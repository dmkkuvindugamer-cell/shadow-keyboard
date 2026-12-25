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
        get() = kbPrefs.getBoolean("pref_sinhala_mode", false)
        set(value) {
            kbPrefs.edit().putBoolean("pref_sinhala_mode", value).apply()
        }

    private var isUpperCase: Boolean = false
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
            setPadding(8, 8, 8, 10)
        }

        tvStatus = TextView(this).apply {
            setTextColor(Color.parseColor("#FF7A85"))
            textSize = 10f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(4, 0, 4, 4)
        }
        mainContainer.addView(tvStatus)

        // 1. Top Toolbar: Grid | EN/සිං Pill | Emoji | GIF | Clipboard | Palette | Gear | Mic | Down
        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(6, 5, 6, 5)
            background = keyDrawable("#120206", accentHex, 18f, 3)
        }

        topBar.addView(Button(this).apply {
            text = "⊞"
            setTextColor(Color.WHITE)
            textSize = 13f
            minWidth = 0
            minimumWidth = 0
            setPadding(4, 2, 4, 2)
            background = keyDrawable("#1E040A", accentHex, 10f, 2)
            setOnClickListener { openStudioActivity() }
        }, LinearLayout.LayoutParams(0, 66, 0.85f).apply { rightMargin = 4 })

        val langPill = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(2, 2, 2, 2)
            background = keyDrawable("#1A0308", accentHex, 12f, 2)
        }
        langPill.addView(Button(this).apply {
            text = "EN"
            setTextColor(Color.WHITE)
            textSize = 11f
            typeface = Typeface.DEFAULT_BOLD
            minWidth = 0
            minimumWidth = 0
            setPadding(4, 0, 4, 0)
            background = keyDrawable(if (!isSinhalaMode) "#E11D2E" else "#160307", accentHex, 10f, 1)
            setOnClickListener {
                isSinhalaMode = false
                rebuildKeyboardView()
            }
        }, LinearLayout.LayoutParams(0, 58, 1f))
        langPill.addView(Button(this).apply {
            text = "සිං"
            setTextColor(Color.WHITE)
            textSize = 11f
            typeface = Typeface.DEFAULT_BOLD
            minWidth = 0
            minimumWidth = 0
            setPadding(4, 0, 4, 0)
            background = keyDrawable(if (isSinhalaMode) "#E11D2E" else "#160307", accentHex, 10f, 1)
            setOnClickListener {
                isSinhalaMode = true
                rebuildKeyboardView()
            }
        }, LinearLayout.LayoutParams(0, 58, 1f).apply { leftMargin = 2 })
        topBar.addView(langPill, LinearLayout.LayoutParams(0, 66, 1.75f).apply { rightMargin = 4 })

        val midTools = listOf("😊", "GIF", "📋", "🎨", "⚙", "🎤", "⌄")
        midTools.forEachIndexed { idx, label ->
            val btn = Button(this).apply {
                text = label
                setTextColor(Color.WHITE)
                textSize = if (label == "GIF") 10f else 13f
                typeface = Typeface.DEFAULT_BOLD
                minWidth = 0
                minimumWidth = 0
                setPadding(2, 2, 2, 2)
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
            val lp = LinearLayout.LayoutParams(0, 66, 0.9f).apply {
                if (idx > 0) leftMargin = 2
            }
            topBar.addView(btn, lp)
        }
        mainContainer.addView(topBar)

        // 2. Suggestion Strip: 👑 Legend | Shadow | Keyboard | ⌄
        val suggestBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(10, 4, 10, 4)
            background = keyDrawable("#120206", accentHex, 16f, 2)
        }
        val suggestions = listOf("👑 Legend", "Shadow", "Keyboard")
        suggestions.forEachIndexed { sIdx, word ->
            suggestBar.addView(Button(this).apply {
                text = word
                setTextColor(Color.WHITE)
                textSize = 12f
                typeface = Typeface.DEFAULT_BOLD
                minWidth = 0
                minimumWidth = 0
                setPadding(4, 2, 4, 2)
                background = ColorDrawable(Color.TRANSPARENT)
                setOnClickListener { commitStyledText("$word ") }
            }, LinearLayout.LayoutParams(0, 60, 1f))
            if (sIdx < suggestions.lastIndex) {
                suggestBar.addView(View(this).apply {
                    setBackgroundColor(Color.parseColor("#552229"))
                }, LinearLayout.LayoutParams(2, 34))
            }
        }
        suggestBar.addView(Button(this).apply {
            text = "⌄"
            setTextColor(Color.WHITE)
            textSize = 14f
            minWidth = 0
            minimumWidth = 0
            setPadding(4, 2, 4, 2)
            background = ColorDrawable(Color.TRANSPARENT)
            setOnClickListener { requestHideSelf(0) }
        }, LinearLayout.LayoutParams(0, 60, 0.45f))
        mainContainer.addView(
            suggestBar,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = 5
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
                textSize = 14f
                typeface = Typeface.DEFAULT_BOLD
                minWidth = 0
                minimumWidth = 0
                setPadding(2, 4, 2, 4)
                background = keyDrawable("#190409", accentHex, 12f, 2)
                setOnClickListener { commitStyledText(n) }
            }, LinearLayout.LayoutParams(0, 78, 1f).apply {
                if (i > 0) leftMargin = 4
            })
        }
        mainContainer.addView(
            numRow,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = 6
            }
        )

        // 4. QWERTY Rows + Red Action Keys (Shift, Backspace, Enter)
        mainContainer.addView(
            buildGamingQwertyBlock(accentHex),
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = 6
            }
        )

        // 5. Symbol / Emoji / Z-M / Dot / Red Enter Row
        val row4 = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        row4.addView(Button(this).apply {
            text = "?123"
            setTextColor(Color.WHITE)
            textSize = 11f
            typeface = Typeface.DEFAULT_BOLD
            minWidth = 0
            minimumWidth = 0
            setPadding(2, 4, 2, 4)
            background = keyDrawable("#1A040A", accentHex, 12f, 2)
            setOnClickListener { commitStyledText("?123 ") }
        }, LinearLayout.LayoutParams(0, 88, 1.25f).apply { rightMargin = 4 })

        row4.addView(Button(this).apply {
            text = "😊"
            setTextColor(Color.WHITE)
            textSize = 14f
            minWidth = 0
            minimumWidth = 0
            setPadding(2, 4, 2, 4)
            background = keyDrawable("#1A040A", accentHex, 12f, 2)
            setOnClickListener { toggleIosEmojiPicker() }
        }, LinearLayout.LayoutParams(0, 88, 1.05f).apply { rightMargin = 4 })

        listOf("Z", "X", "C", "V", "B", "N", "M").forEach { k ->
            row4.addView(
                makeLetterKey(k, accentHex),
                LinearLayout.LayoutParams(0, 88, 1f).apply { rightMargin = 4 }
            )
        }

        row4.addView(Button(this).apply {
            text = "."
            setTextColor(Color.WHITE)
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            minWidth = 0
            minimumWidth = 0
            setPadding(2, 4, 2, 4)
            background = keyDrawable("#1A040A", accentHex, 12f, 2)
            setOnClickListener { commitStyledText(".") }
        }, LinearLayout.LayoutParams(0, 88, 0.9f).apply { rightMargin = 4 })

        row4.addView(Button(this).apply {
            text = "↵"
            setTextColor(Color.WHITE)
            textSize = 16f
            typeface = Typeface.DEFAULT_BOLD
            minWidth = 0
            minimumWidth = 0
            setPadding(2, 4, 2, 4)
            background = keyDrawable("#C81424", "#FF3B4C", 12f, 2)
            setOnClickListener { currentInputConnection?.commitText("\n", 1) }
        }, LinearLayout.LayoutParams(0, 88, 1.25f))

        mainContainer.addView(
            row4,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = 6
            }
        )

        // 6. Bottom Bar: KB Icon | Globe | 👑 Shadow Keyboard | ••• | KB Icon
        val bottomBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        bottomBar.addView(Button(this).apply {
            text = "⌨"
            setTextColor(Color.WHITE)
            textSize = 15f
            minWidth = 0
            minimumWidth = 0
            setPadding(2, 4, 2, 4)
            background = keyDrawable("#170308", accentHex, 14f, 2)
            setOnClickListener { showImePicker() }
        }, LinearLayout.LayoutParams(0, 86, 1.25f).apply { rightMargin = 5 })

        bottomBar.addView(Button(this).apply {
            text = "🌐"
            setTextColor(Color.WHITE)
            textSize = 15f
            minWidth = 0
            minimumWidth = 0
            setPadding(2, 4, 2, 4)
            background = keyDrawable("#170308", accentHex, 14f, 2)
            setOnClickListener {
                isSinhalaMode = !isSinhalaMode
                rebuildKeyboardView()
            }
        }, LinearLayout.LayoutParams(0, 86, 1.25f).apply { rightMargin = 5 })

        bottomBar.addView(Button(this).apply {
            text = "👑 Shadow Keyboard"
            setTextColor(Color.WHITE)
            textSize = 14f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC)
            minWidth = 0
            minimumWidth = 0
            setPadding(6, 4, 6, 4)
            background = keyDrawable("#160307", accentHex, 16f, 3)
            setOnClickListener { commitStyledText(" ") }
        }, LinearLayout.LayoutParams(0, 86, 4.2f).apply { rightMargin = 5 })

        bottomBar.addView(Button(this).apply {
            text = "•••"
            setTextColor(Color.WHITE)
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            minWidth = 0
            minimumWidth = 0
            setPadding(2, 4, 2, 4)
            background = keyDrawable("#170308", accentHex, 14f, 2)
            setOnClickListener { openStudioActivity() }
        }, LinearLayout.LayoutParams(0, 86, 1.25f).apply { rightMargin = 5 })

        bottomBar.addView(Button(this).apply {
            text = "⌨"
            setTextColor(Color.WHITE)
            textSize = 15f
            minWidth = 0
            minimumWidth = 0
            setPadding(2, 4, 2, 4)
            background = keyDrawable("#170308", accentHex, 14f, 2)
            setOnClickListener { showImePicker() }
        }, LinearLayout.LayoutParams(0, 86, 1.25f))

        mainContainer.addView(
            bottomBar,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = 6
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
                LinearLayout.LayoutParams(0, 92, 1f).apply { rightMargin = 4 }
            )
        }
        r1.addView(Button(this).apply {
            text = "⌫"
            setTextColor(Color.WHITE)
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            minWidth = 0
            minimumWidth = 0
            setPadding(2, 4, 2, 4)
            background = keyDrawable("#C81424", "#FF3B4C", 12f, 2)
            setOnClickListener { currentInputConnection?.deleteSurroundingText(1, 0) }
        }, LinearLayout.LayoutParams(0, 92, 1.25f))
        block.addView(r1)

        val r2 = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        r2.addView(Button(this).apply {
            text = "⬆"
            setTextColor(Color.WHITE)
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            minWidth = 0
            minimumWidth = 0
            setPadding(2, 4, 2, 4)
            background = keyDrawable(if (isUpperCase) "#FF2A3C" else "#B81220", "#FF3B4C", 12f, 2)
            setOnClickListener {
                isUpperCase = !isUpperCase
                rebuildKeyboardView()
            }
        }, LinearLayout.LayoutParams(0, 92, 1.25f).apply { rightMargin = 4 })

        listOf("A", "S", "D", "F", "G", "H", "J", "K", "L").forEach { k ->
            r2.addView(
                makeLetterKey(k, strokeHex),
                LinearLayout.LayoutParams(0, 92, 1f).apply { rightMargin = 4 }
            )
        }

        r2.addView(Button(this).apply {
            text = "↵"
            setTextColor(Color.WHITE)
            textSize = 16f
            typeface = Typeface.DEFAULT_BOLD
            minWidth = 0
            minimumWidth = 0
            setPadding(2, 4, 2, 4)
            background = keyDrawable("#C81424", "#FF3B4C", 12f, 2)
            setOnClickListener { currentInputConnection?.commitText("\n", 1) }
        }, LinearLayout.LayoutParams(0, 92, 1.25f))

        block.addView(
            r2,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = 6
            }
        )

        return block
    }

    private fun makeLetterKey(upperLabel: String, strokeHex: String): Button {
        val lowerCh = upperLabel.lowercase().firstOrNull()
        val sinMapped = if (lowerCh != null) sinhalaKeyMap[lowerCh] else null
        val display = if (isSinhalaMode && sinMapped != null) {
            sinMapped
        } else if (isUpperCase) {
            upperLabel.uppercase()
        } else {
            upperLabel.lowercase()
        }

        return Button(this).apply {
            text = display
            setTextColor(Color.WHITE)
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            minWidth = 0
            minimumWidth = 0
            setPadding(2, 4, 2, 4)
            background = keyDrawable("#190409", strokeHex, 12f, 2)
            setOnClickListener {
                val raw = if (isSinhalaMode && lowerCh != null) {
                    sinhalaKeyMap[lowerCh] ?: lowerCh.toString()
                } else if (isUpperCase) {
                    upperLabel.uppercase()
                } else {
                    upperLabel.lowercase()
                }
                commitStyledText(raw)
            }
        }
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
                    setOnClickListener { currentInputConnection?.commitText(emo, 1) }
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
            val rgbMode = kbPrefs.getString("pref_rgb_mode", "Rainbow Wave") ?: "Rainbow Wave"
            val font = kbPrefs.getString("pref_font_style", "Basic - Sans serif") ?: "Basic - Sans serif"
            val modeLabel = if (isSinhalaMode) "සිං" else "EN"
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

    private fun keyDrawable(fillHex: String, strokeHex: String, radius: Float, strokeWidth: Int): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radius
            setColor(Color.parseColor(fillHex))
            setStroke(strokeWidth, Color.parseColor(strokeHex))
        }
    }
}
