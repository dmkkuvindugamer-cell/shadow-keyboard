package com.shadow.kb

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

class UserProfileActivity : AppCompatActivity() {

    private val prefs by lazy {
        getSharedPreferences("shadow_kb_prefs", Context.MODE_PRIVATE)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableFullScreen()
        render()
    }

    private fun enableFullScreen() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        val ctrl = WindowInsetsControllerCompat(window, window.decorView)
        ctrl.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    }

    private fun render() {
        val accentHex = safeHex(prefs.getString("pref_rgb_accent_hex", "#FF2A3C"))
        val coins = prefs.getInt("pref_coins", 12450)

        val outer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#060103"))
            layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        }
        ViewCompat.setOnApplyWindowInsetsListener(outer) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        val scroll = ScrollView(this).apply { isFillViewport = true }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(14))
        }

        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        topBar.addView(Button(this).apply {
            text = "<"
            setTextColor(Color.WHITE)
            textSize = spScale(16f)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#190409"))
                setStroke(dp(2), Color.parseColor(accentHex))
            }
            setOnClickListener { finish() }
        }, LinearLayout.LayoutParams(dp(42), dp(42)))

        val tCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }
        tCol.addView(TextView(this).apply {
            text = "PROFILE"
            setTextColor(Color.WHITE)
            textSize = spScale(19f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        })
        tCol.addView(TextView(this).apply {
            text = "• Account • Progress • Rewards •"
            setTextColor(Color.LTGRAY)
            textSize = spScale(9.5f)
            gravity = Gravity.CENTER
        })
        topBar.addView(tCol, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        topBar.addView(TextView(this).apply {
            text = "👑"
            textSize = spScale(20f)
            gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(dp(42), dp(42)))
        root.addView(topBar)

        // User Banner Card
        val userCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(12), dp(12), dp(12))
            background = card(accentHex, "#150307", dp(18).toFloat(), dp(2))
        }
        val uTop = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        uTop.addView(TextView(this).apply {
            text = "🥷"
            textSize = spScale(34f)
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(6), dp(12), dp(6))
        })
        val uInfo = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        uInfo.addView(TextView(this).apply {
            text = "Shadow User"
            setTextColor(Color.WHITE)
            textSize = spScale(18f)
            typeface = Typeface.DEFAULT_BOLD
        })
        val badges = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(4), 0, 0)
        }
        badges.addView(TextView(this).apply {
            text = "👑 PRO"
            setTextColor(Color.parseColor("#FFD166"))
            textSize = spScale(9.5f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(8), dp(2), dp(8), dp(2))
            background = card("#D4A017", "#2A1803", dp(8).toFloat(), dp(1))
        })
        badges.addView(TextView(this).apply {
            text = "Level 12"
            setTextColor(Color.WHITE)
            textSize = spScale(9.5f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(8), dp(2), dp(8), dp(2))
            background = card("#FF2A3C", "#3A060E", dp(8).toFloat(), dp(1))
        }.apply { (layoutParams as? ViewGroup.MarginLayoutParams)?.leftMargin = dp(6) })
        uInfo.addView(badges)
        uTop.addView(uInfo)
        userCard.addView(uTop)

        val xpRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(10), 0, dp(4))
        }
        xpRow.addView(TextView(this).apply {
            text = "XP"
            setTextColor(Color.LTGRAY)
            textSize = spScale(10f)
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        xpRow.addView(TextView(this).apply {
            text = "2,340 / 3,000 XP"
            setTextColor(Color.WHITE)
            textSize = spScale(10.5f)
            typeface = Typeface.DEFAULT_BOLD
        })
        userCard.addView(xpRow)
        userCard.addView(ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 3000
            progress = 2340
        })
        userCard.addView(TextView(this).apply {
            text = "660 XP to Level 13"
            setTextColor(Color.LTGRAY)
            textSize = spScale(9.5f)
            setPadding(0, dp(4), 0, 0)
        })
        root.addView(userCard, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(10)
        })

        // 2-Column Profile Stat Tiles
        val statPairs = listOf(
            ("🪙", "$coins", "Coins") to ("💎", "28", "Gems"),
            ("⌨", "45,320", "Total Taps") to ("🎯", "96%", "Accuracy"),
            ("⚡", "68 WPM", "Typing Speed") to ("🔥", "7", "Day Streak")
        )
        statPairs.forEach { (a, b) ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            row.addView(statTile(a.first, a.second, a.third, accentHex),
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { rightMargin = dp(6) })
            row.addView(statTile(b.first, b.second, b.third, accentHex),
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { leftMargin = dp(6) })
            root.addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(8)
            })
        }

        // Menu List Rows
        data class ProfileRowItem(val icon: String, val label: String, val badge: String)
        val profileRows = listOf(
            ProfileRowItem("🎨", "My Themes", "6 Owned"),
            ProfileRowItem("🎛", "My Presets", "3 Saved"),
            ProfileRowItem("🏆", "Achievements", "12 / 30"),
            ProfileRowItem("🎁", "Daily Rewards", "Ready"),
            ProfileRowItem("☁", "Cloud Backup", "Synced"),
            ProfileRowItem("⚙", "Settings", ""),
            ProfileRowItem("🛡", "Privacy", ""),
            ProfileRowItem("🎧", "Help and Support", ""),
            ProfileRowItem("ℹ", "About", "v2.4.1")
        )
        profileRows.forEach { item ->
            val r = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(12), dp(10), dp(12), dp(10))
                background = card("#5A131D", "#120206", dp(12).toFloat(), dp(1))
                setOnClickListener {
                    if (item.label == "Settings") {
                        startActivity(Intent(this@UserProfileActivity, SettingsActivity::class.java))
                    } else {
                        startActivity(Intent(this@UserProfileActivity, StudioActivity::class.java))
                    }
                }
            }
            r.addView(TextView(this).apply {
                text = item.icon
                textSize = spScale(14f)
                setPadding(0, 0, dp(10), 0)
            })
            r.addView(TextView(this).apply {
                text = item.label
                setTextColor(Color.WHITE)
                textSize = spScale(12f)
                typeface = Typeface.DEFAULT_BOLD
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            if (item.badge.isNotEmpty()) {
                r.addView(TextView(this).apply {
                    text = item.badge
                    setTextColor(Color.parseColor("#00E676"))
                    textSize = spScale(10.5f)
                    typeface = Typeface.DEFAULT_BOLD
                    setPadding(0, 0, dp(6), 0)
                })
            }
            r.addView(TextView(this).apply {
                text = "›"
                setTextColor(Color.LTGRAY)
                textSize = spScale(14f)
            })
            root.addView(r, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(6)
            })
        }

        scroll.addView(root)
        outer.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        outer.addView(bottomNav("Profile", accentHex), LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(58)))
        setContentView(outer)
    }

    private fun statTile(ic: String, big: String, sub: String, strokeHex: String): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10), dp(10), dp(10), dp(10))
            background = card(strokeHex, "#140307", dp(14).toFloat(), dp(2))
            addView(TextView(this@UserProfileActivity).apply {
                text = ic
                textSize = spScale(20f)
                setPadding(0, 0, dp(8), 0)
            })
            val col = LinearLayout(this@UserProfileActivity).apply { orientation = LinearLayout.VERTICAL }
            col.addView(TextView(this@UserProfileActivity).apply {
                text = big
                setTextColor(Color.WHITE)
                textSize = spScale(15f)
                typeface = Typeface.DEFAULT_BOLD
            })
            col.addView(TextView(this@UserProfileActivity).apply {
                text = sub
                setTextColor(Color.LTGRAY)
                textSize = spScale(9.5f)
            })
            addView(col)
        }
    }

    private fun bottomNav(active: String, strokeHex: String): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(6), dp(4), dp(6), dp(4))
            setBackgroundColor(Color.parseColor("#090204"))
            listOf("🏠" to "Home", "⌨" to "Keyboard", "🎨" to "Studio", "🛒" to "Store", "👤" to "Profile").forEachIndexed { i, (ic, name) ->
                val sel = name == active
                val cell = LinearLayout(this@UserProfileActivity).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    if (sel) background = card(strokeHex, "#2B060D", dp(12).toFloat(), dp(2))
                    setOnClickListener {
                        when (name) {
                            "Home" -> {
                                startActivity(Intent(this@UserProfileActivity, MainActivity::class.java))
                                finish()
                            }
                            "Keyboard" -> startActivity(Intent(this@UserProfileActivity, StudioActivity::class.java).apply {
                                putExtra("studio_section", "keyboard")
                            })
                            "Studio" -> startActivity(Intent(this@UserProfileActivity, RgbStudioActivity::class.java))
                            "Store" -> startActivity(Intent(this@UserProfileActivity, StudioActivity::class.java).apply {
                                putExtra("studio_section", "store")
                            })
                            "Profile" -> render()
                        }
                    }
                }
                cell.addView(TextView(this@UserProfileActivity).apply {
                    text = ic
                    textSize = spScale(13f)
                    gravity = Gravity.CENTER
                })
                cell.addView(TextView(this@UserProfileActivity).apply {
                    text = name
                    setTextColor(if (sel) Color.WHITE else Color.LTGRAY)
                    textSize = spScale(9.5f)
                    gravity = Gravity.CENTER
                })
                addView(cell, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f).apply {
                    if (i > 0) leftMargin = dp(4)
                })
            }
        }
    }

    private fun safeHex(raw: String?): String {
        val s = raw ?: "#FF2A3C"
        return try {
            Color.parseColor(s)
            s
        } catch (_: Exception) {
            "#FF2A3C"
        }
    }

    private fun dp(v: Int): Int {
        val w = resources.configuration.screenWidthDp.coerceAtLeast(320)
        val scale = (w / 390f).coerceIn(0.85f, 1.3f)
        return Math.round(v * resources.displayMetrics.density * scale)
    }

    private fun spScale(v: Float): Float {
        val w = resources.configuration.screenWidthDp.coerceAtLeast(320)
        val scale = (w / 390f).coerceIn(0.88f, 1.25f)
        return v * scale
    }

    private fun card(strokeHex: String, fillHex: String, radius: Float, strokeW: Int): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radius
            setColor(Color.parseColor(fillHex))
            setStroke(strokeW, Color.parseColor(strokeHex))
        }
    }
}
