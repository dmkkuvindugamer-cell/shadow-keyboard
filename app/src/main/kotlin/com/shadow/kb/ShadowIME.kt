package com.shadow.kb

import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.text.InputType
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast

data class ShadowRuntimeConfig(
    val themeId: String = "shadow_obsidian",
    val rgbMode: String = "neon_red",
    val gamingMode: Boolean = false,
    val incognitoMode: Boolean = false
)

class ShadowIME : InputMethodService() {

    private val shadowPrefSyncReceiver = object : android.content.BroadcastReceiver() {
        override fun onReceive(context: android.content.Context?, intent: android.content.Intent?) {
            try {
                applySyncedRuntimeSettings()
            } catch (_: Exception) {
            }
        }
    }

    private fun applySyncedRuntimeSettings() {
        try {
            val cfg = loadShadowRuntimeConfig()
            val lang = kbPrefs.getString("pref_language_selection", "") ?: ""
            when (lang) {
                "සිංහල" -> if (::btnSiToggle.isInitialized) btnSiToggle.performClick()
                "English" -> if (::btnEnMode.isInitialized) btnEnMode.performClick()
                val cfg = loadShadowRuntimeConfig()
                val tag = if (cfg.gamingMode) " [GAMING]" else if (cfg.incognitoMode) " [INCOGNITO]" else ""
                tvStatus.text = "${cfg.themeId} • ${cfg.rgbMode}$tag"
        } catch (_: Exception) {
        }
    }



    private lateinit var kbPrefs: SharedPreferences
    private var rootView: View? = null

    private var isSinhalaMode = true
    private var isShiftActive = false
    private var isSymbolMode = false

    private val singlishBuffer = StringBuilder()
    private var lastConvertedLength = 0

    private var calcExpr = StringBuilder()
    private val keyButtons = mutableListOf<Button>()

    private lateinit var btnSiToggle: Button
    private lateinit var btnEnMode: Button
    private lateinit var btnCalcToggle: Button
    private lateinit var btnNoteToggle: Button
    private lateinit var tvStatus: TextView

    private val numberKeys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
    private val enRow1 = listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p")
    private val enRow2 = listOf("a", "s", "d", "f", "g", "h", "j", "k", "l")
    private val enRow3 = listOf("z", "x", "c", "v", "b", "n", "m")

    private val siRow1 = listOf("ං", "ඃ", "එ", "ර", "ත", "ය", "උ", "ඉ", "ඔ", "ප")
    private val siRow2 = listOf("අ", "ස", "ද", "ෆ", "ග", "හ", "ජ", "ක", "ල")
    private val siRow3 = listOf("ඓ", "ඔෟ", "ච", "ව", "බ", "න", "ම")

    private val symbolRow1 = listOf("!", "@", "#", "$", "%", "^", "&", "*", "(", ")")
    private val symbolRow2 = listOf("-", "_", "=", "+", "[", "]", "{", "}", "|")
    private val symbolRow3 = listOf("~", "`", ";", ":", "'", "\"", "\\", "/", "?")

    override fun onCreate() {
        super.onCreate()
        try {
            val filter = android.content.IntentFilter("com.shadow.kb.ACTION_SYNC_PREFS")
            if (android.os.Build.VERSION.SDK_INT >= 33) {
                registerReceiver(shadowPrefSyncReceiver, filter, android.content.Context.RECEIVER_NOT_EXPORTED)
            } else {
                registerReceiver(shadowPrefSyncReceiver, filter)
            }
        } catch (_: Exception) {
        }
    }

    override fun onDestroy() {
        try {
            unregisterReceiver(shadowPrefSyncReceiver)
        } catch (_: Exception) {
        }
        super.onDestroy()
    }

    private fun loadShadowRuntimeConfig(): ShadowRuntimeConfig {
        return try {
            ShadowRuntimeConfig(
                themeId = kbPrefs.getString("pref_theme_id", "shadow_obsidian") ?: "shadow_obsidian",
                rgbMode = kbPrefs.getString("pref_rgb_mode", "neon_red") ?: "neon_red",
                gamingMode = kbPrefs.getBoolean("pref_gaming_mode", false),
                incognitoMode = kbPrefs.getBoolean("pref_incognito_mode", false)
            )
        } catch (_: Exception) {
            ShadowRuntimeConfig()
        }
    }

    override fun onCreateInputView(): View {
        val inflater = layoutInflater
        val view = inflater.inflate(R.layout.keyboard_view, null)
        rootView = view

        btnSiToggle = view.findViewById(R.id.btn_si_toggle)
        btnEnMode = view.findViewById(R.id.btn_en_mode)
        btnCalcToggle = view.findViewById(R.id.btn_calc_toggle)
        btnNoteToggle = view.findViewById(R.id.btn_note_toggle)
        tvStatus = view.findViewById(R.id.tv_kb_status)

        btnSiToggle.setOnClickListener {
            isSinhalaMode = true
            isSymbolMode = false
            singlishBuffer.clear()
            lastConvertedLength = 0
            updateModeButtonsVisual()
            rebuildKeys()
        }

        btnEnMode.setOnClickListener {
            isSinhalaMode = false
            isSymbolMode = false
            singlishBuffer.clear()
            lastConvertedLength = 0
            updateModeButtonsVisual()
            rebuildKeys()
        }

        val calcPanel = view.findViewById<View>(R.id.panel_calculator)
        val notePanel = view.findViewById<View>(R.id.panel_notepad)

        btnCalcToggle.setOnClickListener {
            val nextVis = if (calcPanel?.visibility == View.VISIBLE) View.GONE else View.VISIBLE
            calcPanel?.visibility = nextVis
            notePanel?.visibility = View.GONE
        }

        btnNoteToggle.setOnClickListener {
            val nextVis = if (notePanel?.visibility == View.VISIBLE) View.GONE else View.VISIBLE
            notePanel?.visibility = nextVis
            calcPanel?.visibility = View.GONE
        }

        wireCalculator(view)
        wireNotepad(view)
        wireBottomRow(view)
        wireShadowToolbar(view, kbPrefs)

        updateModeButtonsVisual()
        rebuildKeys()
        applyDynamicKeyboardHeight(view)

        return view
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        singlishBuffer.clear()
        lastConvertedLength = 0
        rootView?.let { applyDynamicKeyboardHeight(it) }
        updateModeButtonsVisual()
        rebuildKeys()
    }

    private fun applyDynamicKeyboardHeight(view: View) {
        val scale = (kbPrefs.getInt("pref_kb_height_pct", 100).coerceIn(80, 130)) / 100f
        val rowNum = view.findViewById<LinearLayout>(R.id.row_numbers)
        val r1 = view.findViewById<LinearLayout>(R.id.row_1)
        val r2 = view.findViewById<LinearLayout>(R.id.row_2)
        val r3 = view.findViewById<LinearLayout>(R.id.row_3)
        val rBot = view.findViewById<LinearLayout>(R.id.row_bottom)

        fun scaleHeight(baseDp: Int): Int {
            val density = resources.displayMetrics.density
            return (baseDp * density * scale).toInt().coerceAtLeast(28)
        }

        rowNum?.layoutParams = rowNum.layoutParams?.apply { height = scaleHeight(42) }
        r1?.layoutParams = r1.layoutParams?.apply { height = scaleHeight(54) }
        r2?.layoutParams = r2.layoutParams?.apply { height = scaleHeight(54) }
        r3?.layoutParams = r3.layoutParams?.apply { height = scaleHeight(54) }
        rBot?.layoutParams = rBot.layoutParams?.apply { height = scaleHeight(54) }
    }

    private fun updateModeButtonsVisual() {
        val langLabel = kbPrefs.getString("pref_language_selection", "English + සිංහල (Both)")
            ?: "English + සිංහල (Both)"
        val modeText = when {
            isSymbolMode -> "SHADOW KEYBOARD • SYMBOLS"
            isSinhalaMode -> "SHADOW KEYBOARD • $langLabel"
            else -> "SHADOW KEYBOARD • ENGLISH"
        }
        tvStatus.text = modeText
    }

    private fun rebuildKeys() {
        val view = rootView ?: return
        keyButtons.clear()

        val rowNum = view.findViewById<LinearLayout>(R.id.row_numbers) ?: return
        val row1 = view.findViewById<LinearLayout>(R.id.row_1) ?: return
        val row2 = view.findViewById<LinearLayout>(R.id.row_2) ?: return
        val row3 = view.findViewById<LinearLayout>(R.id.row_3) ?: return

        rowNum.removeAllViews()
        row1.removeAllViews()
        row2.removeAllViews()
        row3.removeAllViews()

        for (num in numberKeys) {
            rowNum.addView(createCharKey(num, 1f))
        }

        val r1Chars = when {
            isSymbolMode -> symbolRow1
            isSinhalaMode -> siRow1
            else -> enRow1.map { if (isShiftActive) it.uppercase() else it }
        }
        for (ch in r1Chars) {
            row1.addView(createCharKey(ch, 1f))
        }

        val r2Chars = when {
            isSymbolMode -> symbolRow2
            isSinhalaMode -> siRow2
            else -> enRow2.map { if (isShiftActive) it.uppercase() else it }
        }
        for (ch in r2Chars) {
            row2.addView(createCharKey(ch, 1f))
        }

        val shiftBtn = createActionKey(if (isShiftActive) "⇧" else "↑", 1.35f) {
            if (!isSymbolMode) {
                isShiftActive = !isShiftActive
                rebuildKeys()
            }
        }
        row3.addView(shiftBtn)

        val r3Chars = when {
            isSymbolMode -> symbolRow3
            isSinhalaMode -> siRow3
            else -> enRow3.map { if (isShiftActive) it.uppercase() else it }
        }
        for (ch in r3Chars) {
            row3.addView(createCharKey(ch, 1f))
        }

        val delBtn = createActionKey("⌫", 1.35f) {
            handleBackspace()
        }
        row3.addView(delBtn)
    }

    private fun createCharKey(label: String, weight: Float): Button {
        return Button(this).apply {
            text = label
            textSize = if (isSinhalaMode && !isSymbolMode) 16f else 15f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            background = makeKeyDrawable("#1A080C", "#FF2A3C")
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, weight).apply {
                setMargins(3, 2, 3, 2)
            }
            setOnClickListener {
                playKeyFeedback()
                onCharacterTyped(label)
            }
            keyButtons.add(this)
        }
    }

