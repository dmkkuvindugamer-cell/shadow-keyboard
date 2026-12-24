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
import android.widget.EditText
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
            text = "⚡ SHADOW MENU • DIRECT KEYBOARD LINK ACTIVE"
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
            "Home" to "Dashboard, IME picker & quick test text",
            "Keyboard Manager" to "Height, number row, layout & one-hand mode",
            "Theme Store" to "Themes, custom theme creator & apply",
            "RGB Studio" to "Wave, Pulse, Fire, Rainbow, Thunder, Ghost & Static",
            "AI Studio" to "Writer, Reply, Grammar, Rewrite, Summary & Translate",
            "Gaming Mode" to "Fast typing, effects, sound & one-hand toggle",
            "Daily Rewards" to "Claim daily points & unlock items",
            "Premium Store" to "Shadow PRO, RGB packs, themes, sounds & fonts",
            "Cloud Backup" to "Backup & restore settings (no messages/passwords)",
            "User Profile" to "Edit username, PRO status, points & stats",
            "Settings" to "Enable Shadow Keyboard & preferences",
            "Privacy Center" to "Incognito toggle & clear clipboard history"
        )

        for ((label, desc) in menuItems) {
            root.addView(createNeonCard(label, desc) {
                openSectionDialog(label, prefs)
            })
        }

        scroll.addView(root)
        setContentView(scroll)
    }

    private fun syncWithKeyboard(prefs: SharedPreferences, reason: String) {
        prefs.edit().putLong("pref_last_sync_ts", System.currentTimeMillis()).apply()
        val intent = Intent("com.shadow.kb.ACTION_SYNC_PREFS").apply {
            setPackage(packageName)
            putExtra("sync_reason", reason)
        }
        sendBroadcast(intent)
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
                    .setMessage("Theme: $activeTheme\nRGB: $activeRgb\nGaming Mode: $gaming")
                    .setPositiveButton("Select Keyboard") { _, _ ->
                        try {
                            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
                        } catch (_: Exception) {
                            Toast.makeText(this, "Open Input Settings manually", Toast.LENGTH_SHORT).show()
                        }
                    }
                    .setNeutralButton("Sync Keyboard") { _, _ ->
                        syncWithKeyboard(prefs, "home_sync")
                        Toast.makeText(this, "Synced with Shadow Keyboard", Toast.LENGTH_SHORT).show()
                    }
                    .setNegativeButton("Close", null)
                    .show()
            }

            "Keyboard Manager" -> {
                val options = arrayOf(
                    "Compact Height (90%)",
                    "Default Height (100%)",
                    "Tall Height (115%)",
                    "Toggle One-Hand Mode",
                    "Toggle Number Row"
                )
                AlertDialog.Builder(this)
                    .setTitle("Keyboard Manager")
                    .setItems(options) { _, which ->
                        when (which) {
                            0 -> prefs.edit().putInt("pref_kb_height_pct", 90).apply()
                            1 -> prefs.edit().putInt("pref_kb_height_pct", 100).apply()
                            2 -> prefs.edit().putInt("pref_kb_height_pct", 115).apply()
                            3 -> prefs.edit().putBoolean("pref_one_hand_mode", !prefs.getBoolean("pref_one_hand_mode", false)).apply()
                            4 -> prefs.edit().putBoolean("pref_number_row", !prefs.getBoolean("pref_number_row", true)).apply()
                        }
                        syncWithKeyboard(prefs, "keyboard_manager")
                        Toast.makeText(this, "Applied: ${options[which]}", Toast.LENGTH_SHORT).show()
                    }
                    .show()
            }

            "Theme Store" -> {
                val customSaved = prefs.getString("pref_custom_theme_name", "")?.takeIf { it.isNotBlank() }
                val themes = mutableListOf(
                    "Black Red Neon",
                    "Gaming Crimson Tech",
                    "Neon Cyber",
                    "Anime Shadow",
                    "Minimal Dark",
                    "Custom Photo Theme"
                ).apply {
                    if (customSaved != null) add("Custom: $customSaved")
                }.toTypedArray()

                AlertDialog.Builder(this)
                    .setTitle("Theme Store")
                    .setItems(themes) { _, which ->
                        prefs.edit().putString("pref_kb_theme", themes[which]).apply()
                        syncWithKeyboard(prefs, "theme_store")
                        Toast.makeText(this, "Theme Active: ${themes[which]}", Toast.LENGTH_SHORT).show()
                    }
                    .setNeutralButton("Create Theme") { _, _ ->
                        val input = EditText(this).apply { hint = "Enter custom theme name" }
                        AlertDialog.Builder(this)
                            .setTitle("Create Custom Theme")
                            .setView(input)
                            .setPositiveButton("Save & Apply") { _, _ ->
                                val name = input.text.toString().trim().ifEmpty { "Shadow Custom" }
                                prefs.edit()
                                    .putString("pref_custom_theme_name", name)
                                    .putString("pref_kb_theme", "Custom: $name")
                                    .apply()
                                syncWithKeyboard(prefs, "custom_theme")
                                Toast.makeText(this, "Saved theme: $name", Toast.LENGTH_SHORT).show()
                            }
                            .setNegativeButton("Cancel", null)
                            .show()
                    }
                    .show()
            }

            "RGB Studio" -> {
                val effects = arrayOf("Wave", "Pulse", "Fire", "Rainbow", "Thunder", "Ghost", "Static", "Reactive")
                AlertDialog.Builder(this)
                    .setTitle("RGB Studio")
                    .setItems(effects) { _, which ->
                        prefs.edit().putString("pref_rgb_mode", effects[which]).apply()
                        syncWithKeyboard(prefs, "rgb_studio")
                        Toast.makeText(this, "RGB Active: ${effects[which]}", Toast.LENGTH_SHORT).show()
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
                        syncWithKeyboard(prefs, "ai_studio")
                        Toast.makeText(this, "AI Tool Active: ${tools[which]}", Toast.LENGTH_SHORT).show()
                    }
                    .show()
            }

            "Gaming Mode" -> {
                val nextGaming = !prefs.getBoolean("pref_gaming_mode", false)
                prefs.edit()
                    .putBoolean("pref_gaming_mode", nextGaming)
                    .putBoolean("pref_sound_enabled", nextGaming)
                    .apply()
                syncWithKeyboard(prefs, "gaming_mode")
                Toast.makeText(
                    this,
                    if (nextGaming) "Gaming Mode ON & synced to keyboard" else "Gaming Mode OFF & synced",
                    Toast.LENGTH_SHORT
                ).show()
            }

            "Daily Rewards" -> {
                val nextPts = prefs.getInt("pref_reward_points", 100) + 25
                prefs.edit().putInt("pref_reward_points", nextPts).apply()
                syncWithKeyboard(prefs, "daily_rewards")
                Toast.makeText(this, "+25 Points! Total: $nextPts", Toast.LENGTH_SHORT).show()
            }

            "Premium Store" -> {
                val nextPro = !prefs.getBoolean("pref_shadow_pro", false)
                prefs.edit().putBoolean("pref_shadow_pro", nextPro).apply()
                syncWithKeyboard(prefs, "premium_store")
                Toast.makeText(
                    this,
                    if (nextPro) "Shadow PRO Enabled & synced" else "Shadow PRO Standard & synced",
                    Toast.LENGTH_SHORT
                ).show()
            }

            "Cloud Backup" -> {
                prefs.edit().putLong("pref_last_backup_ts", System.currentTimeMillis()).apply()
                syncWithKeyboard(prefs, "cloud_backup")
                Toast.makeText(this, "Preferences backed up & synced (no messages/pass)", Toast.LENGTH_SHORT).show()
            }

            "User Profile" -> {
                val currentName = prefs.getString("pref_username", "ShadowPlayer") ?: "ShadowPlayer"
                val input = EditText(this).apply { setText(currentName) }
                val pts = prefs.getInt("pref_reward_points", 100)
                val pro = if (prefs.getBoolean("pref_shadow_pro", false)) "PRO" else "Standard"
                AlertDialog.Builder(this)
                    .setTitle("User Profile ($pro • $pts pts)")
                    .setView(input)
                    .setPositiveButton("Save") { _, _ ->
                        val updated = input.text.toString().trim().ifEmpty { "ShadowPlayer" }
                        prefs.edit().putString("pref_username", updated).apply()
                        syncWithKeyboard(prefs, "user_profile")
                        Toast.makeText(this, "Profile updated: $updated", Toast.LENGTH_SHORT).show()
                    }
                    .setNegativeButton("Close", null)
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
                syncWithKeyboard(prefs, "privacy_center")
                Toast.makeText(
                    this,
                    "Incognito: ${if (nextIncog) "ON" else "OFF"} • Synced",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }
}
