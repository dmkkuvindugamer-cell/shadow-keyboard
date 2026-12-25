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
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private val prefs by lazy {
        getSharedPreferences("shadow_kb_prefs", Context.MODE_PRIVATE)
    }

    private var activeTab: String = "Home"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        renderDashboard()
    }

    private fun renderDashboard() {
        val outerFrame = FrameLayout(this).apply {
            setBackgroundColor(Color.parseColor("#070204"))
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        val scroll = ScrollView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            ).apply {
                bottomMargin = 148
            }
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20, 20, 20, 24)
        }

        // Top Brand Banner
        val banner = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(20, 24, 20, 24)
            background = neonCard("#FF2A3C", "#180408", 24f)
        }
        banner.addView(TextView(this).apply {
            text = "SHADOW KEYBOARD"
            setTextColor(Color.parseColor("#FF2A3C"))
            textSize = 26f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        })
        banner.addView(TextView(this).apply {
            text = "TYPE LIKE A LEGEND"
            setTextColor(Color.WHITE)
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(0, 4, 0, 0)
        })
        root.addView(banner)

        // Keyboard Active + Quick Test Row
        val activeRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(16, 12, 16, 12)
            background = neonCard("#FF2A3C", "#140407", 20f)
        }

        val statusBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        statusBox.addView(TextView(this).apply {
            text = if (isShadowImeEnabled()) "✓  Keyboard Active" else "•  Enable Shadow KB"
            setTextColor(Color.parseColor("#00E676"))
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
        })
        statusBox.addView(TextView(this).apply {
            text = if (isShadowImeEnabled()) "Ready to type!" else "Tap to open Input Settings"
            setTextColor(Color.LTGRAY)
            textSize = 12f
        })
        activeRow.addView(statusBox, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        val btnQuickTest = Button(this).apply {
            text = "⚡ Quick Test >"
            setTextColor(Color.WHITE)
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            background = neonCard("#FF2A3C", "#2A060D", 16f)
            setOnClickListener { showQuickTestDialog() }
        }
        activeRow.addView(btnQuickTest)

        root.addView(
            activeRow,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = 14
            }
        )

        // 3x3 Feature Grid
        val gridItems = listOf(
            Triple("🎨", "Theme Store", "Download & Apply Themes"),
            Triple("🌈", "RGB Studio", "Customize RGB Effects"),
            Triple("🤖", "AI Studio", "Smart AI Tools"),
            Triple("🎮", "Gaming Mode", "Optimized for Gamers"),
            Triple("🎁", "Daily Rewards", "Get Free Rewards"),
            Triple("☁️", "Cloud Backup", "Backup & Restore"),
            Triple("👑", "Premium Store", "Unlock Premium Features"),
            Triple("👤", "User Profile", "Manage Your Account"),
            Triple("⚙️", "Settings", "Customize Your Keyboard")
        )

        for (rowIdx in 0 until 3) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
            }
            for (colIdx in 0 until 3) {
                val item = gridItems[rowIdx * 3 + colIdx]
                val card = buildFeatureCard(item.first, item.second, item.third) {
                    handleFeatureClick(item.second)
                }
                row.addView(
                    card,
                    LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                        setMargins(5, 5, 5, 5)
                    }
                )
            }
            root.addView(
                row,
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = if (rowIdx == 0) 12 else 0
                }
            )
        }

        // Bottom Split: Ultimate Pro Promo + Your Stats & Be a Legend
        val bottomSplit = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        val proCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(14, 14, 14, 14)
            background = neonCard("#FF6D00", "#190609", 20f)
        }
        proCard.addView(TextView(this).apply {
            text = "SHADOW KEYBOARD\nULTIMATE PRO"
            setTextColor(Color.parseColor("#FFD600"))
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
        })
        proCard.addView(TextView(this).apply {
            text = "✓ More Themes\n✓ Powerful AI\n✓ Next Level Experience"
            setTextColor(Color.WHITE)
            textSize = 11f
            setPadding(0, 8, 0, 10)
        })
        proCard.addView(Button(this).apply {
            text = "👑 Upgrade Now >"
            setTextColor(Color.WHITE)
            textSize = 11f
            typeface = Typeface.DEFAULT_BOLD
            background = neonCard("#FFD600", "#3B1800", 14f)
            setOnClickListener {
                Toast.makeText(this@MainActivity, "Shadow Ultimate Pro", Toast.LENGTH_SHORT).show()
            }
        })

        val rightCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        val statsCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(12, 12, 12, 12)
            background = neonCard("#FF2A3C", "#140407", 18f)
        }
        statsCard.addView(TextView(this).apply {
            text = "📊 Your Stats"
            setTextColor(Color.WHITE)
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
        })

        val metricsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 8, 0, 0)
        }
        val statsData = listOf(
            "12.5K" to "Total Taps",
            "98%" to "Accuracy",
            prefs.getInt("pref_rewards_count", 47).toString() to "Rewards"
        )
        statsData.forEach { (valText, lblText) ->
            val col = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
            }
            col.addView(TextView(this).apply {
                text = valText
                setTextColor(Color.WHITE)
                textSize = 13f
                typeface = Typeface.DEFAULT_BOLD
            })
            col.addView(TextView(this).apply {
                text = lblText
                setTextColor(Color.LTGRAY)
                textSize = 9f
            })
            metricsRow.addView(col, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        }
        statsCard.addView(metricsRow)

        val legendCard = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(12, 12, 12, 12)
            background = neonCard("#FF2A3C", "#160408", 18f)
        }
        legendCard.addView(TextView(this).apply {
            text = "🏆 Be a Legend!"
            setTextColor(Color.parseColor("#FFD600"))
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
        })

        rightCol.addView(statsCard)
        rightCol.addView(
            legendCard,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = 10
            }
        )

        bottomSplit.addView(
            proCard,
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.15f).apply {
                rightMargin = 6
            }
        )
        bottomSplit.addView(
            rightCol,
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                leftMargin = 6
            }
        )

        root.addView(
            bottomSplit,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = 14
            }
        )

        scroll.addView(root)
        outerFrame.addView(scroll)

        // Fixed Bottom Navigation Bar matching image: Home, Keyboard, Themes, Rewards (3), PRO, More
        val navBar = buildBottomNavBar()
        val navParams = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            132,
            Gravity.BOTTOM
        ).apply {
            leftMargin = 12
            rightMargin = 12
            bottomMargin = 10
        }
        outerFrame.addView(navBar, navParams)

        setContentView(outerFrame)
    }

    private fun buildBottomNavBar(): LinearLayout {
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(8, 6, 8, 6)
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 28f
                setColor(Color.parseColor("#0D0205"))
                setStroke(3, Color.parseColor("#FF2A3C"))
            }
        }

        val badgeCount = prefs.getInt("pref_badge_rewards", 3)
        val tabs = listOf(
            Triple("🏠", "Home", 0),
            Triple("⌨️", "Keyboard", 0),
            Triple("🎨", "Themes", 0),
            Triple("🎁", "Rewards", badgeCount),
            Triple("👑", "PRO", 0),
            Triple("•••", "More", 0)
        )

        tabs.forEach { (icon, label, badge) ->
            val isSelected = activeTab == label
            val slot = FrameLayout(this).apply {
                background = if (isSelected) {
                    GradientDrawable().apply {
                        shape = GradientDrawable.RECTANGLE
                        cornerRadius = 22f
                        setColor(Color.parseColor("#38060E"))
                        setStroke(3, Color.parseColor("#FF2A3C"))
                    }
                } else {
                    null
                }
                setOnClickListener {
                    activeTab = label
                    handleNavTab(label)
                    renderDashboard()
                }
            }

            val col = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
            }

            col.addView(TextView(this).apply {
                text = icon
                textSize = 18f
                gravity = Gravity.CENTER
            })
            col.addView(TextView(this).apply {
                text = label
                textSize = 11f
                typeface = if (isSelected) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                setTextColor(if (isSelected) Color.parseColor("#FF3B4B") else Color.WHITE)
                gravity = Gravity.CENTER
            })

            slot.addView(col)

            if (badge > 0) {
                val badgeTv = TextView(this).apply {
                    text = badge.toString()
                    textSize = 10f
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(Color.WHITE)
                    gravity = Gravity.CENTER
                    background = GradientDrawable().apply {
                        shape = GradientDrawable.OVAL
                        setColor(Color.parseColor("#FF1E2D"))
                    }
                }
                val bParams = FrameLayout.LayoutParams(36, 36, Gravity.TOP or Gravity.END).apply {
                    topMargin = 4
                    rightMargin = 8
                }
                slot.addView(badgeTv, bParams)
            }

            bar.addView(
                slot,
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f).apply {
                    setMargins(2, 2, 2, 2)
                }
            )
        }

        return bar
    }

    private fun buildFeatureCard(
        emojiIcon: String,
        title: String,
        subtitle: String,
        onClick: () -> Unit
    ): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(10, 14, 10, 14)
            background = neonCard("#FF2A3C", "#160408", 18f)
            setOnClickListener { onClick() }

            addView(TextView(this@MainActivity).apply {
                text = emojiIcon
                textSize = 24f
                gravity = Gravity.CENTER
            })
            addView(TextView(this@MainActivity).apply {
                text = title
                setTextColor(Color.WHITE)
                textSize = 12f
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                setPadding(0, 6, 0, 2)
            })
            addView(TextView(this@MainActivity).apply {
                text = subtitle
                setTextColor(Color.LTGRAY)
                textSize = 9f
                gravity = Gravity.CENTER
            })
        }
    }

    private fun handleFeatureClick(title: String) {
        when (title) {
            "RGB Studio", "Gaming Mode" -> {
                startActivity(Intent(this, RgbStudioActivity::class.java))
            }
            "Daily Rewards" -> {
                val nextCount = prefs.getInt("pref_rewards_count", 47) + 1
                prefs.edit()
                    .putInt("pref_rewards_count", nextCount)
                    .putInt("pref_badge_rewards", 0)
                    .apply()
                Toast.makeText(this, "Claimed! Rewards: $nextCount", Toast.LENGTH_SHORT).show()
                renderDashboard()
            }
            "Settings" -> {
                try {
                    startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
                } catch (_: Exception) {
                    Toast.makeText(this, "Open Input Settings", Toast.LENGTH_SHORT).show()
                }
            }
            "User Profile" -> {
                startActivity(Intent(this, UserProfileActivity::class.java))
            }
            else -> {
                Toast.makeText(this, "$title opened", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun handleNavTab(label: String) {
        when (label) {
            "Keyboard" -> {
                val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                imm?.showInputMethodPicker()
            }
            "Themes" -> startActivity(Intent(this, RgbStudioActivity::class.java))
            "Rewards" -> {
                prefs.edit().putInt("pref_badge_rewards", 0).apply()
                handleFeatureClick("Daily Rewards")
            }
            "PRO" -> Toast.makeText(this, "Shadow Ultimate Pro", Toast.LENGTH_SHORT).show()
            "More" -> handleFeatureClick("Settings")
            else -> Toast.makeText(this, "Home", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showQuickTestDialog() {
        val input = EditText(this).apply {
            hint = "Type here to test Shadow Keyboard..."
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
            setBackgroundColor(Color.parseColor("#180509"))
            setPadding(16, 16, 16, 16)
        }
        AlertDialog.Builder(this)
            .setTitle("⚡ Quick Keyboard Test")
            .setView(input)
            .setPositiveButton("Done", null)
            .show()
    }

    private fun isShadowImeEnabled(): Boolean {
        return try {
            val enabled = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_INPUT_METHODS).orEmpty()
            enabled.contains(packageName)
        } catch (_: Exception) {
            false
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

    private fun openKeyboardSettingsAndSync() {
        try {
            getSharedPreferences("shadow_kb_prefs", MODE_PRIVATE)
                .edit()
                .putLong("pref_last_settings_sync", System.currentTimeMillis())
                .apply()
            sendBroadcast(Intent("com.shadow.kb.ACTION_SYNC_PREFS").apply {
                setPackage(packageName)
            })
            startActivity(Intent(android.provider.Settings.ACTION_INPUT_METHOD_SETTINGS))
        } catch (_: Exception) {
            Toast.makeText(this, "Open Android Settings > Languages & Input > On-screen keyboard", Toast.LENGTH_SHORT).show()
        }
    }
}
