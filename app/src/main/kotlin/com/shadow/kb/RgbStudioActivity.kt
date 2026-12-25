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
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

class RgbStudioActivity : AppCompatActivity() {

    private val prefs by lazy {
        getSharedPreferences("shadow_kb_prefs", Context.MODE_PRIVATE)
    }

    private val effects = listOf(
        "Breathing" to "〰",
        "Wave" to "🌊",
        "Ripple" to "◎",
        "Reactive" to "👆",
        "Fire" to "🔥",
        "Thunder" to "⚡",
        "Ghost" to "👻",
        "Matrix" to "01",
        "Aurora" to "🌌",
        "Starfall" to "🌠",
        "Neon Pulse" to "💓",
        "Gradient Flow" to "🌈"
    )

    private val swatches = listOf(
        "#FF1E2D", "#FF7A00", "#FFD600", "#00E676",
        "#00E5FF", "#2979FF", "#AA00FF", "#FF2A85"
    )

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
        val accentHex = safeHex(prefs.getString("pref_rgb_accent_hex", "#FF1E2D"))
        val curEffect = prefs.getString("pref_rgb_mode", "Gradient Flow") ?: "Gradient Flow"
        val brightness = prefs.getInt("pref_rgb_brightness", 85)
        val speed = prefs.getInt("pref_rgb_speed", 75)
        val glow = prefs.getInt("pref_rgb_glow", 80)
        val transparency = prefs.getInt("pref_rgb_transparency", 35)
        val activePreset = prefs.getString("pref_rgb_preset", "Crimson") ?: "Crimson"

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

        // Top Bar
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

        val hCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }
        hCol.addView(TextView(this).apply {
            text = "RGB Studio"
            setTextColor(Color.WHITE)
            textSize = spScale(19f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        })
        hCol.addView(TextView(this).apply {
            text = "Create • Customize • Experience"
            setTextColor(Color.LTGRAY)
            textSize = spScale(10f)
            gravity = Gravity.CENTER
        })
        topBar.addView(hCol, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        topBar.addView(TextView(this).apply {
            text = "👑"
            textSize = spScale(20f)
            gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(dp(42), dp(42)))
        root.addView(topBar)

        // Live Keyboard Preview
        val kbPreview = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(8), dp(8), dp(8))
            background = card(accentHex, "#120206", dp(18).toFloat(), dp(2))
        }
        kbPreview.addView(rowKeys(listOf("1","2","3","4","5","6","7","8","9","0"), accentHex))
        kbPreview.addView(rowKeys(listOf("Q","W","E","R","T","Y","U","I","O","P"), accentHex).apply {
            (layoutParams as? ViewGroup.MarginLayoutParams)?.topMargin = dp(4)
        })
        kbPreview.addView(rowKeys(listOf("A","S","D","F","G","H","J","K","L"), accentHex).apply {
            (layoutParams as? ViewGroup.MarginLayoutParams)?.topMargin = dp(4)
        })
        kbPreview.addView(rowKeys(listOf("⇧","Z","X","C","V","B","N","M","⌫"), accentHex).apply {
            (layoutParams as? ViewGroup.MarginLayoutParams)?.topMargin = dp(4)
        })
        val bRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        bRow.addView(cellKey("?123", accentHex, 0.9f))
        bRow.addView(cellKey("😊", accentHex, 0.7f))
        bRow.addView(cellKey("SHADOW", accentHex, 2.8f))
        bRow.addView(cellKey(".", accentHex, 0.6f))
        bRow.addView(cellKey("↵", accentHex, 0.9f))
        kbPreview.addView(bRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(4)
        })
        root.addView(kbPreview, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(10)
        })

        // 12 RGB Effects (3 rows x 4 cols)
        for (r in 0..2) {
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            for (c in 0..3) {
                val (eName, eIcon) = effects[r * 4 + c]
                val sel = eName == curEffect
                val eCard = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    setPadding(dp(4), dp(8), dp(4), dp(8))
                    background = card(
                        if (sel) "#FF2A3C" else "#6B1622",
                        if (sel) "#2D060E" else "#140307",
                        dp(12).toFloat(),
                        if (sel) dp(2) else dp(1)
                    )
                    setOnClickListener {
                        prefs.edit().putString("pref_rgb_mode", eName).apply()
                        syncKeyboard()
                        render()
                    }
                }
                eCard.addView(TextView(this).apply {
                    text = eIcon
                    setTextColor(Color.WHITE)
                    textSize = spScale(15f)
                    gravity = Gravity.CENTER
                })
                eCard.addView(TextView(this).apply {
                    text = eName
                    setTextColor(Color.WHITE)
                    textSize = spScale(9.5f)
                    typeface = Typeface.DEFAULT_BOLD
                    gravity = Gravity.CENTER
                })
                row.addView(eCard, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    if (c > 0) leftMargin = dp(5)
                })
            }
            root.addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(7)
            })
        }

        // Color Swatches
        val swRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(8), dp(8), dp(8), dp(8))
            background = card("#6B1622", "#140307", dp(14).toFloat(), dp(2))
        }
        swatches.forEachIndexed { i, hex ->
            val checked = hex.equals(accentHex, true)
            swRow.addView(Button(this).apply {
                text = if (checked) "✓" else ""
                setTextColor(Color.WHITE)
                textSize = spScale(10f)
                minWidth = 0
                minimumWidth = 0
                setPadding(0, 0, 0, 0)
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(Color.parseColor(hex))
                    setStroke(if (checked) dp(2) else dp(1), Color.WHITE)
                }
                setOnClickListener {
                    prefs.edit().putString("pref_rgb_accent_hex", hex).apply()
                    syncKeyboard()
                    render()
                }
            }, LinearLayout.LayoutParams(dp(30), dp(30)).apply {
                if (i > 0) leftMargin = dp(6)
            })
        }
        root.addView(swRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(10)
        })

        // 4 Sliders
        val sliderBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = card("#6B1622", "#140307", dp(16).toFloat(), dp(2))
        }
        fun makeSlider(lbl: String, key: String, cur: Int) {
            sliderBox.addView(TextView(this).apply {
                text = "$lbl: $cur%"
                setTextColor(Color.WHITE)
                textSize = spScale(11.5f)
                typeface = Typeface.DEFAULT_BOLD
            })
            sliderBox.addView(SeekBar(this).apply {
                max = 100
                progress = cur
                setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                        if (fromUser) prefs.edit().putInt(key, p).apply()
                    }
                    override fun onStartTrackingTouch(sb: SeekBar?) {}
                    override fun onStopTrackingTouch(sb: SeekBar?) {
                        syncKeyboard()
                        render()
                    }
                })
            })
        }
