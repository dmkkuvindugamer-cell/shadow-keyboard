package com.shadow.kb

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView

class ShadowIME : InputMethodService() {

    private var isSinhalaMode = true
    private var isShiftOn = false
    private val singlishBuffer = StringBuilder()
    private var lastConvertedLength = 0

    private val sinhalaMap = mapOf(
        "q" to "ද", "w" to "ව", "e" to "එ", "r" to "ර", "t" to "ට",
        "y" to "ය", "u" to "උ", "i" to "ඉ", "o" to "ඔ", "p" to "ප",
        "a" to "අ", "s" to "ස", "d" to "ඩ", "f" to "ෆ", "g" to "ග",
        "h" to "හ", "j" to "ජ", "k" to "ක", "l" to "ල",
        "z" to "ඦ", "x" to "ං", "c" to "ක", "v" to "ව", "b" to "බ",
        "n" to "න", "m" to "ම"
    )

    private val keyFrames = mutableListOf<Pair<String, FrameLayout>>()
    private lateinit var btnToggle: Button
    private lateinit var tvStatus: TextView

    override fun onCreateInputView(): View {
        val view = layoutInflater.inflate(R.layout.keyboard_view, null)
        val prefs = getSharedPreferences("shadow_kb_prefs", Context.MODE_PRIVATE)

        val showNumberRow = prefs.getBoolean("pref_number_row", true)
        val singlishEnabled = prefs.getBoolean("pref_singlish_mode", true)
        val sizePref = prefs.getString("pref_kb_size", "Normal (100%)") ?: "Normal (100%)"
        val scale = when {
            sizePref.contains("85%") -> 0.85f
            sizePref.contains("120%") -> 1.2f
            else -> 1.0f
        }
        val rowHeightPx = (48 * scale).toInt()

        btnToggle = view.findViewById(R.id.btn_si_toggle)
        tvStatus = view.findViewById(R.id.tv_kb_status)
        tvStatus.text = if (singlishEnabled) "SHADOW • SINGLISH READY" else "SHADOW"

        val rowNumbers = view.findViewById<LinearLayout>(R.id.row_numbers)
        val row1 = view.findViewById<LinearLayout>(R.id.row_1)
        val row2 = view.findViewById<LinearLayout>(R.id.row_2)
        val row3 = view.findViewById<LinearLayout>(R.id.row_3)

        listOf(row1, row2, row3).forEach { r ->
            r.layoutParams = r.layoutParams.apply { height = rowHeightPx }
        }

        rowNumbers.removeAllViews()
        if (showNumberRow) {
            rowNumbers.visibility = View.VISIBLE
            listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0").forEach { num ->
                val b = Button(this).apply {
                    text = num
                    textSize = 13f
                    setTextColor(Color.parseColor("#E6E6EC"))
                    background = keyBgDrawable()
                    setPadding(0, 0, 0, 0)
                    layoutParams = LinearLayout.LayoutParams(
                        0,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        1f
                    ).apply { setMargins(2, 1, 2, 1) }
                    setOnClickListener {
                        resetSinglishBuffer()
                        currentInputConnection?.commitText(num, 1)
                    }
                }
                rowNumbers.addView(b)
            }
        } else {
            rowNumbers.visibility = View.GONE
        }

