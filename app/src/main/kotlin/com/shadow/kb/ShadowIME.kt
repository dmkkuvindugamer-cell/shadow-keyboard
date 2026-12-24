package com.shadow.kb

import android.inputmethodservice.InputMethodService
import android.view.KeyEvent
import android.view.View
import android.widget.Button

class ShadowIME : InputMethodService() {
    private var isSinhalaMode = true

    override fun onCreateInputView(): View {
        val view = layoutInflater.inflate(R.layout.keyboard_view, null)
        val toggleBtn = view.findViewById<Button>(R.id.btn_si_toggle)
        val spaceBtn = view.findViewById<Button>(R.id.btn_space)
        val enterBtn = view.findViewById<Button>(R.id.btn_enter)

        toggleBtn.setOnClickListener {
            isSinhalaMode = !isSinhalaMode
            toggleBtn.text = if (isSinhalaMode) "සිං" else "EN"
        }
        spaceBtn.setOnClickListener {
            currentInputConnection?.commitText(" ", 1)
        }
        enterBtn.setOnClickListener {
            currentInputConnection?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
            currentInputConnection?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
        }
        return view
    }
}
