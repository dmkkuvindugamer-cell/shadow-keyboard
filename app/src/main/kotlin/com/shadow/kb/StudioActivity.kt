package com.shadow.kb

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

class StudioActivity : AppCompatActivity() {

    private val prefs by lazy {
        getSharedPreferences("shadow_kb_prefs", Context.MODE_PRIVATE)
    }

    private var section: String = "keyboard"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableFullScreen()
        section = intent?.getStringExtra("studio_section") ?: "keyboard"
        render()
    }

    private fun enableFullScreen() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        val ctrl = WindowInsetsControllerCompat(window, window.decorView)
        ctrl.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    }

    private fun render() {
        if (section == "store") {
            renderStoreScreen()
        } else {
            renderKeyboardSettingsScreen()
        }
    }

    private fun renderKeyboardSettingsScreen() {
        val accentHex = safeHex(prefs.getString("pref_rgb_accent_hex", "#FF2A3C"))
        val layoutMode = prefs.getString("pref_layout_mode", "Normal") ?: "Normal"
        val kbHeight = prefs.getInt("pref_kb_height", 45)
        val keySize = prefs.getInt("pref_key_size", 60)
        val keySpacing = prefs.getInt("pref_key_spacing", 40)
        val bottomPad = prefs.getInt("pref_bottom_padding", 30)
        val inputMode = prefs.getString("pref_input_mode", "sinhala") ?: "sinhala"
        val longPress = prefs.getInt("pref_long_press_ms", 250)
        val doubleSpace = prefs.getInt("pref_double_space_ms", 300)

        val outer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#060103"))
            layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        }
        ViewCompat.setOnApplyWindowInsetsListener(outer) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        val scroll = ScrollView(this).apply { isFillViewport = true }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(14))
        }

        // Top Bar
        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        topBar.addView(Button(this).apply {
            text = "<"
            setTextColor(Color.WHITE)
            textSize = spScale(16f)
            background = circleBg("#190409", accentHex, dp(2))
            setOnClickListener { finish() }
        }, LinearLayout.LayoutParams(dp(42), dp(42)))

        val titleCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }
        titleCol.addView(TextView(this).apply {
            text = "KEYBOARD"
            setTextColor(Color.WHITE)
            textSize = spScale(19f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        })
        titleCol.addView(TextView(this).apply {
            text = "Layout • Size • Behavior"
            setTextColor(Color.LTGRAY)
            textSize = spScale(10f)
            gravity = Gravity.CENTER
        })
        topBar.addView(titleCol, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        topBar.addView(TextView(this).apply {
            text = "👑"
            textSize = spScale(20f)
            gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(dp(42), dp(42)))
        root.addView(topBar)

        // Live Keyboard Preview Box
        val previewBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(8), dp(8), dp(8))
            background = card(accentHex, "#130206", dp(18).toFloat(), dp(2))
        }
        previewBox.addView(miniKeysRow(listOf("1","2","3","4","5","6","7","8","9","0"), accentHex))
        previewBox.addView(miniKeysRow(listOf("Q","W","E","R","T","Y","U","I","O","P"), accentHex).apply {
            (layoutParams as? ViewGroup.MarginLayoutParams)?.topMargin = dp(4)
        })
        previewBox.addView(miniKeysRow(listOf("A","S","D","F","G","H","J","K","L"), accentHex).apply {
            (layoutParams as? ViewGroup.MarginLayoutParams)?.topMargin = dp(4)
        })
        previewBox.addView(miniKeysRow(listOf("⇧","Z","X","C","V","B","N","M","⌫"), accentHex).apply {
            (layoutParams as? ViewGroup.MarginLayoutParams)?.topMargin = dp(4)
        })
        val pBot = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        pBot.addView(miniCell("?123", accentHex, 0.9f))
        pBot.addView(miniCell("😊", accentHex, 0.7f))
        pBot.addView(miniCell("SHADOW", accentHex, 2.8f))
        pBot.addView(miniCell(".", accentHex, 0.6f))
        pBot.addView(miniCell("↵", accentHex, 0.9f))
        previewBox.addView(pBot, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(4)
})
        root.addView(previewBox, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(10)
        })

        // Layout Mode Selector
        root.addView(TextView(this).apply {
            text = "Layout Mode"
            setTextColor(Color.WHITE)
            textSize = spScale(14f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(2), dp(10), dp(2), dp(6))
        })
        val modesRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf(
            "⌨" to "Normal",
            "📱" to "One-Hand",
            "🗗" to "Floating",
            "⊞" to "Split",
            "🎮" to "Gaming"
        ).forEachIndexed { idx, (ic, mode) ->
            val sel = mode == layoutMode
            val mCard = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(4), dp(8), dp(4), dp(8))
                background = card(
                    if (sel) "#FF2A3C" else "#6B1622",
                    if (sel) "#2D060E" else "#140307",
                    dp(12).toFloat(),
                    if (sel) dp(2) else dp(1)
                )
                setOnClickListener {
                    prefs.edit().putString("pref_layout_mode", mode).apply()
                    syncToKeyboard()
                    renderKeyboardSettingsScreen()
                }
            }
            mCard.addView(TextView(this).apply {
                text = ic
                textSize = spScale(16f)
                gravity = Gravity.CENTER
            })
            mCard.addView(TextView(this).apply {
                text = mode
                setTextColor(Color.WHITE)
                textSize = spScale(9.5f)
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
            })
            modesRow.addView(mCard, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                if (idx > 0) leftMargin = dp(5)
            })
        }
        root.addView(modesRow)

        // Sliders Block
        val slidersCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = card("#6B1622", "#130206", dp(16).toFloat(), dp(2))
        }
        fun addSlider(label: String, key: String, valNow: Int, thumbHex: String) {
            slidersCard.addView(TextView(this).apply {
                text = "$label: $valNow%"
                setTextColor(Color.WHITE)
                textSize = spScale(12f)
                typeface = Typeface.DEFAULT_BOLD
            })
            slidersCard.addView(SeekBar(this).apply {
                max = 100
                progress = valNow
                setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                        if (fromUser) prefs.edit().putInt(key, p).apply()
                    }
                    override fun onStartTrackingTouch(sb: SeekBar?) {}
                    override fun onStopTrackingTouch(sb: SeekBar?) {
                        syncToKeyboard()
                        renderKeyboardSettingsScreen()
                    }
                })
            })
        }
        addSlider("↕ Keyboard Height", "pref_kb_height", kbHeight, "#00E5FF")
        addSlider("A Key Size", "pref_key_size", keySize, "#00E5FF")
        addSlider("↔ Key Spacing", "pref_key_spacing", keySpacing, "#00E5FF")
        addSlider("↓ Bottom Padding", "pref_bottom_padding", bottomPad, "#00E5FF")
        root.addView(slidersCard, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(10)
        })

        // Behavior Switches
        data class BehaviorRow(val icon: String, val title: String, val sub: String, val key: String, val def: Boolean)
        listOf(
            BehaviorRow("#", "Number Row", "Show numbers above letters", "pref_show_number_row", true),
            BehaviorRow("👆", "Swipe Typing", "Glide to type words", "pref_swipe_typing", true),
            BehaviorRow("✓", "Auto Correct", "Fix typing mistakes", "pref_auto_correct", true),
            BehaviorRow("💬", "Word Prediction", "Enable Sinhala predictions", "pref_word_prediction", true),
            BehaviorRow("((•))", "Key Popup", "Haptic feedback on keypress", "pref_key_popup", true),
            BehaviorRow("🔊", "Sound on Keypress", "Play key click sound", "pref_sound_effects", true),
            BehaviorRow("🕵", "Incognito Mode", "Don't learn typing", "pref_incognito_mode", false)
        ).forEach { item ->
            val checked = prefs.getBoolean(item.key, item.def)
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(12), dp(8), dp(12), dp(8))
                background = card("#6B1622", "#130206", dp(14).toFloat(), dp(2))
            }
            row.addView(TextView(this).apply {
                text = item.icon
                setTextColor(Color.parseColor("#FF4D5E"))
                textSize = spScale(15f)
                setPadding(0, 0, dp(10), 0)
            })
            val c = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            c.addView(TextView(this).apply {
                text = item.title
                setTextColor(Color.WHITE)
                textSize = spScale(12f)
                typeface = Typeface.DEFAULT_BOLD
            })
            c.addView(TextView(this).apply {
                text = item.sub
                setTextColor(Color.LTGRAY)
                textSize = spScale(9.5f)
            })
            row.addView(c, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            row.addView(Switch(this).apply {
                isChecked = checked
                setOnCheckedChangeListener { _, isOn ->
                    prefs.edit().putBoolean(item.key, isOn).apply()
                    syncToKeyboard()
                }
            })
            root.addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(8)
            })
        }

        // Keyboard Language Selector Card
        val langCard = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10), dp(8), dp(10), dp(8))
            background = card("#6B1622", "#130206", dp(14).toFloat(), dp(2))
        }
        val lCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        lCol.addView(TextView(this).apply {
            text = "Keyboard Language"
            setTextColor(Color.WHITE)
            textSize = spScale(11.5f)
            typeface = Typeface.DEFAULT_BOLD
        })
        lCol.addView(TextView(this).apply {
            text = "Tap to change input language"
            setTextColor(Color.LTGRAY)
            textSize = spScale(9f)
        })
        langCard.addView(lCol, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        listOf("sinhala" to "සිංහල Sinhala", "english" to "English", "singlish" to "Singlish").forEach { (code, lbl) ->
            val act = inputMode == code
            langCard.addView(Button(this).apply {
                text = lbl
                setTextColor(Color.WHITE)
                textSize = spScale(9.5f)
                typeface = Typeface.DEFAULT_BOLD
                minWidth = 0
                minimumWidth = 0
                setPadding(dp(6), dp(2), dp(6), dp(2))
                background = card(if (act) "#FF2A3C" else "#4E131B", if (act) "#3A060E" else "#180408", dp(10).toFloat(), dp(1))
                setOnClickListener {
                    prefs.edit()
                        .putString("pref_input_mode", code)
                        .putBoolean("pref_sinhala_mode", code != "english")
                        .apply()
                    syncToKeyboard()
                    renderKeyboardSettingsScreen()
                }
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(34)).apply { leftMargin = dp(4) })
        }
        root.addView(langCard, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(10)
        })

        // Long Press Delay & Double Space Period
        val timingRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        fun timingBox(title: String, sub: String, options: List<Int>, selectedVal: Int, prefKey: String): LinearLayout {
            val box = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(8), dp(8), dp(8), dp(8))
                background = card("#6B1622", "#130206", dp(14).toFloat(), dp(2))
            }
            box.addView(TextView(this).apply {
                text = title
                setTextColor(Color.WHITE)
                textSize = spScale(11f)
                typeface = Typeface.DEFAULT_BOLD
            })
            box.addView(TextView(this).apply {
                text = sub
                setTextColor(Color.LTGRAY)
                textSize = spScale(8.5f)
            })
            val bRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, dp(6), 0, 0)
            }
            options.forEachIndexed { idx, ms ->
                val active = ms == selectedVal
                bRow.addView(Button(this).apply {
                    text = "${ms}ms"
                    setTextColor(Color.WHITE)
                    textSize = spScale(9f)
                    typeface = Typeface.DEFAULT_BOLD
                    minWidth = 0
                    minimumWidth = 0
                    setPadding(dp(2), dp(2), dp(2), dp(2))
                    background = card(if (active) "#FF2A3C" else "#4E131B", if (active) "#3A060E" else "#180408", dp(8).toFloat(), dp(1))
                    setOnClickListener {
                        prefs.edit().putInt(prefKey, ms).apply()
                        syncToKeyboard()
                        renderKeyboardSettingsScreen()
                    }
                }, LinearLayout.LayoutParams(0, dp(28), 1f).apply {
                    if (idx > 0) leftMargin = dp(4)
                })
            }
            box.addView(bRow)
            return box
        }
        timingRow.addView(timingBox("Long Press Delay", "Hold key for symbols", listOf(250, 400, 600), longPress, "pref_long_press_ms"),
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { rightMargin = dp(6) })
        timingRow.addView(timingBox("Double Space Period", "Insert period on double tap", listOf(300, 450, 600), doubleSpace, "pref_double_space_ms"),
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { leftMargin = dp(6) })
        root.addView(timingRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(10)
        })

        scroll.addView(root)
        outer.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        outer.addView(bottomNav("Keyboard", accentHex), LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(58)))
        setContentView(outer)
    }

    private fun renderStoreScreen() {
        val accentHex = safeHex(prefs.getString("pref_rgb_accent_hex", "#FF2A3C"))
        var coins = prefs.getInt("pref_coins", 12450)
        val activeTheme = prefs.getString("pref_active_theme_name", "Neon Red") ?: "Neon Red"

        val outer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#060103"))
            layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        }
        ViewCompat.setOnApplyWindowInsetsListener(outer) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        val scroll = ScrollView(this).apply { isFillViewport = true }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(14))
        }

        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        topBar.addView(Button(this).apply {
            text = "<"
            setTextColor(Color.WHITE)
            textSize = spScale(16f)
            background = circleBg("#190409", accentHex, dp(2))
            setOnClickListener { finish() }
        }, LinearLayout.LayoutParams(dp(42), dp(42)))

        val tCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }
        tCol.addView(TextView(this).apply {
            text = "STORE"
            setTextColor(Color.WHITE)
            textSize = spScale(19f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        })
        tCol.addView(TextView(this).apply {
            text = "Themes • Fonts • More"
            setTextColor(Color.LTGRAY)
            textSize = spScale(10f)
            gravity = Gravity.CENTER
        })
        topBar.addView(tCol, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        topBar.addView(TextView(this).apply {
            text = "👑"
            textSize = spScale(20f)
            gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(dp(42), dp(42)))
        root.addView(topBar)

        // Coins Balance Card
        val coinCard = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = card(accentHex, "#160308", dp(16).toFloat(), dp(2))
        }
        coinCard.addView(TextView(this).apply {
            text = "🪙  $coins"
            setTextColor(Color.WHITE)
            textSize = spScale(20f)
            typeface = Typeface.DEFAULT_BOLD
        })
        val cSub = TextView(this).apply {
            text = "Coins"
            setTextColor(Color.LTGRAY)
            textSize = spScale(11f)
            setPadding(dp(6), dp(4), 0, 0)
        }
        coinCard.addView(cSub, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        coinCard.addView(Button(this).apply {
            text = "🪙 +"
            setTextColor(Color.WHITE)
            textSize = spScale(11f)
            background = card("#D4A017", "#2A1803", dp(10).toFloat(), dp(1))
            setOnClickListener {
                coins += 250
                prefs.edit().putInt("pref_coins", coins).apply()
                renderStoreScreen()
            }
        }, LinearLayout.LayoutParams(dp(64), dp(38)))
        root.addView(coinCard, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(10)
        })

        // Theme Store Grid matching screenshot
        val themes = listOf(
            Triple("Neon Red", "FREE", "#FF2A3C") to Triple("Cyber Blue", "500 coins", "#00B0FF"),
            Triple("Galaxy Purple", "800 coins", "#AA00FF") to Triple("Gold Legend", "PRO", "#FFD166"),
            Triple("Ice Crystal", "FREE", "#80D8FF") to Triple("Fire Dragon", "1000 coins", "#FF6D00")
        )
        themes.forEach { (l, r) ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            row.addView(themeItemCard(l.first, l.second, l.third, activeTheme == l.first) {
                prefs.edit()
                    .putString("pref_active_theme_name", l.first)
                    .putString("pref_rgb_accent_hex", l.third)
                    .apply()
                syncToKeyboard()
                Toast.makeText(this@MainActivityOrSelf(), "Applied ${l.first}", Toast.LENGTH_SHORT).show()
                renderStoreScreen()
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { rightMargin = dp(6) })
            row.addView(themeItemCard(r.first, r.second, r.third, activeTheme == r.first) {
                prefs.edit()
                    .putString("pref_active_theme_name", r.first)
                    .putString("pref_rgb_accent_hex", r.third)
                    .apply()
                syncToKeyboard()
                Toast.makeText(this@MainActivityOrSelf(), "Applied ${r.first}", Toast.LENGTH_SHORT).show()
                renderStoreScreen()
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { leftMargin = dp(6) })
            root.addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(8)
            })
        }

        scroll.addView(root)
        outer.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        outer.addView(bottomNav("Store", accentHex), LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(58)))
        setContentView(outer)
    }

    private fun MainActivityOrSelf(): Context = this

    private fun themeItemCard(name: String, price: String, hex: String, isActive: Boolean, onAction: () -> Unit): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(8), dp(8), dp(8))
            background = card(if (isActive) "#00E676" else "#6B1622", "#140307", dp(14).toFloat(), dp(2))
            addView(TextView(this@StudioActivity).apply {
                text = "⌨ $name"
                setTextColor(Color.parseColor(hex))
                textSize = spScale(12f)
                typeface = Typeface.DEFAULT_BOLD
            })
            addView(TextView(this@StudioActivity).apply {
                text = if (isActive) "ACTIVE • $price" else price
                setTextColor(Color.LTGRAY)
                textSize = spScale(9.5f)
            })
            addView(Button(this@StudioActivity).apply {
                text = if (price == "FREE") "Apply" else "Buy"
                setTextColor(Color.WHITE)
                textSize = spScale(10.5f)
                typeface = Typeface.DEFAULT_BOLD
                minWidth = 0
                minimumWidth = 0
                setPadding(0, 0, 0, 0)
                background = card("#FF2A3C", "#4A0712", dp(10).toFloat(), dp(1))
                setOnClickListener { onAction() }
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(34)).apply { topMargin = dp(6) })
        }
    }

    private fun miniKeysRow(keys: List<String>, strokeHex: String): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            keys.forEachIndexed { i, k ->
                addView(miniCell(k, strokeHex, 1f).apply {
                    if (i > 0) (layoutParams as? ViewGroup.MarginLayoutParams)?.leftMargin = dp(2)
                })
            }
        }
    }

    private fun miniCell(label: String, strokeHex: String, weight: Float): TextView {
        return TextView(this).apply {
            text = label
            setTextColor(Color.WHITE)
            textSize = spScale(9f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(dp(1), dp(4), dp(1), dp(4))
            background = card(strokeHex, "#190409", dp(6).toFloat(), dp(1))
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, weight)
        }
    }

    private fun bottomNav(active: String, strokeHex: String): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(6), dp(4), dp(6), dp(4))
            setBackgroundColor(Color.parseColor("#090204"))
            listOf("🏠" to "Home", "⌨" to "Keyboard", "🎨" to "Studio", "🛒" to "Store", "👤" to "Profile").forEachIndexed { i, (ic, name) ->
                val sel = name == active
                val cell = LinearLayout(this@StudioActivity).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    if (sel) background = card(strokeHex, "#2B060D", dp(12).toFloat(), dp(2))
                    setOnClickListener {
                        when (name) {
                            "Home" -> {
                                startActivity(Intent(this@StudioActivity, MainActivity::class.java))
                                finish()
                            }
                            "Keyboard" -> {
                                section = "keyboard"
                                renderKeyboardSettingsScreen()
                            }
                            "Studio" -> startActivity(Intent(this@StudioActivity, RgbStudioActivity::class.java))
                            "Store" -> {
                                section = "store"
                                renderStoreScreen()
                            }
                            "Profile" -> startActivity(Intent(this@StudioActivity, UserProfileActivity::class.java))
                        }
                    }
                }
                cell.addView(TextView(this@StudioActivity).apply {
                    text = ic
                    textSize = spScale(13f)
                    gravity = Gravity.CENTER
                })
                cell.addView(TextView(this@StudioActivity).apply {
                    text = name
                    setTextColor(if (sel) Color.WHITE else Color.LTGRAY)
                    textSize = spScale(9.5f)
                    gravity = Gravity.CENTER
                })
                addView(cell, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f).apply {
                    if (i > 0) leftMargin = dp(4)
                })
            }
        }
    }

    private fun syncToKeyboard() {
        try {
            sendBroadcast(Intent("com.shadow.kb.ACTION_SYNC_PREFS").apply { setPackage(packageName) })
        } catch (_: Exception) {
        }
    }

    private fun safeHex(raw: String?): String {
        val s = raw ?: "#FF2A3C"
        return try {
            Color.parseColor(s)
            s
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

    private fun card(strokeHex: String, fillHex: String, radius: Float, strokeW: Int): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radius
            setColor(Color.parseColor(fillHex))
            setStroke(strokeW, Color.parseColor(strokeHex))
        }
    }

    private fun circleBg(fillHex: String, strokeHex: String, strokeW: Int): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.parseColor(fillHex))
            setStroke(strokeW, Color.parseColor(strokeHex))
        }
    }
}
