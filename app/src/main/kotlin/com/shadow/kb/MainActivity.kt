package com.shadow.kb

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var contentContainer: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("shadow_prefs", Context.MODE_PRIVATE)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#120B24"))
        }

        val header = TextView(this).apply {
            text = "SHADOW KEYBOARD"
            setTextColor(Color.parseColor("#00FFFF"))
            textSize = 22f
            gravity = Gravity.CENTER
            setPadding(16, 36, 16, 16)
        }
        root.addView(header)

        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }
        contentContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 12, 24, 24)
        }
        scroll.addView(contentContainer)
        root.addView(scroll)

        val navBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.parseColor("#1B1035"))
            setPadding(8, 12, 8, 12)
        }

        val tabs = listOf("Menu", "Themes", "Settings", "About", "More")
        tabs.forEach { tabName ->
            val btn = Button(this).apply {
                text = tabName
                textSize = 11f
                setTextColor(Color.WHITE)
                setBackgroundColor(Color.parseColor("#2A1A4A"))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginEnd = 4
                }
                setOnClickListener { showTab(tabName, prefs) }
            }
            navBar.addView(btn)
        }
        root.addView(navBar)

        setContentView(root)
        showTab("Settings", prefs)
    }

    private fun showTab(tab: String, prefs: android.content.SharedPreferences) {
        contentContainer.removeAllViews()
        when (tab) {
            "Menu" -> {
                addCard("Quick Actions", listOf(
                    "Enable Shadow Keyboard" to View.OnClickListener {
                        startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
                    },
                    "Switch Input Method" to View.OnClickListener {
                        val imm = getSystemService(INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
                        imm.showInputMethodPicker()
                    }
                ))
            }
            "Themes" -> {
                val themes = listOf("Shadow Dark", "Neon Cyberpunk", "Midnight Purple", "Matrix Green", "Custom RGB Glow")
                themes.forEach { themeName ->
                    addCard(themeName, listOf("Apply Theme" to View.OnClickListener {
                        prefs.edit().putString("theme", themeName).apply()
                        Toast.makeText(this, "Theme: $themeName", Toast.LENGTH_SHORT).show()
                    }))
                }
            }
            "Settings" -> {
                addSettingRow("Layout", prefs.getString("layout", "Sinhala + English QWERTY")!!) {
                    val next = if (prefs.getString("layout", "") == "Wijesekera") "Singlish + QWERTY" else "Wijesekera"
                    prefs.edit().putString("layout", next).apply()
                    showTab("Settings", prefs)
                }
                addSettingRow("Emoji Style", prefs.getString("emoji_style", "Shadow Neon")!!) {
                    val next = if (prefs.getString("emoji_style", "") == "3D Glossy Emoji") "Shadow Neon" else "3D Glossy Emoji"
                    prefs.edit().putString("emoji_style", next).apply()
                    showTab("Settings", prefs)
                }
                addSettingRow("Font", prefs.getString("font", "Orbitron / Sinhala Unicode")!!) {
                    val next = if (prefs.getString("font", "") == "Roboto Mono") "Orbitron / Sinhala Unicode" else "Roboto Mono"
                    prefs.edit().putString("font", next).apply()
                    showTab("Settings", prefs)
                }
                addSettingRow("Border Style", prefs.getString("border_style", "Cyber Glow")!!) {
                    val next = if (prefs.getString("border_style", "") == "Rounded") "Cyber Glow" else "Rounded"
                    prefs.edit().putString("border_style", next).apply()
                    showTab("Settings", prefs)
                }
                addToggleRow(prefs, "haptic", "Haptic Vibration", true)
                addToggleRow(prefs, "clipboard", "Clipboard History", false)
            }
            "About" -> {
                addCard("About Shadow Keyboard", listOf(
                    "Sinhala + English Multi-Functional Keyboard (v2.1)" to null
                ))
            }
            "More" -> {
                val userName = prefs.getString("account_name", "Shadow User") ?: "Shadow User"
                val userEmail = prefs.getString("account_email", "shadow.user@example.com") ?: "shadow.user@example.com"
                addCard("Account", listOf(
                    "Name: $userName" to null,
                    "Email: $userEmail" to null
                ))
            }
        }
    }

    private fun addCard(title: String, rows: List<Pair<String, View.OnClickListener?>>) {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#1D1236"))
            setPadding(20, 16, 20, 16)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 16 }
        }
        box.addView(TextView(this).apply {
            text = title
            setTextColor(Color.parseColor("#FF007F"))
            textSize = 16f
        })
        rows.forEach { (label, listener) ->
            val tv = TextView(this).apply {
                text = label
                setTextColor(Color.WHITE)
                setPadding(0, 12, 0, 4)
                if (listener != null) setOnClickListener(listener)
            }
            box.addView(tv)
        }
        contentContainer.addView(box)
    }

    private fun addSettingRow(title: String, value: String, onClick: () -> Unit) {
        addCard("$title: $value", listOf("Tap to change" to View.OnClickListener { onClick() }))
    }

    private fun addToggleRow(
        prefs: android.content.SharedPreferences,
        key: String,
        label: String,
        default: Boolean
    ) {
        val sw = Switch(this).apply {
            text = label
            setTextColor(Color.WHITE)
            isChecked = prefs.getBoolean(key, default)
            setOnCheckedChangeListener { _, isChecked ->
                prefs.edit().putBoolean(key, isChecked).apply()
            }
            setPadding(0, 12, 0, 12)
        }
        contentContainer.addView(sw)
    }
}
