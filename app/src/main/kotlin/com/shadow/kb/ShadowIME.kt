package com.shadow.kb

import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.speech.RecognizerIntent
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.TextView
import android.widget.Toast

data class ShadowRuntimeConfig(
    val themeId: String = "shadow_obsidian",
    val rgbMode: String = "neon_red",
    val gamingMode: Boolean = false,
    val incognitoMode: Boolean = false
)

class ShadowIME : InputMethodService() {

    private lateinit var kbPrefs: SharedPreferences
    private lateinit var tvStatus: TextView

    private var calcPanel: View? = null
    private var notePanel: View? = null
    private var emojiStrip: HorizontalScrollView? = null

    private var btnTbEmoji: Button? = null
    private var btnTbGif: Button? = null
    private var btnTbCopy: Button? = null
    private var btnTbLang: Button? = null
    private var btnTbAi: Button? = null
    private var btnTbSettings: Button? = null
    private var btnVoice: Button? = null
    private var btnHide: Button? = null
    private var btnSpace: Button? = null
    private var btnSiToggle: Button? = null
    private var btnEnMode: Button? = null

    private var isSinhalaMode: Boolean = false
    private val calcExpr = StringBuilder()
    private val singlishBuffer = StringBuilder()
    private var lastConvertedLength: Int = 0

