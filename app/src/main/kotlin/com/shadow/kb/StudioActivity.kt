package com.shadow.kb

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.HorizontalScrollView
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

class StudioActivity : AppCompatActivity() {

    private val prefs by lazy {
        getSharedPreferences("shadow_kb_prefs", Context.MODE_PRIVATE)
    }

    private var currentSection: String = "keyboard"
    private var storeCategory: String = "Themes"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        currentSection = intent?.getStringExtra("studio_section") ?: "keyboard"
        openSection(currentSection)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        currentSection = intent.getStringExtra("studio_section") ?: "keyboard"
        openSection(currentSection)
    }

    private fun openSection(sec: String) {
        currentSection = sec
        if (sec == "store") renderStore() else renderKeyboard()
    }

    private fun renderKeyboard() {
        val stroke = safeAccent()
        val layoutMode = prefs.getString("pref_layout_mode", "Normal") ?: "Normal"
        val kbHeight = prefs.getInt("pref_kb_height", 45)
        val keySize = prefs.getInt("pref_key_size", 60)
        val keySpacing = prefs.getInt("pref_key_spacing", 40)
        val bottomPad = prefs.getInt("pref_bottom_padding", 30)
        val langMode = prefs.getString("pref_input_mode", "sinhala") ?: "sinhala"
        val longPress = prefs.getInt("pref_long_press_ms", 250)
        val doubleSpace = prefs.getInt("pref_double_space_ms", 300)

        val outer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#060103"))
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }
        ViewCompat.setOnApplyWindowInsetsListener(outer) { v, insets ->
            val b = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(b.left, b.top, b.right, b.bottom)
            insets
        }

        val scroll = ScrollView(this).apply { isFillViewport = true }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(14))
        }

        // Top Header
        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        top.addView(Button(this).apply {
            text = "<"
            setTextColor(Color.WHITE)
            textSize = 16f
            background = circle(stroke, "#190409", dp(2))
            setOnClickListener { finish() }
        }, LinearLayout.LayoutParams(dp(42), dp(42)))

        val tCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }
        tCol.addView(TextView(this).apply {
            text = "KEYBOARD"
            setTextColor(Color.WHITE); textSize = 19f; typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER
        })
        tCol.addView(TextView(this).apply {
            text = "Layout • Size • Behavior"
            setTextColor(Color.LTGRAY); textSize = 10f; gravity = Gravity.CENTER
        })
        top.addView(tCol, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        top.addView(TextView(this).apply {
            text = "👑"; textSize = 20f; gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(dp(42), dp(42)))
        root.addView(top)

        // Live Glowing Keyboard Preview Box
        val prev = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(8), dp(8), dp(8))
            background = box("#120206", stroke, dp(18).toFloat(), dp(2))
        }
        prev.addView(miniRow(listOf("1","2","3","4","5","6","7","8","9","0"), stroke))
        prev.addView(miniRow(listOf("Q","W","E","R","T","Y","U","I","O","P"), stroke).apply {
            (layoutParams as? ViewGroup.MarginLayoutParams)?.topMargin = dp(4)
        })
        prev.addView(miniRow(listOf("A","S","D","F","G","H","J","K","L"), stroke).apply {
            (layoutParams as? ViewGroup.MarginLayoutParams)?.topMargin = dp(4)
        })
        prev.addView(miniRow(listOf("⇧","Z","X","C","V","B","N","M","⌫"), stroke).apply {
            (layoutParams as? ViewGroup.MarginLayoutParams)?.topMargin = dp(4)
        })
        val pBot = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        pBot.addView(miniCell("?123", stroke, 0.9f))
        pBot.addView(miniCell("😊", stroke, 0.7f))
        pBot.addView(miniCell("SHADOW", stroke, 2.8f))
        pBot.addView(miniCell(".", stroke, 0.6f))
        pBot.addView(miniCell("↵", stroke, 0.9f))
        prev.addView(pBot, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(4)
        })
        root.addView(prev, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(10)
        })

        // Layout Mode Row
        root.addView(heading("Layout Mode"))
        val mRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf(
            "⌨" to "Normal",
            "📱" to "One-Hand",
            "🗗" to "Floating",
            "⊞" to "Split",
            "🎮" to "Gaming"
        ).forEachIndexed { idx, (ic, mode) ->
            val sel = mode == layoutMode
            val mc = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(4), dp(8), dp(4), dp(8))
                background = box(
                    if (sel) "#2D060E" else "#140307",
                    if (sel) "#FF2A3C" else "#6B1622",
                    dp(12).toFloat(),
                    if (sel) dp(2) else dp(1)
                )
                setOnClickListener {
                    prefs.edit().putString("pref_layout_mode", mode).apply()
                    syncKeyboard()
                    Toast.makeText(this@StudioActivity, "Layout: $mode", Toast.LENGTH_SHORT).show()
                    renderKeyboard()
                }
            }
            mc.addView(TextView(this).apply { text = ic; textSize = 15f; gravity = Gravity.CENTER })
            mc.addView(TextView(this).apply {
                text = mode; setTextColor(Color.WHITE); textSize = 9.5f
                typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER
            })
            mRow.addView(mc, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                if (idx > 0) leftMargin = dp(5)
            })
        }
        root.addView(mRow)

        // 4 Sliders Card
        val slBox = box("#130206", "#6B1622", dp(16).toFloat(), dp(2)).apply {
            // handled via LinearLayout below
        }
        val slidersCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = box("#130206", "#6B1622", dp(16).toFloat(), dp(2))
        }
        fun addSlider(label: String, key: String, valNow: Int) {
            slidersCard.addView(TextView(this).apply {
                text = "$label: $valNow%"
                setTextColor(Color.WHITE); textSize = 12f; typeface = Typeface.DEFAULT_BOLD
            })
            slidersCard.addView(SeekBar(this).apply {
                max = 100; progress = valNow
                setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) {
                        if (fromUser) prefs.edit().putInt(key, p).apply()
                    }
                    override fun onStartTrackingTouch(s: SeekBar?) {}
                    override fun onStopTrackingTouch(s: SeekBar?) {
                        syncKeyboard()
                        renderKeyboard()
                    }
                })
            })
        }
        addSlider("↕ Keyboard Height", "pref_kb_height", kbHeight)
        addSlider("A Key Size", "pref_key_size", keySize)
        addSlider("↔ Key Spacing", "pref_key_spacing", keySpacing)
        addSlider("↓ Bottom Padding", "pref_bottom_padding", bottomPad)
        root.addView(slidersCard, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(10)
        })

        // 7 Behavior Switches matching screenshot
        listOf(
            Triple("#", "Number Row" to "Show numbers above letters", "pref_show_number_row" to true),
            Triple("👆", "Swipe Typing" to "Glide to type words", "pref_swipe_typing" to true),
            Triple("✓", "Auto Correct" to "Fix typing mistakes", "pref_auto_correct" to true),
            Triple("💬", "Word Prediction" to "Enable Sinhala predictions", "pref_word_prediction" to true),
            Triple("((•))", "Key Popup" to "Haptic feedback on keypress", "pref_key_popup" to true),
            Triple("🔊", "Sound on Keypress" to "Play key click sound", "pref_sound_effects" to true),
            Triple("🕵", "Incognito Mode" to "Don't learn typing", "pref_incognito_mode" to false)
        ).forEach { (ic, titles, prefPair) ->
            val checked = prefs.getBoolean(prefPair.first, prefPair.second)
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(12), dp(8), dp(12), dp(8))
                background = box("#130206", "#6B1622", dp(14).toFloat(), dp(2))
            }
            row.addView(TextView(this).apply {
                text = ic; setTextColor(Color.parseColor("#FF4D5E")); textSize = 15f; setPadding(0, 0, dp(10), 0)
            })
            val c = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            c.addView(TextView(this).apply {
                text = titles.first; setTextColor(Color.WHITE); textSize = 12f; typeface = Typeface.DEFAULT_BOLD
            })
            c.addView(TextView(this).apply {
                text = titles.second; setTextColor(Color.LTGRAY); textSize = 9.5f
            })
            row.addView(c, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            row.addView(Switch(this).apply {
                isChecked = checked
                setOnCheckedChangeListener { _, isOn ->
                    prefs.edit().putBoolean(prefPair.first, isOn).apply()
                    syncKeyboard()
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
            background = box("#130206", "#6B1622", dp(14).toFloat(), dp(2))
        }
        val lCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        lCol.addView(TextView(this).apply {
            text = "Keyboard Language"; setTextColor(Color.WHITE); textSize = 11.5f; typeface = Typeface.DEFAULT_BOLD
        })
        lCol.addView(TextView(this).apply {
            text = "Tap to change input language"; setTextColor(Color.LTGRAY); textSize = 9f
        })
        langCard.addView(lCol, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        listOf("sinhala" to "සිංහල Sinhala", "english" to "English", "singlish" to "Singlish").forEach { (code, lbl) ->
            val act = langMode == code
            langCard.addView(Button(this).apply {
                text = lbl
                setTextColor(Color.WHITE); textSize = 9.5f; typeface = Typeface.DEFAULT_BOLD
                minWidth = 0; minimumWidth = 0
                setPadding(dp(6), dp(2), dp(6), dp(2))
                background = box(if (act) "#3A060E" else "#180408", if (act) "#FF2A3C" else "#4E131B", dp(10).toFloat(), dp(1))
                setOnClickListener {
                    prefs.edit()
                        .putString("pref_input_mode", code)
                        .putBoolean("pref_sinhala_mode", code != "english")
                        .apply()
                    syncKeyboard()
                    Toast.makeText(this@StudioActivity, "Language: $lbl", Toast.LENGTH_SHORT).show()
                    renderKeyboard()
                }
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(34)).apply { leftMargin = dp(4) })
        }
        root.addView(langCard, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(10)
        })

        // Long Press Delay & Double Space Period
        val tRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        fun delayCard(title: String, sub: String, opts: List<Int>, cur: Int, pKey: String): LinearLayout {
            val b = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(8), dp(8), dp(8), dp(8))
                background = box("#130206", "#6B1622", dp(14).toFloat(), dp(2))
            }
            b.addView(TextView(this).apply {
                text = title; setTextColor(Color.WHITE); textSize = 11f; typeface = Typeface.DEFAULT_BOLD
            })
            b.addView(TextView(this).apply {
                text = sub; setTextColor(Color.LTGRAY); textSize = 8.5f
            })
            val r = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, dp(6), 0, 0)
            }
            opts.forEachIndexed { i, ms ->
                val on = ms == cur
                r.addView(Button(this).apply {
                    text = "${ms}ms"
                    setTextColor(Color.WHITE); textSize = 9f; typeface = Typeface.DEFAULT_BOLD
                    minWidth = 0; minimumWidth = 0
                    setPadding(dp(2), dp(2), dp(2), dp(2))
                    background = box(if (on) "#3A060E" else "#180408", if (on) "#FF2A3C" else "#4E131B", dp(8).toFloat(), dp(1))
                    setOnClickListener {
                        prefs.edit().putInt(pKey, ms).apply()
                        syncKeyboard()
                        renderKeyboard()
                    }
                }, LinearLayout.LayoutParams(0, dp(28), 1f).apply { if (i > 0) leftMargin = dp(4) })
            }
            b.addView(r)
            return b
        }
        tRow.addView(delayCard("Long Press Delay", "Hold key for symbols", listOf(250, 400, 600), longPress, "pref_long_press_ms"),
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { rightMargin = dp(6) })
        tRow.addView(delayCard("Double Space Period", "Insert period on double tap", listOf(300, 450, 600), doubleSpace, "pref_double_space_ms"),
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { leftMargin = dp(6) })
        root.addView(tRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(10)
        })

        scroll.addView(root)
        outer.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        outer.addView(bottomNav("Keyboard", stroke), LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(58)))
        setContentView(outer)
    }

    private fun renderStore() {
        val stroke = safeAccent()
        var coins = prefs.getInt("pref_coins", 12450)
        val activeTheme = prefs.getString("pref_active_theme_name", "Neon Red") ?: "Neon Red"
        val streakDay = prefs.getInt("pref_reward_day", 2)

        val outer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#060103"))
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }
        ViewCompat.setOnApplyWindowInsetsListener(outer) { v, insets ->
            val b = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(b.left, b.top, b.right, b.bottom)
            insets
        }

        val scroll = ScrollView(this).apply { isFillViewport = true }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(14))
        }

        // Top Header
        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        top.addView(Button(this).apply {
            text = "<"
            setTextColor(Color.WHITE); textSize = 16f
            background = circle(stroke, "#190409", dp(2))
            setOnClickListener { finish() }
        }, LinearLayout.LayoutParams(dp(42), dp(42)))

        val tCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }
        tCol.addView(TextView(this).apply {
            text = "STORE"; setTextColor(Color.WHITE); textSize = 19f; typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER
        })
        tCol.addView(TextView(this).apply {
            text = "Themes • Fonts • More"; setTextColor(Color.LTGRAY); textSize = 10f; gravity = Gravity.CENTER
        })
        top.addView(tCol, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        top.addView(TextView(this).apply {
            text = "👑"; textSize = 20f; gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(dp(42), dp(42)))
        root.addView(top)

        // Coins Balance Card + Coin/Gem + buttons
        val coinCard = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = box("#170308", stroke, dp(16).toFloat(), dp(2))
        }
        coinCard.addView(TextView(this).apply {
            text = "🪙  $coins"; setTextColor(Color.WHITE); textSize = 21f; typeface = Typeface.DEFAULT_BOLD
        })
        coinCard.addView(TextView(this).apply {
            text = "  Coins"; setTextColor(Color.LTGRAY); textSize = 11f
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        coinCard.addView(Button(this).apply {
            text = "🪙 +"; setTextColor(Color.WHITE); textSize = 11f; typeface = Typeface.DEFAULT_BOLD
            minWidth = 0; minimumWidth = 0
            background = box("#2B1804", "#D4A017", dp(10).toFloat(), dp(1))
            setOnClickListener {
                coins += 500
                prefs.edit().putInt("pref_coins", coins).apply()
                Toast.makeText(this@StudioActivity, "+500 Coins Added", Toast.LENGTH_SHORT).show()
                renderStore()
            }
        }, LinearLayout.LayoutParams(dp(54), dp(36)).apply { rightMargin = dp(6) })
        coinCard.addView(Button(this).apply {
            text = "💎 +"; setTextColor(Color.WHITE); textSize = 11f; typeface = Typeface.DEFAULT_BOLD
            minWidth = 0; minimumWidth = 0
            background = box("#061E2E", "#00B0FF", dp(10).toFloat(), dp(1))
            setOnClickListener {
                Toast.makeText(this@StudioActivity, "+10 Gems Added", Toast.LENGTH_SHORT).show()
            }
        }, LinearLayout.LayoutParams(dp(54), dp(36)))
        root.addView(coinCard, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(10)
        })

        // Category Pills Row (Themes, Fonts, Stickers, Sounds, Effects, Premium)
        val pillScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            setPadding(0, dp(10), 0, dp(8))
        }
        val pillRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf(
            "🎨" to "Themes",
            "A" to "Fonts",
            "😊" to "Stickers",
            "🎵" to "Sounds",
            "✨" to "Effects",
            "👑" to "Premium"
        ).forEachIndexed { i, (ic, cat) ->
            val sel = cat == storeCategory
            pillRow.addView(Button(this).apply {
                text = "$ic $cat"
                setTextColor(Color.WHITE); textSize = 10.5f; typeface = Typeface.DEFAULT_BOLD
                minWidth = 0; minimumWidth = 0
                setPadding(dp(10), dp(2), dp(10), dp(2))
                background = box(if (sel) "#3A060E" else "#140307", if (sel) "#FF2A3C" else "#6B1622", dp(12).toFloat(), dp(1))
                setOnClickListener {
                    storeCategory = cat
                    if (cat == "Fonts") {
                        showFontPicker()
                    } else if (cat == "Sounds") {
                        val sOn = !prefs.getBoolean("pref_sound_effects", true)
                        prefs.edit().putBoolean("pref_sound_effects", sOn).apply()
                        syncKeyboard()
                        Toast.makeText(this@StudioActivity, if (sOn) "Key Sounds ON" else "Key Sounds OFF", Toast.LENGTH_SHORT).show()
                    }
                    renderStore()
                }
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(36)).apply {
                if (i > 0) leftMargin = dp(6)
            })
        }
        pillScroll.addView(pillRow)
        root.addView(pillScroll)

        // Featured Shadow PRO Banner
        val proBanner = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = box("#23040A", "#FF2A3C", dp(16).toFloat(), dp(2))
        }
        proBanner.addView(TextView(this).apply {
            text = "FEATURED ★"
            setTextColor(Color.WHITE); textSize = 9f; typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(6), dp(2), dp(6), dp(2))
            background = box("#A81122", "#FF2A3C", dp(6).toFloat(), dp(1))
        })
        proBanner.addView(TextView(this).apply {
            text = "Shadow PRO"
            setTextColor(Color.WHITE); textSize = 22f; typeface = Typeface.DEFAULT_BOLD
            setPadding(0, dp(6), 0, 0)
        })
        proBanner.addView(TextView(this).apply {
            text = "Lifetime\nUnlock everything. No ads. Forever."
            setTextColor(Color.LTGRAY); textSize = 11f
        })
        proBanner.addView(Button(this).apply {
            text = "Go Premium  >"
            setTextColor(Color.WHITE); textSize = 11f; typeface = Typeface.DEFAULT_BOLD
            minWidth = 0; minimumWidth = 0
            setPadding(dp(14), dp(2), dp(14), dp(2))
            background = box("#C9182B", "#FF4D5E", dp(12).toFloat(), dp(1))
            setOnClickListener {
                prefs.edit().putBoolean("pref_shadow_pro", true).putInt("pref_coins", coins + 2000).apply()
                Toast.makeText(this@StudioActivity, "Shadow PRO Unlocked + 2000 Coins!", Toast.LENGTH_SHORT).show()
                renderStore()
            }
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(36)).apply { topMargin = dp(8) })
        root.addView(proBanner, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(4)
        })

        // Theme Store Section Header
        val tsHead = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(2), dp(12), dp(2), dp(6))
        }
        tsHead.addView(TextView(this).apply {
            text = "Theme Store ($storeCategory)"; setTextColor(Color.WHITE); textSize = 15f; typeface = Typeface.DEFAULT_BOLD
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        tsHead.addView(TextView(this).apply {
            text = "See All >"; setTextColor(Color.LTGRAY); textSize = 11f
            setOnClickListener { Toast.makeText(this@StudioActivity, "Showing all Shadow themes", Toast.LENGTH_SHORT).show() }
        })
        root.addView(tsHead)

        // 2-Column Theme Grid matching screenshot
        data class StoreTheme(val name: String, val tag: String, val btnText: String, val hex: String)
        val grid = listOf(
            StoreTheme("Neon Red", "FREE", "Apply", "#FF2A3C") to StoreTheme("Cyber Blue", "500 coins", "Buy", "#00B0FF"),
            StoreTheme("Galaxy Purple", "800 coins", "Buy", "#AA00FF") to StoreTheme("Gold Legend", "PRO", "Buy", "#FFD166"),
            StoreTheme("Ice Crystal", "FREE", "Apply", "#80D8FF") to StoreTheme("Fire Dragon", "1000 coins", "Buy", "#FF6D00")
        )
        grid.forEach { (l, r) ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            row.addView(themeTile(l, activeTheme == l.name, coins) {
                prefs.edit()
                    .putString("pref_active_theme_name", l.name)
                    .putString("pref_rgb_accent_hex", l.hex)
                    .apply()
                syncKeyboard()
                Toast.makeText(this@StudioActivity, "Applied ${l.name} to Keyboard", Toast.LENGTH_SHORT).show()
                renderStore()
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { rightMargin = dp(6) })

            row.addView(themeTile(r, activeTheme == r.name, coins) {
                prefs.edit()
                    .putString("pref_active_theme_name", r.name)
                    .putString("pref_rgb_accent_hex", r.hex)
                    .apply()
                syncKeyboard()
                Toast.makeText(this@StudioActivity, "Applied ${r.name} to Keyboard", Toast.LENGTH_SHORT).show()
                renderStore()
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { leftMargin = dp(6) })

            root.addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(8)
            })
        }

        // Daily Free Reward Card
        val rewCard = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = box("#150307", stroke, dp(16).toFloat(), dp(2))
        }
        rewCard.addView(TextView(this).apply {
            text = "🎁"; textSize = 26f; setPadding(0, 0, dp(10), 0)
        })
        val rCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        rCol.addView(TextView(this).apply {
            text = "Daily Free Reward"; setTextColor(Color.WHITE); textSize = 13f; typeface = Typeface.DEFAULT_BOLD
        })
        rCol.addView(TextView(this).apply {
            text = "Come back every day for free coins! (Day $streakDay)"; setTextColor(Color.LTGRAY); textSize = 9.5f
        })
        rewCard.addView(rCol, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        rewCard.addView(Button(this).apply {
            text = "Claim 🎁"; setTextColor(Color.WHITE); textSize = 10.5f; typeface = Typeface.DEFAULT_BOLD
            minWidth = 0; minimumWidth = 0
            setPadding(dp(8), dp(2), dp(8), dp(2))
            background = box("#C9182B", "#FF4D5E", dp(12).toFloat(), dp(1))
            setOnClickListener {
                val nextDay = (streakDay % 7) + 1
                prefs.edit()
                    .putInt("pref_coins", coins + 150)
                    .putInt("pref_reward_day", nextDay)
                    .apply()
                Toast.makeText(this@StudioActivity, "Claimed +150 Daily Coins!", Toast.LENGTH_SHORT).show()
                renderStore()
            }
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(38)))
        root.addView(rewCard, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(10)
        })

        scroll.addView(root)
        outer.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        outer.addView(bottomNav("Store", stroke), LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(58)))
        setContentView(outer)
    }

    private fun themeTile(t: Any, isActive: Boolean, coins: Int, onApplied: () -> Unit): LinearLayout {
        val name = t.javaClass.getDeclaredField("name").apply { isAccessible = true }.get(t) as String
        val tag = t.javaClass.getDeclaredField("tag").apply { isAccessible = true }.get(t) as String
        val btnText = t.javaClass.getDeclaredField("btnText").apply { isAccessible = true }.get(t) as String
        val hex = t.javaClass.getDeclaredField("hex").apply { isAccessible = true }.get(t) as String

        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(8), dp(8), dp(8))
            background = box("#140307", if (isActive) "#00E676" else "#6B1622", dp(14).toFloat(), dp(2))

            addView(TextView(this@StudioActivity).apply {
                text = "⌨  $name"
                setTextColor(Color.parseColor(hex)); textSize = 13f; typeface = Typeface.DEFAULT_BOLD
            })
            addView(TextView(this@StudioActivity).apply {
                text = if (isActive) "ACTIVE • $tag" else tag
                setTextColor(if (tag == "FREE") Color.parseColor("#00E676") else Color.parseColor("#FFD166"))
                textSize = 10f; typeface = Typeface.DEFAULT_BOLD
                setPadding(0, dp(2), 0, dp(6))
            })
            addView(Button(this@StudioActivity).apply {
                text = if (isActive) "Applied ✓" else btnText
                setTextColor(Color.WHITE); textSize = 11f; typeface = Typeface.DEFAULT_BOLD
                minWidth = 0; minimumWidth = 0
                background = box("#5C0A15", "#FF2A3C", dp(10).toFloat(), dp(1))
                setOnClickListener {
                    val cost = when {
                        "500" in tag -> 500
                        "800" in tag -> 800
                        "1000" in tag -> 1000
                        else -> 0
                    }
                    if (cost > 0) {
                        if (coins >= cost) {
                            prefs.edit().putInt("pref_coins", coins - cost).apply()
                        } else {
                            Toast.makeText(this@StudioActivity, "Applied preview ($name)", Toast.LENGTH_SHORT).show()
                        }
                    }
                    onApplied()
                }
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(34)))
        }
    }

    private fun showFontPicker() {
        val fonts = arrayOf("Basic - Sans serif", "Gothic", "Script", "Techno", "Bitmap", "Fancy")
        AlertDialog.Builder(this)
            .setTitle("Select Keyboard Font")
            .setItems(fonts) { _, idx ->
                prefs.edit().putString("pref_font_style", fonts[idx]).apply()
                syncKeyboard()
                Toast.makeText(this, "Font: ${fonts[idx]}", Toast.LENGTH_SHORT).show()
            }.show()
    }

    private fun miniRow(keys: List<String>, stroke: String): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            keys.forEachIndexed { i, k ->
                addView(miniCell(k, stroke, 1f).apply {
                    if (i > 0) (layoutParams as? ViewGroup.MarginLayoutParams)?.leftMargin = dp(2)
                })
            }
        }
    }

    private fun miniCell(label: String, stroke: String, weight: Float): TextView {
        return TextView(this).apply {
            text = label; setTextColor(Color.WHITE); textSize = 9f; typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER; setPadding(dp(1), dp(4), dp(1), dp(4))
            background = box("#190409", stroke, dp(6).toFloat(), dp(1))
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, weight)
        }
    }

    private fun heading(txt: String) = TextView(this).apply {
        text = txt; setTextColor(Color.WHITE); textSize = 14f; typeface = Typeface.DEFAULT_BOLD
        setPadding(dp(2), dp(10), dp(2), dp(6))
    }

    private fun bottomNav(active: String, stroke: String) = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(6), dp(4), dp(6), dp(4))
        setBackgroundColor(Color.parseColor("#090204"))
        listOf("🏠" to "Home", "⌨" to "Keyboard", "🎨" to "Studio", "🛒" to "Store", "👤" to "Profile").forEachIndexed { i, (ic, name) ->
            val sel = name == active
            val cell = LinearLayout(this@StudioActivity).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                if (sel) background = box("#2B060D", stroke, dp(12).toFloat(), dp(2))
                setOnClickListener {
                    when (name) {
                        "Home" -> { startActivity(Intent(this@StudioActivity, MainActivity::class.java)); finish() }
                        "Keyboard" -> openSection("keyboard")
                        "Studio" -> startActivity(Intent(this@StudioActivity, RgbStudioActivity::class.java))
                        "Store" -> openSection("store")
                        "Profile" -> startActivity(Intent(this@StudioActivity, UserProfileActivity::class.java))
                    }
                }
            }
            cell.addView(TextView(this@StudioActivity).apply { text = ic; textSize = 13f; gravity = Gravity.CENTER })
            cell.addView(TextView(this@StudioActivity).apply {
                text = name
                setTextColor(if (sel) Color.WHITE else Color.LTGRAY)
                textSize = 9.5f; gravity = Gravity.CENTER
            })
            addView(cell, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f).apply {
                if (i > 0) leftMargin = dp(4)
            })
        }
    }

    private fun syncKeyboard() {
        try {
            sendBroadcast(Intent("com.shadow.kb.ACTION_SYNC_PREFS").apply { setPackage(packageName) })
        } catch (_: Exception) {
        }
    }

    private fun safeAccent(): String {
        val raw = prefs.getString("pref_rgb_accent_hex", "#FF2A3C") ?: "#FF2A3C"
        return try { Color.parseColor(raw); raw } catch (_: Exception) { "#FF2A3C" }
    }

    private fun dp(v: Int) = Math.round(v * resources.displayMetrics.density)
    private fun box(fill: String, stroke: String, r: Float, w: Int) = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE; cornerRadius = r
        setColor(Color.parseColor(fill)); setStroke(w, Color.parseColor(stroke))
    }
    private fun circle(stroke: String, fill: String, w: Int) = GradientDrawable().apply {
        shape = GradientDrawable.OVAL; setColor(Color.parseColor(fill)); setStroke(w, Color.parseColor(stroke))
    }
}
