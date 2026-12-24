package com.shadow.kb

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var contentContainer: LinearLayout
    private lateinit var prefs: SharedPreferences

    private val pickPhotoLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            prefs.edit().putString("custom_photo_uri", uri.toString()).apply()
            Toast.makeText(this, "Custom Photo Theme saved", Toast.LENGTH_SHORT).show()
            showTab("Themes")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = getSharedPreferences("shadow_prefs", Context.MODE_PRIVATE)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#120B24"))
        }

        root.addView(TextView(this).apply {
            text = "SHADOW KEYBOARD"
            setTextColor(Color.parseColor("#00FFFF"))
            textSize = 22f
            gravity = Gravity.CENTER
            setPadding(16, 36, 16, 16)
        })

        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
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

        listOf("Menu", "Themes", "Settings", "Clipboard", "More").forEach { tabName ->
            val btn = Button(this).apply {
                text = tabName
                textSize = 10f
                setTextColor(Color.WHITE)
                setBackgroundColor(Color.parseColor("#2A1A4A"))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginEnd = 3
                }
                setOnClickListener { showTab(tabName) }
            }
            navBar.addView(btn)
        }
        root.addView(navBar)

        setContentView(root)
        showTab("Settings")
    }

    private fun showTab(tab: String) {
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
                val currentPhoto = prefs.getString("custom_photo_uri", "None")
                addCard("Custom Photo Theme", listOf(
                    "Pick Background Photo" to View.OnClickListener {
                        pickPhotoLauncher.launch(arrayOf("image/*"))
                    },
                    "Clear Photo Theme" to View.OnClickListener {
                        prefs.edit().remove("custom_photo_uri").apply()
                        showTab("Themes")
                    },
                    "Current: ${currentPhoto?.take(36)}" to null
                ))
                listOf("Shadow Dark", "Neon Cyberpunk", "Midnight Purple", "Matrix Green").forEach { theme ->
                    addCard(theme, listOf("Apply Theme" to View.OnClickListener {
                        prefs.edit().putString("theme", theme).apply()
                        Toast.makeText(this, "Theme: $theme", Toast.LENGTH_SHORT).show()
                    }))
                }
            }
            "Settings" -> {
                val scale = prefs.getFloat("keyboard_size_scale", 1.0f)
                addCard("Keyboard Size: ${(scale * 100).toInt()}%", listOf(
                    "Compact (85%)" to View.OnClickListener {
                        prefs.edit().putFloat("keyboard_size_scale", 0.85f).apply()
                        showTab("Settings")
                    },
                    "Normal (100%)" to View.OnClickListener {
                        prefs.edit().putFloat("keyboard_size_scale", 1.0f).apply()
                        showTab("Settings")
                    },
                    "Large (120%)" to View.OnClickListener {
                        prefs.edit().putFloat("keyboard_size_scale", 1.2f).apply()
                        showTab("Settings")
                    }
                ))
                addToggleRow("number_row", "Number Row (1–0)", true)
                addToggleRow("incognito_mode", "Incognito Mode (No Clipboard Save)", false)
            }
            "Clipboard" -> {
                val raw = prefs.getString("clipboard_history", "") ?: ""
                val items = raw.split("||").filter { it.isNotBlank() }
                addCard("Clipboard History (${items.size})", listOf(
                    "Clear History" to View.OnClickListener {
                        prefs.edit().remove("clipboard_history").apply()
                        showTab("Clipboard")
                    }
                ))
                items.forEach { item -> addCard("Copied", listOf(item to null)) }
            }
            "More" -> {
                addCard("Account", listOf(
                    "Name: ${prefs.getString("account_name", "Shadow User")}" to null,
                    "Email: ${prefs.getString("account_email", "shadow.user@example.com")}" to null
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
            ).apply { bottomMargin = 14 }
        }
        box.addView(TextView(this).apply {
            text = title
            setTextColor(Color.parseColor("#FF007F"))
            textSize = 15f
        })
        rows.forEach { (label, listener) ->
            val tv = TextView(this).apply {
                text = label
                setTextColor(Color.WHITE)
                setPadding(0, 10, 0, 4)
                if (listener != null) setOnClickListener(listener)
            }
            box.addView(tv)
        }
        contentContainer.addView(box)
    }

    private fun addToggleRow(key: String, label: String, default: Boolean) {
        val sw = Switch(this).apply {
            text = label
            setTextColor(Color.WHITE)
            isChecked = prefs.getBoolean(key, default)
            setOnCheckedChangeListener { _, checked ->
                prefs.edit().putBoolean(key, checked).apply()
            }
            setPadding(0, 12, 0, 12)
        }
        contentContainer.addView(sw)
    }
}