        keyFrames.clear()
        listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p").forEach {
            row1.addView(createPhotoStyleKey(it, singlishEnabled))
        }
        listOf("a", "s", "d", "f", "g", "h", "j", "k", "l").forEach {
            row2.addView(createPhotoStyleKey(it, singlishEnabled))
        }

        val shiftBtn = createBottomActionButton("⇧", 1.25f) {
            isShiftOn = !isShiftOn
            refreshKeyLabels()
        }
        row3.addView(shiftBtn)

        listOf("z", "x", "c", "v", "b", "n", "m").forEach {
            row3.addView(createPhotoStyleKey(it, singlishEnabled))
        }

        val delBtn = createBottomActionButton("⌫", 1.25f) {
            if (singlishBuffer.isNotEmpty()) {
                singlishBuffer.deleteCharAt(singlishBuffer.length - 1)
                updateSinglishText()
            } else {
                currentInputConnection?.deleteSurroundingText(1, 0)
            }
        }
        row3.addView(delBtn)

        val toggleAction = View.OnClickListener {
            isSinhalaMode = !isSinhalaMode
            resetSinglishBuffer()
            btnToggle.text = if (isSinhalaMode) "සිං" else "EN"
            refreshKeyLabels()
        }
        btnToggle.setOnClickListener(toggleAction)
        view.findViewById<Button>(R.id.btn_globe).setOnClickListener(toggleAction)

        view.findViewById<Button>(R.id.btn_hide_kb).setOnClickListener {
            resetSinglishBuffer()
            requestHideSelf(0)
        }

        view.findViewById<Button>(R.id.btn_123).setOnClickListener {
            resetSinglishBuffer()
            currentInputConnection?.commitText("123", 1)
        }

        view.findViewById<Button>(R.id.btn_comma).setOnClickListener {
            resetSinglishBuffer()
            currentInputConnection?.commitText(",", 1)
        }

        view.findViewById<Button>(R.id.btn_space).setOnClickListener {
            resetSinglishBuffer()
            currentInputConnection?.commitText(" ", 1)
        }

        view.findViewById<Button>(R.id.btn_dot).setOnClickListener {
            resetSinglishBuffer()
            currentInputConnection?.commitText(".", 1)
        }

        view.findViewById<Button>(R.id.btn_enter).setOnClickListener {
            resetSinglishBuffer()
            currentInputConnection?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
            currentInputConnection?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
        }

        refreshKeyLabels()
        return view
    }

    private fun resetSinglishBuffer() {
        singlishBuffer.clear()
        lastConvertedLength = 0
    }

    private fun updateSinglishText() {
        val ic = currentInputConnection ?: return
        if (lastConvertedLength > 0) {
            ic.deleteSurroundingText(lastConvertedLength, 0)
            lastConvertedLength = 0
        }
        if (singlishBuffer.isNotEmpty()) {
            val converted = SinglishConverter.convertWord(singlishBuffer.toString())
            ic.commitText(converted, 1)
            lastConvertedLength = converted.length
        }
    }

    private fun keyBgDrawable(): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(Color.parseColor("#252529"))
            cornerRadius = 14f
        }
    }

    private fun createPhotoStyleKey(enKey: String, singlishEnabled: Boolean): FrameLayout {
        val siChar = sinhalaMap[enKey] ?: enKey

        val frame = FrameLayout(this).apply {
            background = keyBgDrawable()
            isClickable = true
            isFocusable = true
            layoutParams = LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.MATCH_PARENT,
                1f
            ).apply { setMargins(2, 1, 2, 1) }
        }

        val tvMain = TextView(this).apply {
            tag = "main"
            text = if (isShiftOn) enKey.uppercase() else enKey
            textSize = 18f
            setTextColor(Color.parseColor("#E6E6EC"))
            gravity = Gravity.CENTER
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        val tvHint = TextView(this).apply {
            tag = "hint"
            text = siChar
            textSize = 10f
            setTextColor(Color.parseColor("#C8C8D2"))
            gravity = Gravity.TOP or Gravity.END
            setPadding(0, 4, 8, 0)
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        frame.addView(tvMain)
        frame.addView(tvHint)

        frame.setOnClickListener {
            if (isSinhalaMode) {
                resetSinglishBuffer()
                currentInputConnection?.commitText(siChar, 1)
            } else if (singlishEnabled) {
                singlishBuffer.append(enKey)
                updateSinglishText()
            } else {
                val out = if (isShiftOn) enKey.uppercase() else enKey
                currentInputConnection?.commitText(out, 1)
            }
        }

        frame.setOnLongClickListener {
            resetSinglishBuffer()
            currentInputConnection?.commitText(siChar, 1)
            true
        }

        keyFrames.add(enKey to frame)
        return frame
    }

    private fun createBottomActionButton(label: String, weight: Float, onClick: () -> Unit): Button {
        return Button(this).apply {
            text = label
            textSize = 15f
            setTextColor(Color.parseColor("#D8D8E0"))
            background = keyBgDrawable()
            setPadding(0, 0, 0, 0)
            layoutParams = LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.MATCH_PARENT,
                weight
            ).apply { setMargins(2, 1, 2, 1) }
            setOnClickListener { onClick() }
        }
    }

    private fun refreshKeyLabels() {
        for ((enKey, frame) in keyFrames) {
            val tvMain = frame.findViewWithTag<TextView>("main")
            val tvHint = frame.findViewWithTag<TextView>("hint")
            val siChar = sinhalaMap[enKey] ?: enKey
            val enLabel = if (isShiftOn) enKey.uppercase() else enKey
            if (isSinhalaMode) {
                tvMain.text = siChar
                tvHint.text = enLabel
            } else {
                tvMain.text = enLabel
                tvHint.text = siChar
            }
        }
    }
}
