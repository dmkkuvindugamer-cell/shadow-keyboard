package com.shadow.kb

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Rect
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.net.Uri
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView

class ShadowIME : InputMethodService() {

    private var isSinhalaMode = true
    private var isShiftOn = false
    private val singlishBuffer = StringBuilder()
    private var lastConvertedLength = 0

    private var isSwiping = false
    private var lastSwipedKey: String? = null
    private val swipeWordBuilder = StringBuilder()

    private val calcInput = StringBuilder()

    // Active theme palette
    private var keyBgHex = "#252529"
    private var hintColorHex = "#C8C8D2"
    private var accentColorHex = "#00FFFF"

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

        val themeName = prefs.getString("pref_kb_theme", "Shadow Neon") ?: "Shadow Neon"
        val customPhotoUri = prefs.getString("custom_photo_uri", null)
        applyKeyboardTheme(view, themeName, customPhotoUri)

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
        tvStatus.setTextColor(Color.parseColor(accentColorHex))

        val calcPanel = view.findViewById<LinearLayout>(R.id.panel_calculator)
        val notePanel = view.findViewById<LinearLayout>(R.id.panel_notepad)
        val tvCalcExpr = view.findViewById<TextView>(R.id.tv_calc_expr)
        val etNote = view.findViewById<EditText>(R.id.et_quick_note)
        etNote.setText(prefs.getString("saved_quick_note", ""))

