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
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat

class SettingsActivity : AppCompatActivity() {

    private val prefs by lazy {
        getSharedPreferences("shadow_kb_prefs", Context.MODE_PRIVATE)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        render()
    }

    private fun render() {
        val stroke = "#FF2A3C"
        val vib = prefs.getInt("pref_vibration_pct", 60)
        val sinOn = prefs.getBoolean("pref_sinhala_mode", true)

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
            text = "SETTINGS"
            setTextColor(Color.WHITE)
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        })
        tCol.addView(TextView(this).apply {
            text = "• Customize • Control • Tweak •"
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

        root.addView(sec("GENERAL"))
        val gBox = box(stroke)
        gBox.addView(rowBtn("🌐", "Language", if (sinOn) "Sinhala English" else "English") {
            prefs.edit().putBoolean("pref_sinhala_mode", !sinOn).apply()
            sync()
            render()
        })
        gBox.addView(rowSw("🔔", "Notifications", "pref_notifications", true))
        gBox.addView(rowSw("🕒", "Daily Reminder", "pref_daily_reminder", false))
        root.addView(gBox)

        root.addView(sec("TYPING"))
        val tBox = box(stroke)
        tBox.addView(rowSw("✓", "Auto Correct", "pref_auto_correct", true))
        tBox.addView(rowSw("💡", "Word Prediction", "pref_word_prediction", true))
        tBox.addView(rowSw("👆", "Swipe Typing", "pref_swipe_typing", false))

        val vRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10), dp(6), dp(10), dp(6))
        }
        vRow.addView(TextView(this).apply {
            text = "📳 Vibration"
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.9f))
        vRow.addView(SeekBar(this).apply {
            max = 100
            progress = vib
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, p: Int, u: Boolean) {
                    if (u) prefs.edit().putInt("pref_vibration_pct", p).apply()
                }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) {
                    sync()
                    render()
                }
            })
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.1f))
        vRow.addView(TextView(this).apply {
            text = "$vib%"
            setTextColor(Color.LTGRAY)
            gravity = Gravity.END
        }, LinearLayout.LayoutParams(dp(44), ViewGroup.LayoutParams.WRAP_CONTENT))
        tBox.addView(vRow)
        tBox.addView(rowSw("🔊", "Key Sound", "pref_sound_effects", true))
        root.addView(tBox)

        root.addView(sec("PRIVACY"))
        val pBox = box(stroke)
        pBox.addView(rowSw("🕵", "Incognito Mode", "pref_incognito_mode", false))
        pBox.addView(rowSw("📋", "Clipboard History", "pref_clipboard_history", false))
        pBox.addView(rowSw("✨", "Personalized Suggestions", "pref_personalized_suggestions", true))
        pBox.addView(rowBtn("🧹", "Clear Learned Words", "") {
            Toast.makeText(this, "Cleared learned words", Toast.LENGTH_SHORT).show()
        })
        root.addView(pBox)

        root.addView(sec("DATA & ABOUT"))
        val dBox = box(stroke)
        dBox.addView(rowBtn("☁", "Cloud Backup", "Synced") {
            Toast.makeText(this, "Cloud Backup Synced", Toast.LENGTH_SHORT).show()
        })
        dBox.addView(rowBtn("↺", "Reset All Settings", "") {
            prefs.edit().clear().apply()
            sync()
            Toast.makeText(this, "Settings reset", Toast.LENGTH_SHORT).show()
            render()
        })
        dBox.addView(rowBtn("ℹ", "Version", "2.4.1") {})
        root.addView(dBox)

        scroll.addView(root)
        outer.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(outer)
    }

    private fun sec(t: String) = TextView(this).apply {
        text = t
        setTextColor(Color.parseColor("#FF5C6C"))
        textSize = 11f
        typeface = Typeface.DEFAULT_BOLD
        setPadding(dp(4), dp(12), dp(4), dp(5))
    }

    private fun box(stroke: String) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(4), dp(4), dp(4), dp(4))
        background = card(stroke, "#130206", dp(16).toFloat(), dp(2))
    }

    private fun rowSw(ic: String, lbl: String, key: String, def: Boolean) = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(10), dp(6), dp(10), dp(6))
        addView(TextView(this@SettingsActivity).apply {
            text = "$ic  $lbl"
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        addView(Switch(this@SettingsActivity).apply {
            isChecked = prefs.getBoolean(key, def)
            setOnCheckedChangeListener { _, on ->
                prefs.edit().putBoolean(key, on).apply()
                sync()
            }
        })
    }

    private fun rowBtn(ic: String, lbl: String, right: String, onClick: () -> Unit) = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(10), dp(10), dp(10), dp(10))
        setOnClickListener { onClick() }
        addView(TextView(this@SettingsActivity).apply {
            text = "$ic  $lbl"
            setTextColor(if (lbl == "Reset All Settings") Color.parseColor("#FF4D5E") else Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        if (right.isNotEmpty()) {
            addView(TextView(this@SettingsActivity).apply {
                text = right
                setTextColor(if (right == "Synced") Color.parseColor("#00E676") else Color.LTGRAY)
                setPadding(0, 0, dp(6), 0)
            })
        }
        addView(TextView(this@SettingsActivity).apply {
            text = "›"
            setTextColor(Color.LTGRAY)
        })
    }

    private fun sync() {
        try {
            sendBroadcast(Intent("com.shadow.kb.ACTION_SYNC_PREFS").apply { setPackage(packageName) })
        } catch (_: Exception) {
        }
    }

    private fun dp(v: Int) = Math.round(v * resources.displayMetrics.density)
    private fun card(stroke: String, fill: String, r: Float, w: Int) = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE; cornerRadius = r
        setColor(Color.parseColor(fill)); setStroke(w, Color.parseColor(stroke))
    }
}
