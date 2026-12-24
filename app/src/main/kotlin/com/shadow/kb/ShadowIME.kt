package com.shadow.kb

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class ShadowIME : InputMethodService() {

    private var isSinhalaMode = true
    private var isShiftOn = false
    private var isSymbolsLayer = false
    private var isExtraSymbols = false
    private var isEmojiPickerOpen = false

    private val singlishBuffer = StringBuilder()
    private var lastConvertedLength = 0

    private var isSwiping = false
    private var lastSwipedKey: String? = null
    private val swipeWordBuilder = StringBuilder()
    private val calcInput = StringBuilder()

    private var keyBgHex = "#252529"
    private var hintColorHex = "#00FFFF"
    private var borderColorHex = "#A020F0"
    private var borderWidthPx = 0
    private var cornerRadiusPx = 14f
    private var keyTypeface: Typeface = Typeface.SANS_SERIF
    private var hapticEnabled = true
    private var soundEnabled = false
    private var swipeEnabled = true
    private var singlishPhoneticOn = false

    private val sinhalaMap = mapOf(
        "q" to "ද", "w" to "ව", "e" to "එ", "r" to "ර", "t" to "ට",
        "y" to "ය", "u" to "උ", "i" to "ඉ", "o" to "ඔ", "p" to "ප",
        "a" to "අ", "s" to "ස", "d" to "ඩ", "f" to "ෆ", "g" to "ග",
        "h" to "හ", "j" to "ජ", "k" to "ක", "l" to "ල",
        "z" to "ඦ", "x" to "ං", "c" to "ක", "v" to "ව", "b" to "බ",
        "n" to "න", "m" to "ම"
    )

    private val facesEmojis = listOf(
        "😀", "😃", "😄", "😁", "😆", "😅", "😂", "🤣", "🥲", "🥹", "☺️", "😊",
        "😇", "🙂", "🙃", "😉", "😌", "😍", "🥰", "😘", "😗", "😙", "😚", "😋",
        "😛", "😝", "😜", "🤪", "🤨", "🧐", "🤓", "😎", "🥸", "🤩", "🥳", "😏",
        "😒", "😞", "😔", "😟", "😕", "🙁", "☹️", "😣", "😖", "😫", "😩", "🥺",
        "😢", "😭", "😮‍💨", "😤", "😠", "😡", "🤬", "🤯", "😳", "🥵", "🥶", "😱",
        "😨", "😰", "😥", "😓", "🫣", "🫡", "🤔", "🫢", "🤭", "🤫", "🤥", "😶",
        "😶‍🌫️", "😐", "😑", "😬", "🫨", "🫠", "🙄", "😯", "😦", "😧", "😮", "😲",
        "🥱", "😴", "🤤", "😪", "😵", "😵‍💫", "🫥", "🤐", "🥴", "🤢", "🤮", "🤧",
        "😷", "🤒", "🤕", "🤑", "🤠", "😈", "👿", "👹", "👺", "🤡", "💩", "👻",
        "💀", "☠️", "👽", "👾", "🤖", "🎃", "😺", "😸", "😹", "😻", "😼", "😽"
    )

    private val peopleHandsEmojis = listOf(
        "👋", "🤚", "🖐", "✋", "🖖", "👌", "🤌", "🤏", "✌️", "🤞", "🫰", "🤟",
        "🤘", "🤙", "🫵", "🫱", "🫲", "🫸", "🫷", "🫳", "🫴", "👈", "👉", "👆",
        "🖕", "👇", "☝️", "👍", "👎", "✊", "👊", "🤛", "🤜", "👏", "🫶", "🙌",
        "👐", "🤲", "🤝", "🙏", "✍️", "💅", "🤳", "💪", "🦵", "🦶", "👂", "👃",
        "👄", "🫦", "💋", "👶", "👧", "🧒", "👦", "👩", "🧑", "👨", "👵", "🧓",
        "👴", "👮", "👷", "💂", "🕵️", "👩‍⚕️", "👨‍⚕️", "👩‍🎓", "👨‍🎓", "👩‍🏫", "👨‍🏫", "👩‍💻",
        "👨‍💻", "👰", "🤵", "👸", "🤴", "🦸", "🦹", "🎅", "🧙", "🧝", "🧛", "🧟",
        "🧞", "🧜", "🧚", "👼", "🤰", "💃", "🕺", "👭", "👬", "👫", "🫂", "🧳",
        "👓", "🕶", "👔", "👕", "👖", "👗", "👘", "🥻", "🩴", "🩱", "👙", "👜",
        "🎒", "👟", "👠", "👢", "👑", "👒", "🎩", "🎓", "🧢", "💍", "💼", "👋🏻",
        "👋🏼", "👋🏽", "👋🏾", "👋🏿", "👍🏻", "👍🏼", "👍🏽", "👍🏾", "👍🏿", "🙏🏻", "🙏🏼", "🙏🏽"
    )

    private val natureFoodEmojis = listOf(
        "🐶", "🐱", "🐭", "🐹", "🐰", "🦊", "🐻", "🐼", "🐨", "🐯", "🦁", "🐮",
        "🐷", "🐸", "🐵", "🐔", "🐧", "🐦", "🐤", "🦆", "🦅", "🦉", "🦇", "🐺",
        "🐴", "🦄", "🐝", "🐛", "🦋", "🐌", "🐞", "🐢", "🐍", "🦖", "🐙", "🦑",
        "🦐", "🦞", "🦀", "🐡", "🐠", "🐟", "🐬", "🐳", "🦈", "🐊", "🐅", "🐆",
        "🦓", "🦍", "🐘", "🦛", "🦏", "🐪", "🦒", "🦘", "🐕", "🐈", "🐓", "🦚",
        "🦜", "🦢", "🦩", "🕊", "🐇", "🦝", "🦔", "🐾", "🐉", "🌵", "🎄", "🌲",
        "🌳", "🌴", "🌱", "🌿", "☘️", "🍀", "🍃", "🍂", "🍁", "🍄", "🐚", "🌾",
        "💐", "🌷", "🪷", "🌹", "🌺", "🌸", "🌼", "🌻", "🌞", "🌕", "🌙", "🌎",
        "🌟", "✨", "⚡️", "💥", "🔥", "🌈", "☀️", "⛅️", "☁️", "🌧", "❄️", "🌊",
        "🍏", "🍎", "🍐", "🍊", "🍋", "🍌", "🍉", "🍇", "🍓", "🫐", "🍒", "🍑",
        "🥭", "🍍", "🥥", "🥝", "🍅", "🍆", "🥑", "🥦", "🌽", "🥕", "🧄", "🧅",
        "🥔", "🥐", "🍞", "🧀", "🥚", "🍳", "🥞", "🥓", "🥩", "🍗", "🍔", "🍟",
        "🍕", "🥪", "🌮", "🌯", "🥗", "🍝", "🍜", "🍲", "🍛", "🍣", "🍱", "🥟",
        "🍙", "🍚", "🍨", "🍦", "🥧", "🧁", "🍰", "🎂", "🍭", "🍬", "🍫", "🍿",
        "🍩", "🍪", "🍯", "🥛", "☕️", "🍵", "🧃", "🥤", "🧋", "🍺", "🍻", "🥂"
    )

    private val sportsObjectsSymbolsEmojis = listOf(
        "⚽️", "🏀", "🏈", "⚾️", "🥎", "🎾", "🏐", "🏉", "🎱", "🏓", "🏸", "🏏",
        "⛳️", "🪁", "🏹", "🎣", "🥊", "🛹", "🏆", "🥇", "🥈", "🥉", "🏅", "🎫",
        "🎪", "🎭", "🎨", "🎬", "🎤", "🎧", "🎼", "🎹", "🥁", "🎷", "🎺", "🎸",
        "🎻", "🎲", "🎯", "🎳", "🎮", "🎰", "🧩", "🚗", "🚕", "🚌", "🚎", "🏎",
        "🚓", "🚑", "🚒", "🚚", "🚲", "🛵", "🏍", "🚨", "✈️", "🚀", "🛸", "🚁",
        "⛵️", "🚤", "🛳", "🚢", "⚓️", "🎡", "🎢", "🏰", "🏔", "🏝", "🌋", "⛺️",
        "🏠", "🏥", "🏦", "🏨", "🏫", "⛪️", "🕌", "🕍", "🛕", "🌇", "🌃", "🌉",
        "⌚️", "📱", "💻", "⌨️", "🖥", "📷", "📸", "📺", "📻", "🎙", "⏰", "🔋",
        "🔌", "💡", "🔦", "🕯", "💸", "💵", "💰", "💳", "💎", "⚖️", "🔧", "🔨",
        "⚙️", "🧲", "💣", "🔪", "🗡", "⚔️", "🛡", "🔮", "📿", "💊", "💉", "🩺",
        "🧹", "🔑", "🗝", "🚪", "🛋", "🛏", "🧸", "🎁", "🎈", "🎀", "🎊", "🎉",
        "✉️", "📧", "📦", "📜", "📄", "📊", "📅", "🗑", "📋", "📁", "📰", "📓",
        "📚", "📖", "🔖", "📎", "📐", "📏", "🧮", "📌", "📍", "✂️", "🖊", "✏️",
        "🔍", "🔒", "🔓", "❤️", "🩷", "🧡", "💛", "💚", "💙", "🩵", "💜", "🖤",
        "🩶", "🤍", "🤎", "❤️‍🔥", "💔", "❣️", "💕", "💞", "💓", "💗", "💖", "💘",
        "💝", "💟", "☮️", "✝️", "☪️", "🕉", "☸️", "✡️", "☯️", "♈️", "♉️", "♊️",
        "♋️", "♌️", "♍️", "♎️", "♏️", "♐️", "♑️", "♒️", "♓️", "❌", "⭕️", "🛑",
        "🚫", "💯", "💢", "♨️", "❗️", "❓", "‼️", "⁉️", "⚠️", "♻️", "✅", "❇️",
        "🌐", "💤", "📶", "ℹ️", "🆗", "🆙", "🆒", "🆕", "🆓", "1️⃣", "2️⃣", "3️⃣",
        "#️⃣", "*️⃣", "▶️", "⏸", "⏹", "⏭", "⏮", "⏩", "⏪", "◀️", "➡️", "⬅️",
        "⬆️", "⬇️", "🔀", "🔁", "🔄", "🎵", "🎶", "➕", "➖", "➗", "✖️", "♾",
        "™️", "©️", "®️", "✔️", "☑️", "🔴", "🟠", "🟡", "🟢", "🔵", "🟣", "⚫️",
        "⚪️", "🟤", "🔺", "🔻", "🔶", "🔷", "🔳", "🔲", "▪️", "▫️", "🟥", "🟦",
        "🔔", "📣", "💬", "💭", "♠️", "♣️", "♥️", "♦️", "🃏", "🎴", "🀄️", "🕐"
    )

    private val flagEmojis = listOf(
        "🇱🇰", "🇮🇳", "🇺🇸", "🇬🇧", "🇨🇦", "🇦🇺", "🇯🇵", "🇰🇷", "🇩🇪", "🇫🇷", "🇮🇹", "🇪🇸",
        "🇧🇷", "🇦🇪", "🇸🇦", "🇶🇦", "🇸🇬", "🇲🇾", "🇹🇭", "🇳🇿", "🇨🇭", "🇸🇪", "🇳🇴", "🇳🇱",
        "🇧🇪", "🇵🇹", "🇬🇷", "🇹🇷", "🇪🇬", "🇿🇦", "🇳🇬", "🇰🇪", "🇲🇽", "🇦🇷", "🇨🇱", "🇨🇴",
        "🇵🇪", "🇮🇩", "🇵🇭", "🇻🇳", "🇵🇰", "🇧🇩", "🇳🇵", "🇲🇻", "🇷🇺", "🇺🇦", "🇵🇱", "🇦🇹",
        "🇩🇰", "🇫🇮", "🇮🇪", "🇮🇱", "🇯🇴", "🇰🇼", "🇴🇲", "🇧🇭", "🇱🇧", "🇲🇦", "🇹🇳", "🇩🇿",
        "🏳️", "🏴", "🏁", "🚩", "🏳️‍🌈", "🏳️‍⚧️", "🏴‍☠️", "🇺🇳", "🇪🇺"
    )

    private val numSymbolRow1 = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
    private val numSymbolRow2 = listOf("@", "#", "$", "%", "&", "*", "-", "+", "(", ")")
    private val numSymbolRow3 = listOf("!", "?", ":", ";", "'", "\"", "/", "=", "_", "~")

    private val extraSymbolRow1 = listOf("[", "]", "{", "}", "<", ">", "^", "|", "\\", "`")
    private val extraSymbolRow2 = listOf("€", "£", "¥", "₹", "§", "•", "©", "®", "™", "±")
    private val extraSymbolRow3 = listOf("«", "»", "¿", "¡", "÷", "×", "≠", "≈", "∞", "√")

    private val keyFrames = mutableListOf<Pair<String, FrameLayout>>()
    private lateinit var btnEnMode: Button
    private lateinit var btnSiToggle: Button
    private lateinit var btn123: Button
    private lateinit var tvStatus: TextView

    private fun loadFlaticonDrawables(): List<Pair<Int, String>> {
        val allPool = facesEmojis + peopleHandsEmojis + natureFoodEmojis + sportsObjectsSymbolsEmojis
        val items = mutableListOf<Pair<Int, String>>()
        for (idx in 1..80) {
            val id = resources.getIdentifier("ic_emoji_$idx", "drawable", packageName)
            if (id != 0) {
                items.add(id to allPool[(idx - 1) % allPool.size])
            }
        }
        return items
    }

    override fun onCreateInputView(): View {
        val view = layoutInflater.inflate(R.layout.keyboard_view, null)
        val prefs = getSharedPreferences("shadow_kb_prefs", Context.MODE_PRIVATE)

        val themeName = prefs.getString("pref_kb_theme", "Shadow Dark") ?: "Shadow Dark"
        val customPhotoUri = prefs.getString("custom_photo_uri", null)
        val fontStyle = prefs.getString("pref_font_style", "Sinhala Unicode") ?: "Sinhala Unicode"
        val cornerStyle = prefs.getString("pref_corner_style", "Cyber") ?: "Cyber"
        val langPref = prefs.getString("pref_kb_lang", "සිංහල + English") ?: "සිංහල + English"

        borderWidthPx = (prefs.getInt("pref_border_thickness", 0).coerceIn(0, 6)) * 2
        borderColorHex = prefs.getString("pref_glow_color", "#A020F0") ?: "#A020F0"
        hapticEnabled = prefs.getBoolean("pref_haptic", true)
        soundEnabled = prefs.getBoolean("pref_key_sound", false)
        swipeEnabled = prefs.getBoolean("pref_swipe", true)
        singlishPhoneticOn = langPref.contains("Singlish")

        cornerRadiusPx = when (cornerStyle) {
            "Sharp" -> 2f
            "Round" -> 24f
            else -> 14f
        }

        keyTypeface = when (fontStyle) {
            "Retro Cyber" -> Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            "Roboto Mono" -> Typeface.MONOSPACE
            "Futuristic Neon" -> Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            else -> Typeface.SANS_SERIF
        }

        applyThemeToRoot(view, themeName, customPhotoUri)

        isSinhalaMode = !langPref.startsWith("English")
        val showNumberRow = prefs.getBoolean("pref_number_row", false)
        val heightPct = prefs.getInt("pref_kb_height_pct", 100).coerceIn(75, 140)
        val rowHeightPx = ((48 * heightPct) / 100f).toInt()

        btnEnMode = view.findViewById(R.id.btn_en_mode)
        btnSiToggle = view.findViewById(R.id.btn_si_toggle)
        btn123 = view.findViewById(R.id.btn_123)
        tvStatus = view.findViewById(R.id.tv_kb_status)
        tvStatus.setTextColor(Color.parseColor(hintColorHex))

        val calcPanel = view.findViewById<LinearLayout>(R.id.panel_calculator)
        val notePanel = view.findViewById<LinearLayout>(R.id.panel_notepad)
        val tvCalcExpr = view.findViewById<TextView>(R.id.tv_calc_expr)
        val etNote = view.findViewById<EditText>(R.id.et_quick_note)
        etNote.setText(prefs.getString("saved_quick_note", ""))

        val rowNumbers = view.findViewById<LinearLayout>(R.id.row_numbers)
        val row1 = view.findViewById<LinearLayout>(R.id.row_1)
        val row2 = view.findViewById<LinearLayout>(R.id.row_2)
        val row3 = view.findViewById<LinearLayout>(R.id.row_3)

        listOf(row1, row2, row3).forEach { r ->
            r.layoutParams = r.layoutParams.apply { height = rowHeightPx }
        }

        val rootLinear = view as LinearLayout
        val emojiContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                (156 * heightPct / 100f).toInt()
            )
        }

        val categoryTabScroll = HorizontalScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                32
            )
        }
        val categoryTabBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }
        categoryTabScroll.addView(categoryTabBar)

        val emojiScroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }
        val emojiGrid = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }
        emojiScroll.addView(emojiGrid)

        emojiContainer.addView(categoryTabScroll)
        emojiContainer.addView(emojiScroll)

        val flaticonItems = loadFlaticonDrawables()

        fun populateEmojiGrid(categoryKey: String) {
            emojiGrid.removeAllViews()
            if (categoryKey == "ICONS" && flaticonItems.isNotEmpty()) {
                flaticonItems.chunked(8).forEach { chunk ->
                    val rView = LinearLayout(this).apply {
                        orientation = LinearLayout.HORIZONTAL
                        layoutParams = LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            40
                        )
                    }
                    chunk.forEach { (resId, fallbackChar) ->
                        val iv = ImageView(this).apply {
                            setImageResource(resId)
                            scaleType = ImageView.ScaleType.FIT_CENTER
                            setPadding(6, 4, 6, 4)
                            layoutParams = LinearLayout.LayoutParams(
                                0,
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                1f
                            )
                            setOnClickListener {
                                feedbackTap()
                                currentInputConnection?.commitText(fallbackChar, 1)
                            }
                        }
                        rView.addView(iv)
                    }
                    emojiGrid.addView(rView)
                }
                return
            }

            val listToShow = when (categoryKey) {
                "FACES" -> facesEmojis
                "PEOPLE" -> peopleHandsEmojis
                "NATURE_FOOD" -> natureFoodEmojis
                "OBJECTS_SYM" -> sportsObjectsSymbolsEmojis
                "FLAGS" -> flagEmojis
                else -> facesEmojis + peopleHandsEmojis + natureFoodEmojis + sportsObjectsSymbolsEmojis + flagEmojis
            }

            listToShow.chunked(10).forEach { chunk ->
                val rView = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        36
                    )
                }
                chunk.forEach { em ->
                    val tvE = TextView(this).apply {
                        text = em
                        textSize = 17f
                        gravity = Gravity.CENTER
                        layoutParams = LinearLayout.LayoutParams(
                            0,
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            1f
                        )
                        setOnClickListener {
                            feedbackTap()
                            currentInputConnection?.commitText(em, 1)
                        }
                    }
                    rView.addView(tvE)
                }
                emojiGrid.addView(rView)
            }
        }

        val categories = mutableListOf(
            "ALL" to "All",
            "FACES" to "😀 Faces",
            "PEOPLE" to "👋 People",
            "NATURE_FOOD" to "🐶🍔 Nature/Food",
            "OBJECTS_SYM" to "⚽️💖 Symbols",
            "FLAGS" to "🏳️ Flags"
        )
        if (flaticonItems.isNotEmpty()) {
            categories.add(1, "ICONS" to "🎨 Icons")
        }

        categories.forEach { (key, label) ->
            val tabBtn = Button(this).apply {
                text = label
                textSize = 10f
                setTextColor(Color.parseColor("#FFFFFF"))
                setBackgroundColor(0xFF25252A.toInt())
                setPadding(12, 0, 12, 0)
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                ).apply { setMargins(2, 1, 2, 1) }
                setOnClickListener {
                    feedbackTap()
                    populateEmojiGrid(key)
                }
            }
            categoryTabBar.addView(tabBtn)
        }

        populateEmojiGrid(if (flaticonItems.isNotEmpty()) "ICONS" else "ALL")

        val idxRow1 = rootLinear.indexOfChild(row1)
        if (idxRow1 >= 0) {
            rootLinear.addView(emojiContainer, idxRow1)
        }

        fun updateModeButtonsVisual() {
            val quickSi = rootLinear.findViewWithTag<android.widget.Button>("quick_si_btn")
            val quickEn = rootLinear.findViewWithTag<android.widget.Button>("quick_en_btn")
            val activeBg = 0xFF7A1218.toInt()
            val inactiveBg = 0xFF1A0A0D.toInt()
            val activeFg = 0xFFFFFFFF.toInt()
            val inactiveFg = 0xFFFF6B6B.toInt()

            if (isSinhalaMode) {
                btnSiToggle.setBackgroundColor(activeBg)
                btnSiToggle.setTextColor(activeFg)
                btnEnMode.setBackgroundColor(inactiveBg)
                btnEnMode.setTextColor(inactiveFg)
                quickSi?.setBackgroundColor(activeBg)
                quickSi?.setTextColor(activeFg)
                quickEn?.setBackgroundColor(inactiveBg)
                quickEn?.setTextColor(inactiveFg)
                tvStatus.text = if (activeBatterySaver) "සිංහල • ECO" else "සිංහල"
                rootLinear.findViewById<android.widget.Button>(R.id.btn_top_select_si)?.setBackgroundColor(0xFF8B151B.toInt())
                rootLinear.findViewById<android.widget.Button>(R.id.btn_top_select_si)?.setTextColor(0xFFFFFFFF.toInt())
                rootLinear.findViewById<android.widget.Button>(R.id.btn_top_select_en)?.setBackgroundColor(0xFF1A0A0D.toInt())
                rootLinear.findViewById<android.widget.Button>(R.id.btn_top_select_en)?.setTextColor(0xFFFF7A7A.toInt())
            } else {
                btnEnMode.setBackgroundColor(activeBg)
                btnEnMode.setTextColor(activeFg)
                btnSiToggle.setBackgroundColor(inactiveBg)
                btnSiToggle.setTextColor(inactiveFg)
                quickEn?.setBackgroundColor(activeBg)
                quickEn?.setTextColor(activeFg)
                quickSi?.setBackgroundColor(inactiveBg)
                quickSi?.setTextColor(inactiveFg)
                tvStatus.text = if (activeBatterySaver) "ENGLISH • ECO" else "ENGLISH"
                rootLinear.findViewById<android.widget.Button>(R.id.btn_top_select_en)?.setBackgroundColor(0xFF8B151B.toInt())
                rootLinear.findViewById<android.widget.Button>(R.id.btn_top_select_en)?.setTextColor(0xFFFFFFFF.toInt())
                rootLinear.findViewById<android.widget.Button>(R.id.btn_top_select_si)?.setBackgroundColor(0xFF1A0A0D.toInt())
                rootLinear.findViewById<android.widget.Button>(R.id.btn_top_select_si)?.setTextColor(0xFFFF7A7A.toInt())
            }
        }

        fun rebuildKeys() {
            keyFrames.clear()
            row1.removeAllViews()
            row2.removeAllViews()
            row3.removeAllViews()

            if (isSymbolsLayer) {
                val r1 = if (isExtraSymbols) extraSymbolRow1 else numSymbolRow1
                val r2 = if (isExtraSymbols) extraSymbolRow2 else numSymbolRow2
                val r3 = if (isExtraSymbols) extraSymbolRow3 else numSymbolRow3

                r1.forEach { sym -> row1.addView(createSimpleSymbolKey(sym, 1f)) }
                r2.forEach { sym -> row2.addView(createSimpleSymbolKey(sym, 1f)) }

                val toggleSymBtn = createBottomActionButton(
                    if (isExtraSymbols) "123" else "#+=",
                    1.35f
                ) {
                    feedbackTap()
                    isExtraSymbols = !isExtraSymbols
                    rebuildKeys()
                }
                row3.addView(toggleSymBtn)

                r3.forEach { sym -> row3.addView(createSimpleSymbolKey(sym, 1f)) }

                val delBtn = createBottomActionButton("⌫", 1.35f) {
                    feedbackTap()
                    currentInputConnection?.deleteSurroundingText(1, 0)
                }
                row3.addView(delBtn)
            } else {
                listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p").forEach {
                    row1.addView(createPhotoStyleKey(it))
                }
                listOf("a", "s", "d", "f", "g", "h", "j", "k", "l").forEach {
                    row2.addView(createPhotoStyleKey(it))
                }

                val shiftBtn = createBottomActionButton("⇧", 1.25f) {
                    feedbackTap()
                    isShiftOn = !isShiftOn
                    refreshKeyLabels()
                }
                row3.addView(shiftBtn)

                listOf("z", "x", "c", "v", "b", "n", "m").forEach {
                    row3.addView(createPhotoStyleKey(it))
                }

                val delBtn = createBottomActionButton("⌫", 1.25f) {
                    feedbackTap()
                    if (singlishBuffer.isNotEmpty()) {
                        singlishBuffer.deleteCharAt(singlishBuffer.length - 1)
                        updateSinglishText()
                    } else {
                        currentInputConnection?.deleteSurroundingText(1, 0)
                    }
                }
                row3.addView(delBtn)
                refreshKeyLabels()
            }
        }

        fun closeEmojiIfOpen() {
            if (isEmojiPickerOpen) {
                isEmojiPickerOpen = false
                emojiContainer.visibility = View.GONE
                row1.visibility = View.VISIBLE
                row2.visibility = View.VISIBLE
                row3.visibility = View.VISIBLE
                if (showNumberRow) rowNumbers.visibility = View.VISIBLE
            }
        }

        btnEnMode.setOnClickListener {
            feedbackTap()
            isSymbolsLayer = false
            isExtraSymbols = false
            btn123.text = "123"
            closeEmojiIfOpen()
            resetSinglishBuffer()
            isSinhalaMode = false
            updateModeButtonsVisual()
            rebuildKeys()
        }

        btnSiToggle.setOnClickListener {
            feedbackTap()
            isSymbolsLayer = false
            isExtraSymbols = false
            btn123.text = "123"
            closeEmojiIfOpen()
            resetSinglishBuffer()
            isSinhalaMode = true
            updateModeButtonsVisual()
            rebuildKeys()
        }

        view.findViewById<Button>(R.id.btn_globe).setOnClickListener {
            feedbackTap()
            isSymbolsLayer = false
            isExtraSymbols = false
            btn123.text = "123"
            closeEmojiIfOpen()
            resetSinglishBuffer()
            isSinhalaMode = !isSinhalaMode
            updateModeButtonsVisual()
            rebuildKeys()
        }

        view.findViewById<Button>(R.id.btn_voice).setOnClickListener {
            feedbackTap()
            val intent = Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                putExtra("start_voice_typing", true)
            }
            startActivity(intent)
        }

        view.findViewById<Button>(R.id.btn_calc_toggle).setOnClickListener {
            feedbackTap()
            notePanel.visibility = View.GONE
            calcPanel.visibility = if (calcPanel.visibility == View.VISIBLE) View.GONE else View.VISIBLE
        }

        view.findViewById<Button>(R.id.btn_note_toggle).setOnClickListener {
            feedbackTap()
            calcPanel.visibility = View.GONE
            notePanel.visibility = if (notePanel.visibility == View.VISIBLE) View.GONE else View.VISIBLE
        }

        tvStatus.setOnClickListener {
            feedbackTap()
            isEmojiPickerOpen = !isEmojiPickerOpen
            emojiContainer.visibility = if (isEmojiPickerOpen) View.VISIBLE else View.GONE
            listOf(rowNumbers, row1, row2, row3).forEach { r ->
                if (r != rowNumbers || showNumberRow) {
                    r.visibility = if (isEmojiPickerOpen) View.GONE else View.VISIBLE
                }
            }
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
            val out = if (tvCalcExpr.text.isNullOrBlank()) "0" else tvCalcExpr.text.toString()
            currentInputConnection?.commitText(out, 1)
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

        rowNumbers.removeAllViews()
        if (showNumberRow) {
            rowNumbers.visibility = View.VISIBLE
            numSymbolRow1.forEach { num ->
                val b = Button(this).apply {
                    text = num
                    textSize = 13f
                    typeface = keyTypeface
                    setTextColor(Color.parseColor("#E6E6EC"))
                    background = keyBgDrawable()
                    setPadding(0, 0, 0, 0)
                    layoutParams = LinearLayout.LayoutParams(
                        0,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        1f
                    ).apply { setMargins(2, 1, 2, 1) }
                    setOnClickListener {
                        feedbackTap()
                        resetSinglishBuffer()
                        currentInputConnection?.commitText(num, 1)
                    }
                }
                rowNumbers.addView(b)
            }
        } else {
            rowNumbers.visibility = View.GONE
        }

        btn123.setOnClickListener {
            feedbackTap()
            isSymbolsLayer = !isSymbolsLayer
            isExtraSymbols = false
            btn123.text = if (isSymbolsLayer) "ABC" else "123"
            rebuildKeys()
        }

        view.findViewById<Button>(R.id.btn_hide_kb).setOnClickListener {
            resetSinglishBuffer()
            requestHideSelf(0)
        }

        view.findViewById<Button>(R.id.btn_comma).setOnClickListener {
            feedbackTap()
            resetSinglishBuffer()
            currentInputConnection?.commitText(",", 1)
        }

        view.findViewById<Button>(R.id.btn_space).setOnClickListener {
            feedbackTap()
            resetSinglishBuffer()
            currentInputConnection?.commitText(" ", 1)
        }

        view.findViewById<Button>(R.id.btn_dot).setOnClickListener {
            feedbackTap()
            resetSinglishBuffer()
            currentInputConnection?.commitText(".", 1)
        }

        view.findViewById<Button>(R.id.btn_enter).setOnClickListener {
            feedbackTap()
            resetSinglishBuffer()
            currentInputConnection?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
            currentInputConnection?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
        }

        updateModeButtonsVisual()
        rebuildKeys()
        }

            prefs.edit().putString("pref_language_selection", "English").putString("pref_kb_lang", "English").apply()
            syncTopLanguageButtons()
        }

        syncTopLanguageButtons()
        }

            prefs.edit().putString("pref_language_selection", "English").putString("pref_kb_lang", "English").apply()
            syncTopLanguageButtons()
        }


        }


        view.findViewById<Button>(R.id.btn_emoji_heart)?.setOnClickListener { insertTextNow("❤️") }
        view.findViewById<Button>(R.id.btn_emoji_haha)?.setOnClickListener { insertTextNow("😂") }
        view.findViewById<Button>(R.id.btn_emoji_love)?.setOnClickListener { insertTextNow("😍") }
        view.findViewById<Button>(R.id.btn_emoji_fire)?.setOnClickListener { insertTextNow("🔥") }


        }

            prefs.edit().putString("pref_language_selection", next).putString("pref_kb_lang", next).apply()
            when (next) {
                "සිංහල" -> if (!isSinhalaMode) btnSiToggle.performClick()
                "English" -> if (isSinhalaMode) btnEnMode.performClick()
                else -> btnSiToggle.performClick()
            }
            btnTbLang.text = "🌐 $next ▾"
            syncTopLanguageButtons()
        }

        }

            startActivity(intent)
        }

        syncTopLanguageButtons()

        
        val kbPrefs = getSharedPreferences("shadow_kb_prefs", android.content.Context.MODE_PRIVATE)
        applyDynamicKeyboardHeight(view)
        val btnTopSi = view.findViewById<Button>(R.id.btn_top_select_si)
        val btnTopEn = view.findViewById<Button>(R.id.btn_top_select_en)
        val btnTbMenu = view.findViewById<Button>(R.id.btn_tb_menu)
        val btnTbEmoji = view.findViewById<Button>(R.id.btn_tb_emoji)
        val btnTbGif = view.findViewById<Button>(R.id.btn_tb_gif)
        val btnTbCopy = view.findViewById<Button>(R.id.btn_tb_copy)
        val btnTbLang = view.findViewById<Button>(R.id.btn_tb_lang)
        val btnTbAi = view.findViewById<Button>(R.id.btn_tb_ai)
        val btnTbSettings = view.findViewById<Button>(R.id.btn_tb_settings)
        val emojiStrip = view.findViewById<android.view.View>(R.id.quick_emoji_strip)
        val calcPanel = view.findViewById<android.view.View>(R.id.panel_calculator)
        val notePanel = view.findViewById<android.view.View>(R.id.panel_notepad)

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
            if (!isSinhalaMode) {
                btnSiToggle.performClick()
            }
            kbPrefs.edit().putString("pref_language_selection", "Sinhala").putString("pref_kb_lang", "Sinhala").apply()
            syncTopLanguageButtons()
        }

        btnTopEn?.setOnClickListener {
            if (isSinhalaMode) {
                btnEnMode.performClick()
            }
            kbPrefs.edit().putString("pref_language_selection", "English").putString("pref_kb_lang", "English").apply()
            syncTopLanguageButtons()
        }

        btnTbMenu?.setOnClickListener {
            val showCalc = calcPanel?.visibility != android.view.View.VISIBLE
            calcPanel?.visibility = if (showCalc) android.view.View.VISIBLE else android.view.View.GONE
            notePanel?.visibility = android.view.View.GONE
        }

        btnTbEmoji?.setOnClickListener {
            val strip = emojiStrip ?: return@setOnClickListener
            strip.visibility = if (strip.visibility == android.view.View.VISIBLE) {
                android.view.View.GONE
            } else {
                android.view.View.VISIBLE
            }
        }

        fun insertTextNow(txtVal: String) {
            currentInputConnection?.commitText(txtVal, 1)
        }

        view.findViewById<Button>(R.id.btn_emoji_heart)?.setOnClickListener { insertTextNow("❤️") }
        view.findViewById<Button>(R.id.btn_emoji_haha)?.setOnClickListener { insertTextNow("😂") }
        view.findViewById<Button>(R.id.btn_emoji_love)?.setOnClickListener { insertTextNow("😍") }
        view.findViewById<Button>(R.id.btn_emoji_fire)?.setOnClickListener { insertTextNow("🔥") }

        btnTbGif?.setOnClickListener { insertTextNow("✨🔥") }

        btnTbCopy?.setOnClickListener {
            val cm = getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
            val clipTxt = cm?.primaryClip?.getItemAt(0)?.coerceToText(this)?.toString()
            if (!clipTxt.isNullOrEmpty()) {
                insertTextNow(clipTxt)
            } else {
                val savedNote = kbPrefs.getString("saved_quick_note", "") ?: ""
                if (savedNote.isNotEmpty()) insertTextNow(savedNote)
            }
        }

        btnTbLang?.setOnClickListener {
            val current = kbPrefs.getString("pref_language_selection", "English + සිංහල (Both)") ?: "English + සිංහල (Both)"
            val next = when (current) {
                "English" -> "සිංහල"
                "සිංහල" -> "English + සිංහල (Both)"
                else -> "English"
            }
            kbPrefs.edit().putString("pref_language_selection", next).putString("pref_kb_lang", next).apply()
            when (next) {
                "සිංහල" -> if (!isSinhalaMode) btnSiToggle.performClick()
                "English" -> if (isSinhalaMode) btnEnMode.performClick()
                else -> btnSiToggle.performClick()
            }
            btnTbLang.text = "🌐 $next ▾"
            syncTopLanguageButtons()
        }

        btnTbAi?.setOnClickListener {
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
            val intent = android.content.Intent(this, MainActivity::class.java).apply {
                addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(intent)
        }

        syncTopLanguageButtons()

        return view
    }

    private fun createSimpleSymbolKey(sym: String, weight: Float): Button {
        return Button(this).apply {
            text = sym
            textSize = 15f
            typeface = keyTypeface
            setTextColor(Color.parseColor("#FFFFFF"))
            background = keyBgDrawable()
            setPadding(0, 0, 0, 0)
            layoutParams = LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.MATCH_PARENT,
                weight
            ).apply { setMargins(2, 1, 2, 1) }
            setOnClickListener {
                feedbackTap()
                currentInputConnection?.commitText(sym, 1)
            }
        }
    }

    private fun applyThemeToRoot(root: View, themeName: String, photoUriStr: String?) {
        when (themeName) {
            "Neon Cyberpunk" -> {
                root.setBackgroundColor(Color.parseColor("#140724"))
                keyBgHex = "#2A0E44"
                hintColorHex = "#FF79C6"
            }
            "Midnight Purple" -> {
                root.setBackgroundColor(Color.parseColor("#110726"))
                keyBgHex = "#231047"
                hintColorHex = "#C4B5FD"
            }
            "Matrix Green" -> {
                root.setBackgroundColor(Color.parseColor("#06170C"))
                keyBgHex = "#0D2B18"
                hintColorHex = "#50FA7B"
            }
            "Custom Photo Background" -> {
                root.setBackgroundColor(Color.parseColor("#120B24"))
                keyBgHex = "#C81E1338"
                hintColorHex = "#00FFFF"
                if (!photoUriStr.isNullOrBlank()) {
                    try {
                        val stream = contentResolver.openInputStream(Uri.parse(photoUriStr))
                        root.background = BitmapDrawable(resources, stream)
                    } catch (_: Exception) {
                        root.setBackgroundColor(Color.parseColor("#120B24"))
                    }
                }
            }
            else -> {
                root.setBackgroundColor(Color.parseColor("#0D0D0F"))
                keyBgHex = "#252529"
                hintColorHex = "#C8C8D2"
            }
        }
    }

    private fun feedbackTap() {
        if (soundEnabled) {
            try {
                val am = getSystemService(Context.AUDIO_SERVICE) as AudioManager
                am.playSoundEffect(AudioManager.FX_KEYPRESS_STANDARD)
            } catch (_: Exception) {
            }
        }
        if (hapticEnabled) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                    vm.defaultVibrator.vibrate(VibrationEffect.createOneShot(14, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    val v = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                    @Suppress("DEPRECATION")
                    v.vibrate(14)
                }
            } catch (_: Exception) {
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
            cornerRadius = cornerRadiusPx
            if (borderWidthPx > 0) {
                setStroke(borderWidthPx, Color.parseColor(borderColorHex))
            }
        }
    }

    private fun createPhotoStyleKey(enKey: String): FrameLayout {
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
            typeface = keyTypeface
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
            typeface = keyTypeface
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
            if (!swipeEnabled) return@setOnTouchListener false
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
                        val outWord = if (isSinhalaMode) {
                            SinglishConverter.convertWord(swipedRaw)
                        } else {
                            if (isShiftOn) swipedRaw.uppercase() else swipedRaw
                        }
                        resetSinglishBuffer()
                        currentInputConnection?.commitText("$outWord ", 1)
                        tvStatus.text = if (isSinhalaMode) "සිංහල" else "ENGLISH"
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
            feedbackTap()
            if (isSinhalaMode) {
                resetSinglishBuffer()
                currentInputConnection?.commitText(siChar, 1)
            } else if (singlishPhoneticOn) {
                singlishBuffer.append(enKey)
                updateSinglishText()
            } else {
                val out = if (isShiftOn) enKey.uppercase() else enKey
                currentInputConnection?.commitText(out, 1)
            }
        }

        frame.setOnLongClickListener {
            feedbackTap()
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
            typeface = keyTypeface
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
            tvMain.text = enLabel
            tvHint.text = siChar
        }
    }

    // --- Added from Shadow Keyboard UI Settings ---
    private fun readKeyboardUiSettings(): Map<String, Any> {
        val prefs = getSharedPreferences("shadow_kb_prefs", android.content.Context.MODE_PRIVATE)
        return mapOf(
            "size_preset" to (prefs.getString("pref_size_preset", "Medium") ?: "Medium"),
            "key_height_factor" to (prefs.getFloat("pref_key_height_factor", 1.0f).coerceIn(0.75f, 1.45f)),
            "font_size_factor" to (prefs.getFloat("pref_font_size_factor", 1.0f).coerceIn(0.75f, 1.35f)),
            "key_spacing_dp" to (prefs.getInt("pref_key_spacing_dp", 2).coerceIn(0, 10)),
            "nav_bar_distance_dp" to (prefs.getInt("pref_nav_bar_distance_dp", 48).coerceIn(0, 80)),
            "letter_symbol_color" to (prefs.getString("pref_letter_symbol_color", "#FFFFFF") ?: "#FFFFFF"),
            "font_style_family" to (prefs.getString("pref_font_style_family", "Default") ?: "Default"),
            "sinhala_layout_engine" to (prefs.getString("pref_sinhala_layout_engine", "Smart Phonetic") ?: "Smart Phonetic"),
            "emoji_bar_suggestions" to prefs.getBoolean("pref_emoji_bar_suggestions", true),
            "action_keys_box" to prefs.getBoolean("pref_action_keys_box", false),
            "wallpaper_sync" to prefs.getBoolean("pref_wallpaper_sync", false),
            "sound_pack" to (prefs.getString("pref_sound_pack", "Mechanical") ?: "Mechanical")
        )
    }

    private fun resetAllKeyboardUiSettings() {
        val prefs = getSharedPreferences("shadow_kb_prefs", android.content.Context.MODE_PRIVATE)
        prefs.edit()
            .putString("pref_size_preset", "Medium")
            .putFloat("pref_key_height_factor", 1.0f)
            .putFloat("pref_font_size_factor", 1.0f)
            .putInt("pref_key_spacing_dp", 2)
            .putInt("pref_nav_bar_distance_dp", 48)
            .putString("pref_letter_symbol_color", "#FFFFFF")
            .putString("pref_font_style_family", "Default")
            .putString("pref_sinhala_layout_engine", "Smart Phonetic")
            .putBoolean("pref_emoji_bar_suggestions", true)
            .putBoolean("pref_action_keys_box", false)
            .putBoolean("pref_wallpaper_sync", false)
            .putString("pref_sound_pack", "Mechanical")
            .apply()
    }


    // --- Active New Settings Engine for Shadow Keyboard ---
    private var activeKeyHeightFactor = 1.0f
    private var activeFontSizeFactor = 1.0f
    private var activeKeySpacingDp = 2
    private var activeKeyRoundnessDp = 10
    private var activeRgbBrightnessPct = 80
    private var activeAnimationSpeed = "Normal"
    private var activeBatterySaver = false
    private var activeAutoCorrection = true
    private var activeEmojiSuggestions = true

    private fun applyNewKeyboardSettingsFromPrefs() {
        val prefs = getSharedPreferences("shadow_kb_prefs", android.content.Context.MODE_PRIVATE)
        activeBatterySaver = prefs.getBoolean("pref_battery_saver_mode", false)

        val rawSize = prefs.getString("pref_key_size", "Medium") ?: "Medium"
        val presetScale = when (rawSize) {
            "Small" -> 0.88f
            "Large" -> 1.14f
            else -> 1.0f
        }

        val rawHeightPct = prefs.getInt("pref_keyboard_height_pct", 100).coerceIn(75, 140)
        activeKeyHeightFactor = ((rawHeightPct / 100f) * presetScale).coerceIn(0.70f, 1.50f)

        activeFontSizeFactor = prefs.getFloat("pref_font_size_factor", 1.0f).coerceIn(0.75f, 1.35f)
        activeKeySpacingDp = prefs.getInt("pref_key_spacing_dp", 2).coerceIn(0, 8)
        activeKeyRoundnessDp = prefs.getInt("pref_key_roundness_dp", 10).coerceIn(0, 24)

        val rawBright = prefs.getInt("pref_rgb_brightness", 80).coerceIn(0, 100)
        activeRgbBrightnessPct = if (activeBatterySaver) (rawBright * 0.4f).toInt() else rawBright
        activeAnimationSpeed = if (activeBatterySaver) "Slow" else (prefs.getString("pref_animation_speed", "Normal") ?: "Normal")

        activeAutoCorrection = prefs.getBoolean("pref_auto_correction", true)
        activeEmojiSuggestions = prefs.getBoolean("pref_emoji_suggestions", true)
        hapticEnabled = prefs.getBoolean("pref_haptic_feedback", prefs.getBoolean("pref_haptic", true))
        soundEnabled = prefs.getInt("pref_sound_volume_pct", 70) > 0 || prefs.getBoolean("pref_key_sound", false)

        val langSel = prefs.getString("pref_language_selection", prefs.getString("pref_kb_lang", "Sinhala + English") ?: "Sinhala + English") ?: "Sinhala + English"
        if (!langSel.startsWith("English", ignoreCase = true)) {
            isSinhalaMode = true
        }
    }

    private fun computeScaledRowHeight(baseDp: Int = 46): Int {
        val density = resources.displayMetrics.density
        return (baseDp * activeKeyHeightFactor * density).toInt().coerceAtLeast((28 * density).toInt())
    }

    private fun computeScaledKeyMargins(): android.widget.LinearLayout.LayoutParams {
        val density = resources.displayMetrics.density
        val m = (activeKeySpacingDp * density).toInt()
        return android.widget.LinearLayout.LayoutParams(
            0,
            android.view.ViewGroup.LayoutParams.MATCH_PARENT,
            1f
        ).apply { setMargins(m, (1 * density).toInt(), m, (1 * density).toInt()) }
    }

    private fun applyBrightnessToHex(hex: String, brightnessPct: Int): String {
        return try {
            val baseColor = android.graphics.Color.parseColor(hex)
            val factor = (brightnessPct.coerceIn(10, 100) / 100f)
            val r = (android.graphics.Color.red(baseColor) * factor).toInt().coerceIn(0, 255)
            val g = (android.graphics.Color.green(baseColor) * factor).toInt().coerceIn(0, 255)
            val b = (android.graphics.Color.blue(baseColor) * factor).toInt().coerceIn(0, 255)
            String.format("#%02X%02X%02X", r, g, b)
        } catch (_: Exception) {
            hex
        }
    }

    private fun buildConfiguredKeyDrawable(): android.graphics.drawable.GradientDrawable {
        val density = resources.displayMetrics.density
        val radiusPx = activeKeyRoundnessDp * density
        val strokePx = if (borderWidthPx > 0) borderWidthPx.coerceAtMost(8) else (1 * density).toInt()
        val adjustedBg = applyBrightnessToHex(keyBgHex, activeRgbBrightnessPct)
        val adjustedBorder = applyBrightnessToHex(borderColorHex, activeRgbBrightnessPct)

        return android.graphics.drawable.GradientDrawable().apply {
            shape = android.graphics.drawable.GradientDrawable.RECTANGLE
            setColor(android.graphics.Color.parseColor(adjustedBg))
            cornerRadius = radiusPx
            setStroke(strokePx, android.graphics.Color.parseColor(adjustedBorder))
        }
    }


    // --- Shadow Keyboard Super Advanced Features & Helpers ---
    private fun loadAdvancedKeyboardFeatures(): Map<String, Any> {
        val prefs = getSharedPreferences("shadow_kb_prefs", android.content.Context.MODE_PRIVATE)
        val incognito = prefs.getBoolean("pref_incognito_mode", false)
        return mapOf(
            "emoji_prediction" to prefs.getBoolean("pref_emoji_prediction", true),
            "emoji_mix" to prefs.getBoolean("pref_emoji_mix", true),
            "voice_typing" to prefs.getBoolean("pref_voice_typing", true),
            "fancy_fonts_style" to (prefs.getString("pref_fancy_fonts_style", "Normal") ?: "Normal"),
            "text_translator_target" to (prefs.getString("pref_text_translator_target", "si") ?: "si"),
            "funny_kb_theme" to prefs.getBoolean("pref_funny_kb_theme", false),
            "diy_photo_enabled" to prefs.getBoolean("pref_diy_photo_enabled", false),
            "music_kb_enabled" to prefs.getBoolean("pref_music_kb_enabled", false),
            "ai_auto_reply" to (!incognito && prefs.getBoolean("pref_ai_auto_reply", false)),
            "ai_grammar_fix" to (!incognito && prefs.getBoolean("pref_ai_grammar_fix", true)),
            "clipboard_history_enabled" to (!incognito && prefs.getBoolean("pref_clipboard_history", true)),
            "custom_key_layout" to (prefs.getString("pref_custom_key_layout", "Default") ?: "Default"),
            "swipe_typing" to prefs.getBoolean("pref_swipe_typing", true),
            "number_row" to prefs.getBoolean("pref_number_row", false),
            "one_hand_mode" to (prefs.getString("pref_one_hand_mode", "Off") ?: "Off"),
            "floating_keyboard" to prefs.getBoolean("pref_floating_keyboard", false),
            "incognito_mode" to incognito,
            "gif_sticker_panel" to prefs.getBoolean("pref_gif_sticker_panel", true)
        )
    }

    private fun suggestEmojiForWord(word: String): String {
        val w = word.trim().lowercase()
        return when {
            w.contains("happy") || w.contains("smile") || w.contains("haha") || w.contains("lol") -> "😂"
            w.contains("love") || w.contains("heart") || w.contains("adare") -> "❤️"
            w.contains("sad") || w.contains("cry") -> "😢"
            w.contains("fire") || w.contains("lit") || w.contains("supiri") -> "🔥"
            w.contains("ok") || w.contains("good") || w.contains("hari") -> "👍"
            w.contains("thanks") || w.contains("thank") || w.contains("pin") -> "🙏"
            w.contains("cat") || w.contains("pusek") -> "🐱"
            w.contains("music") || w.contains("song") -> "🎵"
            else -> "✨"
        }
    }

    private fun mixTwoEmojis(first: String, second: String): String {
        val a = first.trim()
        val b = second.trim()
        if (a.isEmpty()) return b
        if (b.isEmpty()) return a
        return "$a$b"
    }

    private fun applyFancyFontStyle(text: String, style: String): String {
        return when (style) {
            "Brackets" -> "『$text』"
            "Stars" -> "✦ $text ✦"
            "Sparkles" -> "✨ $text ✨"
            else -> text
        }
    }

    private fun fixBasicGrammar(text: String): String {
        val trimmed = text.trim().replace(Regex("\\s+"), " ")
        if (trimmed.isEmpty()) return ""
        val capitalized = trimmed.replaceFirstChar { it.uppercase() }
        return if (capitalized.last() in listOf('.', '!', '?')) capitalized else "$capitalized."
    

    private fun buildQuickAutoReply(incoming: String): String {
        val lower = incoming.lowercase()
        return when {
            lower.contains("?") || lower.contains("koheda") || lower.contains("mokada") ->
                "මම දැන් බලන්නම්, විස්තර එවන්නම්."
            lower.contains("hi") || lower.contains("hello") || lower.contains("ayubowan") ->
                "ආයුබෝවන්! කොහොමද?"
            else -> "හරි, තේරුණා 👍"
        
    

    private fun triggerQuickFeatureAction(actionName: String) {
        val ic = currentInputConnection ?: return
        when (actionName) {
            "EMOJI_MIX" -> ic.commitText(mixTwoEmojis("😂", "🔥"), 1)
            "AI_REPLY" -> ic.commitText(buildQuickAutoReply("hi"), 1)
            "FANCY_TAG" -> ic.commitText(applyFancyFontStyle("Shadow", "Sparkles"), 1)
            "INC_TOGGLE" -> {
                val prefs = getSharedPreferences("shadow_kb_prefs", android.content.Context.MODE_PRIVATE)
                val nextVal = !prefs.getBoolean("pref_incognito_mode", false)
                prefs.edit().putBoolean("pref_incognito_mode", nextVal).apply()
            
        
    


    private fun applyDynamicKeyboardHeight(rootView: android.view.View) {
        val prefs = getSharedPreferences("shadow_kb_prefs", android.content.Context.MODE_PRIVATE)
        val rawHeightPct = prefs.getInt("pref_keyboard_height_pct", 115).coerceIn(85, 150)
        val heightScale = (rawHeightPct / 100f).coerceIn(0.85f, 1.50f)
        val density = resources.displayMetrics.density

        fun scaleRow(viewId: Int, baseDp: Int) {
            val row = rootView.findViewById<android.view.View>(viewId) ?: return
            val lp = row.layoutParams ?: return
            lp.height = (baseDp * heightScale * density).toInt().coerceAtLeast((34 * density).toInt())
            row.layoutParams = lp
        

        scaleRow(R.id.row_numbers, 42)
        scaleRow(R.id.row_1, 54)
        scaleRow(R.id.row_2, 54)
        scaleRow(R.id.row_3, 54)
        scaleRow(R.id.row_bottom, 54)
        rootView.requestLayout()
    

