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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        renderStudio()
    }

    private fun renderStudio() {
        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#070204"))
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20, 20, 20, 40)
        }

        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        topBar.addView(Button(this).apply {
            text = "← Back"
            setTextColor(Color.WHITE)
            textSize = 12f
            background = box("#FF2A3C", "#160408", 14f)
            setOnClickListener { finish() }
        })
        topBar.addView(TextView(this).apply {
            text = "SHADOW KEYBOARD STUDIO"
            setTextColor(Color.WHITE)
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(14, 0, 0, 0)
        })
        root.addView(topBar)

        // Live Preview Box at top
        val preview = buildLivePreview()
        root.addView(
            preview,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = 14
            }
        )

        val studioItems = listOf(
            "🌈 RGB Studio" to "RGB Effects හදන්න",
            "🎨 Theme Creator" to "තමන්ගේ Theme හදන්න",
            "🖼 Wallpaper Studio" to "Photo Wallpaper හදන්න",
            "🔊 Sound Studio" to "Key Sounds හදන්න",
            "🔤 Font Studio" to "Fonts තෝරන්න",
            "🤖 AI Studio" to "AI Writing Tools",
            "🎮 Gaming Studio" to "Gaming Settings",
            "🛠 Toolbar Editor" to "Toolbar එක Customize කරන්න",
            "😊 Emoji Studio" to "Emoji & Stickers",
            "👁 Live Preview" to "Keyboard Preview බලන්න"
        )

        studioItems.forEach { (title, desc) ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(16, 14, 16, 14)
                background = box("#FF2A3C", "#140407", 18f)
                setOnClickListener { openStudioTool(title) }
            }
            val textCol = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
            }
            textCol.addView(TextView(this).apply {
                text = title
                setTextColor(Color.WHITE)
                textSize = 15f
                typeface = Typeface.DEFAULT_BOLD
            })
            textCol.addView(TextView(this).apply {
                text = desc
                setTextColor(Color.LTGRAY)
                textSize = 12f
                setPadding(0, 2, 0, 0)
            })
            card.addView(textCol, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            card.addView(TextView(this).apply {
                text = "›"
                setTextColor(Color.parseColor("#FF2A3C"))
                textSize = 22f
                typeface = Typeface.DEFAULT_BOLD
            })

            root.addView(
                card,
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = 10
                }
            )
        }

        scroll.addView(root)
        setContentView(scroll)
    }

    private fun buildLivePreview(): LinearLayout {
        val theme = prefs.getString("pref_theme_id", "Shadow Obsidian") ?: "Shadow Obsidian"
        val rgb = prefs.getString("pref_rgb_mode", "Breathing") ?: "Breathing"
        val sound = prefs.getString("pref_sound_pack", "Mechanical Click") ?: "Mechanical Click"
        val font = prefs.getString("pref_font_style", "Bold Neon") ?: "Bold Neon"
        val wallpaper = prefs.getString("pref_wallpaper_mode", "Obsidian Void") ?: "Obsidian Void"
        val toolbarOrder = prefs.getString("pref_toolbar_order", "Emoji, GIF, Copy, Lang, AI") ?: "Emoji, GIF, Copy, Lang, AI"
        val gaming = prefs.getBoolean("pref_gaming_mode", false)

        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 16, 16, 16)
            background = box(if (gaming) "#FF6D00" else "#FF2A3C", "#180408", 20f)
        }
        panel.addView(TextView(this).apply {
            text = "👁 Live Keyboard Preview"
            setTextColor(Color.parseColor("#FFD600"))
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
        })
        panel.addView(TextView(this).apply {
            text = "Theme: $theme • RGB: $rgb • Font: $font\nSound: $sound • Wallpaper: $wallpaper\nToolbar: $toolbarOrder • Gaming: ${if (gaming)"ON" else "OFF"}"
            setTextColor(Color.WHITE)
            textSize = 12f
            setPadding(0, 6, 0, 10)
        })

        val sampleRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        listOf("Q", "W", "E", "R", "T", "Y").forEach { k ->
            sampleRow.addView(
                Button(this).apply {
                    text = k
                    setTextColor(Color.WHITE)
                    textSize = 12f
                    typeface = Typeface.DEFAULT_BOLD
                    background = box("#FF2A3C", "#24050B", 10f)
                },
                LinearLayout.LayoutParams(0, 76, 1f).apply {
                    setMargins(3, 0, 3, 0)
                }
            )
        }
        panel.addView(sampleRow)
        return panel
    }

    private fun openStudioTool(title: String) {
        when (title) {
            "🌈 RGB Studio" -> startActivity(Intent(this, RgbStudioActivity::class.java))
            "🎨 Theme Creator" -> showChoiceDialog(
                title,
                "pref_theme_id",
                listOf("Shadow Obsidian", "Crimson Pulse", "Cyber Neon", "Midnight Gold")
            )
            "🖼 Wallpaper Studio" -> showChoiceDialog(
                title,
                "pref_wallpaper_mode",
                listOf("Obsidian Void", "Red Smoke", "Custom Photo", "Matrix Grid")
            )
            "🔊 Sound Studio" -> showChoiceDialog(
                title,
                "pref_sound_pack",
                listOf("Mechanical Click", "Soft Thock", "Cyber Beep", "Silent")
            )
            "🔤 Font Studio" -> showFontCategoryDialog(title)
            "🤖 AI Studio" -> {
                val cur = prefs.getString("pref_ai_tone", "Smart & Concise") ?: "Smart & Concise"
                showChoiceDialog(title, "pref_ai_tone", listOf("Smart & Concise", "Friendly", "Formal", "Sinhala + English"))
                Toast.makeText(this, "AI Tone: $cur", Toast.LENGTH_SHORT).show()
            }
            "🎮 Gaming Studio" -> {
                val current = prefs.getBoolean("pref_gaming_mode", false)
                val sw = Switch(this).apply {
                    text = "Enable Gaming Mode (Zero Lag & Lock Layout)"
                    isChecked = current
                    setPadding(24, 24, 24, 24)
                }
                AlertDialog.Builder(this)
                    .setTitle(title)
                    .setView(sw)
                    .setPositiveButton("Save") { _, _ ->
                        prefs.edit().putBoolean("pref_gaming_mode", sw.isChecked).apply()
                        syncKeyboard()
                        renderStudio()
                    }
                    .setNegativeButton("Cancel", null)
                    .show()
            }
            "🛠 Toolbar Editor" -> showTextInputDialog(
                title,
                "pref_toolbar_order",
                prefs.getString("pref_toolbar_order", "Emoji, GIF, Copy, Lang, AI") ?: ""
            )
            "😊 Emoji Studio" -> showChoiceDialog(
                title,
                "pref_emoji_pack",
                listOf("Shadow Pack 🔥😎✨", "Gaming Pack 🎮🏆⚡", "Love & Vibe ❤️🖤🌙")
            )
            "👁 Live Preview" -> {
                val vol = prefs.getInt("pref_preview_scale", 100)
                val sb = SeekBar(this).apply {
                    max = 120
                    progress = vol
                    setPadding(24, 24, 24, 24)
                }
                AlertDialog.Builder(this)
                    .setTitle("$title (Key Scale)")
                    .setView(sb)
                    .setPositiveButton("Apply") { _, _ ->
                        prefs.edit().putInt("pref_preview_scale", sb.progress.coerceAtLeast(70)).apply()
                        syncKeyboard()
                        renderStudio()
                    }
                    .setNegativeButton("Close", null)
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
                        syncKeyboard()
                        renderStudio()
                        Toast.makeText(this, "Font set: $chosen", Toast.LENGTH_SHORT).show()
                    }
                    .show()
            }
            .show()
    }

    private fun showChoiceDialog(title: String, key: String, options: List<String>) {
        AlertDialog.Builder(this)
            .setTitle(title)
            .setItems(options.toTypedArray()) { _, which ->
                prefs.edit().putString(key, options[which]).apply()
                syncKeyboard()
                renderStudio()
                Toast.makeText(this, "Saved: ${options[which]}", Toast.LENGTH_SHORT).show()
            }
            .show()
    }

    private fun showTextInputDialog(title: String, key: String, initial: String) {
        val input = EditText(this).apply {
            setText(initial)
            setPadding(24, 24, 24, 24)
        }
        AlertDialog.Builder(this)
            .setTitle(title)
            .setView(input)
            .setPositiveButton("Save") { _, _ ->
                prefs.edit().putString(key, input.text.toString().trim()).apply()
                syncKeyboard()
                renderStudio()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun syncKeyboard() {
        try {
            sendBroadcast(Intent("com.shadow.kb.ACTION_SYNC_PREFS").apply {
                setPackage(packageName)
            })
        } catch (_: Exception) {
        }
    }

    private fun box(strokeHex: String, fillHex: String, radius: Float): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radius
            setColor(Color.parseColor(fillHex))
            setStroke(3, Color.parseColor(strokeHex))
        }
    }
}
