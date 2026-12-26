package com.shadow.kb

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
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

class StudioActivity : AppCompatActivity() {

    private val prefs by lazy {
        getSharedPreferences("shadow_kb_prefs", Context.MODE_PRIVATE)
    }

    private var currentSection: String = "keyboard"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        currentSection = intent?.getStringExtra("studio_section") ?: "keyboard"
        showSection(currentSection)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        currentSection = intent.getStringExtra("studio_section") ?: "keyboard"
        showSection(currentSection)
    }

    private fun showSection(sec: String) {
        currentSection = sec
        if (sec == "store") {
            buildStoreView()
        } else {
            buildKeyboardView()
        }
    }

    private fun buildKeyboardView() {
        val stroke = "#FF2A3C"
        val mode = prefs.getString("pref_layout_mode", "Normal") ?: "Normal"
        val kbH = prefs.getInt("pref_kb_height", 45)
        val keyS = prefs.getInt("pref_key_size", 60)
        val langMode = prefs.getString("pref_input_mode", "sinhala") ?: "sinhala"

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

        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        top.addView(Button(this).apply {
            text = "<"
            setTextColor(Color.WHITE)
            background = card(stroke, "#190409", dp(20).toFloat(), dp(2))
            setOnClickListener { finish() }
        }, LinearLayout.LayoutParams(dp(40), dp(40)))
        top.addView(TextView(this).apply {
            text = "KEYBOARD SETTINGS"
            setTextColor(Color.WHITE)
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        root.addView(top)

        // Layout Modes
        root.addView(lbl("Layout Mode"))
        val mRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf("Normal", "One-Hand", "Floating", "Split", "Gaming").forEachIndexed { idx, m ->
            val active = m == mode
            mRow.addView(Button(this).apply {
                text = m
                setTextColor(Color.WHITE)
                textSize = 9.5f
                typeface = Typeface.DEFAULT_BOLD
                minWidth = 0; minimumWidth = 0
                setPadding(dp(2), dp(2), dp(2), dp(2))
                background = card(if (active) "#FF2A3C" else "#6B1622", "#140307", dp(10).toFloat(), dp(2))
                setOnClickListener {
                    prefs.edit().putString("pref_layout_mode", m).apply()
                    syncKb()
                    buildKeyboardView()
                }
            }, LinearLayout.LayoutParams(0, dp(38), 1f).apply {
                if (idx > 0) leftMargin = dp(4)
            })
        }
        root.addView(mRow)

        // Height & Key Size Sliders
        val sBox = panel(stroke)
        sBox.addView(TextView(this).apply {
            text = "Keyboard Height: $kbH%"
            setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
        })
        sBox.addView(SeekBar(this).apply {
            max = 100; progress = kbH
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, p: Int, u: Boolean) {
                    if (u) prefs.edit().putInt("pref_kb_height", p).apply()
                }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) { syncKb(); buildKeyboardView() }
            })
        })
        sBox.addView(TextView(this).apply {
            text = "Key Size: $keyS%"
            setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
        })
        sBox.addView(SeekBar(this).apply {
            max = 100; progress = keyS
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, p: Int, u: Boolean) {
                    if (u) prefs.edit().putInt("pref_key_size", p).apply()
                }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) { syncKb(); buildKeyboardView() }
            })
        })
        root.addView(sBox, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(10)
        })

        // Switches
        val swBox = panel(stroke)
        listOf(
            Triple("Number Row", "pref_show_number_row", true),
            Triple("Auto Correct", "pref_auto_correct", true),
            Triple("Word Prediction", "pref_word_prediction", true),
            Triple("Key Sound", "pref_sound_effects", true),
            Triple("Incognito Mode", "pref_incognito_mode", false)
        ).forEach { (title, key, def) ->
            val r = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(8), dp(6), dp(8), dp(6))
            }
            r.addView(TextView(this).apply {
                text = title; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            r.addView(Switch(this).apply {
                isChecked = prefs.getBoolean(key, def)
                setOnCheckedChangeListener { _, checked ->
                    prefs.edit().putBoolean(key, checked).apply()
                    syncKb()
                }
            })
            swBox.addView(r)
        }
        root.addView(swBox, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(10)
        })

        // Language Mode Buttons
        root.addView(lbl("Language Mode"))
        val lRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf("sinhala" to "සිංහල", "english" to "English", "singlish" to "Singlish").forEachIndexed { idx, (code, label) ->
            val sel = code == langMode
            lRow.addView(Button(this).apply {
                text = label
                setTextColor(Color.WHITE)
                typeface = Typeface.DEFAULT_BOLD
                minWidth = 0; minimumWidth = 0
                background = card(if (sel) "#FF2A3C" else "#6B1622", "#140307", dp(10).toFloat(), dp(2))
                setOnClickListener {
                    prefs.edit()
                        .putString("pref_input_mode", code)
                        .putBoolean("pref_sinhala_mode", code != "english")
                        .apply()
                    syncKb()
                    buildKeyboardView()
                }
            }, LinearLayout.LayoutParams(0, dp(40), 1f).apply {
                if (idx > 0) leftMargin = dp(6)
            })
        }
        root.addView(lRow)

        scroll.addView(root)
        outer.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        outer.addView(nav("Keyboard", stroke), LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(58)))
        setContentView(outer)
    }

    private fun buildStoreView() {
        val stroke = "#FF2A3C"
        var coins = prefs.getInt("pref_coins", 12450)
        val activeTheme = prefs.getString("pref_active_theme_name", "Neon Red") ?: "Neon Red"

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

        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        top.addView(Button(this).apply {
            text = "<"
            setTextColor(Color.WHITE)
            background = card(stroke, "#190409", dp(20).toFloat(), dp(2))
            setOnClickListener { finish() }
        }, LinearLayout.LayoutParams(dp(40), dp(40)))
        top.addView(TextView(this).apply {
            text = "STORE • THEMES & PRO"
            setTextColor(Color.WHITE)
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        root.addView(top)

        val coinBox = panel(stroke)
        val cRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        cRow.addView(TextView(this).apply {
            text = "🪙 $coins Coins"
            setTextColor(Color.WHITE); textSize = 16f; typeface = Typeface.DEFAULT_BOLD
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        cRow.addView(Button(this).apply {
            text = "+ 250"
            setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
            background = card("#D4A017", "#2A1803", dp(10).toFloat(), dp(1))
            setOnClickListener {
                coins += 250
                prefs.edit().putInt("pref_coins", coins).apply()
                buildStoreView()
            }
        }, LinearLayout.LayoutParams(dp(72), dp(36)))
        coinBox.addView(cRow)
        root.addView(coinBox, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(10)
        })

        listOf(
            Triple("Neon Red", "FREE", "#FF2A3C"),
            Triple("Cyber Blue", "500 coins", "#00B0FF"),
            Triple("Galaxy Purple", "800 coins", "#AA00FF"),
            Triple("Gold Legend", "PRO", "#FFD166"),
            Triple("Ice Crystal", "FREE", "#80D8FF"),
            Triple("Fire Dragon", "1000 coins", "#FF6D00")
        ).forEach { (tName, price, hex) ->
            val isAct = tName == activeTheme
            val itemBox = panel(if (isAct) "#00E676" else stroke)
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            col.addView(TextView(this).apply {
                text = "⌨ $tName"
                setTextColor(Color.parseColor(hex)); textSize = 14f; typeface = Typeface.DEFAULT_BOLD
            })
            col.addView(TextView(this).apply {
                text = if (isAct) "ACTIVE • $price" else price
                setTextColor(Color.LTGRAY); textSize = 10f
            })
            row.addView(col, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            row.addView(Button(this).apply {
                text = if (price == "FREE") "Apply" else "Unlock"
                setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD
                background = card("#FF2A3C", "#4A0712", dp(10).toFloat(), dp(1))
                setOnClickListener {
                    prefs.edit()
                        .putString("pref_active_theme_name", tName)
                        .putString("pref_rgb_accent_hex", hex)
                        .apply()
                    syncKb()
                    Toast.makeText(this@StudioActivity, "Applied $tName", Toast.LENGTH_SHORT).show()
                    buildStoreView()
                }
            }, LinearLayout.LayoutParams(dp(84), dp(36)))
            itemBox.addView(row)
            root.addView(itemBox, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(8)
            })
        }

        scroll.addView(root)
        outer.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        outer.addView(nav("Store", stroke), LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(58)))
        setContentView(outer)
    }

    private fun lbl(textStr: String) = TextView(this).apply {
        text = textStr
        setTextColor(Color.WHITE); textSize = 13f; typeface = Typeface.DEFAULT_BOLD
        setPadding(dp(2), dp(10), dp(2), dp(6))
    }

    private fun panel(stroke: String) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(10), dp(8), dp(10), dp(8))
        background = card(stroke, "#130206", dp(14).toFloat(), dp(2))
    }

    private fun nav(active: String, stroke: String) = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(6), dp(4), dp(6), dp(4))
        setBackgroundColor(Color.parseColor("#090204"))
        listOf("🏠" to "Home", "⌨" to "Keyboard", "🎨" to "Studio", "🛒" to "Store", "👤" to "Profile").forEachIndexed { i, (ic, name) ->
            val sel = name == active
            val cell = LinearLayout(this@StudioActivity).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                if (sel) background = card(stroke, "#2B060D", dp(12).toFloat(), dp(2))
                setOnClickListener {
                    when (name) {
                        "Home" -> { startActivity(Intent(this@StudioActivity, MainActivity::class.java)); finish() }
                        "Keyboard" -> showSection("keyboard")
                        "Studio" -> startActivity(Intent(this@StudioActivity, RgbStudioActivity::class.java))
                        "Store" -> showSection("store")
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

    private fun syncKb() {
        try {
            sendBroadcast(Intent("com.shadow.kb.ACTION_SYNC_PREFS").apply { setPackage(packageName) })
        } catch (_: Exception) {
        }
    }

    private fun dp(v: Int) = Math.round(v * resources.displayMetrics.density)
    private fun card(stroke: String, fill: String, r: Float, w: Int) = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE; cornerRadius = r
        setColor(Color.parseColor(fill)); setStroke(w, Color.parseColor(stroke))
    }
}