makeSlider("☀ Brightness", "pref_rgb_brightness", brightness)
        makeSlider("⏱ Animation Speed", "pref_rgb_speed", speed)
        makeSlider("✨ Glow Intensity", "pref_rgb_glow", glow)
        makeSlider("💧 Key Transparency", "pref_rgb_transparency", transparency)
        root.addView(sliderBox, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(10)
        })

        // 6 Switches matching screenshot
        data class RgbSwitch(val ic: String, val title: String, val sub: String, val key: String, val def: Boolean)
        listOf(
            RgbSwitch("⊞", "Per-Key Lighting", "Customize individual keys", "pref_per_key_lighting", true),
            RgbSwitch("〰", "Key Trail Effect", "Light follows your typing", "pref_key_trail_effect", true),
            RgbSwitch("🎵", "Sound Sync Light", "Sync light with key sounds", "pref_sound_sync_light", true),
            RgbSwitch("🖼", "Wallpaper Sync", "Match your wallpaper colors", "pref_wallpaper_sync", false),
            RgbSwitch("☀", "Auto Day Night", "Change with time of day", "pref_auto_day_night", false),
            RgbSwitch("🍃", "Battery Saver", "Reduce power usage", "pref_battery_saver", false)
        ).forEach { item ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(12), dp(8), dp(12), dp(8))
                background = card("#6B1622", "#140307", dp(14).toFloat(), dp(2))
            }
            row.addView(TextView(this).apply {
                text = item.ic
                setTextColor(Color.parseColor("#FF4D5E"))
                textSize = spScale(15f)
                setPadding(0, 0, dp(10), 0)
            })
            val c = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            c.addView(TextView(this).apply {
                text = item.title
                setTextColor(Color.WHITE)
                textSize = spScale(12f)
                typeface = Typeface.DEFAULT_BOLD
            })
            c.addView(TextView(this).apply {
                text = item.sub
                setTextColor(Color.LTGRAY)
                textSize = spScale(9.5f)
            })
            row.addView(c, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            row.addView(Switch(this).apply {
                isChecked = prefs.getBoolean(item.key, item.def)
                setOnCheckedChangeListener { _, checked ->
                    prefs.edit().putBoolean(item.key, checked).apply()
                    syncKeyboard()
                }
            })
            root.addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(8)
            })
        }

        // My Presets (Crimson, Cyber, Sunset, + Add New)
        root.addView(TextView(this).apply {
            text = "My Presets ›"
            setTextColor(Color.WHITE)
            textSize = spScale(13f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(2), dp(10), dp(2), dp(6))
        })
        val presetRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf("Crimson" to "#FF2A3C", "Cyber" to "#00E5FF", "Sunset" to "#FF7A00", "+ Add New" to "#8A8A8A").forEachIndexed { idx, (pName, pHex) ->
            val sel = pName == activePreset
            presetRow.addView(Button(this).apply {
                text = pName
                setTextColor(Color.WHITE)
                textSize = spScale(9.5f)
                typeface = Typeface.DEFAULT_BOLD
                minWidth = 0
                minimumWidth = 0
                setPadding(dp(2), dp(2), dp(2), dp(2))
                background = card(if (sel) "#00E5FF" else "#6B1622", "#170408", dp(10).toFloat(), dp(2))
                setOnClickListener {
                    if (pName != "+ Add New") {
                        prefs.edit()
                            .putString("pref_rgb_preset", pName)
                            .putString("pref_rgb_accent_hex", pHex)
                            .apply()
                        syncKeyboard()
                        render()
                    } else {
                        Toast.makeText(this@RgbStudioActivity, "Preset Added", Toast.LENGTH_SHORT).show()
                    }
                }
            }, LinearLayout.LayoutParams(0, dp(42), 1f).apply {
                if (idx > 0) leftMargin = dp(5)
            })
        }
        root.addView(presetRow)

        // Save Preset & Apply to Keyboard
        val actRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        actRow.addView(Button(this).apply {
            text = "💾 SAVE PRESET"
            setTextColor(Color.WHITE)
            textSize = spScale(11.5f)
            typeface = Typeface.DEFAULT_BOLD
            minWidth = 0
            minimumWidth = 0
            background = card("#8A1C2A", "#190409", dp(14).toFloat(), dp(2))
            setOnClickListener {
                syncKeyboard()
                Toast.makeText(this@RgbStudioActivity, "Saved RGB Preset", Toast.LENGTH_SHORT).show()
            }
        }, LinearLayout.LayoutParams(0, dp(48), 1f).apply { rightMargin = dp(8) })

        actRow.addView(Button(this).apply {
            text = "✓ APPLY TO KEYBOARD"
            setTextColor(Color.WHITE)
            textSize = spScale(11.5f)
            typeface = Typeface.DEFAULT_BOLD
            minWidth = 0
            minimumWidth = 0
            background = card("#FF2A3C", "#A81122", dp(14).toFloat(), dp(2))
            setOnClickListener {
                prefs.edit().putString("pref_active_studio_tab", "RGB Studio").apply()
                syncKeyboard()
                Toast.makeText(this@RgbStudioActivity, "Applied to Shadow Keyboard", Toast.LENGTH_SHORT).show()
            }
        }, LinearLayout.LayoutParams(0, dp(48), 1.3f))
        root.addView(actRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(12)
        })

        scroll.addView(root)
        outer.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        outer.addView(bottomBar("Studio", accentHex), LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(58)))
        setContentView(outer)
    }

    private fun rowKeys(keys: List<String>, strokeHex: String): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            keys.forEachIndexed { idx, k ->
                addView(cellKey(k, strokeHex, 1f).apply {
                    if (idx > 0) (layoutParams as? ViewGroup.MarginLayoutParams)?.leftMargin = dp(2)
                })
            }
        }
    }

    private fun cellKey(label: String, strokeHex: String, weight: Float): TextView {
        return TextView(this).apply {
            text = label
            setTextColor(Color.WHITE)
            textSize = spScale(9f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(dp(1), dp(4), dp(1), dp(4))
            background = card(strokeHex, "#190409", dp(6).toFloat(), dp(1))
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, weight)
        }
    }

    private fun bottomBar(active: String, strokeHex: String): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(6), dp(4), dp(6), dp(4))
            setBackgroundColor(Color.parseColor("#090204"))
            listOf("🏠" to "Home", "⌨" to "Keyboard", "🎨" to "Studio", "🛒" to "Store", "👤" to "Profile").forEachIndexed { i, (ic, name) ->
                val sel = name == active
                val cell = LinearLayout(this@RgbStudioActivity).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    if (sel) background = card(strokeHex, "#2B060D", dp(12).toFloat(), dp(2))
                    setOnClickListener {
                        when (name) {
                            "Home" -> {
                                startActivity(Intent(this@RgbStudioActivity, MainActivity::class.java))
                                finish()
                            }
                            "Keyboard" -> {
                                startActivity(Intent(this@RgbStudioActivity, StudioActivity::class.java).apply {
                                    putExtra("studio_section", "keyboard")
                                })
                            }
                            "Studio" -> render()
                            "Store" -> {
                                startActivity(Intent(this@RgbStudioActivity, StudioActivity::class.java).apply {
                                    putExtra("studio_section", "store")
                                })
                            }
                            "Profile" -> startActivity(Intent(this@RgbStudioActivity, UserProfileActivity::class.java))
                        }
                    }
                }
                cell.addView(TextView(this@RgbStudioActivity).apply {
                    text = ic
                    textSize = spScale(13f)
                    gravity = Gravity.CENTER
                })
                cell.addView(TextView(this@RgbStudioActivity).apply {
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

    private fun syncKeyboard() {
        try {
            sendBroadcast(Intent("com.shadow.kb.ACTION_SYNC_PREFS").apply { setPackage(packageName) })
        } catch (_: Exception) {
        }
    }

    private fun safeHex(raw: String?): String {
        val s = raw ?: "#FF1E2D"
        return try {
            Color.parseColor(s)
            s
        } catch (_: Exception) {
            "#FF1E2D"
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
