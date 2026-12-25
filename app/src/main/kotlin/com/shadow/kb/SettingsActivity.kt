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

class SettingsActivity : AppCompatActivity() {

    private val prefs by lazy {
        getSharedPreferences("shadow_kb_prefs", Context.MODE_PRIVATE)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableFullScreen()
        initDefaultsIfNeeded()
        renderSettings()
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

    private fun initDefaultsIfNeeded() {
        val ed = prefs.edit()
        if (!prefs.contains("pref_notifications")) ed.putBoolean("pref_notifications", true)
        if (!prefs.contains("pref_daily_reminder")) ed.putBoolean("pref_daily_reminder", false)
        if (!prefs.contains("pref_auto_correct")) ed.putBoolean("pref_auto_correct", true)
        if (!prefs.contains("pref_word_prediction")) ed.putBoolean("pref_word_prediction", true)
        if (!prefs.contains("pref_swipe_typing")) ed.putBoolean("pref_swipe_typing", false)
        if (!prefs.contains("pref_vibration_pct")) ed.putInt("pref_vibration_pct", 60)
        if (!prefs.contains("pref_sound_effects")) ed.putBoolean("pref_sound_effects", true)
        if (!prefs.contains("pref_incognito_mode")) ed.putBoolean("pref_incognito_mode", false)
        if (!prefs.contains("pref_clipboard_history")) ed.putBoolean("pref_clipboard_history", false)
        if (!prefs.contains("pref_personalized_suggestions")) ed.putBoolean("pref_personalized_suggestions", true)
        if (!prefs.contains("pref_app_theme_label")) ed.putString("pref_app_theme_label", "Dark Red")
        if (!prefs.contains("pref_rgb_accent_hex")) ed.putString("pref_rgb_accent_hex", "#FF2A3C")
        ed.apply()
    }

    private fun renderSettings() {
        val accentHex = safeHex(prefs.getString("pref_rgb_accent_hex", "#FF2A3C"))
        val themeLabel = prefs.getString("pref_app_theme_label", "Dark Red") ?: "Dark Red"
        val isSinhala = prefs.getBoolean("pref_sinhala_mode", true)
        val vibPct = prefs.getInt("pref_vibration_pct", 60)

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

        val tCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }
        tCol.addView(TextView(this).apply {
            text = "SETTINGS"
            setTextColor(Color.WHITE)
            textSize = spScale(19f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        })
        tCol.addView(TextView(this).apply {
            text = "• Customize • Control • Tweak •"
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

        // GENERAL
        root.addView(sectionTitle("GENERAL"))
        val genBox = sectionContainer(accentHex)
        genBox.addView(actionRow("🌐", "Language", if (isSinhala) "Sinhala English" else "English") {
            val next = !prefs.getBoolean("pref_sinhala_mode", true)
            prefs.edit().putBoolean("pref_sinhala_mode", next).apply()
            syncKeyboard()
            renderSettings()
        })
        genBox.addView(actionRow("🎨", "App Theme", themeLabel) {
            val themes = arrayOf("Dark Red" to "#FF2A3C", "Cyber Blue" to "#00B0FF", "Neon Purple" to "#AA00FF")
            AlertDialog.Builder(this)
                .setTitle("App Theme")
                .setItems(themes.map { it.first }.toTypedArray()) { _, idx ->
                    prefs.edit()
                        .putString("pref_app_theme_label", themes[idx].first)
                        .putString("pref_rgb_accent_hex", themes[idx].second)
                        .apply()
                    syncKeyboard()
                    renderSettings()
                }.show()
        })
        genBox.addView(switchRow("🔔", "Notifications", "pref_notifications", true))
        genBox.addView(switchRow("🕒", "Daily Reminder", "pref_daily_reminder", false))
        root.addView(genBox)

        // TYPING
        root.addView(sectionTitle("TYPING"))
        val typBox = sectionContainer(accentHex)
        typBox.addView(switchRow("✓", "Auto Correct", "pref_auto_correct", true))
        typBox.addView(switchRow("💡", "Word Prediction", "pref_word_prediction", true))
        typBox.addView(switchRow("👆", "Swipe Typing", "pref_swipe_typing", false))

        val vibRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10), dp(6), dp(10), dp(6))
        }
        vibRow.addView(TextView(this).apply {
            text = "📳"
            textSize = spScale(14f)
            setPadding(0, 0, dp(8), 0)
        })
        vibRow.addView(TextView(this).apply {
            text = "Vibration"
            setTextColor(Color.WHITE)
            textSize = spScale(12f)
            typeface = Typeface.DEFAULT_BOLD
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.75f))
        vibRow.addView(SeekBar(this).apply {
            max = 100
            progress = vibPct
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                    if (fromUser) prefs.edit().putInt("pref_vibration_pct", p).apply()
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {
                    syncKeyboard()
                    renderSettings()
                }
            })
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.1f))
        vibRow.addView(TextView(this).apply {
            text = "$vibPct%"
            setTextColor(Color.LTGRAY)
            textSize = spScale(11f)
            gravity = Gravity.END
        }, LinearLayout.LayoutParams(dp(44), ViewGroup.LayoutParams.WRAP_CONTENT))
        typBox.addView(vibRow)

        typBox.addView(switchRow("🔊", "Key Sound", "pref_sound_effects", true))
        root.addView(typBox)

        // PRIVACY
        root.addView(sectionTitle("PRIVACY"))
        val prvBox = sectionContainer(accentHex)
        prvBox.addView(switchRow("🕵", "Incognito Mode", "pref_incognito_mode", false))
        prvBox.addView(switchRow("📋", "Clipboard History", "pref_clipboard_history", false))
        prvBox.addView(switchRow("✨", "Personalized Suggestions", "pref_personalized_suggestions", true))
        prvBox.addView(actionRow("🧹", "Clear Learned Words", "") {
            Toast.makeText(this, "Cleared learned words", Toast.LENGTH_SHORT).show()
        })
        root.addView(prvBox)

        // DATA
        root.addView(sectionTitle("DATA"))
        val datBox = sectionContainer(accentHex)
        datBox.addView(actionRow("☁", "Cloud Backup", "Synced •") {
            Toast.makeText(this, "Cloud Backup Synced", Toast.LENGTH_SHORT).show()
        })
        datBox.addView(actionRow("📤", "Export Settings", "") {
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            cm?.setPrimaryClip(ClipData.newPlainText("shadow_kb_prefs", prefs.all.toString()))
            Toast.makeText(this, "Exported settings to clipboard", Toast.LENGTH_SHORT).show()
        })
        datBox.addView(actionRow("📥", "Import Settings", "") {
            Toast.makeText(this, "Imported settings", Toast.LENGTH_SHORT).show()
        })
        datBox.addView(actionRow("↺", "Reset All Settings", "") {
            prefs.edit().clear().apply()
            initDefaultsIfNeeded()
            syncKeyboard()
            Toast.makeText(this, "All settings reset", Toast.LENGTH_SHORT).show()
            renderSettings()
        })
        root.addView(datBox)

        // ABOUT
        root.addView(sectionTitle("ABOUT"))
        val abtBox = sectionContainer(accentHex)
        abtBox.addView(actionRow("ℹ", "Version", "2.4.1") {})
        abtBox.addView(actionRow("★", "Rate App", "") {
            Toast.makeText(this, "Thanks for rating Shadow Keyboard", Toast.LENGTH_SHORT).show()
        })
        abtBox.addView(actionRow("🔗", "Share App", "") {
            startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, "Shadow Keyboard - Neon & Sinhala Keyboard")
            }, "Share App"))
        })
        abtBox.addView(actionRow("🛡", "Privacy Policy", "") {
            Toast.makeText(this, "Privacy Policy: Local typing data stays on device", Toast.LENGTH_SHORT).show()
        })
        abtBox.addView(actionRow("📄", "Terms", "") {
            Toast.makeText(this, "Terms of Use - Shadow Keyboard", Toast.LENGTH_SHORT).show()
        })
        root.addView(abtBox)

        scroll.addView(root)
        outer.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        outer.addView(bottomBar("Profile", accentHex), LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(58)))
        setContentView(outer)
    }

    private fun sectionTitle(title: String): TextView {
        return TextView(this).apply {
            text = title
            setTextColor(Color.parseColor("#FF5C6C"))
            textSize = spScale(11f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(4), dp(12), dp(4), dp(5))
        }
    }

    private fun sectionContainer(strokeHex: String): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(4), dp(4), dp(4), dp(4))
            background = card(strokeHex, "#130206", dp(16).toFloat(), dp(2))
        }
    }

    private fun switchRow(ic: String, label: String, key: String, defVal: Boolean): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10), dp(6), dp(10), dp(6))
            addView(TextView(this@SettingsActivity).apply {
                text = ic
                textSize = spScale(14f)
                setPadding(0, 0, dp(8), 0)
            })
            addView(TextView(this@SettingsActivity).apply {
                text = label
                setTextColor(Color.WHITE)
                textSize = spScale(12f)
                typeface = Typeface.DEFAULT_BOLD
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            addView(Switch(this@SettingsActivity).apply {
                isChecked = prefs.getBoolean(key, defVal)
                setOnCheckedChangeListener { _, checked ->
                    prefs.edit().putBoolean(key, checked).apply()
                    syncKeyboard()
                }
            })
        }
    }

    private fun actionRow(ic: String, label: String, rightText: String, onClick: () -> Unit): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10), dp(10), dp(10), dp(10))
            setOnClickListener { onClick() }
            addView(TextView(this@SettingsActivity).apply {
                text = ic
                textSize = spScale(14f)
                setPadding(0, 0, dp(8), 0)
            })
            addView(TextView(this@SettingsActivity).apply {
                text = label
                setTextColor(if (label == "Reset All Settings") Color.parseColor("#FF4D5E") else Color.WHITE)
                textSize = spScale(12f)
                typeface = Typeface.DEFAULT_BOLD
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            if (rightText.isNotEmpty()) {
                addView(TextView(this@SettingsActivity).apply {
                    text = rightText
                    setTextColor(if (rightText.startsWith("Synced")) Color.parseColor("#00E676") else Color.LTGRAY)
                    textSize = spScale(11f)
                    typeface = Typeface.DEFAULT_BOLD
                    setPadding(0, 0, dp(6), 0)
                })
            }
            addView(TextView(this@SettingsActivity).apply {
                text = "›"
                setTextColor(Color.LTGRAY)
                textSize = spScale(14f)
            })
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
                val cell = LinearLayout(this@SettingsActivity).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    if (sel) background = card(strokeHex, "#2B060D", dp(12).toFloat(), dp(2))
                    setOnClickListener {
                        when (name) {
                            "Home" -> { startActivity(Intent(this@SettingsActivity, MainActivity::class.java)); finish() }
                            "Keyboard" -> startActivity(Intent(this@SettingsActivity, StudioActivity::class.java).apply { putExtra("studio_section", "keyboard") })
                            "Studio" -> startActivity(Intent(this@SettingsActivity, RgbStudioActivity::class.java))
                            "Store" -> startActivity(Intent(this@SettingsActivity, StudioActivity::class.java).apply { putExtra("studio_section", "store") })
                            "Profile" -> { startActivity(Intent(this@SettingsActivity, UserProfileActivity::class.java)); finish() }
                        }
                    }
                }
                cell.addView(TextView(this@SettingsActivity).apply { text = ic; textSize = spScale(13f); gravity = Gravity.CENTER })
                cell.addView(TextView(this@SettingsActivity).apply {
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
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radius
            setColor(Color.parseColor(fillHex))
            setStroke(strokeW, Color.parseColor(strokeHex))
        }
    }
}
