package com.shadow.kb

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class ShadowIME : InputMethodService() {

    private val kbPrefs by lazy {
        getSharedPreferences("shadow_kb_prefs", Context.MODE_PRIVATE)
    }

    private var isSinhalaMode: Boolean
        get() = kbPrefs.getBoolean("pref_sinhala_mode", true)
        set(value) {
            kbPrefs.edit().putBoolean("pref_sinhala_mode", value).apply()
        }

    private var iosEmojiBarView: View? = null
    private lateinit var tvStatus: TextView
    private var rootView: LinearLayout? = null
    private var receiverRegistered = false

    private val sinhalaKeyMap: Map<Char, String> = mapOf(
        'q' to "ං", 'w' to "ව්", 'e' to "එ", 'r' to "ර", 't' to "ට",
        'y' to "ය", 'u' to "උ", 'i' to "ඉ", 'o' to "ඔ", 'p' to "ප",
        'a' to "අ", 's' to "ස", 'd' to "ද", 'f' to "ෆ", 'g' to "ග",
        'h' to "හ", 'j' to "ජ", 'k' to "ක", 'l' to "ල",
        'z' to "ඦ", 'x' to "ඪ", 'c' to "ච", 'v' to "ව", 'b' to "බ",
        'n' to "න", 'm' to "ම"
    )

    private val syncReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == "com.shadow.kb.ACTION_SYNC_PREFS") {
                reloadShadowKeyboardSettings()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        try {
            val filter = IntentFilter("com.shadow.kb.ACTION_SYNC_PREFS")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(syncReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                @Suppress("DEPRECATION")
                registerReceiver(syncReceiver, filter)
            }
            receiverRegistered = true
        } catch (_: Exception) {
        }
    }

    override fun onDestroy() {
        if (receiverRegistered) {
            try {
                unregisterReceiver(syncReceiver)
            } catch (_: Exception) {
            }
            receiverRegistered = false
        }
        super.onDestroy()
    }

    override fun onCreateInputView(): View {
        val accentHex = safeAccentColor()
        val mainContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#080204"))
            setPadding(8, 8, 8, 12)
        }

        tvStatus = TextView(this).apply {
            setTextColor(Color.parseColor("#FF9AA2"))
            textSize = 11f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(4, 2, 4, 6)
        }
        mainContainer.addView(tvStatus)

        // Top Toolbar Row
        val toolbar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val toolItems = listOf("😊", "GIF", "COPY", "EN", "AI", "⚙", "🎤", "▼")
        toolItems.forEachIndexed { idx, label ->
            val btn = Button(this).apply {
                text = label
                setTextColor(Color.WHITE)
                textSize = 11f
                typeface = Typeface.DEFAULT_BOLD
                minWidth = 0
                minimumWidth = 0
                setPadding(4, 4, 4, 4)
                background = keyDrawable("#190409", accentHex, 10f)
                setOnClickListener {
                    when (label) {
                        "😊" -> toggleIosEmojiPicker()
                        "EN" -> {
                            isSinhalaMode = !isSinhalaMode
                            rebuildKeyboardView()
                        }
                        "AI" -> commitStyledText("✨ ")
                        "⚙" -> {
                            try {
                                val intent = Intent(this@ShadowIME, StudioActivity::class.java).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                startActivity(intent)
                            } catch (_: Exception) {
                            }
                        }
                        else -> Toast.makeText(this@ShadowIME, label, Toast.LENGTH_SHORT).show()
                    }
                }
            }
            val lp = LinearLayout.LayoutParams(0, 76, 1f).apply {
                if (idx > 0) leftMargin = 4
            }
            toolbar.addView(btn, lp)
        }
        mainContainer.addView(toolbar)

        // Sinhala / English Quick Strip
        val modeRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        modeRow.addView(Button(this).apply {
            text = "සිංහල"
            setTextColor(Color.WHITE)
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            background = keyDrawable(if (isSinhalaMode) "#330710" else "#150408", accentHex, 10f)
            setOnClickListener {
                isSinhalaMode = true
                rebuildKeyboardView()
            }
        }, LinearLayout.LayoutParams(0, 74, 1.3f).apply { rightMargin = 4 })

        modeRow.addView(Button(this).apply {
            text = "English"
            setTextColor(Color.WHITE)
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            background = keyDrawable(if (!isSinhalaMode) "#330710" else "#150408", accentHex, 10f)
            setOnClickListener {
                isSinhalaMode = false
                rebuildKeyboardView()
            }
        }, LinearLayout.LayoutParams(0, 74, 1f).apply { rightMargin = 4 })

        modeRow.addView(Button(this).apply {
            text = "සිංහල"
            setTextColor(Color.WHITE)
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            background = keyDrawable("#150408", accentHex, 10f)
            setOnClickListener {
                isSinhalaMode = true
                rebuildKeyboardView()
            }
        }, LinearLayout.LayoutParams(0, 74, 1f).apply { rightMargin = 4 })

        modeRow.addView(Button(this).apply {
            text = "↵"
            setTextColor(Color.WHITE)
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            background = keyDrawable("#FF2A3C", "#FF2A3C", 10f)
            setOnClickListener {
                currentInputConnection?.commitText("\n", 1)
            }
        }, LinearLayout.LayoutParams(0, 74, 0.75f))

        mainContainer.addView(
            modeRow,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = 6
            }
        )

        // Letters Block (Sinhala QWERTY / English QWERTY)
        mainContainer.addView(
            buildLetterKeysBlock(accentHex),
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = 4
            }
        )

        // Spacebar Row
        val spaceBtn = Button(this).apply {
            text = if (isSinhalaMode) "SPACE • සිංහල" else "SPACE • ENGLISH"
            setTextColor(Color.WHITE)
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            background = keyDrawable("#140307", accentHex, 12f)
            setOnClickListener {
                currentInputConnection?.commitText(" ", 1)
            }
        }
        mainContainer.addView(
            spaceBtn,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 80).apply {
                topMargin = 6
            }
        )

        rootView = mainContainer
        reloadShadowKeyboardSettings()
        return mainContainer
    }

    private fun rebuildKeyboardView() {
        try {
            val view = onCreateInputView()
            setInputView(view)
        } catch (_: Exception) {
        }
    }

    private fun buildLetterKeysBlock(strokeHex: String): LinearLayout {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(2, 4, 2, 4)
        }
        val rows = listOf(
            listOf("Q", "W", "E", "R", "T", "Y", "U", "I", "O", "P"),
            listOf("A", "S", "D", "F", "G", "H", "J", "K", "L"),
            listOf("⇧", "Z", "X", "C", "V", "B", "N", "M", "⌫")
        )
        rows.forEachIndexed { rIdx, keys ->
            val rowView = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
            }
            keys.forEachIndexed { kIdx, label ->
                val lowerCh = label.lowercase().firstOrNull()
                val sinMapped = if (lowerCh != null) sinhalaKeyMap[lowerCh] else null
                val displayText = if (isSinhalaMode && sinMapped != null && lowerCh != null) {
                    "$lowerCh $sinMapped"
                } else {
                    label
                }

                val btn = Button(this).apply {
                    text = displayText
                    setTextColor(Color.WHITE)
                    textSize = 12f
                    typeface = Typeface.DEFAULT_BOLD
                    minWidth = 0
                    minimumWidth = 0
                    setPadding(2, 6, 2, 6)
                    background = keyDrawable("#1A0509", strokeHex, 10f)
                    setOnClickListener {
                        when (label) {
                            "⌫" -> currentInputConnection?.deleteSurroundingText(1, 0)
                            "⇧" -> {
                                isSinhalaMode = !isSinhalaMode
                                rebuildKeyboardView()
                            }
                            else -> {
                                val raw = if (isSinhalaMode && lowerCh != null) {
                                    sinhalaKeyMap[lowerCh] ?: lowerCh.toString()
                                } else {
                                    label.lowercase()
                                }
                                commitStyledText(raw)
                            }
                        }
                    }
                }
                val lp = LinearLayout.LayoutParams(0, 108, 1f).apply {
                    if (kIdx > 0) leftMargin = 4
                }
                rowView.addView(btn, lp)
            }
            val rowLp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                if (rIdx > 0) topMargin = 6
            }
            container.addView(rowView, rowLp)
        }
        return container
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
            val existing = iosEmojiBarView
            if (existing != null && existing.parent != null) {
                (existing.parent as? ViewGroup)?.removeView(existing)
                iosEmojiBarView = null
                return
            }

            val host = (window?.window?.decorView as? ViewGroup)
                ?: (rootView?.parent as? ViewGroup)
                ?: run {
                    currentInputConnection?.commitText("😊", 1)
                    return
                }

            val strip = HorizontalScrollView(this).apply {
                setBackgroundColor(Color.parseColor("#140307"))
            }
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(8, 6, 8, 6)
            }

            loadIosEmojisFromAssets().forEach { emo ->
                val btn = Button(this).apply {
                    text = emo
                    textSize = 18f
                    minWidth = 0
                    minimumWidth = 0
                    setPadding(12, 4, 12, 4)
                    setBackgroundColor(Color.parseColor("#22050B"))
                    setTextColor(Color.WHITE)
                    setOnClickListener {
                        currentInputConnection?.commitText(emo, 1)
                    }
                }
                row.addView(btn, LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    92
                ).apply { rightMargin = 8 })
            }

            strip.addView(row)
            val lp = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                108,
                Gravity.BOTTOM
            ).apply { bottomMargin = 220 }
            host.addView(strip, lp)
            iosEmojiBarView = strip
        } catch (_: Exception) {
        }
    }

    private fun reloadShadowKeyboardSettings() {
        try {
            val activeTab = kbPrefs.getString("pref_active_studio_tab", "RGB Studio") ?: "RGB Studio"
            val theme = kbPrefs.getString("pref_theme_id", "shadow_obsidian") ?: "shadow_obsidian"
            val rgbMode = kbPrefs.getString("pref_rgb_mode", "Color cycle") ?: "Color cycle"
            val font = kbPrefs.getString("pref_font_style", "Basic - Sans serif") ?: "Basic - Sans serif"
            if (::tvStatus.isInitialized) {
                tvStatus.text = "$theme • $rgbMode • $activeTab • $font"
            }
        } catch (_: Exception) {
        }
    }

    private fun safeAccentColor(): String {
        val hex = kbPrefs.getString("pref_rgb_accent_hex", "#FF2A3C") ?: "#FF2A3C"
        return try {
            Color.parseColor(hex)
            hex
        } catch (_: Exception) {
            "#FF2A3C"
        }
    }

    private fun keyDrawable(fillHex: String, strokeHex: String, radius: Float): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radius
            setColor(Color.parseColor(fillHex))
            setStroke(2, Color.parseColor(strokeHex))
        }
    }
}