        view.findViewById<Button>(R.id.btn_voice).setOnClickListener {
            val intent = Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                putExtra("start_voice_typing", true)
            }
            startActivity(intent)
        }

        view.findViewById<Button>(R.id.btn_calc_toggle).setOnClickListener {
            notePanel.visibility = View.GONE
            calcPanel.visibility = if (calcPanel.visibility == View.VISIBLE) View.GONE else View.VISIBLE
        }

        view.findViewById<Button>(R.id.btn_note_toggle).setOnClickListener {
            calcPanel.visibility = View.GONE
            notePanel.visibility = if (notePanel.visibility == View.VISIBLE) View.GONE else View.VISIBLE
        }

        fun appendCalc(token: String) {
            calcInput.append(token)
            tvCalcExpr.text = calcInput.toString()
        }

        listOf(
            R.id.calc_0 to "0", R.id.calc_1 to "1", R.id.calc_2 to "2", R.id.calc_3 to "3",
            R.id.calc_4 to "4", R.id.calc_5 to "5", R.id.calc_6 to "6", R.id.calc_7 to "7",
            R.id.calc_8 to "8", R.id.calc_9 to "9", R.id.calc_plus to "+", R.id.calc_minus to "-",
            R.id.calc_mul to "*", R.id.calc_div to "/"
        ).forEach { (id, sym) ->
            view.findViewById<Button>(id).setOnClickListener { appendCalc(sym) }
        }

        view.findViewById<Button>(R.id.btn_calc_clear).setOnClickListener {
            calcInput.clear()
            tvCalcExpr.text = "0"
        }

        view.findViewById<Button>(R.id.calc_eq).setOnClickListener {
            val res = evalSimpleExpression(calcInput.toString())
            calcInput.clear()
            calcInput.append(res)
            tvCalcExpr.text = res
        }

        view.findViewById<Button>(R.id.btn_calc_insert).setOnClickListener {
            val textToInsert = if (tvCalcExpr.text.isNullOrBlank()) "0" else tvCalcExpr.text.toString()
            currentInputConnection?.commitText(textToInsert, 1)
        }

        view.findViewById<Button>(R.id.btn_note_save).setOnClickListener {
            prefs.edit().putString("saved_quick_note", etNote.text.toString()).apply()
            tvStatus.text = "NOTE SAVED"
        }

        view.findViewById<Button>(R.id.btn_note_insert).setOnClickListener {
            val noteText = etNote.text.toString()
            if (noteText.isNotEmpty()) {
                currentInputConnection?.commitText(noteText, 1)
            }
        }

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

    private fun applyKeyboardTheme(root: View, themeName: String, photoUriStr: String?) {
        when (themeName) {
            "Crimson Shadow" -> {
                root.setBackgroundColor(Color.parseColor("#1A0510"))
                keyBgHex = "#330B1E"
                hintColorHex = "#FF85B8"
                accentColorHex = "#FF007F"
            }
            "Cyber Violet" -> {
                root.setBackgroundColor(Color.parseColor("#180A2E"))
                keyBgHex = "#2A144D"
                hintColorHex = "#D8A8FF"
                accentColorHex = "#C060FF"
            }
            "Custom Photo" -> {
                root.setBackgroundColor(Color.parseColor("#120B24"))
                keyBgHex = "#CC1E1338"
                hintColorHex = "#00FFFF"
                accentColorHex = "#00FFFF"
                if (!photoUriStr.isNullOrBlank()) {
                    try {
                        val stream = contentResolver.openInputStream(Uri.parse(photoUriStr))
                        val drawable = BitmapDrawable(resources, stream)
                        root.background = drawable
                    } catch (_: Exception) {
                        root.setBackgroundColor(Color.parseColor("#120B24"))
                    }
                }
            }
            else -> {
                root.setBackgroundColor(Color.parseColor("#120B24"))
                keyBgHex = "#252529"
                hintColorHex = "#00FFFF"
                accentColorHex = "#00FFFF"
            }
        }
    }

    private fun evalSimpleExpression(expr: String): String {
        if (expr.isBlank()) return "0"
        return try {
            val tokens = mutableListOf<String>()
            val numBuf = StringBuilder()
            for (ch in expr) {
                if (ch.isDigit() || ch == '.') {
                    numBuf.append(ch)
                } else if (ch in listOf('+', '-', '*', '/')) {
                    if (numBuf.isNotEmpty()) {
                        tokens.add(numBuf.toString())
                        numBuf.clear()
                    }
                    tokens.add(ch.toString())
                }
            }
            if (numBuf.isNotEmpty()) tokens.add(numBuf.toString())
            if (tokens.isEmpty()) return "0"

            var acc = tokens[0].toDoubleOrNull() ?: return "Err"
            var idx = 1
            while (idx + 1 < tokens.size) {
                val op = tokens[idx]
                val rhs = tokens[idx + 1].toDoubleOrNull() ?: return "Err"
                acc = when (op) {
                    "+" -> acc + rhs
                    "-" -> acc - rhs
                    "*" -> acc * rhs
                    "/" -> if (rhs == 0.0) return "Err" else acc / rhs
                    else -> acc
                }
                idx += 2
            }
            if (acc % 1.0 == 0.0) acc.toLong().toString() else acc.toString()
        } catch (_: Exception) {
            "Err"
        }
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

    private fun findKeyAtRawTouch(rawX: Int, rawY: Int): String? {
        val rect = Rect()
        for ((k, frame) in keyFrames) {
            frame.getGlobalVisibleRect(rect)
            if (rect.contains(rawX, rawY)) {
                return k
            }
        }
        return null
    }

    private fun keyBgDrawable(): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(Color.parseColor(keyBgHex))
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
            setTextColor(Color.parseColor(hintColorHex))
            gravity = Gravity.TOP or Gravity.END
            setPadding(0, 4, 8, 0)
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        frame.addView(tvMain)
        frame.addView(tvHint)

        frame.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    isSwiping = false
                    lastSwipedKey = enKey
                    swipeWordBuilder.clear()
                    swipeWordBuilder.append(enKey)
                    false
                }
                MotionEvent.ACTION_MOVE -> {
                    val hovered = findKeyAtRawTouch(event.rawX.toInt(), event.rawY.toInt())
                    if (hovered != null && hovered != lastSwipedKey) {
                        isSwiping = true
                        lastSwipedKey = hovered
                        swipeWordBuilder.append(hovered)
                        tvStatus.text = "SWIPE: ${swipeWordBuilder}"
                    }
                    false
                }
                MotionEvent.ACTION_UP -> {
                    if (isSwiping && swipeWordBuilder.length > 1) {
                        val swipedRaw = swipeWordBuilder.toString()
                        val outWord = if (isSinhalaMode || singlishEnabled) {
                            SinglishConverter.convertWord(swipedRaw)
                        } else {
                            swipedRaw
                        }
                        resetSinglishBuffer()
                        currentInputConnection?.commitText("$outWord ", 1)
                        tvStatus.text = "SWIPE + SHADOW"
                        isSwiping = false
                        swipeWordBuilder.clear()
                        true
                    } else {
                        isSwiping = false
                        swipeWordBuilder.clear()
                        false
                    }
                }
                else -> false
            }
        }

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