    private val shadowPrefSyncReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            try {
                applySyncedRuntimeSettings()
            } catch (_: Exception) {
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        kbPrefs = getSharedPreferences("shadow_kb_prefs", Context.MODE_PRIVATE)
        tvStatus = TextView(this).apply {
            setTextColor(Color.parseColor("#FF2A3C"))
            textSize = 11f
        }
        val filter = IntentFilter("com.shadow.kb.ACTION_SYNC_PREFS")
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(shadowPrefSyncReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                registerReceiver(shadowPrefSyncReceiver, filter)
            }
        } catch (_: Exception) {
        }
        applySyncedRuntimeSettings()
    }

    override fun onDestroy() {
        try {
            unregisterReceiver(shadowPrefSyncReceiver)
        } catch (_: Exception) {
        }
        super.onDestroy()
    }

    override fun onCreateInputView(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#070204"))
            setPadding(8, 8, 8, 8)
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        val calcBox = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(8, 6, 8, 6)
            visibility = View.GONE
        }
        calcPanel = calcBox

        val noteBox = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(8, 6, 8, 6)
            visibility = View.GONE
        }
        notePanel = noteBox

        val strip = HorizontalScrollView(this).apply {
            visibility = View.GONE
        }
        emojiStrip = strip

        val toolbar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        btnTbEmoji = makeToolbarButton("😀")
        btnTbGif = makeToolbarButton("GIF")
        btnTbCopy = makeToolbarButton("COPY")
        btnTbLang = makeToolbarButton(if (isSinhalaMode) "සිං" else "EN")
        btnTbAi = makeToolbarButton("AI")
        btnTbSettings = makeToolbarButton("⚙")
        btnVoice = makeToolbarButton("🎤")
        btnHide = makeToolbarButton("▼")

        listOfNotNull(
            btnTbEmoji, btnTbGif, btnTbCopy, btnTbLang,
            btnTbAi, btnTbSettings, btnVoice, btnHide
        ).forEach { b ->
            toolbar.addView(
                b,
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    setMargins(3, 2, 3, 2)
                }
            )
        }

        val modeRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 6, 0, 6)
        }
        btnSiToggle = makeToolbarButton("සිංහල").apply {
            setOnClickListener {
                playKeyFeedback()
                isSinhalaMode = true
                kbPrefs.edit().putString("pref_language_selection", "සිංහල").apply()
                syncTopLanguageButtons()
                updateModeButtonsVisual()
            }
        }
        btnEnMode = makeToolbarButton("English").apply {
            setOnClickListener {
                playKeyFeedback()
                isSinhalaMode = false
                kbPrefs.edit().putString("pref_language_selection", "English").apply()
                syncTopLanguageButtons()
                updateModeButtonsVisual()
            }
        }
        modeRow.addView(btnSiToggle, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        modeRow.addView(btnEnMode, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        btnSpace = makeToolbarButton("SPACE").apply {
            setOnClickListener {
                playKeyFeedback()
                currentInputConnection?.commitText(" ", 1)
                singlishBuffer.clear()
                lastConvertedLength = 0
            }
        }

        root.addView(tvStatus)
        root.addView(calcBox)
        root.addView(noteBox)
        root.addView(strip)
        root.addView(toolbar)
        root.addView(modeRow)
        root.addView(btnSpace, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        wireShadowToolbar(kbPrefs)
        syncTopLanguageButtons()
        updateModeButtonsVisual()
        return root
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        applySyncedRuntimeSettings()
    }

    private fun wireShadowToolbar(prefs: SharedPreferences) {
        btnTbEmoji?.setOnClickListener {
            playKeyFeedback()
            val stripView = emojiStrip ?: return@setOnClickListener
            if (stripView.visibility == View.VISIBLE) {
                stripView.visibility = View.GONE
            } else {
                calcPanel?.visibility = View.GONE
                notePanel?.visibility = View.GONE
                stripView.visibility = View.VISIBLE
            }
        }

        btnTbGif?.setOnClickListener {
            playKeyFeedback()
            insertEmojiItem("🔥")
        }

        btnTbCopy?.setOnClickListener {
            playKeyFeedback()
            try {
                val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                val clipText = cm?.primaryClip?.getItemAt(0)?.coerceToText(this)?.toString().orEmpty()
                if (clipText.isNotEmpty() && !isIncognitoEnabled()) {
                    saveClipboardHistoryItem(clipText)
                    Toast.makeText(this, "Copied to Shadow history", Toast.LENGTH_SHORT).show()
                } else {
                    val sample = "Shadow KB • #FF2A3C"
                    cm?.setPrimaryClip(ClipData.newPlainText("ShadowKB", sample))
                    if (!isIncognitoEnabled()) saveClipboardHistoryItem(sample)
                }
            } catch (_: Exception) {
            }
        }

        btnTbLang?.setOnClickListener { v ->
            playKeyFeedback()
            val langBtn = btnTbLang ?: return@setOnClickListener
            showLanguageSelectorPopup(v, prefs, langBtn, btnSpace)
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
            try {
                val intent = Intent(this, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                startActivity(intent)
            } catch (_: Exception) {
            }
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
        try {
            val container = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setBackgroundColor(Color.parseColor("#070204"))
                setPadding(12, 8, 12, 8)
            }
            val bEn = makeToolbarButton("English").apply {
                setOnClickListener {
                    isSinhalaMode = false
                    prefs.edit().putString("pref_language_selection", "English").apply()
                    btnLang?.text = "EN"
                    btnSpace?.text = "SPACE"
                    updateModeButtonsVisual()
                }
            }
            val bSi = makeToolbarButton("සිංහල").apply {
                setOnClickListener {
                    isSinhalaMode = true
                    prefs.edit().putString("pref_language_selection", "සිංහල").apply()
                    btnLang?.text = "සිං"
                    btnSpace?.text = "SPACE • සිං"
                    updateModeButtonsVisual()
                }
            }
            container.addView(bEn)
            container.addView(bSi)
            val popup = PopupWindow(
                container,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                true
            )
            popup.showAsDropDown(anchorView)
        } catch (_: Exception) {
        }
    }

    private fun selectNextCatalogFont() {
        try {
            val fonts = FontCatalog.allFonts
            if (fonts.isEmpty()) return
            val current = kbPrefs.getString("pref_font_style", fonts.first()) ?: fonts.first()
            val nextIdx = (fonts.indexOf(current) + 1) % fonts.size
            val nextFont = fonts[nextIdx]
            kbPrefs.edit().putString("pref_font_style", nextFont).apply()
            tvStatus.text = "Font: $nextFont"
            commitStyledText("Shadow")
        } catch (_: Exception) {
        }
    }

    private fun commitStyledText(rawText: String) {
        val ic = currentInputConnection ?: return
        val fontStyle = kbPrefs.getString("pref_font_style", "Basic - Sans serif") ?: "Basic - Sans serif"
        val styled = stylizeTextForFont(rawText, fontStyle)
        ic.commitText(styled, 1)
    }

    private fun stylizeTextForFont(input: String, fontStyle: String): String {
        val key = fontStyle.lowercase()
        return when {
            "gothic" in key || "medieval" in key || "celtic" in key || "fraktur" in key ->
                mapAlphabet(input, "𝔞𝔄","𝔟𝔅","𝔠ℭ","𝔡𝔇","𝔢𝔈","𝔣𝔉","𝔤𝔊","𝔥ℌ","𝔦ℑ","𝔧𝔍","𝔨𝔎","𝔩𝔏","𝔪𝔐","𝔫𝔑","𝔬𝔒","𝔭𝔓","𝔮𝔔","𝔯ℜ","𝔰𝔖","𝔱𝔗","𝔲𝔘","𝔳𝔙","𝔴𝔚","𝔵𝔛","𝔶𝔜","𝔷ℨ")
            "script" in key || "calligraphy" in key || "handwritten" in key || "brush" in key ->
                mapAlphabet(input, "𝒶𝒜","𝒷ℬ","𝒸𝒞","𝒹𝒟","ℯℰ","𝒻ℱ","ℊ𝒢","𝒽ℋ","𝒾ℐ","𝒿𝒥","𝓀𝒦","𝓁ℒ","𝓂ℳ","𝓃𝒩","ℴ𝒪","𝓅𝒫","𝓆𝒬","𝓇ℛ","𝓈𝒮","𝓉𝒯","𝓊𝒰","𝓋𝒱","𝓌𝒲","𝓍𝒳","𝓎𝒴","𝓏𝒵")
            "techno" in key || "fixed width" in key || "sci-fi" in key || "lcd" in key ->
                mapAlphabet(input, "𝚊𝙰","𝚋𝙱","𝚌𝙲","𝚍𝙳","𝚎𝙴","𝚏𝙵","𝚐𝙶","𝚑𝙷","𝚒𝙸","𝚓𝙹","𝚔𝙺","𝚕𝙻","𝚖𝙼","𝚗𝙽","𝚘𝙾","𝚙𝙿","𝚚𝚀","𝚛𝚁","𝚜𝚂","𝚝𝚃","𝚞𝚄","𝚟𝚅","𝚠𝚆","𝚡𝚇","𝚢𝚈","𝚣𝚉")
            "bitmap" in key || "pixel" in key || "square" in key || "grid" in key ->
                mapAlphabet(input, "🄰🅐","🄱🅑","🄲🅒","🄳🅓","🄴🅔","🄵🅕","🄶🅖","🄷🅗","🄸🅘","🄹🅙","🄺🅚","🄻🅛","🄼🅜","🄽🅝","🄾🅞","🄿🅟","🅀🅀","🅁🅡","🅂🅢","🅃🅣","🅄🅤","🅅🅥","🅆🅆","🅇🅧","🅈🅨","🅉🅩")
            "fancy" in key || "cartoon" in key || "comic" in key || "groovy" in key || "retro" in key ->
                mapAlphabet(input, "ⓐⒶ","ⓑⒷ","ⓒⒸ","ⓓⒹ","ⓔⒺ","ⓕⒻ","ⓖⒼ","ⓗⒽ","ⓘⒾ","ⓙⒿ","ⓚⓀ","ⓛⓁ","ⓜⓂ","ⓝⓃ","ⓞⓄ","ⓟⓅ","ⓠⓆ","ⓡⓇ","ⓢⓈ","ⓣⓉ","ⓤⓊ","ⓥⓋ","ⓦⓌ","ⓧⓍ","ⓨⓎ","ⓩⓏ")
            "dingbats" in key || "alien" in key || "star" in key || "holiday" in key ->
                input.map { ch -> if (ch == ' ') " ✦ " else ch.toString() }.joinToString("")
            else -> input
        }
    }

    private fun mapAlphabet(input: String, vararg pairs: String): String {
        val lowerMap = HashMap<Char, String>()
        val upperMap = HashMap<Char, String>()
        for (i in pairs.indices) {
            val lChar = ('a' + i)
            val uChar = ('A' + i)
            val p = pairs[i]
            if (p.length >= 2) {
                lowerMap[lChar] = p[0].toString()
                upperMap[uChar] = p[1].toString()
            }
        }
        val sb = StringBuilder()
        for (ch in input) {
            when {
                lowerMap.containsKey(ch) -> sb.append(lowerMap[ch])
                upperMap.containsKey(ch) -> sb.append(upperMap[ch])
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun syncTopLanguageButtons() {
        btnTbLang?.text = if (isSinhalaMode) "සිං" else "EN"
        btnSpace?.text = if (isSinhalaMode) "SPACE • සිං" else "SPACE"
    }

    private fun updateModeButtonsVisual() {
        val activeColor = Color.parseColor("#FF2A3C")
        val idleColor = Color.parseColor("#18070B")
        btnSiToggle?.setBackgroundColor(if (isSinhalaMode) activeColor else idleColor)
        btnEnMode?.setBackgroundColor(if (!isSinhalaMode) activeColor else idleColor)
    }

    private fun applySyncedRuntimeSettings() {
        try {
            val cfg = loadShadowRuntimeConfig()
            val lang = kbPrefs.getString("pref_language_selection", "") ?: ""
            when (lang) {
                "සිංහල" -> {
                    isSinhalaMode = true
                    btnSiToggle?.performClick()
                }
                "English" -> {
                    isSinhalaMode = false
                    btnEnMode?.performClick()
                }
            }
            val tag = if (cfg.gamingMode) " [GAMING]" else if (cfg.incognitoMode) " [INCOGNITO]" else ""
            tvStatus.text = "${cfg.themeId} • ${cfg.rgbMode}$tag"
            syncTopLanguageButtons()
            updateModeButtonsVisual()
        } catch (_: Exception) {
        }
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

    private fun isIncognitoEnabled(): Boolean {
        return try {
            loadShadowRuntimeConfig().incognitoMode
        } catch (_: Exception) {
            false
        }
    }

    private fun appendCalcToken(token: Any) {
        calcExpr.append(token.toString())
        val result = evalSimpleMath(calcExpr.toString())
        if (result.isNotEmpty()) {
            currentInputConnection?.setComposingText(result, 1)
        }
    }

    private fun evalSimpleMath(expr: String): String {
        return try {
            val clean = expr.replace(" ", "")
            val parts = clean.split("+")
            if (parts.size == 2) {
                val a = parts[0].toDoubleOrNull()
                val b = parts[1].toDoubleOrNull()
                if (a != null && b != null) {
                    val sum = a + b
                    if (sum % 1.0 == 0.0) sum.toLong().toString() else sum.toString()
                } else ""
            } else ""
        } catch (_: Exception) {
            ""
        }
    }

    private fun fixBasicGrammar(input: String): String {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return input
        return trimmed.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
    }

    private fun saveClipboardHistoryItem(item: String) {
        try {
            if (item.isNotBlank() && !isIncognitoEnabled()) {
                kbPrefs.edit().putString("last_clipboard_item", item).apply()
            }
        } catch (_: Exception) {
        }
    }

    private fun insertEmojiItem(emoji: String) {
        try {
            playKeyFeedback()
            currentInputConnection?.commitText(emoji, 1)
            if (!isIncognitoEnabled()) {
                saveClipboardHistoryItem(emoji)
            }
        } catch (_: Exception) {
        }
    }

    private fun playKeyFeedback() {
        try {
            val cfg = loadShadowRuntimeConfig()
            if (!cfg.gamingMode) {
                // Haptic/sound feedback hook
            }
        } catch (_: Exception) {
        }
    }

    private fun makeKeyDrawable(fillHex: String = "#140509", strokeHex: String = "#FF2A3C"): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 10f
            setColor(Color.parseColor(fillHex))
            setStroke(2, Color.parseColor(strokeHex))
        }
    }

    private fun makeToolbarButton(label: String): Button {
        return Button(this).apply {
            text = label
            setTextColor(Color.WHITE)
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            background = makeKeyDrawable()
            setPadding(8, 6, 8, 6)
        }
    }

    private fun reloadShadowKeyboardSettings() {
        try {
            val theme = kbPrefs.getString("pref_theme_id", "Shadow Obsidian") ?: "Shadow Obsidian"
            val font = kbPrefs.getString("pref_font_style", "Basic - Sans serif") ?: "Basic - Sans serif"
            if (::tvStatus.isInitialized) {
                tvStatus.text = "$theme • $font"
            }
        } catch (_: Exception) {
        }
    }

    private fun applyStudioTabSync() {
        try {
            val activeTab = kbPrefs.getString("pref_active_studio_tab", "RGB Studio") ?: "RGB Studio"
            val rgbMode = kbPrefs.getString("pref_rgb_mode", "Rainbow Wave") ?: "Rainbow Wave"
            val brightness = kbPrefs.getInt("pref_rgb_brightness", 100)
            val fontStyle = kbPrefs.getString("pref_font_style", "Basic - Sans serif") ?: "Basic - Sans serif"
            if (::tvStatus.isInitialized) {
                tvStatus.text = "$activeTab • $rgbMode ($brightness%) • $fontStyle"
            }
        } catch (_: Exception) {
        }
    }

    private fun buildLetterKeysBlock(): android.widget.LinearLayout {
        val container = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setPadding(6, 6, 6, 6)
        }
        val rows = listOf(
            listOf("Q", "W", "E", "R", "T", "Y", "U", "I", "O", "P"),
            listOf("A", "S", "D", "F", "G", "H", "J", "K", "L"),
            listOf("⇧", "Z", "X", "C", "V", "B", "N", "M", "⌫")
        )
        rows.forEachIndexed { rIdx, keys ->
            val rowView = android.widget.LinearLayout(this).apply {
                orientation = android.widget.LinearLayout.HORIZONTAL
                gravity = android.view.Gravity.CENTER
            }
            keys.forEachIndexed { kIdx, label ->
                val lowerCh = label.lowercase().firstOrNull()
                val sinHint = if (lowerCh != null && lowerCh in sinhalaKeyMap) {
                    "${label.lowercase()} ${sinhalaKeyMap[lowerCh]}"
                } else {
                    label
                }
                val btn = android.widget.Button(this).apply {
                    text = if (isSinhalaMode && lowerCh != null && lowerCh in sinhalaKeyMap) sinHint else label
                    setTextColor(android.graphics.Color.WHITE)
                    textSize = 12f
                    typeface = android.graphics.Typeface.DEFAULT_BOLD
                    minWidth = 0
                    minimumWidth = 0
                    setPadding(2, 8, 2, 8)
                    background = android.graphics.drawable.GradientDrawable().apply {
                        shape = android.graphics.drawable.GradientDrawable.RECTANGLE
                        cornerRadius = 10f
                        setColor(android.graphics.Color.parseColor("#1A0509"))
                        setStroke(2, android.graphics.Color.parseColor("#FF2A3C"))
                    }
                    setOnClickListener {
                        when (label) {
                            "⌫" -> currentInputConnection?.deleteSurroundingText(1, 0)
                            "⇧" -> {
                                isSinhalaMode = !isSinhalaMode
                                android.widget.Toast.makeText(
                                    this@ShadowIME,
                                    if (isSinhalaMode) "Sinhala QWERTY ON" else "English QWERTY ON",
                                    android.widget.Toast.LENGTH_SHORT
                                ).show()
                            }
                            else -> {
                                val raw = if (isSinhalaMode && lowerCh != null) {
                                    mapSinhalaChar(lowerCh)
                                } else {
                                    label.lowercase()
                                }
                                val fontStyle = kbPrefs.getString("pref_font_style", "Basic - Sans serif") ?: "Basic - Sans serif"
                                val out = try {
                                    stylizeTextForFont(raw, fontStyle)
                                } catch (_: Exception) {
                                    raw
                                }
                                currentInputConnection?.commitText(out, 1)
                            }
                        }
                    }
                }
                val lp = android.widget.LinearLayout.LayoutParams(0, 108, 1f).apply {
                    if (kIdx > 0) leftMargin = 4
                }
                rowView.addView(btn, lp)
            }
            val rowLp = android.widget.LinearLayout.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                if (rIdx > 0) topMargin = 6
            }
            container.addView(rowView, rowLp)
        }
        return container
    }

    private var isSinhalaMode: Boolean
        get() = kbPrefs.getBoolean("pref_sinhala_mode", true)
        set(value) { kbPrefs.edit().putBoolean("pref_sinhala_mode", value).apply() }

    private val sinhalaKeyMap: Map<Char, String> = mapOf(
        'q' to "ං", 'w' to "ව්", 'e' to "එ", 'r' to "ර", 't' to "ට",
        'y' to "ය", 'u' to "උ", 'i' to "ඉ", 'o' to "ඔ", 'p' to "ප",
        'a' to "අ", 's' to "ස", 'd' to "ද", 'f' to "ෆ", 'g' to "ග",
        'h' to "හ", 'j' to "ජ", 'k' to "ක", 'l' to "ල",
        'z' to "ඦ", 'x' to "ඪ", 'c' to "ච", 'v' to "ව", 'b' to "බ",
        'n' to "න", 'm' to "ම"
    )

    private fun mapSinhalaChar(lowerCh: Char): String {
        return sinhalaKeyMap[lowerCh] ?: lowerCh.toString()
    }

    private var iosEmojiBarView: android.view.View? = null

    private fun loadIosEmojisFromAssets(): List<String> {
        val fallback = listOf(
            "😂", "❤️", "🔥", "😭", "😍", "🥺", "✨", "🙏",
            "😎", "💀", "🤣", "🫶", "💯", "🎉", "🖤", "⚡",
            "😘", "😊", "👑", "🎶", "🫡", "🤍", "🥳", "👀"
        )
        return try {
            val files = assets.list("ios_emojis").orEmpty()
                .map { it.substringBeforeLast(".") }
                .filter { it.isNotBlank() }
            if (files.isNotEmpty()) files.take(36) else fallback
        } catch (_: Exception) {
            fallback
        }
    }

    private fun toggleIosEmojiPicker() {
        try {
            val root = (window?.decorView as? android.view.ViewGroup) ?: return
            val existing = iosEmojiBarView
            if (existing != null && existing.parent != null) {
                (existing.parent as? android.view.ViewGroup)?.removeView(existing)
                iosEmojiBarView = null
                return
            }

            val strip = android.widget.HorizontalScrollView(this).apply {
                setBackgroundColor(android.graphics.Color.parseColor("#140307"))
            }
            val row = android.widget.LinearLayout(this).apply {
                orientation = android.widget.LinearLayout.HORIZONTAL
                setPadding(8, 6, 8, 6)
            }

            loadIosEmojisFromAssets().forEach { emo ->
                val btn = android.widget.Button(this).apply {
                    text = emo
                    textSize = 18f
                    minWidth = 0
                    minimumWidth = 0
                    setPadding(12, 4, 12, 4)
                    setBackgroundColor(android.graphics.Color.parseColor("#22050B"))
                    setTextColor(android.graphics.Color.WHITE)
                    setOnClickListener {
                        currentInputConnection?.commitText(emo, 1)
                    }
                }
                row.addView(btn, android.widget.LinearLayout.LayoutParams(
                    android.view.ViewGroup.LayoutParams.WRAP_CONTENT,
                    92
                ).apply { rightMargin = 8 })
            }

            strip.addView(row)
            val lp = android.widget.FrameLayout.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                108,
                android.view.Gravity.BOTTOM
            ).apply { bottomMargin = 220 }
            root.addView(strip, lp)
            iosEmojiBarView = strip
        } catch (_: Exception) {
        }
    }
}
