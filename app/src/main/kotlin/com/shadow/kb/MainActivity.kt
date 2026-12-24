package com.shadow.kb

import android.content.Context
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.switchmaterial.SwitchMaterial

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val prefs = getSharedPreferences("shadow_kb_prefs", Context.MODE_PRIVATE)

        val accountCard = findViewById<LinearLayout>(R.id.card_account)
        val tvName = findViewById<TextView>(R.id.tv_account_name)
        val tvEmail = findViewById<TextView>(R.id.tv_account_email)
        val settingsSection = findViewById<LinearLayout>(R.id.layout_settings_section)
        val tvTabInfo = findViewById<TextView>(R.id.tv_tab_info)

        tvName.text = prefs.getString("account_name", "Shadow User")
        tvEmail.text = prefs.getString("account_email", "dmkkuvindugamer-cell@users.noreply.github.com")

        val spLayout = findViewById<Spinner>(R.id.sp_layout)
        val spEmoji = findViewById<Spinner>(R.id.sp_emoji)
        val spEmojiStyle = findViewById<Spinner>(R.id.sp_emoji_style)
        val spFont = findViewById<Spinner>(R.id.sp_font)
        val spBorderColor = findViewById<Spinner>(R.id.sp_border_color)
        val spCornerRounding = findViewById<Spinner>(R.id.sp_corner_rounding)
        val spTheme = findViewById<Spinner>(R.id.sp_theme)

        val swDualLabel = findViewById<SwitchMaterial>(R.id.sw_dual_label)
        val swKeyPreview = findViewById<SwitchMaterial>(R.id.sw_key_preview)
        val swKeyShadow = findViewById<SwitchMaterial>(R.id.sw_key_shadow)
        val swHaptic = findViewById<SwitchMaterial>(R.id.sw_haptic)
        val swClipboard = findViewById<SwitchMaterial>(R.id.sw_clipboard)
        val swSwipe = findViewById<SwitchMaterial>(R.id.sw_swipe)
        val swPhonetic = findViewById<SwitchMaterial>(R.id.sw_phonetic)

        val layouts = listOf(
            "Sinhala (Wijesekera / Singlish) + English QWERTY",
            "Singlish Phonetic",
            "English QWERTY"
        )
        val emojis = listOf("Shadow Neon", "Standard Emoji", "3D Glossy Emoji")
        val emojiStyles = listOf("Style", "Cyber Ring", "Minimal Glow")
        val fonts = listOf(
            "Aa Futuristic Neon",
            "Aa Sinhala Unicode Standard",
            "Aa Retro Cyber",
            "Ao Roboto Mono"
        )
        val borderColors = listOf("#00FFFF (Cyan)", "#A020F0 (Purple)", "#FF007F (Magenta)")
        val cornerRoundings = listOf("Cyber", "Sharp", "Rounded")
        val themes = listOf(
            "Shadow Dark (Active)",
            "Neon Cyberpunk",
            "Midnight Purple",
            "Matrix Green",
            "Custom RGB Glow"
        )

        fun setupSpinner(spinner: Spinner, items: List<String>, key: String) {
            spinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, items)
            val saved = prefs.getString(key, items.first())
            spinner.setSelection(items.indexOf(saved).coerceAtLeast(0))
        }

        setupSpinner(spLayout, layouts, "pref_layout")
        setupSpinner(spEmoji, emojis, "pref_emoji")
        setupSpinner(spEmojiStyle, emojiStyles, "pref_emoji_style")
        setupSpinner(spFont, fonts, "pref_font")
        setupSpinner(spBorderColor, borderColors, "pref_border_color")
        setupSpinner(spCornerRounding, cornerRoundings, "pref_corner_rounding")
        setupSpinner(spTheme, themes, "pref_theme")

        swDualLabel.isChecked = prefs.getBoolean("pref_dual_label", true)
        swKeyPreview.isChecked = prefs.getBoolean("pref_key_preview", false)
        swKeyShadow.isChecked = prefs.getBoolean("pref_key_shadow", false)
        swHaptic.isChecked = prefs.getBoolean("pref_haptic", true)
        swClipboard.isChecked = prefs.getBoolean("pref_clipboard", false)
        swSwipe.isChecked = prefs.getBoolean("pref_swipe", false)
        swPhonetic.isChecked = prefs.getBoolean("pref_phonetic", false)

        findViewById<Button>(R.id.btn_save_all).setOnClickListener {
            prefs.edit()
                .putString("pref_layout", spLayout.selectedItem.toString())
                .putString("pref_emoji", spEmoji.selectedItem.toString())
                .putString("pref_emoji_style", spEmojiStyle.selectedItem.toString())
                .putString("pref_font", spFont.selectedItem.toString())
                .putString("pref_border_color", spBorderColor.selectedItem.toString())
                .putString("pref_corner_rounding", spCornerRounding.selectedItem.toString())
                .putString("pref_theme", spTheme.selectedItem.toString())
                .putBoolean("pref_dual_label", swDualLabel.isChecked)
                .putBoolean("pref_key_preview", swKeyPreview.isChecked)
                .putBoolean("pref_key_shadow", swKeyShadow.isChecked)
                .putBoolean("pref_haptic", swHaptic.isChecked)
                .putBoolean("pref_clipboard", swClipboard.isChecked)
                .putBoolean("pref_swipe", swSwipe.isChecked)
                .putBoolean("pref_phonetic", swPhonetic.isChecked)
                .apply()
            Toast.makeText(this, "Saved Shadow Keyboard settings", Toast.LENGTH_SHORT).show()
        }

        fun selectTab(tab: String) {
            // More tab එකේදී Account card එක උඩින්ම පෙන්වයි; Settings tab එකේදී Settings cards පෙන්වයි
            accountCard.visibility = if (tab == "MORE") View.VISIBLE else View.GONE
            settingsSection.visibility = if (tab == "SETTINGS") View.VISIBLE else View.GONE
            tvTabInfo.text = when (tab) {
                "MENU" -> "Quick Actions:\n• Enable Shadow in System Input Settings\n• Switch between Sinhala & English"
                "THEMES" -> "Theme: ${prefs.getString("pref_theme", "Shadow Dark (Active)")}\nBorder: ${prefs.getString("pref_border_color", "#00FFFF (Cyan)")}"
                "SETTINGS" -> "Layout: ${prefs.getString("pref_layout", layouts.first())}"
                "ABOUT" -> "Shadow Keyboard — Sinhala + English Multi-Functional v2.1"
                else -> "Account details displayed at top. More options available."
            }
        }

        selectTab("SETTINGS")

        findViewById<Button>(R.id.tab_menu).setOnClickListener { selectTab("MENU") }
        findViewById<Button>(R.id.tab_themes).setOnClickListener { selectTab("THEMES") }
        findViewById<Button>(R.id.tab_settings).setOnClickListener { selectTab("SETTINGS") }
        findViewById<Button>(R.id.tab_about).setOnClickListener { selectTab("ABOUT") }
        findViewById<Button>(R.id.tab_more).setOnClickListener { selectTab("MORE") }
    }
}
