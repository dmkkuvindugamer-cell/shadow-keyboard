package com.shadow.kb

import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color
import android.inputmethodservice.InputMethodService
import android.net.Uri
import android.view.KeyEvent
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class ShadowIME : InputMethodService() {

    private enum class InputMode { SINGLISH, SINHALA, ENGLISH }

    private var mode = InputMode.SINGLISH
    private val composeBuffer = StringBuilder()
    private lateinit var previewText: TextView

    override fun onCreateInputView(): View {
        val prefs = getSharedPreferences("shadow_prefs", Context.MODE_PRIVATE)
        val view = layoutInflater.inflate(R.layout.keyboard_view, null)

        val bgImage = view.findViewById<ImageView>(R.id.img_custom_bg)
        val photoUriStr = prefs.getString("custom_photo_uri", null)
        if (!photoUriStr.isNullOrBlank()) {
            try {
                bgImage.setImageURI(Uri.parse(photoUriStr))
                bgImage.visibility = View.VISIBLE
            } catch (_: Exception) {
                bgImage.visibility = View.GONE
            }
        }

        val sizeScale = prefs.getFloat("keyboard_size_scale", 1.0f)
        val keyHeight = (42 * sizeScale).toInt().coerceIn(32, 60)

        val numberRow = view.findViewById<LinearLayout>(R.id.row_numbers)
        val showNumbers = prefs.getBoolean("number_row", true)
        numberRow.visibility = if (showNumbers) View.VISIBLE else View.GONE
        populateRow(numberRow, listOf("1","2","3","4","5","6","7","8","9","0"), (34 * sizeScale).toInt())

        populateRow(view.findViewById(R.id.row_1), listOf("q","w","e","r","t","y","u","i","o","p"), keyHeight)
        populateRow(view.findViewById(R.id.row_2), listOf("a","s","d","f","g","h","j","k","l"), keyHeight)
        populateRow(view.findViewById(R.id.row_3), listOf("z","x","c","v","b","n","m"), keyHeight)

        previewText = view.findViewById(R.id.tv_compose_preview)
        val modeBtn = view.findViewById<Button>(R.id.btn_mode_toggle)
        val clipBtn = view.findViewById<Button>(R.id.btn_clip_paste)
        val spaceBtn = view.findViewById<Button>(R.id.btn_space)
        val delBtn = view.findViewById<Button>(R.id.btn_del)
        val enterBtn = view.findViewById<Button>(R.id.btn_enter)

        modeBtn.setOnClickListener {
            flushCompose()
            mode = when (mode) {
                InputMode.SINGLISH -> InputMode.SINHALA
                InputMode.SINHALA -> InputMode.ENGLISH
                InputMode.ENGLISH -> InputMode.SINGLISH
            }
            modeBtn.text = when (mode) {
                InputMode.SINGLISH -> "SING"
                InputMode.SINHALA -> "සිං"
                InputMode.ENGLISH -> "EN"
            }
        }

        clipBtn.setOnClickListener {
            val incognito = prefs.getBoolean("incognito_mode", false)
            if (incognito) {
                Toast.makeText(this, "Incognito ON", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val clipText = cm.primaryClip?.getItemAt(0)?.coerceToText(this)?.toString()
            if (!clipText.isNullOrBlank()) {
                saveClipboardHistory(prefs, clipText)
                currentInputConnection?.commitText(clipText, 1)
            }
        }

        spaceBtn.setOnClickListener {
            flushCompose()
            currentInputConnection?.commitText(" ", 1)
        }

        delBtn.setOnClickListener {
            if (composeBuffer.isNotEmpty()) {
                composeBuffer.deleteCharAt(composeBuffer.length - 1)
                updatePreview()
            } else {
                currentInputConnection?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DEL))
                currentInputConnection?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DEL))
            }
        }

        enterBtn.setOnClickListener {
            flushCompose()
            currentInputConnection?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
            currentInputConnection?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
        }

        return view
    }

    private fun populateRow(container: LinearLayout, keys: List<String>, heightDp: Int) {
        container.removeAllViews()
        keys.forEach { key ->
            val btn = Button(this).apply {
                text = key
                textSize = 13f
                setTextColor(Color.WHITE)
                setBackgroundColor(Color.parseColor("#241542"))
                setPadding(0, 0, 0, 0)
                layoutParams = LinearLayout.LayoutParams(0, heightDp * 2, 1f).apply {
                    marginEnd = 3
                }
                setOnClickListener { onKeyPress(key) }
            }
            container.addView(btn)
        }
    }

    private fun onKeyPress(key: String) {
        when (mode) {
            InputMode.SINGLISH -> {
                if (key.all { it.isDigit() }) {
                    flushCompose()
                    currentInputConnection?.commitText(key, 1)
                } else {
                    composeBuffer.append(key)
                    updatePreview()
                }
            }
            InputMode.SINHALA -> {
                val mapped = SinglishConverter.convertWord(key)
                currentInputConnection?.commitText(mapped.replace("්", ""), 1)
            }
            InputMode.ENGLISH -> {
                currentInputConnection?.commitText(key, 1)
            }
        }
    }

    private fun updatePreview() {
        val raw = composeBuffer.toString()
        val converted = SinglishConverter.convertWord(raw)
        previewText.text = if (raw.isEmpty()) "" else "$raw → $converted"
        currentInputConnection?.setComposingText(converted, 1)
    }

    private fun flushCompose() {
        if (composeBuffer.isNotEmpty()) {
            val converted = SinglishConverter.convertWord(composeBuffer.toString())
            currentInputConnection?.commitText(converted, 1)
            composeBuffer.clear()
            previewText.text = ""
        }
    }

    private fun saveClipboardHistory(prefs: android.content.SharedPreferences, text: String) {
        val existing = prefs.getString("clipboard_history", "") ?: ""
        val items = existing.split("||").filter { it.isNotBlank() }.toMutableList()
        items.remove(text)
        items.add(0, text)
        val trimmed = items.take(15).joinToString("||")
        prefs.edit().putString("clipboard_history", trimmed).apply()
    }
}
