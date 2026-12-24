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

    private val neonRed = Color.parseColor("#FF2A3C")
    private val softNeon = Color.parseColor("#FF5A68")
    private val bgBlack = Color.parseColor("#070204")
    private val cardDark = Color.parseColor("#140509")
    private val cardHighlight = Color.parseColor("#240710")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("shadow_kb_prefs", Context.MODE_PRIVATE)

        val scroll = ScrollView(this).apply {
            setBackgroundColor(bgBlack)
            setPadding(24, 28, 24, 32)
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val badge = TextView(this).apply {
            text = "⚡ SHADOW MENU • NEON RED EDITION"
            setTextColor(softNeon)
            textSize = 11f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            background = makeNeonBox(cardHighlight, neonRed, 24f, 2)
            setPadding(20, 8, 20, 8)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                bottomMargin = 10
            }
        }

        val title = TextView(this).apply {
            text = "SHADOW KEYBOARD"
            setTextColor(Color.WHITE)
            textSize = 24f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }

        val subtitle = TextView(this).apply {
            text = "BLACK + RED NEON CONTROL CENTER"
            setTextColor(neonRed)
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(0, 4, 0, 22)
        }

        root.addView(badge)
        root.addView(title)
        root.addView(subtitle)

        val menuItems = listOf(
            "Home" to "Main Dashboard • Status & quick shortcuts",
            "Keyboard Manager" to "Keyboard setup, layouts & height",
            "Theme Store" to "Free, Pro, Gaming, Neon, Anime & custom themes",
            "RGB Studio" to "Wave, Pulse, Fire, Rainbow, Thunder, Ghost & Static",
            "AI Studio" to "Writer, Reply, Grammar, Rewriter, Summary & Translate",
            "Gaming Mode" to "Fast typing, key effects, mechanical sound & one-hand",
            "Daily Rewards" to "Daily/weekly gifts, challenges, badges & points",
            "Premium Store" to "Shadow PRO, RGB packs, themes, sounds & fonts",
            "Cloud Backup" to "Sync settings, themes & RGB profiles (no messages/pass)",
            "User Profile" to "Username, PRO badge, stats, points & achievements",
            "Settings" to "App preferences & input method setup",
            "Privacy Center" to "Incognito mode, clipboard history & data controls"
        )

        for ((label, desc) in menuItems) {
            root.addView(createNeonCard(label, desc) {
                openSectionDialog(label, prefs)
            })
        }

        scroll.addView(root)
        setContentView(scroll)
    }

    private fun makeNeonBox(fillColor: Int, strokeColor: Int, radiusPx: Float, strokePx: Int): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radiusPx
            setColor(fillColor)
            setStroke(strokePx, strokeColor)
        }
    }

    private fun createNeonCard(titleText: String, descText: String, onClick: () -> Unit): Button {
        return Button(this).apply {
            text = "▸ $titleText\n    $descText"
            textSize = 14f
            isAllCaps = false
            gravity = Gravity.START or Gravity.CENTER_VERTICAL
            setTextColor(Color.WHITE)
            background = makeNeonBox(cardDark, neonRed, 18f, 3)
            setPadding(22, 18, 22, 18)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 14
            }
            setOnClickListener { onClick() }
        }
    }

    private fun openSectionDialog(section: String, prefs: SharedPreferences) {
        when (section) {
            "Home" -> {
                val activeTheme = prefs.getString("pref_kb_theme", "Black Red Neon") ?: "Black Red Neon"
                val activeRgb = prefs.getString("pref_rgb_mode", "Pulse") ?: "Pulse"
                val gaming = if (prefs.getBoolean("pref_gaming_mode", false)) "ON" else "OFF"
                AlertDialog.Builder(this)
                    .setTitle("Home • Main Dashboard")
                    .setMessage("Theme: $activeTheme\nRGB Effect: $activeRgb\nGaming Mode: $gaming")
                    .setPositiveButton("Enable Keyboard") { _, _ ->
                        try {
                            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
                        } catch (_: Exception) {
                            Toast.makeText(this, "Open Input Settings manually", Toast.LENGTH_SHORT).show()
                        }
                    }
                    .setNegativeButton("Close", null)
                    .show()
            }

            "Keyboard Manager" -> {
                val options = arrayOf("Compact (90%)", "Default (100%)", "Tall (115%)", "One-Hand Mode Toggle")
                AlertDialog.Builder(this)
                    .setTitle("Keyboard Manager")
                    .setItems(options) { _, which ->
                        when (which) {
                            0 -> prefs.edit().putInt("pref_kb_height_pct", 90).apply()
                            1 -> prefs.edit().putInt("pref_kb_height_pct", 100).apply()
                            2 -> prefs.edit().putInt("pref_kb_height_pct", 115).apply()
                            3 -> {
                                val next = !prefs.getBoolean("pref_one_hand_mode", false)
                                prefs.edit().putBoolean("pref_one_hand_mode", next).apply()
                            }
                        }
                        Toast.makeText(this, "Saved: ${options[which]}", Toast.LENGTH_SHORT).show()
                    }
                    .show()
            }

            "Theme Store" -> {
                val themes = arrayOf(
                    "Black Red Neon (Default)",
                    "Gaming Crimson Tech",
                    "Neon Cyber",
                    "Anime Shadow",
                    "Minimal Dark",
                    "Custom Photo Theme"
                )
                AlertDialog.Builder(this)
                    .setTitle("Theme Store")
                    .setItems(themes) { _, which ->
                        prefs.edit().putString("pref_kb_theme", themes[which]).apply()
                        Toast.makeText(this, "Applied Theme: ${themes[which]}", Toast.LENGTH_SHORT).show()
                    }
                    .show()
            }

            "RGB Studio" -> {
                val effects = arrayOf("Wave", "Pulse", "Fire", "Rainbow", "Thunder", "Ghost", "Static", "Reactive")
                AlertDialog.Builder(this)
                    .setTitle("RGB Studio")
                    .setItems(effects) { _, which ->
                        prefs.edit().putString("pref_rgb_mode", effects[which]).apply()
                        Toast.makeText(this, "RGB Effect: ${effects[which]}", Toast.LENGTH_SHORT).show()
                    }
                    .show()
            }

            "AI Studio" -> {
                val tools = arrayOf(
                    "AI Text Writer",
                    "AI Reply Generator",
                    "Grammar Checker",
                    "Text Rewriter",
                    "Text Summarizer",
                    "AI Translation (Sinhala ↔ English)"
                )
                AlertDialog.Builder(this)
                    .setTitle("AI Studio")
                    .setItems(tools) { _, which ->
                        prefs.edit().putString("pref_ai_tool", tools[which]).apply()
                        Toast.makeText(this, "Selected: ${tools[which]}", Toast.LENGTH_SHORT).show()
                    }
                    .show()
            }

            "Gaming Mode" -> {
                val nextGaming = !prefs.getBoolean("pref_gaming_mode", false)
                prefs.edit()
                    .putBoolean("pref_gaming_mode", nextGaming)
                    .putBoolean("pref_sound_enabled", nextGaming)
                    .apply()
                Toast.makeText(
                    this,
                    if (nextGaming) "Gaming Mode ON (Fast Typing + Effects)" else "Gaming Mode OFF",
                    Toast.LENGTH_SHORT
                ).show()
            }

            "Daily Rewards" -> {
                val nextPoints = prefs.getInt("pref_reward_points", 100) + 25
                prefs.edit().putInt("pref_reward_points", nextPoints).apply()
                Toast.makeText(this, "Daily Reward Claimed! Points: $nextPoints", Toast.LENGTH_SHORT).show()
            }

            "Premium Store" -> {
                val pro = prefs.getBoolean("pref_shadow_pro", false)
                AlertDialog.Builder(this)
                    .setTitle("Premium Store • Shadow PRO")
                    .setMessage("Status: ${if (pro) "PRO Active" else "Standard"}\nIncludes exclusive neon themes, RGB packs, sound packs & fonts.")
                    .setPositiveButton("Toggle PRO Preview") { _, _ ->
                        prefs.edit().putBoolean("pref_shadow_pro", !pro).apply()
                        Toast.makeText(this, "Updated Shadow PRO status", Toast.LENGTH_SHORT).show()
                    }
                    .setNegativeButton("Close", null)
                    .show()
            }

            "Cloud Backup" -> {
                prefs.edit().putLong("pref_last_backup_ts", System.currentTimeMillis()).apply()
                Toast.makeText(this, "Settings & profiles synced (no messages/passwords)", Toast.LENGTH_SHORT).show()
            }

            "User Profile" -> {
                val pts = prefs.getInt("pref_reward_points", 100)
                val pro = if (prefs.getBoolean("pref_shadow_pro", false)) "PRO" else "Standard"
                AlertDialog.Builder(this)
                    .setTitle("User Profile")
                    .setMessage("User: ShadowPlayer\nPlan: $pro\nReward Points: $pts\nSync: Ready")
                    .setPositiveButton("OK", null)
                    .show()
            }

            "Settings" -> {
                try {
                    startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
                } catch (_: Exception) {
                    Toast.makeText(this, "Open Input Settings manually", Toast.LENGTH_SHORT).show()
                }
            }

            "Privacy Center" -> {
                val nextIncog = !prefs.getBoolean("pref_incognito_mode", false)
                prefs.edit()
                    .putBoolean("pref_incognito_mode", nextIncog)
                    .putString("clipboard_history_list", "")
                    .apply()
                Toast.makeText(
                    this,
                    "Incognito: ${if (nextIncog) "ON" else "OFF"} • Clipboard history cleared",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }
}
