package com.shadow.kb

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class RgbStudioActivity : AppCompatActivity() {

    private val prefs by lazy {
        getSharedPreferences("shadow_kb_prefs", Context.MODE_PRIVATE)
    }

    private val effects = listOf(
        "Breathing" to "〰",
        "Strobing" to "☀",
        "Color Cycle" to "🌈",
        "Static" to "▢",
        "Wave" to "∿",
        "Fire" to "🔥",
        "Thunder" to "⚡",
        "Ghost" to "👻"
    )

    private val paletteHexes = listOf(
        "#FF1E2D", "#FF7A00", "#FFD600", "#00E676",
        "#00E5FF", "#2979FF", "#AA00FF", "#FF2A85", "#FF4081"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        renderRgbStudio()
    }

    private fun renderRgbStudio() {
        val currentEffect = prefs.getString("pref_rgb_mode", "Color Cycle") ?: "Color Cycle"
        val accentHex = safeHex(prefs.getString("pref_rgb_accent_hex", "#FF1E2D"))
        val brightness = prefs.getInt("pref_rgb_brightness", 85)
        val speed = prefs.getInt("pref_rgb_speed", 75)

        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#060103"))
            isFillViewport = true
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(14), dp(14), dp(22))
        }

        // Top Bar: Back + RGB Studio (Create • Customize • Experience) + Crown
        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        topBar.addView(Button(this).apply {
            text = "<"
            setTextColor(Color.WHITE)
            textSize = spScale(15f)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#190409"))
                setStroke(3, Color.parseColor(accentHex))
            }
            setOnClickListener { finish() }
        }, LinearLayout.LayoutParams(dp(44), dp(44)))

        val headCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }
        headCol.addView(TextView(this).apply {
            text = "RGB Studio"
            setTextColor(Color.WHITE)
            textSize = spScale(19f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        })
        headCol.addView(TextView(this).apply {
            text = "Create • Customize • Experience"
            setTextColor(Color.LTGRAY)
            textSize = spScale(9.5f)
            gravity = Gravity.CENTER
        })
        topBar.addView(headCol, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        topBar.addView(TextView(this).apply {
            text = "👑"
            textSize = spScale(19f)
            gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(dp(44), dp(44)))
        root.addView(topBar)

        // Live Keyboard Preview Box
        val kbBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(8, 10, 8, 10)
            background = cardBg(accentHex, "#120206", 20f, 3)
        }
        kbBox.addView(miniRow(listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"), accentHex))
        kbBox.addView(miniRow(listOf("Q", "W", "E", "R", "T", "Y", "U", "I", "O", "P"), accentHex).apply {
            (layoutParams as? ViewGroup.MarginLayoutParams)?.topMargin = 4
        })
        kbBox.addView(miniRow(listOf("A", "S", "D", "F", "G", "H", "J", "K", "L"), accentHex).apply {
            (layoutParams as? ViewGroup.MarginLayoutParams)?.topMargin = 4
        })
        kbBox.addView(miniRow(listOf("⇧", "Z", "X", "C", "V", "B", "N", "M", "⌫"), accentHex).apply {
            (layoutParams as? ViewGroup.MarginLayoutParams)?.topMargin = 4
        })
        val botRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        botRow.addView(miniCell("?123", accentHex, 0.9f))
        botRow.addView(miniCell("😊", accentHex, 0.7f))
        botRow.addView(miniCell("Space", accentHex, 2.8f))
        botRow.addView(miniCell(".", accentHex, 0.6f))
        botRow.addView(miniCell("↵", "#FF2A3C", 0.9f))
        kbBox.addView(botRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = 4
        })
        root.addView(kbBox, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = 10
        })

        // 4x2 RGB Effect Cards
        for (rowIdx in 0..1) {
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            for (colIdx in 0..3) {
                val (effName, effIcon) = effects[rowIdx * 4 + colIdx]
                val selected = effName == currentEffect
                val effCard = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    setPadding(6, 10, 6, 10)
                    background = cardBg(
                        if (selected) "#FF2A3C" else "#6B1622",
                        if (selected) "#2D060E" else "#150408",
                        14f,
                        if (selected) 3 else 2
                    )
                    setOnClickListener {
                        prefs.edit().putString("pref_rgb_mode", effName).apply()
                        syncToKeyboard()
                        renderRgbStudio()
                    }
                }
                effCard.addView(TextView(this).apply {
                    text = effIcon
                    textSize = spScale(15f)
                    gravity = Gravity.CENTER
                })
                effCard.addView(TextView(this).apply {
                    text = effName
                    setTextColor(Color.WHITE)
                    textSize = spScale(9.5f)
                    typeface = Typeface.DEFAULT_BOLD
                    gravity = Gravity.CENTER
                })
                row.addView(effCard, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    if (colIdx > 0) leftMargin = 6
                })
            }
            root.addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = 8
            })
        }

        // Color Swatches Strip
        val swatchRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(8, 8, 8, 8)
            background = cardBg("#6B1622", "#140307", 16f, 2)
        }
        paletteHexes.forEachIndexed { idx, hex ->
            val dot = Button(this).apply {
                text = if (hex.equals(accentHex, true)) "✓" else ""
                setTextColor(Color.WHITE)
                textSize = spScale(10.5f)
                minWidth = 0
                minimumWidth = 0
                setPadding(0, 0, 0, 0)
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(Color.parseColor(hex))
                    setStroke(if (hex.equals(accentHex, true)) 3 else 1, Color.WHITE)
                }
                setOnClickListener {
                    prefs.edit().putString("pref_rgb_accent_hex", hex).apply()
                    syncToKeyboard()
                    renderRgbStudio()
                }
            }
            swatchRow.addView(dot, LinearLayout.LayoutParams(dp(30), dp(30)).apply {
                if (idx > 0) leftMargin = 6
            })
        }
        root.addView(swatchRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = 10
        })

        // Brightness & Animation Speed Sliders
        root.addView(TextView(this).apply {
            text = "☀ Brightness: $brightness%"
            setTextColor(Color.WHITE)
            textSize = spScale(11.5f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(2, 10, 2, 2)
        })
        root.addView(SeekBar(this).apply {
            max = 100
            progress = brightness
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                    if (fromUser) prefs.edit().putInt("pref_rgb_brightness", p).apply()
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {
                    syncToKeyboard()
                    renderRgbStudio()
                }
            })
        })

        root.addView(TextView(this).apply {
            text = "🕒 Animation Speed: $speed%"
            setTextColor(Color.WHITE)
            textSize = spScale(11.5f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(2, 4, 2, 2)
        })
        root.addView(SeekBar(this).apply {
            max = 100
            progress = speed
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                    if (fromUser) prefs.edit().putInt("pref_rgb_speed", p).apply()
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {
                    syncToKeyboard()
                    renderRgbStudio()
                }
            })
        })

        // Toggle Switches matching screenshot
        data class ToggleSpec(
            val icon: String,
            val title: String,
            val subtitle: String,
            val prefKey: String,
            val defaultVal: Boolean
        )
        val toggleSpecs = listOf(
            ToggleSpec("⊞", "Per-Key Lighting", "Customize individual keys", "pref_per_key_lighting", true),
            ToggleSpec("🎵", "Sound Effects", "Play key sounds", "pref_sound_effects", true),
            ToggleSpec("📳", "Haptic Feedback", "Vibrate on key press", "pref_haptic_feedback", true),
            ToggleSpec("🚀", "X-Mode (Low Latency)", "Ultra fast response", "pref_x_mode", true),
            ToggleSpec("🍃", "Battery Saver", "Reduce power usage", "pref_battery_saver", false)
        )
        toggleSpecs.forEach { spec ->
            val ic = spec.icon
            val pair = spec.title to spec.subtitle
            val key = spec.prefKey
            val defVal = spec.defaultVal
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(12, 8, 12, 8)
                background = cardBg("#6B1622", "#140307", 14f, 2)
            }
            card.addView(TextView(this).apply {
                text = ic
                textSize = spScale(15f)
                setPadding(0, 0, 10, 0)
            })
            val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            col.addView(TextView(this).apply {
                text = pair.first
                setTextColor(Color.WHITE)
                textSize = spScale(11.5f)
                typeface = Typeface.DEFAULT_BOLD
            })
            col.addView(TextView(this).apply {
                text = pair.second
                setTextColor(Color.LTGRAY)
                textSize = spScale(9.5f)
            })
            card.addView(col, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            card.addView(Switch(this).apply {
                isChecked = prefs.getBoolean(key, defVal)
                setOnCheckedChangeListener { _, checked ->
                    prefs.edit().putBoolean(key, checked).apply()
                    syncToKeyboard()
                }
            })
            root.addView(card, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = 8
            })
        }

        // Save Preset + Apply to Keyboard Buttons
        val actionRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        actionRow.addView(Button(this).apply {
            text = "💾 Save Preset"
            setTextColor(Color.WHITE)
            textSize = spScale(11.5f)
            typeface = Typeface.DEFAULT_BOLD
            background = cardBg("#8A1C2A", "#190409", 14f, 2)
            setOnClickListener {
                syncToKeyboard()
                Toast.makeText(this@RgbStudioActivity, "RGB Preset Saved", Toast.LENGTH_SHORT).show()
            }
        }, LinearLayout.LayoutParams(0, dp(46), 1f).apply { rightMargin = 8 })

        actionRow.addView(Button(this).apply {
            text = "✓ Apply to Keyboard"
            setTextColor(Color.WHITE)
            textSize = spScale(11.5f)
            typeface = Typeface.DEFAULT_BOLD
            background = cardBg("#FF2A3C", "#8E0D1B", 14f, 2)
            setOnClickListener {
                prefs.edit().putString("pref_active_studio_tab", "RGB Studio").apply()
                syncToKeyboard()
                Toast.makeText(this@RgbStudioActivity, "Applied to Shadow Keyboard", Toast.LENGTH_SHORT).show()
            }
        }, LinearLayout.LayoutParams(0, dp(46), 1.25f))
        root.addView(actionRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = 12
        })

        // Bottom Navigation Bar
        val bottomBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(6, 8, 6, 8)
            background = cardBg("#6B1622", "#110205", 18f, 2)
        }
        listOf("🏠" to "Home", "⌨" to "Keyboard", "🎨" to "Studio", "🛒" to "Store", "👤" to "Profile").forEachIndexed { i, (ic, lbl) ->
            val sel = lbl == "Studio"
            val cell = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(4, 6, 4, 6)
                if (sel) background = cardBg(accentHex, "#2B060D", 14f, 2)
                setOnClickListener {
                    when (lbl) {
                        "Home" -> {
                            startActivity(Intent(this@RgbStudioActivity, MainActivity::class.java))
                            finish()
                        }
                        "Keyboard" -> {
                            try {
                                val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                                imm?.showInputMethodPicker()
                            } catch (_: Exception) {
                            }
                        }
                        "Studio" -> renderRgbStudio()
                        "Store" -> startActivity(Intent(this@RgbStudioActivity, StudioActivity::class.java))
                        "Profile" -> startActivity(Intent(this@RgbStudioActivity, UserProfileActivity::class.java))
                    }
                }
            }
            cell.addView(TextView(this).apply {
                text = ic
                textSize = spScale(12.5f)
                gravity = Gravity.CENTER
            })
            cell.addView(TextView(this).apply {
                text = lbl
                setTextColor(if (sel) Color.WHITE else Color.LTGRAY)
                textSize = spScale(9.5f)
                typeface = if (sel) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                gravity = Gravity.CENTER
            })
            bottomBar.addView(cell, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                if (i > 0) leftMargin = 4
            })
        }
        root.addView(bottomBar, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = 12
        })

        scroll.addView(root)
        setContentView(scroll)
    }

    private fun miniRow(keys: List<String>, strokeHex: String): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            keys.forEachIndexed { idx, k ->
                addView(miniCell(k, strokeHex, 1f).apply {
                    if (idx > 0) (layoutParams as? ViewGroup.MarginLayoutParams)?.leftMargin = 3
                })
            }
        }
    }

    private fun miniCell(label: String, strokeHex: String, weight: Float): TextView {
        return TextView(this).apply {
            text = label
            setTextColor(Color.WHITE)
            textSize = spScale(9.5f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(2, 6, 2, 6)
            background = cardBg(strokeHex, "#190409", 6f, 2)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, weight)
        }
    }

    private fun syncToKeyboard() {
        try {
            sendBroadcast(Intent("com.shadow.kb.ACTION_SYNC_PREFS").apply {
                setPackage(packageName)
            })
        } catch (_: Exception) {
        }
    }

    private fun safeHex(raw: String?): String {
        val c = raw ?: "#FF1E2D"
        return try {
            Color.parseColor(c)
            c
        } catch (_: Exception) {
            "#FF1E2D"
        }
    }

    private fun cardBg(strokeHex: String, fillHex: String, radius: Float, strokeW: Int): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radius
            setColor(Color.parseColor(fillHex))
            setStroke(strokeW, Color.parseColor(strokeHex))
        }
    }
    private fun dp(value: Int): Int {
        val density = resources.displayMetrics.density
        val widthDp = resources.configuration.screenWidthDp.coerceAtLeast(320)
        val scaleFactor = (widthDp / 390f).coerceIn(0.82f, 1.35f)
        return Math.round(value * density * scaleFactor)
    }

    private fun spScale(baseSp: Float): Float {
        val widthDp = resources.configuration.screenWidthDp.coerceAtLeast(320)
        val scaleFactor = (widthDp / 390f).coerceIn(0.85f, 1.25f)
        return baseSp * scaleFactor
    }
}
