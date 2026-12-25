package com.shadow.kb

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

    private var isSinhalaMode: Boolean
        get() = kbPrefs.getBoolean("pref_sinhala_mode", true)
        set(value) {
            kbPrefs.edit().putBoolean("pref_sinhala_mode", value).apply()
        }

    // Normal tap hal-kirima (virama) mode: true -> commits hal consonant (e.g., ක්, ම්, න්) on single tap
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

    // Key hints matching screenshot QWERTY layout
    private val sinhalaHintMap: Map<Char, String> = mapOf(
        'q' to "ද", 'w' to "ව", 'e' to "එ", 'r' to "ර", 't' to "ට",
        'y' to "ය", 'u' to "උ", 'i' to "ඉ", 'o' to "ඔ", 'p' to "ප",
        'a' to "අ", 's' to "ස", 'd' to "ඩ", 'f' to "ෆ", 'g' to "ග",
        'h' to "හ", 'j' to "ජ", 'k' to "ක", 'l' to "ල",
        'z' to "ඦ", 'x' to "ං", 'c' to "ක", 'v' to "ව", 'b' to "බ",
        'n' to "න", 'm' to "ම"
    )

    // Base consonants that support hal-kirima ('්') and pillam combinations
    private val baseConsonants: Set<Char> = setOf(
        'ක', 'ඛ', 'ග', 'ඝ', 'ඟ',
        'ච', 'ඡ', 'ජ', 'ඣ', 'ඤ',
        'ට', 'ඨ', 'ඩ', 'ഢ', 'ණ',
        'ත', 'ථ', 'ද', 'ධ', 'න', 'ඳ',
        'ප', 'ඵ', 'බ', 'භ', 'ම', 'ඹ',
        'ය', 'ර', 'ල', 'ව', 'ශ', 'ෂ', 'ස', 'හ', 'ළ', 'ෆ'
    )

    private val vowelToPillam: Map<Char, String> = mapOf(
        'ා' to "ා",
        'ැ' to "ැ",
        'ෑ' to "ෑ",
        'ි' to "ි",
        'ී' to "ී",
        'ු' to "ු",
        'ູ' to "ູ",
        'ෙ' to "ෙ",
        'ේ' to "ේ",
        'ො' to "ො",
        'ෝ' to "ෝ",
        'ෞ' to "ෞ"
    )

    private val singlishDictionary: Map<String, String> = mapOf(
        "amma" to "අම්මා",
        "appa" to "අප්පා",
        "mama" to "මම",
        "oya" to "ඔයා",
        "api" to "අපි",
        "sinhala" to "සිංහල",
        "shadow" to "ශැඩෝ",
        "keyboard" to "කීබෝඩ්",
        "gedara" to "ගෙදර",
        "kohomada" to "කොහොමද",
        "ela" to "එළ",
        "machan" to "මචං",
        "suba" to "සුබ",
        "pathum" to "පැතුම්",
        "dan" to "දැන්",
        "heta" to "හෙට",
        "ada" to "අද",
        "enna" to "එන්න",
        "yanna" to "යන්න",
        "karanna" to "කරන්න"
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
        val accentHex = safeAccentColor()
        val mainContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#070103"))
            setPadding(dp(6), dp(6), dp(6), dp(8))
        }

        tvStatus = TextView(this).apply {
            setTextColor(Color.parseColor("#FF7A85"))
            textSize = spScale(9.5f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(4), 0, dp(4), dp(3))
        }
        mainContainer.addView(tvStatus)

        // 1. Top Toolbar: Grid | EN/සිං Pill | Emoji | GIF | Clipboard | Palette | Gear | Mic | Down
        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(5), dp(4), dp(5), dp(4))
            background = keyDrawable("#120206", accentHex, dp(14).toFloat(), dp(2))
        }

        topBar.addView(Button(this).apply {
            text = "⊞"
            setTextColor(Color.WHITE)
            textSize = spScale(12f)
            minWidth = 0
            minimumWidth = 0
            setPadding(dp(2), dp(2), dp(2), dp(2))
            background = keyDrawable("#1E040A", accentHex, dp(8).toFloat(), dp(1))
            setOnClickListener { openStudioActivity() }
        }, LinearLayout.LayoutParams(0, dp(38), 0.85f).apply { rightMargin = dp(3) })

        val langPill = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(2), dp(2), dp(2), dp(2))
            background = keyDrawable("#1A0308", accentHex, dp(10).toFloat(), dp(1))
        }
        langPill.addView(Button(this).apply {
            text = "EN"
            setTextColor(Color.WHITE)
            textSize = spScale(10.5f)
            typeface = Typeface.DEFAULT_BOLD
            minWidth = 0
            minimumWidth = 0
            setPadding(dp(2), 0, dp(2), 0)
            background = keyDrawable(if (!isSinhalaMode) "#E11D2E" else "#160307", accentHex, dp(8).toFloat(), dp(1))
            setOnClickListener {
                isSinhalaMode = false
                singlishBuffer.clear()
                rebuildKeyboardView()
            }
        }, LinearLayout.LayoutParams(0, dp(32), 1f))
        langPill.addView(Button(this).apply {
            text = "සිං"
            setTextColor(Color.WHITE)
            textSize = spScale(10.5f)
            typeface = Typeface.DEFAULT_BOLD
            minWidth = 0
            minimumWidth = 0
            setPadding(dp(2), 0, dp(2), 0)
            background = keyDrawable(if (isSinhalaMode) "#E11D2E" else "#160307", accentHex, dp(8).toFloat(), dp(1))
            setOnClickListener {
                isSinhalaMode = true
                rebuildKeyboardView()
            }
        }, LinearLayout.LayoutParams(0, dp(32), 1f).apply { leftMargin = dp(2) })
        topBar.addView(langPill, LinearLayout.LayoutParams(0, dp(38), 1.75f).apply { rightMargin = dp(3) })

        val midTools = listOf("😊", "GIF", "📋", "🎨", "⚙", "🎤", "⌄")
        midTools.forEachIndexed { idx, label ->
            val btn = Button(this).apply {
                text = label
                setTextColor(Color.WHITE)
                textSize = spScale(if (label == "GIF") 9.5f else 12f)
                typeface = Typeface.DEFAULT_BOLD
                minWidth = 0
                minimumWidth = 0
                setPadding(dp(1), dp(2), dp(1), dp(2))
                background = ColorDrawable(Color.TRANSPARENT)
                setOnClickListener {
                    when (label) {
                        "😊" -> toggleIosEmojiPicker()
                        "GIF" -> Toast.makeText(this@ShadowIME, "GIF Picker", Toast.LENGTH_SHORT).show()
                        "📋" -> Toast.makeText(this@ShadowIME, "Clipboard", Toast.LENGTH_SHORT).show()
                        "🎨", "⚙" -> openStudioActivity()
                        "🎤" -> Toast.makeText(this@ShadowIME, "Voice Input", Toast.LENGTH_SHORT).show()
                        "⌄" -> requestHideSelf(0)
                    }
                }
            }
            val lp = LinearLayout.LayoutParams(0, dp(38), 0.9f).apply {
                if (idx > 0) leftMargin = dp(2)
            }
            topBar.addView(btn, lp)
        }
        mainContainer.addView(topBar)

        // 2. Sinhala / Pillam / Hal Bar + Suggestions
        val suggestBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(6), dp(3), dp(6), dp(3))
            background = keyDrawable("#120206", accentHex, dp(12).toFloat(), dp(2))
        }

        val quickChips = if (isSinhalaMode) {
            listOf(
                if (autoHalOnTap) "හල්:ON" else "හල්:OFF",
                "්", "ැ", "ෑ", "ි", "ී", "ු", "ෙ", "ො", "ං", "්‍ර"
            )
        } else {
            listOf("👑 Legend", "Shadow", "Keyboard")
        }

        quickChips.forEachIndexed { sIdx, chip ->
            suggestBar.addView(Button(this).apply {
                text = chip
                setTextColor(if (chip.startsWith("හල්:")) Color.parseColor("#FFD166") else Color.WHITE)
                textSize = spScale(if (isSinhalaMode) 10.5f else 11.5f)
                typeface = Typeface.DEFAULT_BOLD
                minWidth = 0
                minimumWidth = 0
                setPadding(dp(3), dp(1), dp(3), dp(1))
                background = ColorDrawable(Color.TRANSPARENT)
                setOnClickListener {
                    when {
                        chip.startsWith("හල්:") -> {
                            autoHalOnTap = !autoHalOnTap
                            rebuildKeyboardView()
                        }
                        chip == "්‍ර" -> applyRakaraOrYansa("්‍ර")
                        else -> applySinhalaOrStyledToken(chip)
                    }
                }
            }, LinearLayout.LayoutParams(0, dp(34), if (chip.startsWith("හල්:")) 1.35f else 1f))

            if (sIdx < quickChips.lastIndex) {
                suggestBar.addView(View(this).apply {
                    setBackgroundColor(Color.parseColor("#552229"))
                }, LinearLayout.LayoutParams(dp(1), dp(18)))
            }
        }
        mainContainer.addView(
            suggestBar,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(4)
            }
        )

        // 3. Number Row: 1 2 3 4 5 6 7 8 9 0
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
                background = keyDrawable("#190409", accentHex, dp(9).toFloat(), dp(1))
                setOnClickListener { commitStyledText(n) }
            }, LinearLayout.LayoutParams(0, dp(42), 1f).apply {
                if (i > 0) leftMargin = dp(3)
            })
        }
        mainContainer.addView(
            numRow,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(4)
            }
        )

        // 4. QWERTY Rows + Red Action Keys
        mainContainer.addView(
            buildGamingQwertyBlock(accentHex),
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(4)
            }
        )

        // 5. ?123 | 😊 | Z X C V B N M | . | Red Enter
        val row4 = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        row4.addView(Button(this).apply {
            text = "?123"
            setTextColor(Color.WHITE)
            textSize = spScale(10f)
            typeface = Typeface.DEFAULT_BOLD
            minWidth = 0
            minimumWidth = 0
            setPadding(dp(1), dp(2), dp(1), dp(2))
            background = keyDrawable("#1A040A", accentHex, dp(9).toFloat(), dp(1))
            setOnClickListener { commitStyledText("?123 ") }
        }, LinearLayout.LayoutParams(0, dp(46), 1.25f).apply { rightMargin = dp(3) })

        row4.addView(Button(this).apply {
            text = "😊"
            setTextColor(Color.WHITE)
            textSize = spScale(13f)
            minWidth = 0
            minimumWidth = 0
            setPadding(dp(1), dp(2), dp(1), dp(2))
            background = keyDrawable("#1A040A", accentHex, dp(9).toFloat(), dp(1))
            setOnClickListener { toggleIosEmojiPicker() }
        }, LinearLayout.LayoutParams(0, dp(46), 1.05f).apply { rightMargin = dp(3) })

        listOf("Z", "X", "C", "V", "B", "N", "M").forEach { k ->
            row4.addView(
                makeLetterKey(k, accentHex),
                LinearLayout.LayoutParams(0, dp(46), 1f).apply { rightMargin = dp(3) }
            )
        }

        row4.addView(Button(this).apply {
            text = "."
            setTextColor(Color.WHITE)
            textSize = spScale(14f)
            typeface = Typeface.DEFAULT_BOLD
            minWidth = 0
            minimumWidth = 0
            setPadding(dp(1), dp(2), dp(1), dp(2))
            background = keyDrawable("#1A040A", accentHex, dp(9).toFloat(), dp(1))
            setOnClickListener { commitStyledText(".") }
        }, LinearLayout.LayoutParams(0, dp(46), 0.9f).apply { rightMargin = dp(3) })

        row4.addView(Button(this).apply {
            text = "↵"
            setTextColor(Color.WHITE)
            textSize = spScale(15f)
            typeface = Typeface.DEFAULT_BOLD
            minWidth = 0
            minimumWidth = 0
            setPadding(dp(1), dp(2), dp(1), dp(2))
            background = keyDrawable("#C81424", "#FF3B4C", dp(9).toFloat(), dp(1))
            setOnClickListener {
                flushSinglishWordIfAny()
                currentInputConnection?.commitText("\n", 1)
            }
        }, LinearLayout.LayoutParams(0, dp(46), 1.25f))

        mainContainer.addView(
            row4,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(4)
            }
        )

        // 6. Bottom Bar: KB | Globe | 👑 Shadow Keyboard | ••• | KB
        val bottomBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        bottomBar.addView(Button(this).apply {
            text = "⌨"
            setTextColor(Color.WHITE)
            textSize = spScale(14f)
            minWidth = 0
            minimumWidth = 0
            setPadding(dp(1), dp(2), dp(1), dp(2))
            background = keyDrawable("#170308", accentHex, dp(10).toFloat(), dp(1))
            setOnClickListener { showImePicker() }
        }, LinearLayout.LayoutParams(0, dp(46), 1.25f).apply { rightMargin = dp(4) })

        bottomBar.addView(Button(this).apply {
            text = "🌐"
            setTextColor(Color.WHITE)
            textSize = spScale(14f)
            minWidth = 0
            minimumWidth = 0
            setPadding(dp(1), dp(2), dp(1), dp(2))
            background = keyDrawable("#170308", accentHex, dp(10).toFloat(), dp(1))
            setOnClickListener {
                isSinhalaMode = !isSinhalaMode
                singlishBuffer.clear()
                rebuildKeyboardView()
            }
        }, LinearLayout.LayoutParams(0, dp(46), 1.25f).apply { rightMargin = dp(4) })

        bottomBar.addView(Button(this).apply {
            text = if (isSinhalaMode) "👑 සිංහල Keyboard" else "👑 Shadow Keyboard"
            setTextColor(Color.WHITE)
            textSize = spScale(13f)
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC)
            minWidth = 0
            minimumWidth = 0
            setPadding(dp(4), dp(2), dp(4), dp(2))
            background = keyDrawable("#160307", accentHex, dp(12).toFloat(), dp(2))
            setOnClickListener {
                flushSinglishWordIfAny()
                commitStyledText(" ")
            }
        }, LinearLayout.LayoutParams(0, dp(46), 4.2f).apply { rightMargin = dp(4) })

        bottomBar.addView(Button(this).apply {
            text = "•••"
            setTextColor(Color.WHITE)
            textSize = spScale(12f)
            typeface = Typeface.DEFAULT_BOLD
            minWidth = 0
            minimumWidth = 0
            setPadding(dp(1), dp(2), dp(1), dp(2))
            background = keyDrawable("#170308", accentHex, dp(10).toFloat(), dp(1))
            setOnClickListener { openStudioActivity() }
        }, LinearLayout.LayoutParams(0, dp(46), 1.25f).apply { rightMargin = dp(4) })

        bottomBar.addView(Button(this).apply {
            text = "⌨"
            setTextColor(Color.WHITE)
            textSize = spScale(14f)
            minWidth = 0
            minimumWidth = 0
            setPadding(dp(1), dp(2), dp(1), dp(2))
            background = keyDrawable("#170308", accentHex, dp(10).toFloat(), dp(1))
            setOnClickListener { showImePicker() }
        }, LinearLayout.LayoutParams(0, dp(46), 1.25f))

        mainContainer.addView(
            bottomBar,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(4)
            }
        )

        rootView = mainContainer
        reloadShadowKeyboardSettings()
        return mainContainer
    }

    private fun buildGamingQwertyBlock(strokeHex: String): LinearLayout {
        val block = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        val r1 = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        listOf("Q", "W", "E", "R", "T", "Y", "U", "I", "O", "P").forEach { k ->
            r1.addView(
                makeLetterKey(k, strokeHex),
                LinearLayout.LayoutParams(0, dp(48), 1f).apply { rightMargin = dp(3) }
            )
        }
        r1.addView(Button(this).apply {
            text = "⌫"
            setTextColor(Color.WHITE)
            textSize = spScale(14f)
            typeface = Typeface.DEFAULT_BOLD
            minWidth = 0
            minimumWidth = 0
            setPadding(dp(1), dp(2), dp(1), dp(2))
            background = keyDrawable("#C81424", "#FF3B4C", dp(9).toFloat(), dp(1))
            setOnClickListener {
                if (singlishBuffer.isNotEmpty()) {
                    singlishBuffer.deleteCharAt(singlishBuffer.lastIndex)
                }
                currentInputConnection?.deleteSurroundingText(1, 0)
            }
        }, LinearLayout.LayoutParams(0, dp(48), 1.25f))
        block.addView(r1)

        val r2 = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        r2.addView(Button(this).apply {
            text = "⬆"
            setTextColor(Color.WHITE)
            textSize = spScale(14f)
            typeface = Typeface.DEFAULT_BOLD
            minWidth = 0
            minimumWidth = 0
            setPadding(dp(1), dp(2), dp(1), dp(2))
            background = keyDrawable(if (isUpperCase) "#FF2A3C" else "#B81220", "#FF3B4C", dp(9).toFloat(), dp(1))
            setOnClickListener {
                isUpperCase = !isUpperCase
                rebuildKeyboardView()
            }
        }, LinearLayout.LayoutParams(0, dp(48), 1.25f).apply { rightMargin = dp(3) })

        listOf("A", "S", "D", "F", "G", "H", "J", "K", "L").forEach { k ->
            r2.addView(
                makeLetterKey(k, strokeHex),
                LinearLayout.LayoutParams(0, dp(48), 1f).apply { rightMargin = dp(3) }
            )
        }

        r2.addView(Button(this).apply {
            text = "↵"
            setTextColor(Color.WHITE)
            textSize = spScale(15f)
            typeface = Typeface.DEFAULT_BOLD
            minWidth = 0
            minimumWidth = 0
            setPadding(dp(1), dp(2), dp(1), dp(2))
            background = keyDrawable("#C81424", "#FF3B4C", dp(9).toFloat(), dp(1))
            setOnClickListener {
                flushSinglishWordIfAny()
                currentInputConnection?.commitText("\n", 1)
            }
        }, LinearLayout.LayoutParams(0, dp(48), 1.25f))

        block.addView(
            r2,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(4)
            }
        )

        return block
    }

    private fun makeLetterKey(upperLabel: String, strokeHex: String): Button {
        val lowerCh = upperLabel.lowercase().firstOrNull()
        val hintChar = if (lowerCh != null) sinhalaHintMap[lowerCh] else null
        val display = if (isSinhalaMode && lowerCh != null && hintChar != null) {
            if (autoHalOnTap && hintChar.firstOrNull() in baseConsonants) {
                "$lowerCh\n${hintChar}්"
            } else {
                "$lowerCh\n$hintChar"
            }
        } else if (isUpperCase) {
            upperLabel.uppercase()
        } else {
            upperLabel.lowercase()
        }

        return Button(this).apply {
            text = display
            setTextColor(Color.WHITE)
            textSize = spScale(if (isSinhalaMode) 10.5f else 13f)
            typeface = Typeface.DEFAULT_BOLD
            minWidth = 0
            minimumWidth = 0
            setPadding(dp(1), dp(1), dp(1), dp(1))
            background = keyDrawable("#190409", strokeHex, dp(9).toFloat(), dp(1))
            setOnClickListener {
                if (lowerCh == null) return@setOnClickListener
                if (isSinhalaMode) {
                    handleSinhalaKeyTap(lowerCh)
                } else {
                    val out = if (isUpperCase) upperLabel.uppercase() else upperLabel.lowercase()
                    commitStyledText(out)
                }
            }
        }
    }

    private fun handleSinhalaKeyTap(lowerCh: Char) {
        val ic = currentInputConnection ?: return
        singlishBuffer.append(lowerCh)

        // 1. Check exact Singlish word match (e.g., "amma", "sinhala", "kohomada")
        val bufStr = singlishBuffer.toString().lowercase()
        val matchedWord = singlishDictionary[bufStr]
        if (matchedWord != null) {
            ic.deleteSurroundingText(singlishBuffer.length - 1, 0)
            ic.commitText(stylizeTextForFont(matchedWord, currentFont()), 1)
            singlishBuffer.clear()
            return
        }

        val mapped = sinhalaHintMap[lowerCh] ?: lowerCh.toString()
        val before = ic.getTextBeforeCursor(4, 0)?.toString().orEmpty()

        // 2. If user types 'a' or 'e' or 'i' or 'o' or 'u' after a consonant + hal ('ක්' + 'a' -> 'ක', 'ක්' + 'e' -> 'කෙ', 'ක්' + 'i' -> 'කි')
        if (before.endsWith("්") && before.length >= 2) {
            val baseChar = before[before.length - 2]
            if (baseChar in baseConsonants) {
                when (lowerCh) {
                    'a' -> {
                        ic.deleteSurroundingText(1, 0)
                        ic.commitText(stylizeTextForFont(baseChar.toString(), currentFont()), 1)
                        return
                    }
                    'e' -> {
                        ic.deleteSurroundingText(1, 0)
                        ic.commitText(stylizeTextForFont("${baseChar}ෙ", currentFont()), 1)
                        return
                    }
                    'i' -> {
                        ic.deleteSurroundingText(1, 0)
                        ic.commitText(stylizeTextForFont("${baseChar}ි", currentFont()), 1)
                        return
                    }
                    'u' -> {
                        ic.deleteSurroundingText(1, 0)
                        ic.commitText(stylizeTextForFont("${baseChar}ු", currentFont()), 1)
                        return
                    }
                    'o' -> {
                        ic.deleteSurroundingText(1, 0)
                        ic.commitText(stylizeTextForFont("${baseChar}ො", currentFont()), 1)
                        return
                    }
                }
            }
        }

        // 3. Normal tap: if autoHalOnTap is ON and mapped char is a consonant, add hal ('්') automatically
        val firstCh = mapped.firstOrNull()
        val tokenToCommit = if (autoHalOnTap && firstCh != null && firstCh in baseConsonants && !mapped.endsWith("්")) {
            "${firstCh}්"
        } else {
            mapped
        }
        commitStyledText(tokenToCommit)
    }

    private fun applyRakaraOrYansa(marker: String) {
        val ic = currentInputConnection ?: return
        val before = ic.getTextBeforeCursor(3, 0)?.toString().orEmpty()
        if (before.isNotEmpty()) {
            val last = before.last()
            if (last == '්') {
                ic.commitText(stylizeTextForFont(marker, currentFont()), 1)
                return
            }
            if (last in baseConsonants) {
                ic.commitText(stylizeTextForFont("්$marker", currentFont()), 1)
                return
            }
        }
        commitStyledText(marker)
    }

    private fun applySinhalaOrStyledToken(token: String) {
        if (!isSinhalaMode) {
            commitStyledText("$token ")
            return
        }
        val ic = currentInputConnection ?: return
        if (token in vowelToPillam.values) {
            val before = ic.getTextBeforeCursor(2, 0)?.toString().orEmpty()
            if (before.endsWith("්") && before.length >= 2) {
                val base = before[before.length - 2]
                if (base in baseConsonants) {
                    ic.deleteSurroundingText(1, 0)
                    ic.commitText(stylizeTextForFont("$base$token", currentFont()), 1)
                    return
                }
            }
        }
        commitStyledText(token)
    }

    private fun flushSinglishWordIfAny() {
        singlishBuffer.clear()
    }

    private fun currentFont(): String {
        return kbPrefs.getString("pref_font_style", "Basic - Sans serif") ?: "Basic - Sans serif"
    }

    private fun openStudioActivity() {
        try {
            val intent = Intent(this, StudioActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(intent)
        } catch (_: Exception) {
        }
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
        val styled = stylizeTextForFont(rawText, currentFont())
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
                setPadding(dp(6), dp(4), dp(6), dp(4))
            }

            loadIosEmojisFromAssets().forEach { emo ->
                val btn = Button(this).apply {
                    text = emo
                    textSize = spScale(16f)
                    minWidth = 0
                    minimumWidth = 0
                    setPadding(dp(8), dp(2), dp(8), dp(2))
                    setBackgroundColor(Color.parseColor("#22050B"))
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
            val activeTab = kbPrefs.getString("pref_active_studio_tab", "RGB Studio") ?: "RGB Studio"
            val rgbMode = kbPrefs.getString("pref_rgb_mode", "Rainbow Wave") ?: "Rainbow Wave"
            val font = currentFont()
            val modeLabel = if (isSinhalaMode) "සිං(${if (autoHalOnTap) "හල්" else "සාමාන්‍ය"})" else "EN"
            if (::tvStatus.isInitialized) {
                tvStatus.text = "$modeLabel • $rgbMode • $activeTab • $font"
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

    private fun keyDrawable(fillHex: String, strokeHex: String, radius: Float, strokeWidth: Int): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radius
            setColor(Color.parseColor(fillHex))
            setStroke(strokeWidth, Color.parseColor(strokeHex))
        }
    }
}
