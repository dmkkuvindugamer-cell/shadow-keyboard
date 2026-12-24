package com.shadow.kb

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.speech.RecognizerIntent
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.LinearLayout
import android.widget.RadioGroup
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.switchmaterial.SwitchMaterial
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private val layoutModes = listOf(
        "Sinhala (Singlish Phonetic) + English QWERTY",
        "Sinhala (Wijesekera Hints) + English QWERTY",
        "English QWERTY Only"
    )

    private val pickImageLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            try {
                contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
            }
            val prefs = getSharedPreferences("shadow_kb_prefs", Context.MODE_PRIVATE)
            prefs.edit()
                .putString("custom_photo_uri", uri.toString())
                .putString("pref_kb_theme", "Custom Photo")
                .apply()
            findViewById<RadioGroup>(R.id.rg_kb_theme).check(R.id.rb_theme_custom_photo)
            Toast.makeText(this, "Custom photo theme selected", Toast.LENGTH_SHORT).show()
        }
    }

    private val voiceLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spoken = matches?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("Shadow Voice", spoken))
                getSharedPreferences("shadow_kb_prefs", Context.MODE_PRIVATE)
                    .edit()
                    .putString("last_voice_text", spoken)
                    .apply()
                Toast.makeText(this, "Voice text copied: $spoken", Toast.LENGTH_LONG).show()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val prefs = getSharedPreferences("shadow_kb_prefs", Context.MODE_PRIVATE)

        if (intent?.getBooleanExtra("start_voice_typing", false) == true) {
            launchVoiceTyping()
        }

        val tvImeMsg = findViewById<TextView>(R.id.tv_ime_status_msg)
        val btnEnableIme = findViewById<Button>(R.id.btn_enable_ime)
        val btnSwitchIme = findViewById<Button>(R.id.btn_switch_ime)

        btnEnableIme.setOnClickListener {
            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        }
        btnSwitchIme.setOnClickListener {
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            imm.showInputMethodPicker()
        }

        if (!isShadowKeyboardEnabled() && !prefs.getBoolean("shown_ime_dialog_once", false)) {
            prefs.edit().putBoolean("shown_ime_dialog_once", true).apply()
            AlertDialog.Builder(this)
                .setTitle("Activate Shadow Keyboard")
                .setMessage("To use Shadow Keyboard while typing, enable it in Input Methods first.")
                .setPositiveButton("Open Settings") { _, _ ->
                    startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
                }
                .setNegativeButton("Later", null)
                .show()
        }

        refreshImeBanner(tvImeMsg)

        // Layout Change
        val tvCurrentLayout = findViewById<TextView>(R.id.tv_current_layout)
        var layoutIdx = layoutModes.indexOf(
            prefs.getString("pref_kb_layout", layoutModes.first())
        ).coerceAtLeast(0)
        tvCurrentLayout.text = layoutModes[layoutIdx]

        findViewById<Button>(R.id.btn_layout_change).setOnClickListener {
            layoutIdx = (layoutIdx + 1) % layoutModes.size
            tvCurrentLayout.text = layoutModes[layoutIdx]
            prefs.edit().putString("pref_kb_layout", layoutModes[layoutIdx]).apply()
            Toast.makeText(this, "Layout: ${layoutModes[layoutIdx]}", Toast.LENGTH_SHORT).show()
        }

        val swDualLabel = findViewById<SwitchMaterial>(R.id.sw_dual_label)
        val swKeyPreview = findViewById<SwitchMaterial>(R.id.sw_key_preview)
        swDualLabel.isChecked = prefs.getBoolean("pref_dual_label", true)
        swKeyPreview.isChecked = prefs.getBoolean("pref_key_preview", true)

        // Emoji Style
        val rgEmoji = findViewById<RadioGroup>(R.id.rg_emoji_style)
        when (prefs.getString("pref_emoji_style", "Shadow Neon")) {
            "Standard Emoji" -> rgEmoji.check(R.id.rb_emoji_std)
            "3D Glossy Emoji" -> rgEmoji.check(R.id.rb_emoji_3d)
            else -> rgEmoji.check(R.id.rb_emoji_neon)
        }

        val spEmojiPack = findViewById<Spinner>(R.id.sp_emoji_pack)
        val packs = listOf("Style: Mood & Love", "Style: Reactions", "Style: Sinhala Chat")
        spEmojiPack.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, packs)

        // Font Style
        val rgFont = findViewById<RadioGroup>(R.id.rg_font_style)
        when (prefs.getString("pref_font_style", "Futuristic Neon")) {
            "Sinhala Unicode" -> rgFont.check(R.id.rb_font_sinhala)
            "Retro Cyber" -> rgFont.check(R.id.rb_font_retro)
            "Roboto Mono" -> rgFont.check(R.id.rb_font_mono)
            else -> rgFont.check(R.id.rb_font_neon)
        }

        // Border Thickness, Glow Color & Corner Style
        val tvThickLbl = findViewById<TextView>(R.id.tv_border_thick_lbl)
        val sbThick = findViewById<SeekBar>(R.id.sb_border_thickness)
        val savedThick = prefs.getInt("pref_border_thickness", 2)
        sbThick.progress = savedThick
        tvThickLbl.text = "Border Thickness: ${savedThick}dp"

        sbThick.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                tvThickLbl.text = "Border Thickness: ${progress}dp"
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        var glowColor = prefs.getString("pref_glow_color", "#A020F0") ?: "#A020F0"
        findViewById<Button>(R.id.btn_glow_purple).setOnClickListener {
            glowColor = "#A020F0"
            Toast.makeText(this, "Glow: Purple (#A020F0)", Toast.LENGTH_SHORT).show()
        }
        findViewById<Button>(R.id.btn_glow_cyan).setOnClickListener {
            glowColor = "#00FFFF"
            Toast.makeText(this, "Glow: Cyan (#00FFFF)", Toast.LENGTH_SHORT).show()
        }
        findViewById<Button>(R.id.btn_glow_pink).setOnClickListener {
            glowColor = "#FF007F"
            Toast.makeText(this, "Glow: Pink (#FF007F)", Toast.LENGTH_SHORT).show()
        }

        var cornerStyle = prefs.getString("pref_corner_style", "Cyber") ?: "Cyber"
        findViewById<Button>(R.id.btn_corner_sharp).setOnClickListener {
            cornerStyle = "Sharp"
            Toast.makeText(this, "Corners: Sharp", Toast.LENGTH_SHORT).show()
        }
        findViewById<Button>(R.id.btn_corner_cyber).setOnClickListener {
            cornerStyle = "Cyber"
            Toast.makeText(this, "Corners: Cyber", Toast.LENGTH_SHORT).show()
        }
        findViewById<Button>(R.id.btn_corner_round).setOnClickListener {
            cornerStyle = "Round"
            Toast.makeText(this, "Corners: Round", Toast.LENGTH_SHORT).show()
        }

        val swKeyShadow = findViewById<SwitchMaterial>(R.id.sw_key_shadow)
        swKeyShadow.isChecked = prefs.getBoolean("pref_key_shadow", true)

        // Themes
        val rgTheme = findViewById<RadioGroup>(R.id.rg_kb_theme)
        when (prefs.getString("pref_kb_theme", "Shadow Dark")) {
            "Neon Cyberpunk" -> rgTheme.check(R.id.rb_theme_cyberpunk)
            "Midnight Purple" -> rgTheme.check(R.id.rb_theme_purple)
            "Matrix Green" -> rgTheme.check(R.id.rb_theme_matrix)
            "Custom Photo" -> rgTheme.check(R.id.rb_theme_custom_photo)
            else -> rgTheme.check(R.id.rb_theme_shadow_dark)
        }

        findViewById<Button>(R.id.btn_pick_photo).setOnClickListener {
            pickImageLauncher.launch("image/*")
        }

        // Advanced Functions
        val swHaptic = findViewById<SwitchMaterial>(R.id.sw_haptic)
        val swClipboard = findViewById<SwitchMaterial>(R.id.sw_clipboard)
        val swSwipe = findViewById<SwitchMaterial>(R.id.sw_swipe)
        val swPhoneticAuto = findViewById<SwitchMaterial>(R.id.sw_phonetic_auto)

        swHaptic.isChecked = prefs.getBoolean("pref_haptic", true)
        swClipboard.isChecked = prefs.getBoolean("pref_clipboard", true)
        swSwipe.isChecked = prefs.getBoolean("pref_swipe", true)
        swPhoneticAuto.isChecked = prefs.getBoolean("pref_phonetic_auto", true)

        findViewById<Button>(R.id.btn_apply_all).setOnClickListener {
            val selectedEmojiStyle = when (rgEmoji.checkedRadioButtonId) {
                R.id.rb_emoji_std -> "Standard Emoji"
                R.id.rb_emoji_3d -> "3D Glossy Emoji"
                else -> "Shadow Neon"
            }
            val selectedFont = when (rgFont.checkedRadioButtonId) {
                R.id.rb_font_sinhala -> "Sinhala Unicode"
                R.id.rb_font_retro -> "Retro Cyber"
                R.id.rb_font_mono -> "Roboto Mono"
                else -> "Futuristic Neon"
            }
            val selectedTheme = when (rgTheme.checkedRadioButtonId) {
                R.id.rb_theme_cyberpunk -> "Neon Cyberpunk"
                R.id.rb_theme_purple -> "Midnight Purple"
                R.id.rb_theme_matrix -> "Matrix Green"
                R.id.rb_theme_custom_photo -> "Custom Photo"
                else -> "Shadow Dark"
            }

            prefs.edit()
                .putString("pref_kb_layout", layoutModes[layoutIdx])
                .putBoolean("pref_dual_label", swDualLabel.isChecked)
                .putBoolean("pref_key_preview", swKeyPreview.isChecked)
                .putString("pref_emoji_style", selectedEmojiStyle)
                .putString("pref_emoji_pack", spEmojiPack.selectedItem.toString())
                .putString("pref_font_style", selectedFont)
                .putInt("pref_border_thickness", sbThick.progress)
                .putString("pref_glow_color", glowColor)
                .putString("pref_corner_style", cornerStyle)
                .putBoolean("pref_key_shadow", swKeyShadow.isChecked)
                .putString("pref_kb_theme", selectedTheme)
                .putBoolean("pref_haptic", swHaptic.isChecked)
                .putBoolean("pref_clipboard", swClipboard.isChecked)
                .putBoolean("pref_swipe", swSwipe.isChecked)
                .putBoolean("pref_phonetic_auto", swPhoneticAuto.isChecked)
                .apply()

            Toast.makeText(this, "All settings saved for Shadow Keyboard!", Toast.LENGTH_SHORT).show()
        }

        // Tabs
        val accountCard = findViewById<LinearLayout>(R.id.card_account)
        val groupLayoutEmoji = findViewById<LinearLayout>(R.id.group_layout_emoji)
        val groupFontsBorder = findViewById<LinearLayout>(R.id.group_fonts_border)
        val groupThemesAdv = findViewById<LinearLayout>(R.id.group_themes_advanced)
        val tvTabInfo = findViewById<TextView>(R.id.tv_tab_info)

        fun switchTab(tab: String) {
            accountCard.visibility = if (tab == "MORE" || tab == "SETTINGS") View.VISIBLE else View.GONE
            groupLayoutEmoji.visibility = if (tab == "SETTINGS") View.VISIBLE else View.GONE
            groupFontsBorder.visibility = if (tab == "SETTINGS" || tab == "THEMES") View.VISIBLE else View.GONE
            groupThemesAdv.visibility = if (tab == "SETTINGS" || tab == "THEMES") View.VISIBLE else View.GONE

            tvTabInfo.text = when (tab) {
                "MENU" -> "Menu: Use '1. Enable Keyboard' & '2. Select Shadow' above to activate typing."
                "THEMES" -> "Themes & Borders: Select theme/photo/glow and tap 'Save & Apply All Settings'."
                "ABOUT" -> "Shadow Keyboard v2.1 — Sinhala + English, Singlish, Emoji Packs, Voice, Swipe, Calculator & Note Pad."
                "MORE" -> "Account: Kasun Perera • Premium Account Active."
                else -> "All keyboard controls active. Tap 'Save & Apply All Settings' to update ShadowIME."
            }
        }

        switchTab("SETTINGS")

        findViewById<Button>(R.id.tab_menu).setOnClickListener { switchTab("MENU") }
        findViewById<Button>(R.id.tab_themes).setOnClickListener { switchTab("THEMES") }
        findViewById<Button>(R.id.tab_settings).setOnClickListener { switchTab("SETTINGS") }
        findViewById<Button>(R.id.tab_about).setOnClickListener { switchTab("ABOUT") }
        findViewById<Button>(R.id.tab_more).setOnClickListener { switchTab("MORE") }
    }

    override fun onResume() {
        super.onResume()
        refreshImeBanner(findViewById(R.id.tv_ime_status_msg))
    }

    private fun isShadowKeyboardEnabled(): Boolean {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        val target = ComponentName(this, ShadowIME::class.java).flattenToString()
        return imm.enabledInputMethodList.any { it.id == target }
    }

    private fun isShadowKeyboardSelected(): Boolean {
        val current = Settings.Secure.getString(contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
        val target = ComponentName(this, ShadowIME::class.java).flattenToString()
        return current == target
    }

    private fun refreshImeBanner(tv: TextView) {
        val enabled = isShadowKeyboardEnabled()
        val selected = isShadowKeyboardSelected()
        tv.text = when {
            enabled && selected -> "Status: Shadow Keyboard is ENABLED & ACTIVE."
            enabled -> "Status: Enabled. Tap '2. Select Shadow' to switch active keyboard."
            else -> "Status: Not enabled yet. Tap '1. Enable Keyboard' to activate."
        }
    }

    private fun launchVoiceTyping() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "si-LK")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "si-LK")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "සිංහලෙන් හෝ ඉංග්‍රීසියෙන් කතා කරන්න...")
        }
        try {
            voiceLauncher.launch(intent)
        } catch (_: Exception) {
            Toast.makeText(
                this,
                "Speech recognition unavailable (${Locale.getDefault()})",
                Toast.LENGTH_SHORT
            ).show()
        }
    }
}
