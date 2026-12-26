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
import android.media.AudioManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView

class ShadowIME : InputMethodService() {

    private val kbPrefs by lazy {
        getSharedPreferences("shadow_kb_prefs", Context.MODE_PRIVATE)
    }

    private var inputMode: String
        get() = kbPrefs.getString("pref_input_mode", if (kbPrefs.getBoolean("pref_sinhala_mode", true)) "sinhala" else "english") ?: "sinhala"
        set(value) {
            kbPrefs.edit()
                .putString("pref_input_mode", value)
                .putBoolean("pref_sinhala_mode", value != "english")
                .apply()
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
    private var lastSpaceTapMs: Long = 0L

    private val sinhalaHintMap: Map<Char, String> = mapOf(
        'q' to "ද", 'w' to "ව", 'e' to "එ", 'r' to "ර", 't' to "ට",
        'y' to "ය", 'u' to "උ", 'i' to "ඉ", 'o' to "ඔ", 'p' to "ප",
        'a' to "අ", 's' to "ස", 'd' to "ඩ", 'f' to "ෆ", 'g' to "ග",
        'h' to "හ", 'j' to "ජ", 'k' to "ක", 'l' to "ල",
        'z' to "ඦ", 'x' to "ං", 'c' to "ක", 'v' to "ව", 'b' to "බ",
        'n' to "න", 'm' to "ම"
    )

    private val baseConsonants: Set<Char> = setOf(
        'ක', 'ඛ', 'ග', 'ඝ', 'ඟ', 'ච', 'ඡ', 'ජ', 'ඣ', 'ඤ',
        'ට', 'ඨ', 'ඩ', 'ഢ', 'ණ', 'ත', 'ථ', 'ද', 'ධ', 'න', 'ඳ',
        'ප', 'ඵ', 'බ', 'භ', 'ම', 'ඹ', 'ය', 'ර', 'ල', 'ව',
        'ශ', 'ෂ', 'ස', 'හ', 'ළ', 'ෆ'
    )

    private val singlishDictionary: Map<String, String> = mapOf(
        "kohomada" to "කොහොමද", "kohoma" to "කොහොම", "koheda" to "කොහෙද",
        "mama" to "මම", "hondin" to "හොඳින්", "innawa" to "ඉන්නවා",
        "amma" to "අම්මා", "appa" to "අප්පා", "oya" to "ඔයා", "api" to "අපි",
        "sinhala" to "සිංහල", "shadow" to "ශැඩෝ", "keyboard" to "කීබෝඩ්",
        "gedara" to "ගෙදර", "ela" to "එළ", "machan" to "මචං", "suba" to "සුබ"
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
        val accentHex = safeAccent()
        val rgbMode = kbPrefs.getString("pref_rgb_mode", "Gradient Flow") ?: "Gradient Flow"
        val showNumRow = kbPrefs.getBoolean("pref_show_number_row", true)
        val kbHeightFactor = (kbPrefs.getInt("pref_kb_height", 45) / 45f).coerceIn(0.75f, 1.35f)
        val keySizeFactor = (kbPrefs.getInt("pref_key_size", 60) / 60f).coerceIn(0.8f, 1.25f)
        val keyGap = (dp(3) + (kbPrefs.getInt("pref_key_spacing", 40) / 25)).coerceIn(dp(2), dp(8))
        val bottomPad = (dp(6) + (kbPrefs.getInt("pref_bottom_padding", 30) / 5)).coerceIn(dp(4), dp(22))

        val keyH = Math.round(dp(46) * kbHeightFactor)

        val mainContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#060512"))
            setPadding(dp(6), dp(6), dp(6), bottomPad)
        }

        tvStatus = TextView(this).apply {
            setTextColor(Color.parseColor("#FF8A94"))
            textSize = spScale(9f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(4), 0, dp(4), dp(2))
        }
        mainContainer.addView(tvStatus)

        // Suggestion Bar
        val suggestBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(8), dp(3), dp(8), dp(3))
            background = keyDrawable("#0B081C", accentHex, dp(14).toFloat(), dp(2))
        }
        val sugWords = if (inputMode == "english") listOf("Hello", "Shadow", "Keyboard") else listOf("කොහොමද", "කොහොම", "කොහෙද")
        sugWords.forEachIndexed { idx, w ->
            suggestBar.addView(Button(this).apply {
                text = w
                setTextColor(Color.WHITE)
                textSize = spScale(11.5f * keySizeFactor)
                typeface = Typeface.DEFAULT_BOLD
                minWidth = 0
                minimumWidth = 0
                setPadding(dp(3), dp(1), dp(3), dp(1))
                background = ColorDrawable(Color.TRANSPARENT)
                setOnClickListener {
                    playKeyFeedback()
                    singlishBuffer.clear()
                    commitStyledText("$w ")
                }
            }, LinearLayout.LayoutParams(0, dp(34), 1f))
            if (idx < sugWords.lastIndex) {
                suggestBar.addView(View(this).apply {
                    setBackgroundColor(Color.parseColor("#47232C"))
                }, LinearLayout.LayoutParams(dp(1), dp(18)))
            }
        }
        suggestBar.addView(Button(this).apply {
            text = ">"
            setTextColor(Color.parseColor(accentHex))
            textSize = spScale(13f)
            minWidth = 0
            minimumWidth = 0
            background = ColorDrawable(Color.TRANSPARENT)
            setOnClickListener {
                autoHalOnTap = !autoHalOnTap
                rebuildKeyboardView()
            }
        }, LinearLayout.LayoutParams(0, dp(34), 0.45f))
        mainContainer.addView(suggestBar)

        // Optional Number Row
        if (showNumRow) {
            val numRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
            }
            listOf("1","2","3","4","5","6","7","8","9","0").forEachIndexed { i, n ->
                numRow.addView(Button(this).apply {
                    text = n
                    setTextColor(Color.WHITE)
                    textSize = spScale(12.5f * keySizeFactor)
                    typeface = Typeface.DEFAULT_BOLD
                    minWidth = 0
                    minimumWidth = 0
                    setPadding(dp(1), dp(1), dp(1), dp(1))
                    background = keyDrawable("#120916", accentHex, dp(9).toFloat(), dp(1))
                    setOnClickListener {
                        playKeyFeedback()
                        commitStyledText(n)
                    }
                }, LinearLayout.LayoutParams(0, Math.round(keyH * 0.9f), 1f).apply {
                    if (i > 0) leftMargin = keyGap
                })
            }
            mainContainer.addView(numRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = keyGap
            })
        }

        // QWERTY Rows
        mainContainer.addView(buildQwertyBlock(accentHex, keyH, keySizeFactor, keyGap),
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = keyGap
            })

        // Bottom Row
        val bot = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        bot.addView(Button(this).apply {
            text = "🌐"
            setTextColor(Color.WHITE)
            textSize = spScale(13.5f)
            minWidth = 0
            minimumWidth = 0
            background = keyDrawable("#120916", accentHex, dp(11).toFloat(), dp(2))
            setOnClickListener { showModeDialog() }
        }, LinearLayout.LayoutParams(0, keyH, 1.15f).apply { rightMargin = keyGap })

        bot.addView(Button(this).apply {
            text = "😊"
            setTextColor(Color.WHITE)
            textSize = spScale(13.5f)
            minWidth = 0
            minimumWidth = 0
            background = keyDrawable("#120916", accentHex, dp(11).toFloat(), dp(2))
            setOnClickListener { toggleIosEmojiPicker() }
        }, LinearLayout.LayoutParams(0, keyH, 1.05f).apply { rightMargin = keyGap })

        bot.addView(Button(this).apply {
            text = "SHADOW"
            setTextColor(Color.WHITE)
            textSize = spScale(12.5f * keySizeFactor)
            typeface = Typeface.DEFAULT_BOLD
            minWidth = 0
            minimumWidth = 0
            background = keyDrawable("#120916", accentHex, dp(13).toFloat(), dp(2))
            setOnClickListener {
                playKeyFeedback()
                handleSpacebarTap()
            }
        }, LinearLayout.LayoutParams(0, keyH, 4.0f).apply { rightMargin = keyGap })

        bot.addView(Button(this).apply {
            text = ".?123"
            setTextColor(Color.WHITE)
            textSize = spScale(10f)
            typeface = Typeface.DEFAULT_BOLD
            minWidth = 0
            minimumWidth = 0
            background = keyDrawable("#120916", accentHex, dp(11).toFloat(), dp(2))
            setOnClickListener {
                playKeyFeedback()
                commitStyledText("?123 ")
            }
        }, LinearLayout.LayoutParams(0, keyH, 1.25f).apply { rightMargin = keyGap })

        bot.addView(Button(this).apply {
            text = "↵"
            setTextColor(Color.WHITE)
            textSize = spScale(14.5f)
            typeface = Typeface.DEFAULT_BOLD
            minWidth = 0
            minimumWidth = 0
            background = keyDrawable("#280814", accentHex, dp(11).toFloat(), dp(2))
            setOnClickListener {
                playKeyFeedback()
                singlishBuffer.clear()
                currentInputConnection?.commitText("\n", 1)
            }
        }, LinearLayout.LayoutParams(0, keyH, 1.25f))

        mainContainer.addView(bot, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = keyGap
        })

        rootView = mainContainer
        reloadShadowKeyboardSettings()
        return mainContainer
    }

    private fun buildQwertyBlock(accentHex: String, keyH: Int, keySizeFactor: Float, keyGap: Int): LinearLayout {
        val block = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        val r1 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf("q","w","e","r","t","y","u","i","o","p").forEachIndexed { i, k ->
            r1.addView(makeKey(k, accentHex, keySizeFactor), LinearLayout.LayoutParams(0, keyH, 1f).apply {
                if (i > 0) leftMargin = keyGap
            })
        }
        block.addView(r1)

        val r2 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf("a","s","d","f","g","h","j","k","l").forEachIndexed { i, k ->
            r2.addView(makeKey(k, accentHex, keySizeFactor), LinearLayout.LayoutParams(0, keyH, 1f).apply {
                if (i > 0) leftMargin = keyGap
            })
        }
        block.addView(r2, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = keyGap
            marginStart = dp(8)
            marginEnd = dp(8)
        })

        val r3 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        r3.addView(Button(this).apply {
            text = "⇧"
            setTextColor(Color.WHITE)
            textSize = spScale(13f)
            minWidth = 0
            minimumWidth = 0
            background = keyDrawable(if (isUpperCase) "#3B0916" else "#120916", accentHex, dp(10).toFloat(), dp(2))
            setOnClickListener {
                playKeyFeedback()
                isUpperCase = !isUpperCase
                rebuildKeyboardView()
            }
        }, LinearLayout.LayoutParams(0, keyH, 1.25f).apply { rightMargin = keyGap })

        listOf("z","x","c","v","b","n","m").forEach { k ->
            r3.addView(makeKey(k, accentHex, keySizeFactor), LinearLayout.LayoutParams(0, keyH, 1f).apply {
                rightMargin = keyGap
            })
        }

        r3.addView(Button(this).apply {
            text = "⌫"
            setTextColor(Color.WHITE)
            textSize = spScale(12.5f)
            minWidth = 0
            minimumWidth = 0
            background = keyDrawable("#120916", accentHex, dp(10).toFloat(), dp(2))
            setOnClickListener {
                playKeyFeedback()
                if (singlishBuffer.isNotEmpty()) singlishBuffer.deleteCharAt(singlishBuffer.lastIndex)
                currentInputConnection?.deleteSurroundingText(1, 0)
            }
        }, LinearLayout.LayoutParams(0, keyH, 1.25f))

        block.addView(r3, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = keyGap
        })

        return block
    }

    private fun makeKey(lowerStr: String, accentHex: String, keySizeFactor: Float): Button {
        val ch = lowerStr.firstOrNull()
        val hint = if (ch != null) sinhalaHintMap[ch] else null
        val display = when (inputMode) {
            "sinhala" -> if (ch != null && hint != null) {
                if (autoHalOnTap && hint.firstOrNull() in baseConsonants) "${hint}්" else hint
            } else lowerStr
            "singlish" -> if (ch != null && hint != null) "$lowerStr\n$hint" else lowerStr
            else -> if (isUpperCase) lowerStr.uppercase() else lowerStr
        }
        return Button(this).apply {
            text = display
            setTextColor(Color.WHITE)
            textSize = spScale((if (inputMode == "singlish") 10f else 12.5f) * keySizeFactor)
            typeface = Typeface.DEFAULT_BOLD
            minWidth = 0
            minimumWidth = 0
            setPadding(dp(1), dp(1), dp(1), dp(1))
            background = keyDrawable("#120916", accentHex, dp(9).toFloat(), dp(1))
            setOnClickListener {
                playKeyFeedback()
                if (ch == null) return@setOnClickListener
                when (inputMode) {
                    "sinhala" -> handleSinhalaKey(ch)
                    "singlish" -> handleSinglishKey(ch)
                    else -> commitStyledText(if (isUpperCase) lowerStr.uppercase() else lowerStr)
                }
            }
        }
    }

    private val pillamByKey: Map<Char, String> = mapOf(
        'a' to "",
        'A' to "ා",
        'q' to "ැ",
        'Q' to "ෑ",
        'i' to "ි",
        'I' to "ී",
        'u' to "ු",
        'U' to "ູ",
        'e' to "ෙ",
        'E' to "ේ",
        'o' to "ො",
        'O' to "ෝ"
    )

    private fun stripTrailingHalIfAny(ic: android.view.inputmethod.InputConnection): Char? {
        val before = ic.getTextBeforeCursor(2, 0)?.toString().orEmpty()
        if (before.length >= 2 && before.endsWith("්")) {
            val base = before[before.length - 2]
            if (base in baseConsonants) {
                ic.deleteSurroundingText(1, 0)
                return base
            }
        }
        return null
    }

    private fun applyPillamCleanly(ic: android.view.inputmethod.InputConnection, ch: Char): Boolean {
        val pillam = pillamByKey[ch] ?: return false
        val base = stripTrailingHalIfAny(ic)
        if (base != null) {
            ic.commitText(stylizeTextForFont("$base$pillam", currentFont()), 1)
            return true
        }
        val before = ic.getTextBeforeCursor(1, 0)?.toString().orEmpty()
        val last = before.lastOrNull()
        if (last != null && last in baseConsonants) {
            ic.deleteSurroundingText(1, 0)
            ic.commitText(stylizeTextForFont("$last$pillam", currentFont()), 1)
            return true
        }
        return false
    }

    private fun handleSinhalaKey(lowerCh: Char) {
        val ic = currentInputConnection ?: return
        if (applyPillamCleanly(ic, lowerCh)) {
            return
        }
        val mapped = sinhalaHintMap[lowerCh] ?: lowerCh.toString()
        val first = mapped.firstOrNull()
        val out = if (autoHalOnTap && first != null && first in baseConsonants && !mapped.endsWith("්")) {
            "${first}්"
        } else {
            mapped
        }
        commitStyledText(out)
    }

    private fun handleSinglishKey(lowerCh: Char) {
        val ic = currentInputConnection ?: return
        singlishBuffer.append(lowerCh)
        val matched = singlishDictionary[singlishBuffer.toString().lowercase()]
        if (matched != null) {
            ic.deleteSurroundingText(singlishBuffer.length - 1, 0)
            ic.commitText(stylizeTextForFont(matched, currentFont()), 1)
            singlishBuffer.clear()
            return
        }
        if (applyPillamCleanly(ic, lowerCh)) {
            return
        }
        handleSinhalaKey(lowerCh)
    }

    private fun handleSpacebarTap() {
        val now = System.currentTimeMillis()
        val doubleSpaceMs = kbPrefs.getInt("pref_double_space_ms", 300).toLong()
        val autoCorrect = kbPrefs.getBoolean("pref_auto_correct", true)
        val ic = currentInputConnection ?: return

        if (autoCorrect && singlishBuffer.isNotEmpty()) {
            val matched = singlishDictionary[singlishBuffer.toString().lowercase()]
            if (matched != null) {
                ic.deleteSurroundingText(singlishBuffer.length, 0)
                ic.commitText(stylizeTextForFont(matched, currentFont()), 1)
            }
        }
        singlishBuffer.clear()

        if (now - lastSpaceTapMs <= doubleSpaceMs) {
            val before = ic.getTextBeforeCursor(2, 0)?.toString().orEmpty()
            if (before.endsWith(" ")) {
                ic.deleteSurroundingText(1, 0)
                ic.commitText(". ", 1)
                lastSpaceTapMs = 0L
                return
            }
        }
        lastSpaceTapMs = now
        commitStyledText(" ")
    }

    private fun playKeyFeedback() {
        if (kbPrefs.getBoolean("pref_sound_effects", true)) {
            try {
                val am = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                am?.playSoundEffect(AudioManager.FX_KEYPRESS_STANDARD)
            } catch (_: Exception) {
            }
        }
        if (kbPrefs.getBoolean("pref_haptic_feedback", true) && kbPrefs.getBoolean("pref_key_popup", true)) {
            try {
                val vib = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                if (vib != null && vib.hasVibrator()) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        vib.vibrate(VibrationEffect.createOneShot(14, VibrationEffect.DEFAULT_AMPLITUDE))
                    } else {
                        @Suppress("DEPRECATION")
                        vib.vibrate(14)
                    }
                }
            } catch (_: Exception) {
            }
        }
    }

    private fun showModeDialog() {
        try {
            val choices = arrayOf("සිංහල", "English", "Singlish")
            val curIdx = when (inputMode) {
                "sinhala" -> 0
                "english" -> 1
                else -> 2
            }
            val dlg = AlertDialog.Builder(this)
                .setTitle("Keyboard Language")
                .setSingleChoiceItems(choices, curIdx) { d, which ->
                    inputMode = when (which) {
                        0 -> "sinhala"
                        1 -> "english"
                        else -> "singlish"
                    }
                    singlishBuffer.clear()
                    d.dismiss()
                    rebuildKeyboardView()
                }
                .create()
            dlg.window?.let { w ->
                val tok = rootView?.windowToken
                if (tok != null) {
                    val lp = w.attributes
                    lp.type = android.view.WindowManager.LayoutParams.TYPE_APPLICATION_ATTACHED_DIALOG
                    lp.token = tok
                    w.attributes = lp
                }
            }
            dlg.show()
        } catch (_: Exception) {
            inputMode = when (inputMode) {
                "sinhala" -> "english"
                "english" -> "singlish"
                else -> "sinhala"
            }
            rebuildKeyboardView()
        }
    }

    private fun currentFont(): String =
        kbPrefs.getString("pref_font_style", "Basic - Sans serif") ?: "Basic - Sans serif"

    private fun rebuildKeyboardView() {
        try {
            setInputView(onCreateInputView())
        } catch (_: Exception) {
        }
    }

    private fun commitStyledText(raw: String) {
        currentInputConnection?.commitText(stylizeTextForFont(raw, currentFont()), 1)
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

    private fun toggleIosEmojiPicker() {
        try {
            val existing = iosEmojiBarView
            if (existing != null && existing.parent != null) {
                (existing.parent as? ViewGroup)?.removeView(existing)
                iosEmojiBarView = null
                return
            }
            val host = (window?.window?.decorView as? ViewGroup) ?: (rootView?.parent as? ViewGroup) ?: return
            val strip = HorizontalScrollView(this).apply { setBackgroundColor(Color.parseColor("#0D0A24")) }
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(dp(6), dp(4), dp(6), dp(4))
            }
            listOf("😂","❤️","🔥","😭","😍","🥺","✨","🙏","😎","💀","🤣","🫶","💯","🎉","🖤","⚡").forEach { emo ->
                row.addView(Button(this).apply {
                    text = emo
                    textSize = spScale(16f)
                    minWidth = 0
                    minimumWidth = 0
                    setBackgroundColor(Color.parseColor("#1A143D"))
                    setTextColor(Color.WHITE)
                    setOnClickListener { currentInputConnection?.commitText(emo, 1) }
                }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(42)).apply { rightMargin = dp(6) })
            }
            strip.addView(row)
            host.addView(strip, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(50), Gravity.BOTTOM).apply {
                bottomMargin = dp(115)
            })
            iosEmojiBarView = strip
        } catch (_: Exception) {
        }
    }

    private fun reloadShadowKeyboardSettings() {
        try {
            if (!::tvStatus.isInitialized) return
            val theme = kbPrefs.getString("pref_active_theme_name", "Neon Red") ?: "Neon Red"
            val rgbMode = kbPrefs.getString("pref_rgb_mode", "Gradient Flow") ?: "Gradient Flow"
            val layoutMode = kbPrefs.getString("pref_layout_mode", "Normal") ?: "Normal"
            val modeName = when (inputMode) {
                "sinhala" -> if (autoHalOnTap) "සිංහල (හල්)" else "සිංහල"
                "singlish" -> "Singlish"
                else -> "English"
            }
            tvStatus.text = "$theme • $rgbMode • $layoutMode • $modeName"
        } catch (_: Exception) {
        }
    }

    private fun safeAccent(): String {
        val hex = kbPrefs.getString("pref_rgb_accent_hex", "#FF2A3C") ?: "#FF2A3C"
        return try {
            Color.parseColor(hex)
            hex
        } catch (_: Exception) {
            "#FF2A3C"
        }
    }

    private fun dp(v: Int): Int {
        val w = resources.configuration.screenWidthDp.coerceAtLeast(320)
        val scale = (w / 390f).coerceIn(0.85f, 1.3f)
        return Math.round(v * resources.displayMetrics.density * scale)
    }

    private fun spScale(v: Float): Float {
        val w = resources.configuration.screenWidthDp.coerceAtLeast(320)
        val scale = (w / 390f).coerceIn(0.88f, 1.25f)
        return v * scale
    }

    private fun keyDrawable(fillHex: String, strokeHex: String, radius: Float, strokeW: Int): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radius
            setColor(Color.parseColor(fillHex))
            setStroke(strokeW, Color.parseColor(strokeHex))
        }
    }
}
