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
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat

class MainActivity : AppCompatActivity() {

    private val prefs by lazy {
        getSharedPreferences("shadow_kb_prefs", Context.MODE_PRIVATE)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        renderFullHomeScreen()
    }

    override fun onResume() {
        super.onResume()
        renderFullHomeScreen()
    }

    private fun isShadowImeEnabled(): Boolean {
        return try {
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            imm?.enabledInputMethodList?.any { it.packageName == packageName } == true
        } catch (_: Exception) {
            false
        }
    }

    private fun renderFullHomeScreen() {
        val accentHex = safeHex(prefs.getString("pref_rgb_accent_hex", "#FF2A3C"))
        val enabled = isShadowImeEnabled()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#060103"))
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setPadding(dp(12), dp(12), dp(12), dp(12))
        }

        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val sysBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(
                dp(12) + sysBars.left,
                dp(10) + sysBars.top,
                dp(12) + sysBars.right,
                dp(10) + sysBars.bottom
            )
            insets
        }

        // 1. Top Header
        val topRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        topRow.addView(Button(this).apply {
            text = "☰"
            setTextColor(Color.WHITE)
            textSize = spScale(15f)
            minWidth = 0
            minimumWidth = 0
            setPadding(0, 0, 0, 0)
            background = cardBg("#6B1622", "#170307", dp(10).toFloat(), dp(2))
            setOnClickListener { startActivity(Intent(this@MainActivity, StudioActivity::class.java)) }
        }, LinearLayout.LayoutParams(dp(42), dp(42)))

        val titleCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }
        titleCol.addView(TextView(this).apply {
            text = "SHADOW KEYBOARD"
            setTextColor(Color.parseColor("#FF2A3C"))
            textSize = spScale(19f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        })
        titleCol.addView(TextView(this).apply {
            text = "TYPE LIKE A LEGEND"
            setTextColor(Color.LTGRAY)
            textSize = spScale(9f)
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
            setPadding(dp(7), dp(4), dp(7), dp(4))
            background = cardBg("#D4A017", "#1D1304", dp(10).toFloat(), dp(2))
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        root.addView(topRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        // 2. Status Banner + Quick Test
        val statusRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val statusCard = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10), dp(6), dp(10), dp(6))
            background = cardBg(accentHex, "#160408", dp(14).toFloat(), dp(2))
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
            textSize = spScale(16f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, 0, dp(8), 0)
        })
        val stCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        stCol.addView(TextView(this).apply {
            text = if (enabled) "Keyboard Enabled" else "Enable Shadow KB"
            setTextColor(Color.parseColor("#00E676"))
            textSize = spScale(12f)
            typeface = Typeface.DEFAULT_BOLD
        })
        stCol.addView(TextView(this).apply {
            text = if (enabled) "Ready to type!" else "Tap to enable in Settings"
            setTextColor(Color.LTGRAY)
            textSize = spScale(9.5f)
        })
        statusCard.addView(stCol, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        val quickTestBtn = Button(this).apply {
            text = "⚡ QUICK TEST >"
            setTextColor(Color.WHITE)
            textSize = spScale(10.5f)
            typeface = Typeface.DEFAULT_BOLD
            minWidth = 0
            minimumWidth = 0
            setPadding(dp(4), dp(2), dp(4), dp(2))
            background = cardBg("#FF2A3C", "#4A0712", dp(14).toFloat(), dp(2))
            setOnClickListener { showQuickTestDialog() }
        }
        statusRow.addView(
            statusCard,
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1.25f).apply { rightMargin = dp(8) }
        )
        statusRow.addView(
            quickTestBtn,
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.9f)
        )
        root.addView(
            statusRow,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 0.85f).apply {
                topMargin = dp(8)
            }
        )

        // 3. 2-Column Feature Grid filling screen height proportionally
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
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f).apply { rightMargin = dp(6) }
            )
            row.addView(
                homeTile(right.first.first, right.first.second, right.second, accentHex),
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f).apply { leftMargin = dp(6) }
            )
            root.addView(
                row,
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f).apply {
                    topMargin = dp(6)
                }
            )
        }

        // 4. Privacy Center Row
        root.addView(
            homeTile("🛡", "Privacy Center", "Your Data, Your Control", accentHex),
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f).apply {
                topMargin = dp(6)
            }
        )

        // 5. Stats + Shadow PRO Row
        val statsProRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val statsBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(8), dp(6), dp(8), dp(6))
            background = cardBg("#8A1C2A", "#150408", dp(14).toFloat(), dp(2))
        }
        statsBox.addView(TextView(this).apply {
            text = "📊 Your Stats"
            setTextColor(Color.WHITE)
            textSize = spScale(10.5f)
            typeface = Typeface.DEFAULT_BOLD
        })
        val numsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(2), 0, 0)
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
            setPadding(dp(6), dp(6), dp(6), dp(6))
            background = cardBg("#D4A017", "#1F1203", dp(14).toFloat(), dp(2))
        }
        proBox.addView(TextView(this).apply {
            text = "👑 Shadow PRO"
            setTextColor(Color.parseColor("#FFD166"))
            textSize = spScale(11f)
            typeface = Typeface.DEFAULT_BOLD
        })
        proBox.addView(Button(this).apply {
            text = "UPGRADE NOW >"
            setTextColor(Color.WHITE)
            textSize = spScale(9f)
            typeface = Typeface.DEFAULT_BOLD
            minWidth = 0
            minimumWidth = 0
            setPadding(dp(2), dp(2), dp(2), dp(2))
            background = cardBg("#FF9F1C", "#4A2703", dp(8).toFloat(), dp(1))
            setOnClickListener {
                Toast.makeText(this@MainActivity, "Shadow PRO Active", Toast.LENGTH_SHORT).show()
            }
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(28)).apply { topMargin = dp(4) })

        statsProRow.addView(
            statsBox,
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1.25f).apply { rightMargin = dp(8) }
        )
        statsProRow.addView(
            proBox,
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.95f)
        )
        root.addView(
            statsProRow,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1.15f).apply {
                topMargin = dp(6)
            }
        )

        // 6. Bottom Navigation Bar
        root.addView(
            buildBottomBar("Home", accentHex),
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 0.95f).apply {
                topMargin = dp(6)
            }
        )

        setContentView(root)
    }

    private fun homeTile(icon: String, title: String, sub: String, strokeHex: String): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
            background = cardBg(strokeHex, "#140307", dp(13).toFloat(), dp(2))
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
                textSize = spScale(15f)
                setPadding(0, 0, dp(6), 0)
            })
            val col = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.VERTICAL }
            col.addView(TextView(this@MainActivity).apply {
                text = title
                setTextColor(Color.WHITE)
                textSize = spScale(11f)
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
                textSize = spScale(14f)
            })
        }
    }

    private fun buildBottomBar(activeTab: String, strokeHex: String): LinearLayout {
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(4), dp(4), dp(4), dp(4))
            background = cardBg("#6B1622", "#110205", dp(14).toFloat(), dp(2))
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
                setPadding(dp(2), dp(2), dp(2), dp(2))
                if (isSel) {
                    background = cardBg(strokeHex, "#2B060D", dp(11).toFloat(), dp(2))
                }
                setOnClickListener {
                    when (name) {
                        "Home" -> renderFullHomeScreen()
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
                textSize = spScale(12f)
                gravity = Gravity.CENTER
            })
            item.addView(TextView(this).apply {
                text = name
                setTextColor(if (isSel) Color.WHITE else Color.LTGRAY)
                textSize = spScale(9f)
                typeface = if (isSel) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                gravity = Gravity.CENTER
            })
            bar.addView(item, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f).apply {
                if (idx > 0) leftMargin = dp(3)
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
            setPadding(dp(14), dp(12), dp(14), dp(12))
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

    private fun dp(value: Int): Int {
        val density = resources.displayMetrics.density
        val widthDp = resources.configuration.screenWidthDp.coerceAtLeast(320)
        val scale = (widthDp / 390f).coerceIn(0.82f, 1.3f)
        return Math.round(value * density * scale)
    }

    private fun spScale(baseSp: Float): Float {
        val widthDp = resources.configuration.screenWidthDp.coerceAtLeast(320)
        val scale = (widthDp / 390f).coerceIn(0.85f, 1.25f)
        return baseSp * scale
    }

    private fun cardBg(strokeHex: String, fillHex: String, radius: Float, strokeW: Int): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radius
            setColor(Color.parseColor(fillHex))
            setStroke(strokeW, Color.parseColor(strokeHex))
        }
    }
}