    private fun createActionKey(label: String, weight: Float, onClick: () -> Unit): Button {
        return Button(this).apply {
            text = label
            textSize = 14f
            setTextColor(Color.parseColor("#FF6B6B"))
            typeface = Typeface.DEFAULT_BOLD
            background = makeKeyDrawable("#26090F", "#FF3B30")
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, weight).apply {
                setMargins(3, 2, 3, 2)
            }
            setOnClickListener {
                playKeyFeedback()
                onClick()
            }
            keyButtons.add(this)
        }
    }

    private fun createSimpleSymbolKey(sym: String, weight: Float): Button {
        return createCharKey(sym, weight)
    }

    private fun makeKeyDrawable(bgHex: String, strokeHex: String): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 12f
            setColor(Color.parseColor(bgHex))
            setStroke(2, Color.parseColor(strokeHex))
        }
    }

    private fun onCharacterTyped(ch: String) {
        val ic = currentInputConnection ?: return
        val langPref = kbPrefs.getString("pref_language_selection", "English + සිංහල (Both)")
            ?: "English + සිංහල (Both)"

        if (!isSymbolMode && isSinhalaMode && langPref == "English + සිංහල (Both)" && ch.length == 1 && ch[0].isLetter()) {
            singlishBuffer.append(ch.lowercase())
            val converted = convertSinglishToSinhala(singlishBuffer.toString())
            if (lastConvertedLength > 0) {
                ic.deleteSurroundingText(lastConvertedLength, 0)
            }
            ic.commitText(converted, 1)
            lastConvertedLength = converted.length
            return
        }

        singlishBuffer.clear()
        lastConvertedLength = 0
        ic.commitText(ch, 1)
        if (isShiftActive && !isSinhalaMode && !isSymbolMode) {
            isShiftActive = false
            rebuildKeys()
        }
    }

    private fun handleBackspace() {
        val ic = currentInputConnection ?: return
        if (singlishBuffer.isNotEmpty() && lastConvertedLength > 0) {
            singlishBuffer.deleteCharAt(singlishBuffer.length - 1)
            ic.deleteSurroundingText(lastConvertedLength, 0)
            if (singlishBuffer.isNotEmpty()) {
                val converted = convertSinglishToSinhala(singlishBuffer.toString())
                ic.commitText(converted, 1)
                lastConvertedLength = converted.length
            } else {
                lastConvertedLength = 0
            }
            return
        }
        ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DEL))
        ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DEL))
    }

    private fun convertSinglishToSinhala(input: String): String {
        val map = listOf(
            "ksha" to "ක්ෂ", "nya" to "ඥ", "gn" to "ඥ", "ndh" to "ඳ", "nd" to "ඬ", "mb" to "ඹ", "ng" to "ඟ",
            "sh" to "ෂ", "ch" to "ච", "th" to "ථ", "dh" to "ධ", "kh" to "ඛ", "gh" to "ඝ", "ph" to "ඵ", "bh" to "භ",
            "aa" to "ආ", "ae" to "ඇ", "aee" to "ඈ", "ii" to "ඊ", "uu" to "ඌ", "ee" to "ඒ", "oo" to "ඕ", "au" to "ඖ",
            "a" to "අ", "i" to "ඉ", "u" to "උ", "e" to "එ", "o" to "ඔ",
            "k" to "ක", "g" to "ග", "c" to "ච", "j" to "ජ", "t" to "ට", "d" to "ඩ", "n" to "න", "p" to "ප",
            "b" to "බ", "m" to "ම", "y" to "ය", "r" to "ර", "l" to "ල", "v" to "ව", "w" to "ව", "s" to "ස", "h" to "හ", "f" to "ෆ"
        )
        var out = input.lowercase()
        for ((k, v) in map) {
            out = out.replace(k, v)
        }
        return out
    }

    private fun wireBottomRow(view: View) {
        val btn123 = view.findViewById<Button>(R.id.btn_123)
        val btnGlobe = view.findViewById<Button>(R.id.btn_globe)
        val btnComma = view.findViewById<Button>(R.id.btn_comma)
        val btnSpace = view.findViewById<Button>(R.id.btn_space)
        val btnDot = view.findViewById<Button>(R.id.btn_dot)
        val btnEnter = view.findViewById<Button>(R.id.btn_enter)

        val savedLang = kbPrefs.getString("pref_language_selection", "English + සිංහල (Both)")
            ?: "English + සිංහල (Both)"
        btnSpace?.text = "කුවි"

        btn123?.setOnClickListener {
            playKeyFeedback()
            isSymbolMode = !isSymbolMode
            btn123.text = if (isSymbolMode) "ABC" else "?123"
            singlishBuffer.clear()
            lastConvertedLength = 0
            updateModeButtonsVisual()
            rebuildKeys()
        }

        btnGlobe?.setOnClickListener {
            playKeyFeedback()
            currentInputConnection?.commitText("😊", 1)
        }

        btnComma?.setOnClickListener {
            playKeyFeedback()
            singlishBuffer.clear()
            lastConvertedLength = 0
            currentInputConnection?.commitText(",", 1)
        }

        btnSpace?.setOnClickListener {
            playKeyFeedback()
            if (singlishBuffer.isNotEmpty()) {
                singlishBuffer.clear()
                lastConvertedLength = 0
                currentInputConnection?.commitText(" ", 1)
            } else {
                showLanguageSelectorPopup(it, kbPrefs, view.findViewById(R.id.btn_tb_lang), btnSpace)
            }
        }

        btnDot?.setOnClickListener {
            playKeyFeedback()
            singlishBuffer.clear()
            lastConvertedLength = 0
            currentInputConnection?.commitText(".", 1)
        }

        btnEnter?.setOnClickListener {
            playKeyFeedback()
            singlishBuffer.clear()
            lastConvertedLength = 0
            val ic = currentInputConnection ?: return@setOnClickListener
            val action = currentInputEditorInfo?.imeOptions?.and(EditorInfo.IME_MASK_ACTION) ?: 0
            if (action != EditorInfo.IME_ACTION_NONE && action != EditorInfo.IME_ACTION_UNSPECIFIED) {
                ic.performEditorAction(action)
            } else {
                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
                ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
            }
        }
    }

    private fun wireShadowToolbar(view: View, prefs: SharedPreferences) {
        val btnTopSi = view.findViewById<Button>(R.id.btn_top_select_si)
        val btnTopEn = view.findViewById<Button>(R.id.btn_top_select_en)
        val btnTbMenu = view.findViewById<Button>(R.id.btn_tb_menu)
        val btnTbEmoji = view.findViewById<Button>(R.id.btn_tb_emoji)
        val btnTbGif = view.findViewById<Button>(R.id.btn_tb_gif)
        val btnTbCopy = view.findViewById<Button>(R.id.btn_tb_copy)
        val btnTbLang = view.findViewById<Button>(R.id.btn_tb_lang)
        val btnTbAi = view.findViewById<Button>(R.id.btn_tb_ai)
        val btnTbSettings = view.findViewById<Button>(R.id.btn_tb_settings)
        val btnQuickSi = view.findViewById<Button>(R.id.btn_quick_si)
        val btnQuickEn = view.findViewById<Button>(R.id.btn_quick_en)
        val btnVoice = view.findViewById<Button>(R.id.btn_voice)
        val btnHide = view.findViewById<Button>(R.id.btn_hide_kb)
        val btnSpace = view.findViewById<Button>(R.id.btn_space)

        val emojiStrip = view.findViewById<View>(R.id.quick_emoji_strip)
        val calcPanel = view.findViewById<View>(R.id.panel_calculator)
        val notePanel = view.findViewById<View>(R.id.panel_notepad)

        fun syncTopLanguageButtons() {
            if (isSinhalaMode) {
                btnTopSi?.setBackgroundColor(0xFF8B151B.toInt())
                btnTopSi?.setTextColor(0xFFFFFFFF.toInt())
                btnTopEn?.setBackgroundColor(0xFF1A0A0D.toInt())
                btnTopEn?.setTextColor(0xFFFF7A7A.toInt())
            } else {
                btnTopEn?.setBackgroundColor(0xFF8B151B.toInt())
                btnTopEn?.setTextColor(0xFFFFFFFF.toInt())
                btnTopSi?.setBackgroundColor(0xFF1A0A0D.toInt())
                btnTopSi?.setTextColor(0xFFFF7A7A.toInt())
            }
        }

        btnTopSi?.setOnClickListener {
            playKeyFeedback()
            if (!isSinhalaMode) btnSiToggle.performClick()
            prefs.edit().putString("pref_language_selection", "සිංහල").putString("pref_kb_lang", "සිංහල").apply()
            btnSpace?.text = "කුවි"
            syncTopLanguageButtons()
            }
        }

        btnTopEn?.setOnClickListener {
            playKeyFeedback()
            if (isSinhalaMode) btnEnMode.performClick()
            prefs.edit().putString("pref_language_selection", "English").putString("pref_kb_lang", "English").apply()
            btnSpace?.text = "කුවි"
            syncTopLanguageButtons()
        }

        btnQuickSi?.setOnClickListener { btnTopSi?.performClick() }
        btnQuickEn?.setOnClickListener { btnTopEn?.performClick() }

        btnTbMenu?.setOnClickListener {
            playKeyFeedback()
            val showCalc = calcPanel?.visibility != View.VISIBLE
            calcPanel?.visibility = if (showCalc) View.VISIBLE else View.GONE
            notePanel?.visibility = View.GONE
        }

        btnTbEmoji?.setOnClickListener {
            playKeyFeedback()
            val pickerPanel = view.findViewById<View>(R.id.emoji_picker_panel)
            val strip = emojiStrip
            if (pickerPanel != null) {
                if (pickerPanel.visibility == View.VISIBLE) {
                    pickerPanel.visibility = View.GONE
                    strip?.visibility = View.GONE
                } else {
                    populateEmojiPickerPanel(view)
                    pickerPanel.visibility = View.VISIBLE
                    strip?.visibility = View.VISIBLE
                }
            } else if (strip != null) {
                strip.visibility = if (strip.visibility == View.VISIBLE) View.GONE else View.VISIBLE
            }
        }

        fun insertTextNow(txtVal: String) {
            currentInputConnection?.commitText(txtVal, 1)
        }

        view.findViewById<Button>(R.id.btn_emoji_heart)?.setOnClickListener {
            playKeyFeedback()
            insertTextNow("❤️")
        }
        view.findViewById<Button>(R.id.btn_emoji_haha)?.setOnClickListener {
            playKeyFeedback()
            insertTextNow("😂")
        }
        view.findViewById<Button>(R.id.btn_emoji_love)?.setOnClickListener {
            playKeyFeedback()
            insertTextNow("😍")
        }
        view.findViewById<Button>(R.id.btn_emoji_fire)?.setOnClickListener {
            playKeyFeedback()
            insertTextNow("🔥")
        }

        btnTbGif?.setOnClickListener {
            playKeyFeedback()
            insertTextNow("✨🔥")
        }

        btnTbCopy?.setOnClickListener {
            playKeyFeedback()
            showClipboardHistoryPopup(prefs)
        }

        btnTbLang?.setOnClickListener {
            playKeyFeedback()
            showLanguageSelectorPopup(it, prefs, btnTbLang, btnSpace)
        }

        btnTbAi?.setOnClickListener {
            playKeyFeedback()
            val ic = currentInputConnection ?: return@setOnClickListener
            val before = ic.getTextBeforeCursor(120, 0)?.toString().orEmpty()
            if (before.isNotBlank()) {
                val fixed = fixBasicGrammar(before)
                ic.deleteSurroundingText(before.length, 0)
                ic.commitText(fixed, 1)
            } else {
                ic.commitText("ආයුබෝවන්! මම කොහොමද උදව් කරන්නේ? ✨", 1)
            }
        }

        btnTbSettings?.setOnClickListener {
            playKeyFeedback()
            val intent = Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(intent)
        }

        btnVoice?.setOnClickListener {
            playKeyFeedback()
            try {
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (isSinhalaMode) "si-LK" else "en-US")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                startActivity(intent)
            } catch (_: Exception) {
                Toast.makeText(this, "Voice input unavailable", Toast.LENGTH_SHORT).show()
            }
        }

        btnHide?.setOnClickListener {
            playKeyFeedback()
            requestHideSelf(0)
        }

        syncTopLanguageButtons()
    }

    private fun showLanguageSelectorPopup(
        anchorView: View,
        prefs: SharedPreferences,
        btnLang: Button?,
        btnSpace: Button?
    ) {
        val options = arrayOf(
            "English",
            "සිංහල",
            "English + සිංහල (Both)"
        )
        val current = prefs.getString("pref_language_selection", "English + සිංහල (Both)")
            ?: "English + සිංහල (Both)"
        val checkedIdx = options.indexOf(current).coerceAtLeast(2)

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#14070A"))
            setPadding(28, 22, 28, 22)
        }

        val titleView = TextView(this).apply {
            text = "🌐 Select Language"
            setTextColor(Color.WHITE)
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(8, 0, 8, 12)
        }
        container.addView(titleView)

        val radioGroup = RadioGroup(this).apply {
            orientation = RadioGroup.VERTICAL
        }

        val dialogRef = arrayOfNulls<AlertDialog>(1)

        options.forEachIndexed { index, label ->
            val rb = RadioButton(this).apply {
                text = label
                textSize = 14f
                setTextColor(Color.WHITE)
                setPadding(12, 14, 12, 14)
                isChecked = (index == checkedIdx)
                setOnClickListener {
                    prefs.edit()
                        .putString("pref_language_selection", label)
                        .putString("pref_kb_lang", label)
                        .apply()

                    when (label) {
                        "සිංහල" -> if (!isSinhalaMode) btnSiToggle.performClick()
                        "English" -> if (isSinhalaMode) btnEnMode.performClick()
                        else -> if (!isSinhalaMode) btnSiToggle.performClick()
                    }

                    btnLang?.text = "🌐 $label ▾"
                    btnSpace?.text = "කුවි"
                    updateModeButtonsVisual()
                    rootView?.let { wireShadowToolbar(it, prefs) }
                    dialogRef[0]?.dismiss()
                }
            }
            radioGroup.addView(rb)
        }

        container.addView(radioGroup)

        val dialog = AlertDialog.Builder(this)
            .setView(container)
            .create()
        dialogRef[0] = dialog
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.parseColor("#14070A")))
        dialog.window?.setGravity(Gravity.CENTER)
        dialog.show()
    }

    private fun wireCalculator(view: View) {
        val tvExpr = view.findViewById<TextView>(R.id.tv_calc_expr) ?: return
        val digitMap = mapOf(
            R.id.calc_0 to "0", R.id.calc_1 to "1", R.id.calc_2 to "2",
            R.id.calc_3 to "3", R.id.calc_4 to "4", R.id.calc_5 to "5",
            R.id.calc_6 to "6", R.id.calc_7 to "7", R.id.calc_8 to "8",
            R.id.calc_9 to "9", R.id.calc_plus to "+", R.id.calc_minus to "-",
            R.id.calc_mul to "*", R.id.calc_div to "/"
        )
        for ((id, token) in digitMap) {
            view.findViewById<Button>(id)?.setOnClickListener {
                calcExpr.append(token.toString())
                tvExpr.text = calcExpr.toString()
            }
        }
        view.findViewById<Button>(R.id.btn_calc_clear)?.setOnClickListener {
            calcExpr.clear()
            tvExpr.text = "0"
        }
        view.findViewById<Button>(R.id.calc_eq)?.setOnClickListener {
            val result = evalSimpleMath(calcExpr.toString())
            calcExpr.clear()
            calcExpr.append(result)
            tvExpr.text = result
        }
        view.findViewById<Button>(R.id.btn_calc_insert)?.setOnClickListener {
            val out = if (calcExpr.isNotEmpty()) calcExpr.toString() else tvExpr.text.toString()
            currentInputConnection?.commitText(out, 1)
        }
    }

    private fun evalSimpleMath(expr: String): String {
        return try {
            val clean = expr.replace(" ", "")
            val tokens = Regex("(?=[+\\-*/])|(?<=[+\\-*/])").split(clean).filter { it.isNotEmpty() }
            if (tokens.isEmpty()) return "0"
            var acc = tokens[0].toDouble()
            var i = 1
            while (i + 1 < tokens.size) {
                val op = tokens[i]
                val num = tokens[i + 1].toDoubleOrNull() ?: 0.0
                when (op) {
                    "+" -> acc += num
                    "-" -> acc -= num
                    "*" -> acc *= num
                    "/" -> if (num != 0.0) acc /= num
                }
                i += 2
            }
            if (acc % 1.0 == 0.0) acc.toLong().toString() else acc.toString()
        } catch (_: Exception) {
            "0"
        }
    }

    private fun wireNotepad(view: View) {
        val etNote = view.findViewById<EditText>(R.id.et_quick_note) ?: return
        etNote.setText(kbPrefs.getString("saved_quick_note", "") ?: "")

        view.findViewById<Button>(R.id.btn_note_save)?.setOnClickListener {
            val txtVal = etNote.text?.toString().orEmpty()
            kbPrefs.edit().putString("saved_quick_note", txtVal).apply()
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            cm?.setPrimaryClip(ClipData.newPlainText("ShadowNote", txtVal))
            Toast.makeText(this, "Saved", Toast.LENGTH_SHORT).show()
        }

        view.findViewById<Button>(R.id.btn_note_insert)?.setOnClickListener {
            val txtVal = etNote.text?.toString().orEmpty()
            if (txtVal.isNotEmpty()) {
                currentInputConnection?.commitText(txtVal, 1)
            }
        }
    }

    private fun fixBasicGrammar(input: String): String {
        val trimmed = input.trim().replace(Regex("\\s+"), " ")
        if (trimmed.isEmpty()) return ""
        val first = trimmed[0]
        return if (first.isLowerCase()) {
            first.uppercaseChar() + trimmed.substring(1)
        } else {
            trimmed
        }
    }

    private fun predictEmojisForText(text: String): List<String> {
        val q = text.lowercase()
        return when {
            "love" in q || "heart" in q || "ආදර" in q -> listOf("❤️", "😍", "💕", "💖")
            "fire" in q || "lit" in q || "hot" in q -> listOf("🔥", "💥", "⚡", "✨")
            "haha" in q || "lol" in q || "funny" in q || "හිනා" in q -> listOf("😂", "🤣", "😹", "😁")
            "sad" in q || "cry" in q || "දුක" in q -> listOf("😢", "😭", "💔", "😔")
            else -> listOf("❤️", "😂", "😍", "🔥")
        }
    }

    private fun mixTwoEmojis(first: String, second: String): String {
        if (first == "❤️" && second == "🔥") return "❤️‍🔥"
        if (first == "😂" && second == "🔥") return "😂🔥"
        if (first == "😍" && second == "❤️") return "🥰"
        return "$first$second"
    }

    private fun applyFancyFont(input: String): String {
        val style = kbPrefs.getString("pref_fancy_font_style", "normal") ?: "normal"
        if (style != "bold_sans") return input
        val sb = StringBuilder()
        for (ch in input) {
            when (ch) {
                in 'A'..'Z' -> sb.appendCodePoint(0x1D5D4 + (ch.code - 'A'.code))
                in 'a'..'z' -> sb.appendCodePoint(0x1D5EE + (ch.code - 'a'.code))
                in '0'..'9' -> sb.appendCodePoint(0x1D7EC + (ch.code - '0'.code))
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun isIncognitoEnabled(): Boolean {
        return kbPrefs.getBoolean("pref_incognito_mode", false)
    }

    private fun getClipboardHistoryItems(): List<String> {
        val raw = kbPrefs.getString("clipboard_history_list", "") ?: ""
        return raw.split("||").map { it.trim() }.filter { it.isNotEmpty() }
    }

    private fun showClipboardHistoryPopup(prefs: SharedPreferences) {
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val currentClip = cm?.primaryClip?.getItemAt(0)?.coerceToText(this)?.toString()?.trim()
        if (!currentClip.isNullOrEmpty() && !isIncognitoEnabled()) {
            saveClipboardHistoryItem(currentClip)
        }

        val items = getClipboardHistoryItems().toMutableList()
        val savedNote = prefs.getString("saved_quick_note", "")?.trim().orEmpty()
        if (savedNote.isNotEmpty() && !items.contains(savedNote)) {
            items.add(savedNote)
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#14070A"))
            setPadding(24, 20, 24, 20)
        }

        val header = TextView(this).apply {
            text = if (isIncognitoEnabled()) "📋 Clipboard History (Incognito)" else "📋 Clipboard History"
            setTextColor(Color.WHITE)
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(4, 0, 4, 12)
        }
        container.addView(header)

        val dialogRef = arrayOfNulls<AlertDialog>(1)

        if (items.isEmpty()) {
            val emptyTv = TextView(this).apply {
                text = "No copied items yet."
                setTextColor(Color.parseColor("#CCCCCC"))
                textSize = 13f
                setPadding(4, 8, 4, 14)
            }
            container.addView(emptyTv)
        } else {
            items.take(8).forEach { entry ->
                val itemBtn = Button(this).apply {
                    text = if (entry.length > 60) entry.take(60) + "..." else entry
                    textSize = 13f
                    isAllCaps = false
                    gravity = Gravity.START or Gravity.CENTER_VERTICAL
                    setTextColor(Color.WHITE)
                    background = makeKeyDrawable("#1F090E", "#FF2A3C")
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply {
                        topMargin = 4
                        bottomMargin = 4
                    }
                    setPadding(16, 12, 16, 12)
                    setOnClickListener {
                        playKeyFeedback()
                        currentInputConnection?.commitText(entry, 1)
                        dialogRef[0]?.dismiss()
                    }
                }
                container.addView(itemBtn)
            }
        }

        val clearBtn = Button(this).apply {
            text = "🗑 Clear History"
            textSize = 12f
            isAllCaps = false
            setTextColor(Color.parseColor("#FF7A7A"))
            setBackgroundColor(Color.parseColor("#280B10"))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = 10
            }
            setOnClickListener {
                playKeyFeedback()
                prefs.edit().putString("clipboard_history_list", "").apply()
                dialogRef[0]?.dismiss()
            }
        }
        container.addView(clearBtn)

        val dialog = AlertDialog.Builder(this)
            .setView(container)
            .create()
        dialogRef[0] = dialog
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.parseColor("#14070A")))
        dialog.window?.setGravity(Gravity.CENTER)
        dialog.show()
    }

    private fun saveClipboardHistoryItem(item: String) {
        if (isIncognitoEnabled() || item.isBlank()) return
        val existing = kbPrefs.getString("clipboard_history_list", "") ?: ""
        val items = existing.split("||").filter { it.isNotBlank() && it != item }.toMutableList()
        items.add(0, item)
        val trimmed = items.take(10).joinToString("||")
        kbPrefs.edit().putString("clipboard_history_list", trimmed).apply()
    }

    private val shadowEmojiCatalog = listOf("😀", "😃", "😄", "😁", "😆", "😅", "😂", "🤣", "🥲", "🥹", "☺️", "😊", "😇", "🙂", "🙃", "😉", "😌", "😍", "🥰", "😘", "😗", "😙", "😚", "😋", "😛", "😝", "😜", "🤪", "🤨", "🧐", "🤓", "😎", "🥸", "🤩", "🥳", "😏", "😒", "😞", "😔", "😟", "😕", "🙁", "☹️", "😣", "😖", "😫", "😩", "🥺", "😢", "😭", "😮‍💨", "😤", "😠", "😡", "🤬", "🤯", "😳", "🥵", "🥶", "😱", "😨", "😰", "😥", "😓", "🫣", "🫡", "🤔", "🫢", "🤭", "🤫", "🤥", "😶", "😶‍🌫️", "😐", "😑", "😬", "🫠", "🙄", "😯", "😦", "😧", "😮", "😲", "🥱", "😴", "🤤", "😪", "😵", "😵‍💫", "🫥", "🤐", "🥴", "🤢", "🤮", "🤧", "😷", "🤒", "🤕", "🤑", "🤠", "😈", "👿", "👹", "👺", "🤡", "💩", "👻", "💀", "☠️", "👽", "👾", "🤖", "🎃", "👋", "🤚", "🖐", "✋", "🖖", "👌", "🤌", "🤏", "✌️🤞", "🫰", "🤟", "🤘", "🤙", "🫵", "👈", "👉", "👇", "☝️", "👍", "👎", "✊", "👊", "🤛", "🤜", "👏", "🫶", "🙌", "👐", "🤲", "🤝", "🙏", "✍️", "💅", "🤳", "💪", "👀", "👅", "👄", "🫦", "💋", "❤️", "🩷", "🧡", "💛", "💚", "💙", "🩵", "💜", "🖤", "🩶", "🤍", "🤎", "❤️‍🔥", "❤️‍🩹", "💔", "💕", "💞", "💓", "💗", "💖", "💘", "💝", "✨", "⭐️", "🌟", "💥", "🔥")

    private fun populateEmojiPickerPanel(view: View) {
        val pickerPanel = view.findViewById<View>(R.id.emoji_picker_panel) ?: return
        val container = view.findViewById<LinearLayout>(R.id.emoji_picker_container) ?: return
        if (container.childCount > 0) return

        val perRow = 7
        var rowLayout: LinearLayout? = null
        shadowEmojiCatalog.forEachIndexed { idx, emo ->
            if (idx % perRow == 0) {
                rowLayout = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply {
                        topMargin = 4
                        bottomMargin = 4
                    }
                }
                container.addView(rowLayout)
            }
            val btn = Button(this).apply {
                text = emo
                textSize = 18f
                setTextColor(Color.WHITE)
                setBackgroundColor(Color.parseColor("#1D090E"))
                layoutParams = LinearLayout.LayoutParams(0, 105, 1f).apply {
                    setMargins(3, 2, 3, 2)
                }
                setOnClickListener {
                    playKeyFeedback()
                    insertEmojiItem(emo)
                }
            }
            rowLayout?.addView(btn)
        }
        pickerPanel.visibility = View.VISIBLE
    }

    private fun insertEmojiItem(emoji: String) {
        singlishBuffer.clear()
        lastConvertedLength = 0
        currentInputConnection?.commitText(emoji, 1)
    }

    private fun playKeyFeedback() {
        try {
            if (kbPrefs.getBoolean("pref_haptic_enabled", true)) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                    vm?.defaultVibrator?.vibrate(VibrationEffect.createOneShot(18, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    val vib = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                    vib?.vibrate(18)
                }
            }
        } catch (_: Exception) {
        }
    }
}

