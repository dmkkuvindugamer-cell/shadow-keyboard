package com.shadow.kb

import android.app.AlertDialog
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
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

    // Modes: "sinhala", "english", "singlish"
    private var inputMode: String
        get() = kbPrefs.getString("pref_input_mode", if (kbPrefs.getBoolean("pref_sinhala_mode", true)) "sinhala" else "english") ?: "sinhala"
        set(value) {
            kbPrefs.edit()
                .putString("pref_input_mode", value)
                .putBoolean("pref_sinhala_mode", value == "sinhala" || value == "singlish")
                .apply()
        }

    private var isSinhalaMode: Boolean
        get() = inputMode == "sinhala" || inputMode == "singlish"
        set(value) {
            inputMode = if (value) "sinhala" else "english"
        }

    private var autoHalOnTap: Boolean
        get() = kbPrefs.getBoolean("pref_sinhala_auto_hal", true)
        set(value) {
            kbPrefs.edit().putBoolean("pref_sinhala_auto_hal", value).apply()
        }

    private var isUpperCase: Boolean = false
    private var iosEmojiBarView: View? = null
    private lateinit var tvStatus: TextView
    private var rootView: LinearLayout? = null
    private var receiverRegistered = false
    private val singlishBuffer = StringBuilder()

    private val sinhalaHintMap: Map<Char, String> = mapOf(
        'q' to "ද", 'w' to "ව", 'e' to "එ", 'r' to "ර", 't' to "ට",
        'y' to "ය", 'u' to "උ", 'i' to "ඉ", 'o' to "ඔ", 'p' to "ප",
        'a' to "අ", 's' to "ස", 'd' to "ඩ", 'f' to "ෆ", 'g' to "ග",
        'h' to "හ", 'j' to "ජ", 'k' to "ක", 'l' to "ල",
        'z' to "ඦ", 'x' to "ං", 'c' to "ක", 'v' to "ව", 'b' to "බ",
        'n' to "න", 'm' to "ම"
    )

    private val baseConsonants: Set<Char> = setOf(
        'ක', 'ඛ', 'ග', 'ඝ', 'ඟ',
        'ච', 'ඡ', 'ජ', 'ඣ', 'ඤ',
        'ට', 'ඨ', 'ඩ', 'ഢ', 'ණ',
        'ත', 'ථ', 'ද', 'ධ', 'න', 'ඳ',
        'ප', 'ඵ', 'බ', 'භ', 'ම', 'ඹ',
        'ය', 'ර', 'ල', 'ව', 'ශ', 'ෂ', 'ස', 'හ', 'ළ', 'ෆ'
    )

    private val singlishDictionary: Map<String, String> = mapOf(
        "kohomada" to "කොහොමද",
        "kohoma" to "කොහොම",
        "koheda" to "කොහෙද",
        "mama" to "මම",
        "hondin" to "හොඳින්",
        "innawa" to "ඉන්නවා",
        "amma" to "අම්මා",
        "appa" to "අප්පා",
        "oya" to "ඔයා",
        "api" to "අපි",
        "sinhala" to "සිංහල",
        "shadow" to "ශැඩෝ",
        "keyboard" to "කීබෝඩ්",
        "gedara" to "ගෙදර",
        "ela" to "එළ",
        "machan" to "මචං",
        "suba" to "සුබ",
        "pathum" to "පැතුම්",
        "enna" to "එන්න",
        "yanna" to "යන්න"
    )

    private val syncReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == "com.shadow.kb.ACTION_SYNC_PREFS") {
                reloadShadowKeyboardSettings()
                rebuildKeyboardView()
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
        val primaryGlow = "#00E5FF"
        val secondaryGlow = "#B537F2"
        val panelFill = "#09081A"
        val keyFill = "#110F2B"

        val mainContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#060512"))
            setPadding(dp(6), dp(6), dp(6), dp(8))
        }

        tvStatus = TextView(this).apply {
            setTextColor(Color.parseColor("#80F3FF"))
            textSize = spScale(9.5f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(4), 0, dp(4), dp(3))
        }
        mainContainer.addView(tvStatus)

        // 1. Suggestion Strip: කොහොමද | කොහොම | කොහෙද | >
        val suggestBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
            background = neonBorder(panelFill, primaryGlow, secondaryGlow, dp(16).toFloat(), dp(2))
        }

        val suggestions = if (inputMode == "english") {
            listOf("Hello", "Shadow", "Keyboard")
        } else {
            listOf("කොහොමද", "කොහොම", "කොහෙද")
        }

        suggestions.forEachIndexed { idx, word ->
            suggestBar.addView(Button(this).apply {
                text = word
                setTextColor(Color.WHITE)
                textSize = spScale(12f)
                typeface = Typeface.DEFAULT_BOLD
                minWidth = 0
                minimumWidth = 0
                setPadding(dp(4), dp(1), dp(4), dp(1))
                background = ColorDrawable(Color.TRANSPARENT)
                setOnClickListener {
                    singlishBuffer.clear()
                    commitStyledText("$word ")
                }
            }, LinearLayout.LayoutParams(0, dp(34), 1f))

            if (idx < suggestions.lastIndex) {
                suggestBar.addView(View(this).apply {
                    setBackgroundColor(Color.parseColor("#3B356B"))
                }, LinearLayout.LayoutParams(dp(1), dp(20)))
            }
        }

        suggestBar.addView(Button(this).apply {
            text = ">"
            setTextColor(Color.parseColor("#80F3FF"))
            textSize = spScale(14f)
            typeface = Typeface.DEFAULT_BOLD
            minWidth = 0
            minimumWidth = 0
            setPadding(dp(4), dp(1), dp(4), dp(1))
            background = ColorDrawable(Color.TRANSPARENT)
            setOnClickListener {
                autoHalOnTap = !autoHalOnTap
                rebuildKeyboardView()
            }
        }, LinearLayout.LayoutParams(0, dp(34), 0.45f))

        mainContainer.addView(
            suggestBar,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        )

        // 2. Number Row: 1 2 3 4 5 6 7 8 9 0
        val numRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0").forEachIndexed { i, n ->
            numRow.addView(Button(this).apply {
                text = n
                setTextColor(Color.WHITE)
                textSize = spScale(13f)
                typeface = Typeface.DEFAULT_BOLD
                minWidth = 0
                minimumWidth = 0
                setPadding(dp(1), dp(2), dp(1), dp(2))
                background = neonBorder(keyFill, primaryGlow, secondaryGlow, dp(9).toFloat(), dp(1))
                setOnClickListener { commitStyledText(n) }
            }, LinearLayout.LayoutParams(0, dp(42), 1f).apply {
                if (i > 0) leftMargin = dp(3)
            })
        }
        mainContainer.addView(
            numRow,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(5)
            }
        )

        // 3. QWERTY Rows (q-p, a-l, shift + z-m + backspace)
        mainContainer.addView(
            buildCyberQwertyBlock(keyFill, primaryGlow, secondaryGlow),
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(5)
            }
        )

        // 4. Bottom Row: 🌐 | 😊 | SHADOW | .?123 | ↵
        val bottomRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        bottomRow.addView(Button(this).apply {
            text = "🌐"
            setTextColor(Color.WHITE)
            textSize = spScale(14f)
            minWidth = 0
            minimumWidth = 0
            setPadding(dp(1), dp(2), dp(1), dp(2))
            background = neonBorder(keyFill, primaryGlow, secondaryGlow, dp(12).toFloat(), dp(2))
            setOnClickListener { showLanguageModeSelector() }
        }, LinearLayout.LayoutParams(0, dp(46), 1.15f).apply { rightMargin = dp(4) })

        bottomRow.addView(Button(this).apply {
            text = "😊"
            setTextColor(Color.WHITE)
            textSize = spScale(14f)
            minWidth = 0
            minimumWidth = 0
            setPadding(dp(1), dp(2), dp(1), dp(2))
            background = neonBorder(keyFill, primaryGlow, secondaryGlow, dp(12).toFloat(), dp(2))
            setOnClickListener { toggleIosEmojiPicker() }
        }, LinearLayout.LayoutParams(0, dp(46), 1.05f).apply { rightMargin = dp(4) })

        bottomRow.addView(Button(this).apply {
            text = "SHADOW"
            setTextColor(Color.WHITE)
            textSize = spScale(13f)
            typeface = Typeface.DEFAULT_BOLD
            minWidth = 0
            minimumWidth = 0
            setPadding(dp(6), dp(2), dp(6), dp(2))
            background = neonBorder(keyFill, primaryGlow, secondaryGlow, dp(14).toFloat(), dp(2))
            setOnClickListener {
                flushSinglishIfMatched()
                singlishBuffer.clear()
                commitStyledText(" ")
            }
        }, LinearLayout.LayoutParams(0, dp(46), 4.0f).apply { rightMargin = dp(4) })

        bottomRow.addView(Button(this).apply {
            text = ".?123"
            setTextColor(Color.WHITE)
            textSize = spScale(10.5f)
            typeface = Typeface.DEFAULT_BOLD
            minWidth = 0
            minimumWidth = 0
            setPadding(dp(2), dp(2), dp(2), dp(2))
            background = neonBorder(keyFill, primaryGlow, secondaryGlow, dp(12).toFloat(), dp(2))
            setOnClickListener { commitStyledText("?123 ") }
        }, LinearLayout.LayoutParams(0, dp(46), 1.25f).apply { rightMargin = dp(4) })

        bottomRow.addView(Button(this).apply {
            text = "↵"
            setTextColor(Color.WHITE)
            textSize = spScale(15f)
            typeface = Typeface.DEFAULT_BOLD
            minWidth = 0
            minimumWidth = 0
            setPadding(dp(2), dp(2), dp(2), dp(2))
            background = neonBorder("#241142", secondaryGlow, primaryGlow, dp(12).toFloat(), dp(2))
            setOnClickListener {
                flushSinglishIfMatched()
                singlishBuffer.clear()
                currentInputConnection?.commitText("\n", 1)
            }
        }, LinearLayout.LayoutParams(0, dp(46), 1.25f))

        mainContainer.addView(
            bottomRow,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(5)
            }
        )

        rootView = mainContainer
        reloadShadowKeyboardSettings()
        return mainContainer
    }

    private fun buildCyberQwertyBlock(keyFill: String, primaryGlow: String, secondaryGlow: String): LinearLayout {
        val block = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        // Row 1: q w e r t y u i o p
        val r1 = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p").forEachIndexed { idx, k ->
            r1.addView(
                makeCyberKey(k, keyFill, primaryGlow, secondaryGlow),
                LinearLayout.LayoutParams(0, dp(46), 1f).apply {
                    if (idx > 0) leftMargin = dp(3)
                }
            )
        }
        block.addView(r1)

        // Row 2: a s d f g h j k l
        val r2 = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        listOf("a", "s", "d", "f", "g", "h", "j", "k", "l").forEachIndexed { idx, k ->
            r2.addView(
                makeCyberKey(k, keyFill, primaryGlow, secondaryGlow),
                LinearLayout.LayoutParams(0, dp(46), 1f).apply {
                    if (idx > 0) leftMargin = dp(3)
                }
            )
        }
        block.addView(
            r2,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(5)
                marginStart = dp(10)
                marginEnd = dp(10)
            }
        )

        // Row 3: Shift + z x c v b n m + Backspace
        val r3 = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        r3.addView(Button(this).apply {
            text = "⇧"
            setTextColor(Color.WHITE)
            textSize = spScale(14f)
            typeface = Typeface.DEFAULT_BOLD
            minWidth = 0
            minimumWidth = 0
            setPadding(dp(1), dp(2), dp(1), dp(2))
            background = neonBorder(if (isUpperCase) "#2C124D" else keyFill, primaryGlow, secondaryGlow, dp(10).toFloat(), dp(2))
            setOnClickListener {
                isUpperCase = !isUpperCase
                rebuildKeyboardView()
            }
        }, LinearLayout.LayoutParams(0, dp(46), 1.25f).apply { rightMargin = dp(3) })

        listOf("z", "x", "c", "v", "b", "n", "m").forEach { k ->
            r3.addView(
                makeCyberKey(k, keyFill, primaryGlow, secondaryGlow),
                LinearLayout.LayoutParams(0, dp(46), 1f).apply { rightMargin = dp(3) }
            )
        }

        r3.addView(Button(this).apply {
            text = "⌫"
            setTextColor(Color.WHITE)
            textSize = spScale(13f)
            typeface = Typeface.DEFAULT_BOLD
            minWidth = 0
            minimumWidth = 0
            setPadding(dp(1), dp(2), dp(1), dp(2))
            background = neonBorder(keyFill, primaryGlow, secondaryGlow, dp(10).toFloat(), dp(2))
            setOnClickListener {
                if (singlishBuffer.isNotEmpty()) {
                    singlishBuffer.deleteCharAt(singlishBuffer.lastIndex)
                }
                currentInputConnection?.deleteSurroundingText(1, 0)
            }
        }, LinearLayout.LayoutParams(0, dp(46), 1.25f))

        block.addView(
            r3,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(5)
            }
        )

        return block
    }

    private fun makeCyberKey(lowerChStr: String, keyFill: String, primaryGlow: String, secondaryGlow: String): Button {
        val lowerCh = lowerChStr.firstOrNull()
        val hintChar = if (lowerCh != null) sinhalaHintMap[lowerCh] else null

        val labelText = when (inputMode) {
            "sinhala" -> {
                if (lowerCh != null && hintChar != null) {
                    if (autoHalOnTap && hintChar.firstOrNull() in baseConsonants) "${hintChar}්" else hintChar
                } else {
                    lowerChStr
                }
            }
            "singlish" -> {
                if (lowerCh != null && hintChar != null) "$lowerChStr\n$hintChar" else lowerChStr
            }
            else -> {
                if (isUpperCase) lowerChStr.uppercase() else lowerChStr
            }
        }

        return Button(this).apply {
            text = labelText
            setTextColor(Color.WHITE)
            textSize = spScale(if (inputMode == "singlish") 10.5f else 13f)
            typeface = Typeface.DEFAULT_BOLD
            minWidth = 0
            minimumWidth = 0
            setPadding(dp(1), dp(1), dp(1), dp(1))
            background = neonBorder(keyFill, primaryGlow, secondaryGlow, dp(9).toFloat(), dp(1))
            setOnClickListener {
                if (lowerCh == null) return@setOnClickListener
                when (inputMode) {
                    "sinhala" -> handleSinhalaDirectKey(lowerCh)
                    "singlish" -> handleSinglishKey(lowerCh)
                    else -> {
                        val out = if (isUpperCase) lowerChStr.uppercase() else lowerChStr
                        commitStyledText(out)
                    }
                }
            }
        }
    }

    private fun handleSinhalaDirectKey(lowerCh: Char) {
        val ic = currentInputConnection ?: return
        val mapped = sinhalaHintMap[lowerCh] ?: lowerCh.toString()
        val before = ic.getTextBeforeCursor(2, 0)?.toString().orEmpty()

        // If a hal consonant is already before cursor and user presses a vowel key (a/e/i/o/u), combine pillam
        if (before.endsWith("්") && before.length >= 2) {
            val base = before[before.length - 2]
            if (base in baseConsonants) {
                when (lowerCh) {
                    'a' -> {
                        ic.deleteSurroundingText(1, 0)
                        ic.commitText(stylizeTextForFont(base.toString(), currentFont()), 1)
                        return
                    }
                    'e' -> {
                        ic.deleteSurroundingText(1, 0)
                        ic.commitText(stylizeTextForFont("${base}ෙ", currentFont()), 1)
                        return
                    }
                    'i' -> {
                        ic.deleteSurroundingText(1, 0)
                        ic.commitText(stylizeTextForFont("${base}ි", currentFont()), 1)
                        return
                    }
                    'u' -> {
                        ic.deleteSurroundingText(1, 0)
                        ic.commitText(stylizeTextForFont("${base}ු", currentFont()), 1)
                        return
                    }
                    'o' -> {
                        ic.deleteSurroundingText(1, 0)
                        ic.commitText(stylizeTextForFont("${base}ො", currentFont()), 1)
                        return
                    }
                }
            }
        }

        val firstCh = mapped.firstOrNull()
        val token = if (autoHalOnTap && firstCh != null && firstCh in baseConsonants && !mapped.endsWith("්")) {
            "${firstCh}්"
        } else {
            mapped
        }
        commitStyledText(token)
    }

    private fun handleSinglishKey(lowerCh: Char) {
        val ic = currentInputConnection ?: return
        singlishBuffer.append(lowerCh)
        val buf = singlishBuffer.toString().lowercase()
        val matched = singlishDictionary[buf]
        if (matched != null) {
            ic.deleteSurroundingText(singlishBuffer.length - 1, 0)
            ic.commitText(stylizeTextForFont(matched, currentFont()), 1)
            singlishBuffer.clear()
            return
        }
        handleSinhalaDirectKey(lowerCh)
    }

    private fun flushSinglishIfMatched() {
        val ic = currentInputConnection ?: return
        val buf = singlishBuffer.toString().lowercase()
        val matched = singlishDictionary[buf]
        if (matched != null && buf.isNotEmpty()) {
            ic.deleteSurroundingText(buf.length, 0)
            ic.commitText(stylizeTextForFont(matched, currentFont()), 1)
        }
    }

    private fun showLanguageModeSelector() {
        try {
            val modes = arrayOf("සිංහල", "English", "Singlish")
            val checkedIndex = when (inputMode) {
                "sinhala" -> 0
                "english" -> 1
                else -> 2
            }
            val dialog = AlertDialog.Builder(this)
                .setTitle("Language / Mode")
                .setSingleChoiceItems(modes, checkedIndex) { dlg, which ->
                    inputMode = when (which) {
                        0 -> "sinhala"
                        1 -> "english"
                        else -> "singlish"
                    }
                    singlishBuffer.clear()
                    dlg.dismiss()
                    rebuildKeyboardView()
                }
                .create()
            dialog.window?.let { w ->
                val token = rootView?.windowToken
                if (token != null) {
                    val lp = w.attributes
                    lp.type = android.view.WindowManager.LayoutParams.TYPE_APPLICATION_ATTACHED_DIALOG
                    lp.token = token
                    w.attributes = lp
                }
            }
            dialog.show()
        } catch (_: Exception) {
            inputMode = when (inputMode) {
                "sinhala" -> "english"
                "english" -> "singlish"
                else -> "sinhala"
            }
            rebuildKeyboardView()
        }
    }

    private fun currentFont(): String {
        return kbPrefs.getString("pref_font_style", "Basic - Sans serif") ?: "Basic - Sans serif"
    }

    private fun showImePicker() {
        try {
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            imm?.showInputMethodPicker()
        } catch (_: Exception) {
        }
    }

    private fun rebuildKeyboardView() {
        try {
            val view = onCreateInputView()
            setInputView(view)
        } catch (_: Exception) {
        }
    }

    private fun commitStyledText(rawText: String) {
        val ic = currentInputConnection ?: return
        ic.commitText(stylizeTextForFont(rawText, currentFont()), 1)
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
                setBackgroundColor(Color.parseColor("#0D0A24"))
            }
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(dp(6), dp(4), dp(6), dp(4))
            }

            loadIosEmojisFromAssets().forEach { emo ->
                val btn = Button(this).apply {
                    text = emo
                    textSize = spScale(16f)
                    minWidth = 0
                    minimumWidth = 0
                    setPadding(dp(8), dp(2), dp(8), dp(2))
                    setBackgroundColor(Color.parseColor("#1A143D"))
                    setTextColor(Color.WHITE)
                    setOnClickListener { currentInputConnection?.commitText(emo, 1) }
                }
                row.addView(btn, LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    dp(44)
                ).apply { rightMargin = dp(6) })
            }

            strip.addView(row)
            val lp = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(52),
                Gravity.BOTTOM
            ).apply { bottomMargin = dp(115) }
            host.addView(strip, lp)
            iosEmojiBarView = strip
        } catch (_: Exception) {
        }
    }

    private fun reloadShadowKeyboardSettings() {
        try {
            val modeText = when (inputMode) {
                "sinhala" -> "සිංහල (${if (autoHalOnTap) "හල්" else "සාමාන්‍ය"})"
                "singlish" -> "Singlish"
                else -> "English"
            }
            val rgbMode = kbPrefs.getString("pref_rgb_mode", "Color Cycle") ?: "Color Cycle"
            val font = currentFont()
            if (::tvStatus.isInitialized) {
                tvStatus.text = "SHADOW • $modeText • $rgbMode • $font"
            }
        } catch (_: Exception) {
        }
    }

    private fun dp(value: Int): Int {
        val density = resources.displayMetrics.density
        val widthDp = resources.configuration.screenWidthDp.coerceAtLeast(320)
        val scale = (widthDp / 390f).coerceIn(0.82f, 1.3f)
        return Math.round(value * density * scale)
    }

    private fun spScale(baseSp: Float): Float {
        val widthDp = resources.configuration.screenWidthDp.coerceAtLeast(320)
        val scale = (widthDp / 390f).coerceIn(0.85f, 1.25f)
        return baseSp * scale
    }

    private fun neonBorder(fillHex: String, startHex: String, endHex: String, radius: Float, strokeWidth: Int): GradientDrawable {
        return GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(Color.parseColor(startHex), Color.parseColor(endHex))
        ).apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radius
            // Inner dark fill inset so neon gradient forms glowing border
            setColor(Color.parseColor(fillHex))
            setStroke(strokeWidth, Color.parseColor(startHex))
        }
    }
}
