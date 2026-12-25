package com.shadow.kb

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat

class UserProfileActivity : AppCompatActivity() {

    private val prefs by lazy {
        getSharedPreferences("shadow_kb_prefs", Context.MODE_PRIVATE)
    }

    data class MenuItem(val ic: String, val title: String, val badge: String)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        render()
    }

    private fun render() {
        val stroke = "#FF2A3C"
        val coins = prefs.getInt("pref_coins", 12450)

        val outer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#060103"))
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }
        ViewCompat.setOnApplyWindowInsetsListener(outer) { v, insets ->
            val b = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(b.left, b.top, b.right, b.bottom)
            insets
        }

        val scroll = ScrollView(this).apply { isFillViewport = true }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(14))
        }

        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        top.addView(Button(this).apply {
            text = "<"
            setTextColor(Color.WHITE)
            background = card(stroke, "#190409", dp(20).toFloat(), dp(2))
            setOnClickListener { finish() }
        }, LinearLayout.LayoutParams(dp(40), dp(40)))

        val tCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }
        tCol.addView(TextView(this).apply {
            text = "PROFILE"
            setTextColor(Color.WHITE)
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        })
        tCol.addView(TextView(this).apply {
            text = "• Account • Progress • Rewards •"
            setTextColor(Color.LTGRAY)
            textSize = 9.5f
            gravity = Gravity.CENTER
        })
        top.addView(tCol, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        top.addView(TextView(this).apply {
            text = "👑"
            textSize = 20f
            gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(dp(40), dp(40)))
        root.addView(top)

        val userCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(12), dp(12), dp(12))
            background = card(stroke, "#150307", dp(16).toFloat(), dp(2))
        }
        userCard.addView(TextView(this).apply {
            text = "🥷  Shadow User   [👑 PRO] [Level 12]"
            setTextColor(Color.WHITE)
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
        })
        userCard.addView(ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 3000
            progress = 2340
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(14)).apply {
            topMargin = dp(8)
        })
        root.addView(userCard, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(10)
        })

        val statRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf("🪙 $coins" to "Coins", "⌨ 45,320" to "Total Taps", "⚡ 68 WPM" to "Speed").forEachIndexed { i, (big, sub) ->
            val sc = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(6), dp(8), dp(6), dp(8))
                background = card(stroke, "#140307", dp(12).toFloat(), dp(2))
            }
            sc.addView(TextView(this).apply {
                text = big
                setTextColor(Color.WHITE)
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
            })
            sc.addView(TextView(this).apply {
                text = sub
                setTextColor(Color.LTGRAY)
                textSize = 9.5f
                gravity = Gravity.CENTER
            })
            statRow.addView(sc, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                if (i > 0) leftMargin = dp(6)
            })
        }
        root.addView(statRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(10)
        })

        val menuItems = listOf(
            MenuItem("🎨", "My Themes", "6 Owned"),
            MenuItem("🎛", "My Presets", "3 Saved"),
            MenuItem("🏆", "Achievements", "12 / 30"),
            MenuItem("🎁", "Daily Rewards", "Ready"),
            MenuItem("☁", "Cloud Backup", "Synced"),
            MenuItem("⚙", "Settings", ""),
            MenuItem("🛡", "Privacy", ""),
            MenuItem("🎧", "Help and Support", ""),
            MenuItem("ℹ", "About", "v2.4.1")
        )

        menuItems.forEach { m ->
            val r = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(12), dp(10), dp(12), dp(10))
                background = card("#5A131D", "#120206", dp(12).toFloat(), dp(1))
                setOnClickListener {
                    if (m.title == "Settings") {
                        startActivity(Intent(this@UserProfileActivity, SettingsActivity::class.java))
                    } else {
                        startActivity(Intent(this@UserProfileActivity, StudioActivity::class.java))
                    }
                }
            }
            r.addView(TextView(this).apply {
                text = "${m.ic}  ${m.title}"
                setTextColor(Color.WHITE)
                typeface = Typeface.DEFAULT_BOLD
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            if (m.badge.isNotEmpty()) {
                r.addView(TextView(this).apply {
                    text = m.badge
                    setTextColor(Color.parseColor("#00E676"))
                    textSize = 10.5f
                    setPadding(0, 0, dp(6), 0)
                })
            }
            r.addView(TextView(this).apply {
                text = "›"
                setTextColor(Color.LTGRAY)
            })
            root.addView(r, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(6)
            })
        }

        scroll.addView(root)
        outer.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(outer)
    }

    private fun dp(v: Int) = Math.round(v * resources.displayMetrics.density)
    private fun card(stroke: String, fill: String, r: Float, w: Int) = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE; cornerRadius = r
        setColor(Color.parseColor(fill)); setStroke(w, Color.parseColor(stroke))
    }
}
