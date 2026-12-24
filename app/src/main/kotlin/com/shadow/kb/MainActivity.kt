package com.shadow.kb

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("shadow_kb_prefs", Context.MODE_PRIVATE)

        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#0B0406"))
            setPadding(24, 28, 24, 28)
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val title = TextView(this).apply {
            text = "SHADOW KEYBOARD"
            setTextColor(Color.WHITE)
            textSize = 22f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }
        val subtitle = TextView(this).apply {
            text = "PRO GAMING CONTROL CENTER"
            setTextColor(Color.parseColor("#FF2A3C"))
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(0, 4, 0, 20)
        }

        root.addView(title)
        root.addView(subtitle)

        val menuItems = listOf(
            "Keyboard Settings" to "Height, number row & layout options",
            "Theme Studio" to "Neon themes, funny themes & DIY photo",
            "RGB Effects" to "Color cycle, breathing, strobing & rate",
            "Sound Studio" to "Gaming key sounds & vibration",
            "AI Assistant" to "Grammar fix, auto reply & translator",
            "Languages" to "English / සිංහල / English + සිංහල",
            "Emoji & GIF" to "Emoji catalog, prediction & mix",
            "Shadow PRO" to "Pro gaming features status",
            "Privacy Center" to "Incognito mode & clipboard history",
            "App Settings" to "Enable keyboard & reset preferences"
        )

        for ((label, desc) in menuItems) {
            root.addView(createMenuCard(label, desc) {
                handleMenuAction(label, prefs)
            })
        }

        scroll.addView(root)
        setContentView(scroll)
    }

    private fun createMenuCard(titleText: String, descText: String, onClick: () -> Unit): Button {
        val bg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 18f
            setColor(Color.parseColor("#16070B"))
            setStroke(2, Color.parseColor("#FF2A3C"))
        }
        return Button(this).apply {
            text = "$titleText\n$descText"
            textSize = 14f
            isAllCaps = false
            gravity = Gravity.START or Gravity.CENTER_VERTICAL
            setTextColor(Color.WHITE)
            background = bg
            setPadding(24, 20, 24, 20)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 14
            }
            setOnClickListener { onClick() }
        }
    }

    private fun handleMenuAction(item: String, prefs: SharedPreferences) {
        when (item) {
            "Keyboard Settings" -> {
                val options = arrayOf("Compact (90%)", "Default (100%)", "Tall (115%)")
                val vals = intArrayOf(90, 100, 115)
                AlertDialog.Builder(this)
                    .setTitle("Keyboard Settings")
                    .setItems(options) { _, which ->
                        prefs.edit().putInt("pref_kb_height_pct", vals[which]).apply()
                        Toast.makeText(this, "Saved: ${options[which]}", Toast.LENGTH_SHORT).show()
                    }
                    .show()
            }

            "Theme Studio" -> {
                val themes = arrayOf("Shadow Neon Red", "Cyber Neon Blue", "Funny / Cute Theme", "DIY Photo Theme")
                val keys = arrayOf("shadow_red", "cyber_blue", "funny_theme", "diy_photo")
                AlertDialog.Builder(this)
                    .setTitle("Theme Studio")
                    .setItems(themes) { _, which ->
                        prefs.edit().putString("pref_kb_theme", keys[which]).apply()
                        Toast.makeText(this, "Theme: ${themes[which]}", Toast.LENGTH_SHORT).show()
                    }
                    .show()
            }

            "RGB Effects" -> {
                val modes = arrayOf("Color Cycle", "Breathing", "Strobing", "Static Red")
                AlertDialog.Builder(this)
                    .setTitle("RGB Effects")
                    .setItems(modes) { _, which ->
                        prefs.edit().putString("pref_rgb_mode", modes[which]).apply()
                        Toast.makeText(this, "RGB Mode: ${modes[which]}", Toast.LENGTH_SHORT).show()
                    }
                    .show()
            }

            "Sound Studio" -> {
                val nextSound = !prefs.getBoolean("pref_sound_enabled", true)
                val nextHaptic = !prefs.getBoolean("pref_haptic_enabled", true)
                prefs.edit()
                    .putBoolean("pref_sound_enabled", nextSound)
                    .putBoolean("pref_haptic_enabled", nextHaptic)
                    .apply()
                Toast.makeText(
                    this,
                    "Sound: ${if (nextSound) "ON" else "OFF"} | Haptic: ${if (nextHaptic) "ON" else "OFF"}",
                    Toast.LENGTH_SHORT
                ).show()
            }

            "AI Assistant" -> {
                val aiModes = arrayOf("Grammar Fix", "Auto Reply", "Quick Translator")
                AlertDialog.Builder(this)
                    .setTitle("AI Assistant")
                    .setItems(aiModes) { _, which ->
                        prefs.edit().putString("pref_ai_mode", aiModes[which]).apply()
                        Toast.makeText(this, "AI Mode: ${aiModes[which]}", Toast.LENGTH_SHORT).show()
                    }
                    .show()
            }

            "Languages" -> {
                val langs = arrayOf("English", "සිංහල", "English + සිංහල (Both)")
                AlertDialog.Builder(this)
                    .setTitle("Select Language")
                    .setItems(langs) { _, which ->
                        val chosen = langs[which]
                        prefs.edit()
                            .putString("pref_language_selection", chosen)
                            .putString("pref_kb_lang", chosen)
                            .apply()
                        Toast.makeText(this, "Language: $chosen", Toast.LENGTH_SHORT).show()
                    }
                    .show()
            }

            "Emoji & GIF" -> {
                val opts = arrayOf("Emoji Prediction ON", "Emoji Mix ON", "Fancy Fonts Toggle")
                AlertDialog.Builder(this)
                    .setTitle("Emoji & GIF")
                    .setItems(opts) { _, which ->
                        if (which == 2) {
                            val cur = prefs.getString("pref_fancy_font_style", "normal")
                            val next = if (cur == "bold_sans") "normal" else "bold_sans"
                            prefs.edit().putString("pref_fancy_font_style", next).apply()
                            Toast.makeText(this, "Fancy Font: $next", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(this, "${opts[which]} saved", Toast.LENGTH_SHORT).show()
                        }
                    }
                    .show()
            }

            "Shadow PRO" -> {
                val nextPro = !prefs.getBoolean("pref_shadow_pro", false)
                prefs.edit().putBoolean("pref_shadow_pro", nextPro).apply()
                Toast.makeText(
                    this,
                    if (nextPro) "Shadow PRO Active" else "Shadow PRO Standard",
                    Toast.LENGTH_SHORT
                ).show()
            }

            "Privacy Center" -> {
                val nextIncog = !prefs.getBoolean("pref_incognito_mode", false)
                prefs.edit()
                    .putBoolean("pref_incognito_mode", nextIncog)
                    .putString("clipboard_history_list", "")
                    .apply()
                Toast.makeText(
                    this,
                    "Incognito: ${if (nextIncog) "ON" else "OFF"} (History cleared)",
                    Toast.LENGTH_SHORT
                ).show()
            }

            "App Settings" -> {
                try {
                    startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
                } catch (_: Exception) {
                    Toast.makeText(this, "Open Input Settings manually", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}
