package com.shadow.kb

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class StudioActivity : AppCompatActivity() {

    private val prefs by lazy {
        getSharedPreferences("shadow_kb_prefs", Context.MODE_PRIVATE)
    }

    private val swatches = listOf(
        "#FF1E2D", "#FF6D00", "#FFD600", "#00E676",
        "#00B0FF", "#2979FF", "#AA00FF", "#FF1744"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        renderStudioScreen()
    }

    private fun renderStudioScreen() {
        val brightness = prefs.getInt("pref_rgb_brightness", 100)
        val speed = prefs.getInt("pref_rgb_speed", 75)
        val effect = prefs.getString("pref_rgb_mode", "Rainbow Wave") ?: "Rainbow Wave"
        val direction = prefs.getString("pref_rgb_direction", "Auto") ?: "Auto"
        val accentHex = prefs.getString("pref_rgb_accent_hex", "#FF2A3C") ?: "#FF2A3C"

        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#060103"))
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 16, 16, 28)
        }

        // Top Bar: Back + SHADOW KEYBOARD (TYPE LIKE A LEGEND) + Settings
        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        topBar.addView(
            iconCircleButton("<", accentHex, "#190409") { finish() },
            LinearLayout.LayoutParams(92, 92)
        )

        val titleBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }
        titleBox.addView(TextView(this).apply {
            text = "SHADOW KEYBOARD"
            setTextColor(Color.parseColor("#FF2A3C"))
            textSize = 20f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        })
        titleBox.addView(TextView(this).apply {
            text = "TYPE LIKE A LEGEND"
            setTextColor(Color.LTGRAY)
            textSize = 10f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        })
        topBar.addView(titleBox, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        topBar.addView(
            iconCircleButton("⚙", accentHex, "#190409") {
                try {
                    startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
                } catch (_: Exception) {
                    Toast.makeText(this, "Settings unavailable", Toast.LENGTH_SHORT).show()
                }
            },
            LinearLayout.LayoutParams(92, 92)
        )
        root.addView(topBar)

        // Studio Hero Banner + Right Badge ("Your Creativity Without Limits!")
        val heroRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val studioBanner = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(14, 12, 14, 12)
            background = neonCard("#9D4EDD", "#190729", 18f)
        }
        studioBanner.addView(TextView(this).apply {
            text = "🎨 STUDIO"
            setTextColor(Color.WHITE)
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
        })
        studioBanner.addView(TextView(this).apply {
            text = "Create • Customize • Express"
            setTextColor(Color.parseColor("#E0C3FC"))
            textSize = 11f
        })

        val creativityBadge = TextView(this).apply {
            text = "Your Creativity\nWithout Limits!"
            setTextColor(Color.WHITE)
            textSize = 11f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(10, 12, 10, 12)
            background = neonCard("#FF2A3C", "#22040A", 16f)
        }

        heroRow.addView(
            studioBanner,
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.3f).apply { rightMargin = 8 }
        )
        heroRow.addView(
            creativityBadge,
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.9f)
        )
        root.addView(
            heroRow,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = 12
            }
        )

        // Quick Tabs Row: RGB Studio | Theme Creator | Wallpaper | More Tools
        val quickTabs = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        val tabDefs = listOf(
            "RGB Studio" to "🌈",
            "Theme Creator" to "🎨",
            "Wallpaper" to "🖼",
            "More Tools" to "⊞"
        )
        tabDefs.forEachIndexed { idx, (label, emo) ->
            val tab = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(6, 10, 6, 10)
                background = neonCard(if (idx == 0) "#FF2A3C" else "#5A1824", "#150408", 14f)
                setOnClickListener { handleQuickTab(label) }
            }
            tab.addView(TextView(this).apply {
                text = emo
                textSize = 14f
                gravity = Gravity.CENTER
            })
            tab.addView(TextView(this).apply {
                text = label
                setTextColor(Color.WHITE)
                textSize = 10f
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
            })
            quickTabs.addView(
                tab,
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    if (idx > 0) leftMargin = 6
                }
            )
        }
        root.addView(
            quickTabs,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = 12
            }
        )

        // Middle Split: Left RGB Keyboard Preview + Right RGB Effect Controls
        val midSplit = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        val kbPreviewBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(8, 10, 8, 10)
            background = neonCard("#FF2A3C", "#0D0414", 18f)
        }
        val numRow = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
        val row1 = listOf("Q", "W", "E", "R", "T", "Y", "U", "I", "O", "P")
        val row2 = listOf("A", "S", "D", "F", "G", "H", "J", "K", "L")
        val row3 = listOf("⇧", "Z", "X", "C", "V", "B", "N", "M", "⌫")

        kbPreviewBox.addView(buildKeyStrip(numRow, accentHex))
        kbPreviewBox.addView(buildKeyStrip(row1, accentHex).apply {
            (layoutParams as? ViewGroup.MarginLayoutParams)?.topMargin = 4
        })
        kbPreviewBox.addView(buildKeyStrip(row2, accentHex).apply {
            (layoutParams as? ViewGroup.MarginLayoutParams)?.topMargin = 4
        })
        kbPreviewBox.addView(buildKeyStrip(row3, accentHex).apply {
            (layoutParams as? ViewGroup.MarginLayoutParams)?.topMargin = 4
        })

        val bottomKeyRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        bottomKeyRow.addView(miniKey("?123", accentHex, 0.85f))
        bottomKeyRow.addView(miniKey("😊", accentHex, 0.65f))
        bottomKeyRow.addView(miniKey(",", accentHex, 0.55f))
        bottomKeyRow.addView(miniKey("Shadow Keyboard", accentHex, 2.2f))
        bottomKeyRow.addView(miniKey(".", accentHex, 0.55f))
        bottomKeyRow.addView(miniKey("↵", accentHex, 0.8f))
        kbPreviewBox.addView(
            bottomKeyRow,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = 4
            }
        )

        val rightPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(10, 10, 10, 10)
            background = neonCard("#FF2A3C", "#130408", 18f)
        }
        rightPanel.addView(TextView(this).apply {
            text = "⚡ RGB Effect"
            setTextColor(Color.parseColor("#FFD600"))
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
        })
        rightPanel.addView(Button(this).apply {
            text = "🌈 $effect ▾"
            setTextColor(Color.WHITE)
            textSize = 10f
            background = neonCard("#7B2CBF", "#1D0733", 10f)
            setOnClickListener {
                showOptionPicker("RGB Effect", "pref_rgb_mode", listOf("Rainbow Wave", "Breathing", "Neon Pulse", "Static Glow"))
            }
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 66).apply { topMargin = 6 })

        rightPanel.addView(TextView(this).apply {
            text = "☀ Brightness        $brightness%"
            setTextColor(Color.WHITE)
            textSize = 10f
            setPadding(0, 8, 0, 2)
        })
        val sbBright = SeekBar(this).apply {
            max = 100
            progress = brightness
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, value: Int, fromUser: Boolean) {
                    if (fromUser) prefs.edit().putInt("pref_rgb_brightness", value).apply()
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {
                    syncPrefsToKeyboard()
                    renderStudioScreen()
                }
            })
        }
        rightPanel.addView(sbBright)

        rightPanel.addView(TextView(this).apply {
            text = "🕒 Speed                 $speed%"
            setTextColor(Color.WHITE)
            textSize = 10f
            setPadding(0, 4, 0, 2)
        })
        val sbSpeed = SeekBar(this).apply {
            max = 100
            progress = speed
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, value: Int, fromUser: Boolean) {
                    if (fromUser) prefs.edit().putInt("pref_rgb_speed", value).apply()
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {
                    syncPrefsToKeyboard()
                    renderStudioScreen()
                }
            })
        }
        rightPanel.addView(sbSpeed)

        rightPanel.addView(Button(this).apply {
            text = "⟳ Direction    $direction ▾"
            setTextColor(Color.WHITE)
            textSize = 10f
            background = neonCard("#FF2A3C", "#23050B", 10f)
            setOnClickListener {
                showOptionPicker("Direction", "pref_rgb_direction", listOf("Auto", "Left → Right", "Right ← Left", "Center Out"))
            }
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 62).apply { topMargin = 8 })

        midSplit.addView(
            kbPreviewBox,
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.35f).apply { rightMargin = 8 }
        )
        midSplit.addView(
            rightPanel,
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.95f)
        )
        root.addView(
            midSplit,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = 12
            }
        )

        // Color Swatches Row + Save Profile Button
        val swatchSaveRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val swatchStrip = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(8, 8, 8, 8)
            background = neonCard("#5A1824", "#140407", 14f)
        }
        swatches.forEach { hex ->
            val dot = View(this).apply {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(Color.parseColor(hex))
                    setStroke(if (hex.equals(accentHex, true)) 4 else 1, Color.WHITE)
                }
                setOnClickListener {
                    prefs.edit().putString("pref_rgb_accent_hex", hex).apply()
                    syncPrefsToKeyboard()
                    renderStudioScreen()
                }
            }
            swatchStrip.addView(dot, LinearLayout.LayoutParams(34, 34).apply { rightMargin = 6 })
        }

        val btnSaveProfile = Button(this).apply {
            text = "💾 Save Profile"
            setTextColor(Color.WHITE)
            textSize = 11f
            typeface = Typeface.DEFAULT_BOLD
            background = neonCard("#FF2A3C", "#25050C", 14f)
            setOnClickListener {
                syncPrefsToKeyboard()
                Toast.makeText(this@StudioActivity, "RGB Profile Saved", Toast.LENGTH_SHORT).show()
            }
        }

        swatchSaveRow.addView(
            swatchStrip,
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.3f).apply { rightMargin = 8 }
        )
        swatchSaveRow.addView(
            btnSaveProfile,
            LinearLayout.LayoutParams(0, 76, 0.85f)
        )
        root.addView(
            swatchSaveRow,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = 10
            }
        )

        // 2-Column Studio Feature Grid
        val pairs = listOf(
            Triple("🎨", "Theme Creator", "Create Your Own Theme") to Triple("🖼", "Wallpaper Studio", "Add Your Photos"),
            Triple("🔊", "Sound Studio", "Set Typing Sounds") to Triple("Aa", "Font Studio", "Choose Cool Fonts"),
            Triple("😊", "Emoji Studio", "Custom Emojis & Stickers") to Triple("⊞", "Toolbar Editor", "Customize Toolbar")
        )
        pairs.forEach { (leftItem, rightItem) ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
            }
            row.addView(
                featureCard(leftItem.first, leftItem.second, leftItem.third),
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { rightMargin = 6 }
            )
            row.addView(
                featureCard(rightItem.first, rightItem.second, rightItem.third),
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { leftMargin = 6 }
            )
            root.addView(
                row,
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = 10
                }
            )
        }

        // Live Preview Bar ("See Your Changes Instantly!" + "Preview Now >")
        val previewBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(14, 12, 14, 12)
            background = neonCard("#FF2A3C", "#21050B", 18f)
        }
        val previewTextCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        previewTextCol.addView(TextView(this).apply {
            text = "👁 Live Preview"
            setTextColor(Color.WHITE)
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
        })
        previewTextCol.addView(TextView(this).apply {
            text = "See Your Changes Instantly!"
            setTextColor(Color.LTGRAY)
            textSize = 11f
        })
        previewBar.addView(previewTextCol, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        previewBar.addView(Button(this).apply {
            text = "Preview Now >"
            setTextColor(Color.WHITE)
            textSize = 11f
            typeface = Typeface.DEFAULT_BOLD
            background = neonCard("#FF2A3C", "#380712", 14f)
            setOnClickListener {
                syncPrefsToKeyboard()
                Toast.makeText(this@StudioActivity, "Live preview active ($effect • $brightness%)", Toast.LENGTH_SHORT).show()
            }
        })
        root.addView(
            previewBar,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = 12
            }
        )

        // Tagline Banner: "Design. Type. Enjoy."
        root.addView(TextView(this).apply {
            text = "👑 Design. Type. Enjoy."
            setTextColor(Color.parseColor("#FFB703"))
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(0, 14, 0, 10)
        })

        // Bottom Navigation: Home | Studio | Store | Profile
        val bottomNav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(8, 10, 8, 10)
            background = neonCard("#5A1824", "#120306", 18f)
        }
        val navItems = listOf(
            "🏠" to "Home",
            "🎨" to "Studio",
            "🛒" to "Store",
            "👤" to "Profile"
        )
        navItems.forEachIndexed { idx, (ic, lbl) ->
            val selected = lbl == "Studio"
            val itemBox = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(6, 6, 6, 6)
                if (selected) {
                    background = neonCard("#9D4EDD", "#260B3D", 14f)
                }
                setOnClickListener {
                    when (lbl) {
                        "Home" -> {
                            startActivity(Intent(this@StudioActivity, MainActivity::class.java))
                            finish()
                        }
                        "Studio" -> renderStudioScreen()
                        "Store" -> Toast.makeText(this@StudioActivity, "Shadow Store", Toast.LENGTH_SHORT).show()
                        "Profile" -> startActivity(Intent(this@StudioActivity, UserProfileActivity::class.java))
                    }
                }
            }
            itemBox.addView(TextView(this).apply {
                text = ic
                textSize = 14f
                gravity = Gravity.CENTER
            })
            itemBox.addView(TextView(this).apply {
                text = lbl
                setTextColor(if (selected) Color.WHITE else Color.LTGRAY)
                textSize = 11f
                typeface = if (selected) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                gravity = Gravity.CENTER
            })
            bottomNav.addView(
                itemBox,
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    if (idx > 0) leftMargin = 4
                }
            )
        }
        root.addView(
            bottomNav,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = 4
            }
        )

        scroll.addView(root)
        setContentView(scroll)
    }

    private fun buildKeyStrip(keys: List<String>, strokeHex: String): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            keys.forEachIndexed { i, k ->
                addView(
                    miniKey(k, strokeHex, 1f).apply {
                        if (i > 0) (layoutParams as? ViewGroup.MarginLayoutParams)?.leftMargin = 3
                    }
                )
            }
        }
    }

    private fun miniKey(label: String, strokeHex: String, weight: Float): TextView {
        return TextView(this).apply {
            text = label
            setTextColor(Color.WHITE)
            textSize = 10f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(2, 6, 2, 6)
            background = neonCard(strokeHex, "#170624", 6f)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, weight)
        }
    }

    private fun featureCard(iconText: String, title: String, subtitle: String): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(12, 12, 12, 12)
            background = neonCard("#FF2A3C", "#160408", 16f)
            setOnClickListener { handleFeatureClick(title) }

            addView(TextView(this@StudioActivity).apply {
                text = iconText
                setTextColor(Color.parseColor("#00E5FF"))
                textSize = 16f
                typeface = Typeface.DEFAULT_BOLD
                setPadding(0, 0, 8, 0)
            })

            val col = LinearLayout(this@StudioActivity).apply {
                orientation = LinearLayout.VERTICAL
            }
            col.addView(TextView(this@StudioActivity).apply {
                text = title
                setTextColor(Color.WHITE)
                textSize = 12f
                typeface = Typeface.DEFAULT_BOLD
            })
            col.addView(TextView(this@StudioActivity).apply {
                text = subtitle
                setTextColor(Color.LTGRAY)
                textSize = 9f
            })
            addView(col, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

            addView(TextView(this@StudioActivity).apply {
                text = "›"
                setTextColor(Color.WHITE)
                textSize = 18f
            })
        }
    }

    private fun handleQuickTab(tab: String) {
        prefs.edit().putString("pref_active_studio_tab", tab).apply()
        syncPrefsToKeyboard()
        when (tab) {
            "RGB Studio" -> startActivity(Intent(this, RgbStudioActivity::class.java))
            "Theme Creator" -> showOptionPicker("Theme Creator", "pref_theme_id", listOf("Shadow Obsidian", "Crimson Pulse", "Cyber Neon"))
            "Wallpaper" -> showOptionPicker("Wallpaper Studio", "pref_wallpaper_mode", listOf("Obsidian Void", "Red Smoke", "Custom Photo"))
            "More Tools" -> showOptionPicker("More Tools", "pref_gaming_mode_label", listOf("Gaming Mode", "AI Assistant", "Key Scale"))
        }
    }

    private fun handleFeatureClick(title: String) {
        when (title) {
            "Theme Creator" -> showOptionPicker(title, "pref_theme_id", listOf("Shadow Obsidian", "Crimson Pulse", "Cyber Neon"))
            "Wallpaper Studio" -> showOptionPicker(title, "pref_wallpaper_mode", listOf("Obsidian Void", "Red Smoke", "Custom Photo"))
            "Sound Studio" -> showOptionPicker(title, "pref_sound_pack", listOf("Mechanical Click", "Soft Thock", "Cyber Beep", "Silent"))
            "Font Studio" -> showFontCategoryDialog(title)
            "Emoji Studio" -> showOptionPicker(title, "pref_emoji_pack", listOf("Shadow Pack 🔥😎✨", "Gaming Pack 🎮🏆⚡", "Love & Vibe ❤️🖤🌙"))
            "Toolbar Editor" -> {
                val input = EditText(this).apply {
                    setText(prefs.getString("pref_toolbar_order", "Emoji, GIF, Copy, Lang, AI") ?: "")
                }
                AlertDialog.Builder(this)
                    .setTitle(title)
                    .setView(input)
                    .setPositiveButton("Save") { _, _ ->
                        prefs.edit().putString("pref_toolbar_order", input.text.toString().trim()).apply()
                        syncPrefsToKeyboard()
                    }
                    .setNegativeButton("Cancel", null)
                    .show()
            }
        }
    }

    private fun showFontCategoryDialog(title: String) {
        val cats = FontCatalog.categories.keys.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("$title - Category")
            .setItems(cats) { _, which ->
                val catName = cats[which]
                val styles = FontCatalog.categories[catName].orEmpty().toTypedArray()
                AlertDialog.Builder(this)
                    .setTitle("$catName Fonts")
                    .setItems(styles) { _, sIdx ->
                        val chosen = "$catName - ${styles[sIdx]}"
                        prefs.edit()
                            .putString("pref_font_category", catName)
                            .putString("pref_font_style", chosen)
                            .apply()
                        syncPrefsToKeyboard()
                        Toast.makeText(this, "Font: $chosen", Toast.LENGTH_SHORT).show()
                    }
                    .show()
            }
            .show()
    }

    private fun showOptionPicker(title: String, key: String, options: List<String>) {
        AlertDialog.Builder(this)
            .setTitle(title)
            .setItems(options.toTypedArray()) { _, idx ->
                prefs.edit().putString(key, options[idx]).apply()
                syncPrefsToKeyboard()
                renderStudioScreen()
            }
            .show()
    }

    private fun syncPrefsToKeyboard() {
        try {
            sendBroadcast(Intent("com.shadow.kb.ACTION_SYNC_PREFS").apply {
                setPackage(packageName)
            })
        } catch (_: Exception) {
        }
    }

    private fun iconCircleButton(label: String, strokeHex: String, fillHex: String, onClick: () -> Unit): Button {
        return Button(this).apply {
            text = label
            setTextColor(Color.WHITE)
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor(fillHex))
                setStroke(3, Color.parseColor(strokeHex))
            }
            setOnClickListener { onClick() }
        }
    }

    private fun neonCard(strokeHex: String, fillHex: String, radius: Float): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radius
            setColor(Color.parseColor(fillHex))
            setStroke(3, Color.parseColor(strokeHex))
        }
    }
}
