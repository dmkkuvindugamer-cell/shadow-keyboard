package com.shadow.kb

import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.ViewGroup
import android.view.WindowManager
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

class MainActivity : AppCompatActivity() {

    private val prefs by lazy {
        getSharedPreferences("shadow_kb_prefs", Context.MODE_PRIVATE)
    }

    data class TileSpec(val icon: String, val title: String, val sub: String)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableFullScreen()
        renderHome()
    }

    override fun onResume() {
        super.onResume()
        enableFullScreen()
        renderHome()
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
        ctrl.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    }

    private fun isKeyboardEnabled(): Boolean {
        return try {
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            imm?.enabledInputMethodList?.any { it.packageName == packageName } == true
        } catch (_: Exception) {
            false
        }
    }

    private fun renderHome() {
        val accentHex = safeHex(prefs.getString("pref_rgb_accent_hex", "#FF2A3C"))
        val enabled = isKeyboardEnabled()

        val outer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#060103"))
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }
        ViewCompat.setOnApplyWindowInsetsListener(outer) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            setBackgroundColor(Color.parseColor("#060103"))
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(14))
        }

        // Top Bar
        val topRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        topRow.addView(Button(this).apply {
            text = "☰"
            setTextColor(Color.WHITE)
            textSize = spScale(15f)
            minWidth = 0; minimumWidth = 0
            background = card("#6B1622", "#170307", dp(10).toFloat(), dp(2))
            setOnClickListener { openTab("Keyboard") }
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
            background = card("#D4A017", "#1D1304", dp(10).toFloat(), dp(2))
            setOnClickListener { openFeatureDialog("Premium Store") }
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        root.addView(topRow)

        // Status + Quick Test
        val statusRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val statusCard = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10), dp(8), dp(10), dp(8))
            background = card(accentHex, "#160408", dp(14).toFloat(), dp(2))
            setOnClickListener {
                try {
                    startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
                } catch (_: Exception) {
                    Toast.makeText(this@MainActivity, "Enable Shadow Keyboard in Input Settings", Toast.LENGTH_SHORT).show()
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

        val quickBtn = Button(this).apply {
            text = "⚡ QUICK TEST >"
            setTextColor(Color.WHITE)
            textSize = spScale(10.5f)
            typeface = Typeface.DEFAULT_BOLD
            minWidth = 0; minimumWidth = 0
            background = card("#FF2A3C", "#4A0712", dp(14).toFloat(), dp(2))
            setOnClickListener { showQuickTest() }
        }
        statusRow.addView(statusCard, LinearLayout.LayoutParams(0, dp(54), 1.25f).apply { rightMargin = dp(8) })
        statusRow.addView(quickBtn, LinearLayout.LayoutParams(0, dp(54), 0.9f))
        root.addView(statusRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(10)
        })

        // Live Preview Card
        val previewCard = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = card(accentHex, "#180409", dp(16).toFloat(), dp(2))
            setOnClickListener { openTab("Studio") }
        }
        previewCard.addView(TextView(this).apply {
            text = "⌨"
            setTextColor(Color.parseColor("#FF4D5E"))
            textSize = spScale(22f)
            setPadding(0, 0, dp(10), 0)
        })
        val pCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        pCol.addView(TextView(this).apply {
            text = "Live Preview  •"
            setTextColor(Color.parseColor("#FF5C6C"))
            textSize = spScale(10f)
            typeface = Typeface.DEFAULT_BOLD
        })
        pCol.addView(TextView(this).apply {
            text = prefs.getString("pref_active_theme_name", "Shadow Neon X1") ?: "Shadow Neon X1"
            setTextColor(Color.WHITE)
            textSize = spScale(14f)
            typeface = Typeface.DEFAULT_BOLD
        })
        pCol.addView(TextView(this).apply {
            text = "Tap to see it in action"
            setTextColor(Color.LTGRAY)
            textSize = spScale(9.5f)
        })
        previewCard.addView(pCol, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        previewCard.addView(Button(this).apply {
            text = "VIEW >"
            setTextColor(Color.WHITE)
            textSize = spScale(10f)
            typeface = Typeface.DEFAULT_BOLD
            minWidth = 0; minimumWidth = 0
            setPadding(dp(8), dp(2), dp(8), dp(2))
            background = card("#FF2A3C", "#4D0712", dp(10).toFloat(), dp(1))
            setOnClickListener { openTab("Studio") }
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(34)))
        root.addView(previewCard, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(10)
        })

        // All 18 Feature Cards
        val rows = listOf(
            TileSpec("⌨", "Keyboard Manager", "Setup & Customize") to TileSpec("🎨", "Theme Store", "Download Themes"),
            TileSpec("🌈", "RGB Studio", "Create RGB Effects") to TileSpec("🤖", "AI Studio", "Smart AI Tools"),
            TileSpec("🎮", "Gaming Mode", "Optimize for Gamers") to TileSpec("🔊", "Sound Studio", "Customize Sounds"),
            TileSpec("📋", "Clipboard Manager", "History & Quick Paste") to TileSpec("🌐", "Language Center", "Sinhala / English"),
            TileSpec("🖼", "Wallpaper Sync", "Sync Your Style") to TileSpec("📏", "Unit Converter", "Length, Weight & More"),
            TileSpec("😊", "Emoji Studio", "Express More") to TileSpec("A", "Font Studio", "Stylish Fonts"),
            TileSpec("☺", "Sticker Maker", "Create Your Own") to TileSpec("文A", "Translate", "Translate Instantly"),
            TileSpec("🎁", "Daily Rewards", "Get Free Rewards") to TileSpec("☁", "Cloud Backup", "Backup & Restore"),
            TileSpec("👑", "Premium Store", "Unlock Premium") to TileSpec("🛡", "Privacy Center", "Your Data, Your Control")
        )
        rows.forEach { (left, right) ->
            val r = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            r.addView(featureCard(left, accentHex),
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { rightMargin = dp(6) })
            r.addView(featureCard(right, accentHex),
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { leftMargin = dp(6) })
            root.addView(r, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(8)
            })
        }

        // Stats + PRO
        val bottomStats = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val statsCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), dp(8), dp(10), dp(8))
            background = card("#8A1C2A", "#150408", dp(14).toFloat(), dp(2))
        }
        statsCard.addView(TextView(this).apply {
            text = "📊 Your Stats"
            setTextColor(Color.WHITE)
            textSize = spScale(11f)
            typeface = Typeface.DEFAULT_BOLD
        })
        val sRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(4), 0, 0)
        }
        listOf("12.5K" to "Total Taps", "98%" to "Accuracy", "48" to "Rewards").forEach { (v, l) ->
            val col = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
            }
            col.addView(TextView(this).apply {
                text = v
                setTextColor(Color.WHITE)
                textSize = spScale(12f)
                typeface = Typeface.DEFAULT_BOLD
            })
            col.addView(TextView(this).apply {
                text = l
                setTextColor(Color.LTGRAY)
                textSize = spScale(8.5f)
            })
            sRow.addView(col, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        }
        statsCard.addView(sRow)

        val proCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(8), dp(8), dp(8))
            background = card("#D4A017", "#1F1203", dp(14).toFloat(), dp(2))
        }
        proCard.addView(TextView(this).apply {
            text = "👑 Shadow PRO"
            setTextColor(Color.parseColor("#FFD166"))
            textSize = spScale(11.5f)
            typeface = Typeface.DEFAULT_BOLD
        })
        proCard.addView(TextView(this).apply {
            text = "Unlock All Features"
            setTextColor(Color.LTGRAY)
            textSize = spScale(8.5f)
        })
        proCard.addView(Button(this).apply {
            text = "UPGRADE NOW >"
            setTextColor(Color.WHITE)
            textSize = spScale(9.5f)
            typeface = Typeface.DEFAULT_BOLD
            minWidth = 0; minimumWidth = 0
            setPadding(dp(4), dp(2), dp(4), dp(2))
            background = card("#FF9F1C", "#4A2703", dp(8).toFloat(), dp(1))
            setOnClickListener { openFeatureDialog("Premium Store") }
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(32)).apply { topMargin = dp(4) })

        bottomStats.addView(statsCard, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.15f).apply { rightMargin = dp(8) })
        bottomStats.addView(proCard, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        root.addView(bottomStats, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(10)
        })

        scroll.addView(root)
        outer.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        outer.addView(navBar("Home", accentHex), LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(58)))
        setContentView(outer)
    }

    private fun featureCard(spec: TileSpec, strokeHex: String): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(9), dp(8), dp(9), dp(8))
            background = card(strokeHex, "#140307", dp(14).toFloat(), dp(2))
            setOnClickListener {
                when (spec.title) {
                    "Keyboard Manager" -> openTab("Keyboard")
                    "Theme Store", "Premium Store" -> openTab("Store")
                    "RGB Studio" -> openTab("Studio")
                    else -> openFeatureDialog(spec.title)
                }
            }
            addView(TextView(this@MainActivity).apply {
                text = spec.icon
                setTextColor(Color.WHITE)
                textSize = spScale(16f)
                setPadding(0, 0, dp(7), 0)
            })
            val col = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.VERTICAL }
            col.addView(TextView(this@MainActivity).apply {
                text = spec.title
                setTextColor(Color.WHITE)
                textSize = spScale(11.5f)
                typeface = Typeface.DEFAULT_BOLD
            })
            col.addView(TextView(this@MainActivity).apply {
                text = spec.sub
                setTextColor(Color.LTGRAY)
                textSize = spScale(9f)
            })
            addView(col, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            addView(TextView(this@MainActivity).apply {
                text = "›"
                setTextColor(Color.WHITE)
                textSize = spScale(14f)
            })
        }
    }

    private fun openFeatureDialog(title: String) {
        when (title) {
            "Language Center" -> {
                val opts = arrayOf("සිංහල (Sinhala)", "English", "Singlish")
                AlertDialog.Builder(this)
                    .setTitle("🌐 Language Center")
                    .setItems(opts) { _, which ->
                        val mode = when (which) { 0 -> "sinhala"; 1 -> "english"; else -> "singlish" }
                        prefs.edit().putString("pref_input_mode", mode).putBoolean("pref_sinhala_mode", mode != "english").apply()
                        broadcastSync()
                        Toast.makeText(this, "Active Mode: ${opts[which]}", Toast.LENGTH_SHORT).show()
                    }.show()
            }
            "Gaming Mode" -> {
                val active = !prefs.getBoolean("pref_gaming_mode", false)
                prefs.edit().putBoolean("pref_gaming_mode", active).putBoolean("pref_x_mode", active).apply()
                broadcastSync()
                Toast.makeText(this, if (active) "Gaming Mode ON" else "Gaming Mode OFF", Toast.LENGTH_SHORT).show()
            }
            "Sound Studio" -> {
                val cur = prefs.getBoolean("pref_sound_effects", true)
                prefs.edit().putBoolean("pref_sound_effects", !cur).apply()
                broadcastSync()
                Toast.makeText(this, if (!cur) "Sound Effects ON" else "Sound Effects OFF", Toast.LENGTH_SHORT).show()
            }
            "Clipboard Manager" -> {
                val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                val clip = cm?.primaryClip?.getItemAt(0)?.coerceToText(this)?.toString().orEmpty()
                AlertDialog.Builder(this)
                    .setTitle("📋 Clipboard Manager")
                    .setMessage(if (clip.isNotBlank()) "Latest Clip:\n$clip" else "Clipboard is ready. Copy text anywhere.")
                    .setPositiveButton("OK", null)
                    .show()
            }
            "Daily Rewards" -> {
                val coins = prefs.getInt("pref_coins", 12450) + 100
                prefs.edit().putInt("pref_coins", coins).apply()
                Toast.makeText(this, "🎁 Claimed +100 Coins! Total: $coins", Toast.LENGTH_SHORT).show()
            }
            "Cloud Backup" -> {
                Toast.makeText(this, "☁ Cloud Backup Synced", Toast.LENGTH_SHORT).show()
            }
            "Privacy Center" -> {
                val inc = !prefs.getBoolean("pref_incognito_mode", false)
                prefs.edit().putBoolean("pref_incognito_mode", inc).apply()
                broadcastSync()
                Toast.makeText(this, if (inc) "Incognito Mode ON" else "Incognito Mode OFF", Toast.LENGTH_SHORT).show()
            }
            else -> {
                AlertDialog.Builder(this)
                    .setTitle(title)
                    .setMessage("$title is active and synced with Shadow Keyboard.")
                    .setPositiveButton("ENABLE", { _, _ ->
                        prefs.edit().putString("pref_last_feature", title).apply()
                        broadcastSync()
                        Toast.makeText(this, "$title Activated", Toast.LENGTH_SHORT).show()
                    })
                    .setNegativeButton("CLOSE", null)
                    .show()
            }
        }
    }

    private fun navBar(active: String, strokeHex: String): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(6), dp(4), dp(6), dp(4))
            setBackgroundColor(Color.parseColor("#090204"))
            listOf("🏠" to "Home", "⌨" to "Keyboard", "🎨" to "Studio", "🛒" to "Store", "👤" to "Profile").forEachIndexed { i, (ic, name) ->
                val sel = name == active
                val cell = LinearLayout(this@MainActivity).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    setPadding(dp(2), dp(2), dp(2), dp(2))
                    if (sel) background = card(strokeHex, "#2B060D", dp(12).toFloat(), dp(2))
                    setOnClickListener { openTab(name) }
                }
                cell.addView(TextView(this@MainActivity).apply {
                    text = ic; textSize = spScale(13f); gravity = Gravity.CENTER
                })
                cell.addView(TextView(this@MainActivity).apply {
                    text = name
                    setTextColor(if (sel) Color.WHITE else Color.LTGRAY)
                    textSize = spScale(9.5f)
                    typeface = if (sel) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                    gravity = Gravity.CENTER
                })
                addView(cell, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f).apply {
                    if (i > 0) leftMargin = dp(4)
                })
            }
        }
    }

    private fun openTab(tab: String) {
        when (tab) {
            "Home" -> renderHome()
            "Keyboard" -> startActivity(Intent(this, StudioActivity::class.java).putExtra("studio_section", "keyboard"))
            "Studio" -> startActivity(Intent(this, RgbStudioActivity::class.java))
            "Store" -> startActivity(Intent(this, StudioActivity::class.java).putExtra("studio_section", "store"))
            "Profile" -> startActivity(Intent(this, UserProfileActivity::class.java))
        }
    }

    private fun showQuickTest() {
        val box = EditText(this).apply {
            hint = "Test Sinhala / English / Singlish typing..."
            setTextColor(Color.WHITE); setHintTextColor(Color.LTGRAY)
            setBackgroundColor(Color.parseColor("#1D050A"))
            setPadding(dp(14), dp(12), dp(14), dp(12))
        }
        AlertDialog.Builder(this)
            .setTitle("⚡ Quick Keyboard Test")
            .setView(box)
            .setPositiveButton("DONE", null)
            .show()
    }

    private fun broadcastSync() {
        try {
            sendBroadcast(Intent("com.shadow.kb.ACTION_SYNC_PREFS").apply { setPackage(packageName) })
        } catch (_: Exception) {
        }
    }

    private fun safeHex(raw: String?): String {
        val s = raw ?: "#FF2A3C"
        return try { Color.parseColor(s); s } catch (_: Exception) { "#FF2A3C" }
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
            shape = GradientDrawable.RECTANGLE; cornerRadius = radius
            setColor(Color.parseColor(fillHex)); setStroke(strokeW, Color.parseColor(strokeHex))
        }
    }
}
