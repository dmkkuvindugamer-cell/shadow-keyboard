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

class RgbStudioActivity : AppCompatActivity() {

    private val prefs by lazy {
        getSharedPreferences("shadow_kb_prefs", Context.MODE_PRIVATE)
    }

    private var selectedMode: String = "Breathing"
    private var selectedColorHex: String = "#FF2A3C"
    private var brightnessVal: Int = 85
    private var rateVal: Int = 60

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        selectedMode = prefs.getString("pref_rgb_mode", "Breathing") ?: "Breathing"
        selectedColorHex = prefs.getString("pref_rgb_color", "#FF2A3C") ?: "#FF2A3C"
        brightnessVal = prefs.getInt("pref_rgb_brightness", 85)
        rateVal = prefs.getInt("pref_rgb_rate", 60)

        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#070204"))
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 24, 24, 48)
        }

        val header = TextView(this).apply {
            text = "RGB STUDIO & X-MODE CONSOLE"
            setTextColor(Color.WHITE)
            textSize = 20f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, 0, 0, 12)
        }
        root.addView(header)

        val previewCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20, 20, 20, 20)
            background = cardDrawable(selectedColorHex)
        }
        val tvPreview = TextView(this).apply {
            text = "Mode: $selectedMode • Color: $selectedColorHex"
            setTextColor(Color.WHITE)
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
        }
        previewCard.addView(tvPreview)
        root.addView(previewCard)

        // Effect Mode Selector (Breathing / Strobing / Color cycle / Static)
        val modes = listOf("Breathing", "Strobing", "Color cycle", "Static")
        val modeRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 16, 0, 8)
        }
        modes.forEach { m ->
            val b = Button(this).apply {
                text = m
                textSize = 11f
                setTextColor(Color.WHITE)
                background = pillDrawable(m == selectedMode)
                setOnClickListener {
                    selectedMode = m
                    prefs.edit().putString("pref_rgb_mode", selectedMode).apply()
                    tvPreview.text = "Mode: $selectedMode • Color: $selectedColorHex"
                    syncKeyboard()
                    recreate()
                }
            }
            modeRow.addView(
                b,
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    setMargins(4, 0, 4, 0)
                }
            )
        }
        root.addView(modeRow)

        // Neon Color Swatches
        val colors = listOf(
            "#FF2A3C", "#FF007F", "#8A2BE2",
            "#00B0FF", "#00E5FF", "#00E676",
            "#FFD600", "#FF6D00", "#FFFFFF"
        )
        val colorRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 8, 0, 16)
        }
        colors.forEach { hex ->
            val swatch = Button(this).apply {
                text = if (hex == selectedColorHex) "✓" else ""
                setTextColor(if (hex == "#FFFFFF" || hex == "#FFD600") Color.BLACK else Color.WHITE)
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(Color.parseColor(hex))
                    setStroke(if (hex == selectedColorHex) 5 else 2, Color.WHITE)
                }
                setOnClickListener {
                    selectedColorHex = hex
                    prefs.edit().putString("pref_rgb_color", selectedColorHex).apply()
                    previewCard.background = cardDrawable(selectedColorHex)
                    tvPreview.text = "Mode: $selectedMode • Color: $selectedColorHex"
                    syncKeyboard()
                    recreate()
                }
            }
            colorRow.addView(
                swatch,
                LinearLayout.LayoutParams(0, 90, 1f).apply {
                    setMargins(3, 3, 3, 3)
                }
            )
        }
        root.addView(colorRow)

        // Brightness Slider (Slow / Medium / High style)
        val tvBright = TextView(this).apply {
            text = "Brightness: $brightnessVal%"
            setTextColor(Color.WHITE)
            textSize = 14f
        }
        val seekBright = SeekBar(this).apply {
            max = 100
            progress = brightnessVal
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                    brightnessVal = p
                    tvBright.text = "Brightness: $brightnessVal%"
                    prefs.edit().putInt("pref_rgb_brightness", brightnessVal).apply()
                    syncKeyboard()
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        }
        root.addView(tvBright)
        root.addView(seekBright)

        // Rate Slider (Slow -> Medium -> High)
        val tvRate = TextView(this).apply {
            text = "Rate: $rateVal% (${rateLabel(rateVal)})"
            setTextColor(Color.WHITE)
            textSize = 14f
            setPadding(0, 12, 0, 0)
        }
        val seekRate = SeekBar(this).apply {
            max = 100
            progress = rateVal
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                    rateVal = p
                    tvRate.text = "Rate: $rateVal% (${rateLabel(rateVal)})"
                    prefs.edit().putInt("pref_rgb_rate", rateVal).apply()
                    syncKeyboard()
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        }
        root.addView(tvRate)
        root.addView(seekRate)

        // X Mode & Incognito Switches
        val swXMode = Switch(this).apply {
            text = "X Mode (Gaming Boost & Low Latency)"
            setTextColor(Color.WHITE)
            isChecked = prefs.getBoolean("pref_gaming_mode", false)
            setPadding(0, 20, 0, 10)
            setOnCheckedChangeListener { _, isChecked ->
                prefs.edit().putBoolean("pref_gaming_mode", isChecked).apply()
                syncKeyboard()
            }
        }
        val swIncognito = Switch(this).apply {
            text = "Incognito Mode (Disable History)"
            setTextColor(Color.WHITE)
            isChecked = prefs.getBoolean("pref_incognito_mode", false)
            setPadding(0, 8, 0, 16)
            setOnCheckedChangeListener { _, isChecked ->
                prefs.edit().putBoolean("pref_incognito_mode", isChecked).apply()
                syncKeyboard()
            }
        }
        root.addView(swXMode)
        root.addView(swIncognito)

        val btnApply = Button(this).apply {
            text = "APPLY TO SHADOW KEYBOARD"
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 18f
                setColor(Color.parseColor("#FF2A3C"))
            }
            setOnClickListener {
                syncKeyboard()
                Toast.makeText(this@RgbStudioActivity, "Synced RGB & X-Mode", Toast.LENGTH_SHORT).show()
            }
        }
        root.addView(
            btnApply,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = 16
            }
        )

        scroll.addView(root)
        setContentView(scroll)
    }

    private fun rateLabel(v: Int): String = when {
        v < 34 -> "Slow"
        v < 67 -> "Medium"
        else -> "High"
    }

    private fun cardDrawable(strokeHex: String): GradientDrawable = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = 20f
        setColor(Color.parseColor("#120508"))
        setStroke(4, Color.parseColor(strokeHex))
    }

    private fun pillDrawable(active: Boolean): GradientDrawable = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = 14f
        setColor(Color.parseColor(if (active) "#FF2A3C" else "#16060A"))
        setStroke(2, Color.parseColor("#FF2A3C"))
    }

    private fun syncKeyboard() {
        try {
            val i = Intent("com.shadow.kb.ACTION_SYNC_PREFS").apply {
                setPackage(packageName)
            }
            sendBroadcast(i)
        } catch (_: Exception) {
        }
    }
}
