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
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private val prefs by lazy {
        getSharedPreferences("shadow_kb_prefs", Context.MODE_PRIVATE)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        renderHomeScreen()
    }

    override fun onResume() {
        super.onResume()
        renderHomeScreen()
    }

    private fun isShadowImeEnabled(): Boolean {
        return try {
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            imm?.enabledInputMethodList?.any { it.packageName == packageName } == true
        } catch (_: Exception) {
            false
        }
    }

    private fun renderHomeScreen() {
        val accentHex = safeHex(prefs.getString("pref_rgb_accent_hex", "#FF2A3C"))
        val enabled = isShadowImeEnabled()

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

        // Top Bar: Menu + SHADOW KEYBOARD + ULTIMATE PRO badge
        val topRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        topRow.addView(Button(this).apply {
            text = "☰"
            setTextColor(Color.WHITE)
            textSize = spScale(15f)
            background = cardBg("#6B1622", "#170307", 12f, 2)
            setOnClickListener {
                startActivity(Intent(this@MainActivity, StudioActivity::class.java))
            }
        }, LinearLayout.LayoutParams(dp(44), dp(44)))

        val titleCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }
        titleCol.addView(TextView(this).apply {
            text = "SHADOW KEYBOARD"
            setTextColor(Color.parseColor("#FF2A3C"))
            textSize = spScale(20f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        })
        titleCol.addView(TextView(this).apply {
            text = "TYPE LIKE A LEGEND"
            setTextColor(Color.LTGRAY)
            textSize = spScale(9.5f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        })
        topRow.addView(titleCol, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        topRow.addView(TextView(this).apply {
            text = "👑\nULTIMATE\nPRO"
            setTextColor(Color.parseColor("#FFD166"))
            textSize = spScale(8.5f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(8, 6, 8, 6)
            background = cardBg("#D4A017", "#1D1304", 12f, 2)
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        root.addView(topRow)

        // Status Banner ("Keyboard Enabled / Ready to type!") + "⚡ Quick Test >"
        val statusRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val statusCard = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(12, 10, 12, 10)
            background = cardBg(accentHex, "#160408", 18f, 3)
            setOnClickListener {
                try {
                    startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
                } catch (_: Exception) {
                }
            }
        }
        statusCard.addView(TextView(this).apply {
            text = if (enabled) "✓" else "!"
            setTextColor(Color.parseColor("#00E676"))
            textSize = spScale(17f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, 0, 10, 0)
        })
        val stCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        stCol.addView(TextView(this).apply {
            text = if (enabled) "Keyboard Enabled" else "Enable Shadow KB"
            setTextColor(Color.parseColor("#00E676"))
            textSize = spScale(12.5f)
            typeface = Typeface.DEFAULT_BOLD
        })
        stCol.addView(TextView(this).apply {
            text = if (enabled) "Ready to type!" else "Tap to enable in Settings"
            setTextColor(Color.LTGRAY)
            textSize = spScale(9.5f)
        })
        statusCard.addView(stCol, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        val quickTestBtn = Button(this).apply {
            text = "⚡ Quick Test >"
            setTextColor(Color.WHITE)
            textSize = spScale(10.5f)
            typeface = Typeface.DEFAULT_BOLD
            background = cardBg("#FF2A3C", "#4A0712", 16f, 2)
            setOnClickListener { showQuickTestDialog() }
        }
        statusRow.addView(
            statusCard,
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.3f).apply { rightMargin = 8 }
        )
        statusRow.addView(
            quickTestBtn,
            LinearLayout.LayoutParams(0, dp(48), 0.85f)
        )
        root.addView(
            statusRow,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = 12
            }
        )

        // 2-Column Home Cards matching screenshot
        val pairs = listOf(
            ("⌨" to "Keyboard Manager" to "Setup & Customize") to ("🎨" to "Theme Store" to "Download Themes"),
            ("🌈" to "RGB Studio" to "Create RGB Effects") to ("🤖" to "AI Studio" to "Smart AI Tools"),
            ("🎮" to "Gaming Mode" to "Optimize for Gamers") to ("🔊" to "Sound Studio" to "Customize Sounds"),
            ("📋" to "Clipboard Manager" to "History & Quick Paste") to ("🌐" to "Language Center" to "Sinhala / English"),
            ("🎁" to "Daily Rewards" to "Get Free Rewards") to ("☁" to "Cloud Backup" to "Backup & Restore"),
            ("👑" to "Premium Store" to "Unlock Premium") to ("👤" to "User Profile" to "Manage Account")
        )
        pairs.forEach { (left, right) ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            row.addView(
                homeTile(left.first.first, left.first.second, left.second, accentHex),
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { rightMargin = 6 }
            )
            row.addView(
                homeTile(right.first.first, right.first.second, right.second, accentHex),
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { leftMargin = 6 }
            )
            root.addView(
                row,
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = 8
                }
            )
        }

        // Privacy Center Wide Card
        root.addView(
            homeTile("🛡", "Privacy Center", "Your Data, Your Control", accentHex),
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = 8
            }
        )

        // Stats + Shadow PRO Row
        val statsProRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val statsBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(10, 10, 10, 10)
            background = cardBg("#8A1C2A", "#150408", 16f, 2)
        }
        statsBox.addView(TextView(this).apply {
            text = "📊 Your Stats"
            setTextColor(Color.WHITE)
            textSize = spScale(10.5f)
            typeface = Typeface.DEFAULT_BOLD
        })
        val numsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 4, 0, 0)
        }
        listOf("12.5K" to "Total Taps", "98%" to "Accuracy", "48" to "Rewards").forEach { (v, lbl) ->
            val c = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
            }
            c.addView(TextView(this).apply {
                text = v
                setTextColor(Color.WHITE)
                textSize = spScale(11.5f)
                typeface = Typeface.DEFAULT_BOLD
            })
            c.addView(TextView(this).apply {
                text = lbl
                setTextColor(Color.LTGRAY)
                textSize = spScale(8.5f)
            })
            numsRow.addView(c, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        }
        statsBox.addView(numsRow)

        val proBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(8, 10, 8, 10)
            background = cardBg("#D4A017", "#1F1203", 16f, 2)
        }
        proBox.addView(TextView(this).apply {
            text = "👑 Shadow PRO"
            setTextColor(Color.parseColor("#FFD166"))
            textSize = spScale(11.5f)
            typeface = Typeface.DEFAULT_BOLD
        })
        proBox.addView(Button(this).apply {
            text = "Upgrade Now >"
            setTextColor(Color.WHITE)
            textSize = spScale(9.5f)
            typeface = Typeface.DEFAULT_BOLD
            background = cardBg("#FF9F1C", "#4A2703", 10f, 1)
            setOnClickListener {
                Toast.makeText(this@MainActivity, "Shadow PRO Active", Toast.LENGTH_SHORT).show()
            }
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(34)).apply { topMargin = 4 })

        statsProRow.addView(
            statsBox,
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.25f).apply { rightMargin = 8 }
        )
        statsProRow.addView(
            proBox,
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.9f)
        )
        root.addView(
            statsProRow,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = 10
            }
        )

        // Bottom Navigation: Home | Keyboard | Studio | Store | Profile
        root.addView(
            buildBottomBar("Home", accentHex),
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = 12
            }
        )

        scroll.addView(root)
        setContentView(scroll)
    }

    private fun homeTile(icon: String, title: String, sub: String, strokeHex: String): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(10, 10, 10, 10)
            background = cardBg(strokeHex, "#140307", 16f, 2)
            setOnClickListener {
                when (title) {
                    "Keyboard Manager" -> {
                        try {
                            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
                        } catch (_: Exception) {
                        }
                    }
                    "RGB Studio" -> startActivity(Intent(this@MainActivity, RgbStudioActivity::class.java))
                    "Language Center" -> {
                        val nextSin = !prefs.getBoolean("pref_sinhala_mode", false)
                        prefs.edit().putBoolean("pref_sinhala_mode", nextSin).apply()
                        syncKeyboard()
                        Toast.makeText(
                            this@MainActivity,
                            if (nextSin) "Sinhala Mode ON" else "English Mode ON",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    "User Profile" -> startActivity(Intent(this@MainActivity, UserProfileActivity::class.java))
                    else -> startActivity(Intent(this@MainActivity, StudioActivity::class.java))
                }
            }

            addView(TextView(this@MainActivity).apply {
                text = icon
                textSize = spScale(17f)
                setPadding(0, 0, 8, 0)
            })
            val col = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.VERTICAL }
            col.addView(TextView(this@MainActivity).apply {
                text = title
                setTextColor(Color.WHITE)
                textSize = spScale(11.5f)
                typeface = Typeface.DEFAULT_BOLD
            })
            col.addView(TextView(this@MainActivity).apply {
                text = sub
                setTextColor(Color.LTGRAY)
                textSize = spScale(8.5f)
            })
            addView(col, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            addView(TextView(this@MainActivity).apply {
                text = "›"
                setTextColor(Color.WHITE)
                textSize = spScale(15f)
            })
        }
    }

    private fun buildBottomBar(activeTab: String, strokeHex: String): LinearLayout {
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(6, 8, 6, 8)
            background = cardBg("#6B1622", "#110205", 18f, 2)
        }
        val tabs = listOf(
            "🏠" to "Home",
            "⌨" to "Keyboard",
            "🎨" to "Studio",
            "🛒" to "Store",
            "👤" to "Profile"
        )
        tabs.forEachIndexed { idx, (ic, name) ->
            val isSel = name == activeTab
            val item = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(4, 6, 4, 6)
                if (isSel) {
                    background = cardBg(strokeHex, "#2B060D", 14f, 2)
                }
                setOnClickListener {
                    when (name) {
                        "Home" -> renderHomeScreen()
                        "Keyboard" -> {
                            try {
                                val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                                imm?.showInputMethodPicker()
                            } catch (_: Exception) {
                            }
                        }
                        "Studio" -> startActivity(Intent(this@MainActivity, RgbStudioActivity::class.java))
                        "Store" -> startActivity(Intent(this@MainActivity, StudioActivity::class.java))
                        "Profile" -> startActivity(Intent(this@MainActivity, UserProfileActivity::class.java))
                    }
                }
            }
            item.addView(TextView(this).apply {
                text = ic
                textSize = spScale(12.5f)
                gravity = Gravity.CENTER
            })
            item.addView(TextView(this).apply {
                text = name
                setTextColor(if (isSel) Color.WHITE else Color.LTGRAY)
                textSize = spScale(9.5f)
                typeface = if (isSel) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                gravity = Gravity.CENTER
            })
            bar.addView(item, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                if (idx > 0) leftMargin = 4
            })
        }
        return bar
    }

    private fun showQuickTestDialog() {
        val input = EditText(this).apply {
            hint = "Type here to test Shadow Keyboard..."
            setTextColor(Color.WHITE)
            setHintTextColor(Color.LTGRAY)
            setBackgroundColor(Color.parseColor("#1D050A"))
            setPadding(20, 18, 20, 18)
        }
        AlertDialog.Builder(this)
            .setTitle("⚡ Quick Keyboard Test")
            .setView(input)
            .setPositiveButton("DONE", null)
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

    private fun safeHex(raw: String?): String {
        val candidate = raw ?: "#FF2A3C"
        return try {
            Color.parseColor(candidate)
            candidate
        } catch (_: Exception) {
            "#FF2A3C"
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
