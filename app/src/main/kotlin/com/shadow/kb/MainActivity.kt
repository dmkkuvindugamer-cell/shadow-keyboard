package com.shadow.kb

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.speech.RecognizerIntent
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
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

    private val pickPhotoLauncher = registerForActivityResult(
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
                .putString("pref_kb_theme", "Custom Photo Background")
                .apply()
            findViewById<RadioGroup>(R.id.rg_theme_select).check(R.id.rb_th_photo)
            Toast.makeText(this, "Custom photo theme saved", Toast.LENGTH_SHORT).show()
        }
    }

    private val voiceLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("Shadow Voice", spoken))
                findViewById<EditText>(R.id.et_test_typing).setText(spoken)
                Toast.makeText(this, "Voice text copied: $spoken", Toast.LENGTH_LONG).show()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        loadSavedAccountName()

        val prefs = getSharedPreferences("shadow_kb_prefs", Context.MODE_PRIVATE)

        if (intent?.getBooleanExtra("start_voice_typing", false) == true) {
            launchVoice()
        }

        val tvImeStatus = findViewById<TextView>(R.id.tv_ime_status)
        findViewById<Button>(R.id.btn_enable_kb).setOnClickListener {
            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        }
        findViewById<Button>(R.id.btn_select_kb).setOnClickListener {
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            imm.showInputMethodPicker()
        }

        if (!isShadowEnabled() && !prefs.getBoolean("shown_startup_ime_prompt", false)) {
            prefs.edit().putBoolean("shown_startup_ime_prompt", true).apply()
            AlertDialog.Builder(this)
                .setTitle("Activate Shadow Keyboard")
                .setMessage("Enable Shadow Keyboard in phone settings first so you can use Sinhala, English, Emojis, Numbers & Symbols.")
                .setPositiveButton("1. Enable Keyboard") { _, _ ->
                    startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
                }
                .setNegativeButton("Later", null)
                .show()
        }

        updateImeStatus(tvImeStatus)

        // Menu tab test input & quick actions
        val etTest = findViewById<EditText>(R.id.et_test_typing)
        findViewById<Button>(R.id.btn_clear_test).setOnClickListener {
            etTest.text.clear()
        }

        val quickActionButtons = listOf(
            R.id.qa_ai to "AI Assistant ready: paste text in Test box to polish.",
            R.id.qa_translator to "Singlish sample 'kohomada' -> ${SinglishConverter.convertWord("kohomada")}",
            R.id.qa_emoji to "Open keyboard and tap ☺ to browse full emoji rows.",
            R.id.qa_clipboard to latestClipboardSummary(),
            R.id.qa_fancy to "Fancy style: 𝑺𝒉𝒂𝒅𝒐𝒘 • 𝕊𝕙𝕒𝕕𝕠𝕨 • [Shadow]",
            R.id.qa_sticker to "Sticker & Emoji packs active on keyboard toolbar.",
            R.id.qa_stats to "Words typed: ${prefs.getInt("typed_words_count", 0)}",
            R.id.qa_more_tools to "Use 🧮 Calculator & 📝 Note Pad right inside the keyboard."
        )
        quickActionButtons.forEach { (id, msg) ->
            findViewById<Button>(id).setOnClickListener {
                Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
            }
        }

        // Themes tab
        val rgTheme = findViewById<RadioGroup>(R.id.rg_theme_select)
        when (prefs.getString("pref_kb_theme", "Neon Cyberpunk")) {
            "Shadow Dark" -> rgTheme.check(R.id.rb_th_shadow_dark)
            "Midnight Purple" -> rgTheme.check(R.id.rb_th_midnight)
            "Matrix Green" -> rgTheme.check(R.id.rb_th_matrix)
            "Custom Photo Background" -> rgTheme.check(R.id.rb_th_photo)
            else -> rgTheme.check(R.id.rb_th_cyberpunk)
        }
        findViewById<Button>(R.id.btn_pick_bg_photo).setOnClickListener {
            pickPhotoLauncher.launch("image/*")
        }

        // Settings tab
        val swAutoCorrect = findViewById<SwitchMaterial>(R.id.sw_auto_correct)
        val sbHeight = findViewById<SeekBar>(R.id.sb_kb_height)
        val tvHeightPct = findViewById<TextView>(R.id.tv_kb_height_pct)
        val swNumberRow = findViewById<SwitchMaterial>(R.id.sw_number_row)
        val swKeySound = findViewById<SwitchMaterial>(R.id.sw_key_sound)
        val swHaptic = findViewById<SwitchMaterial>(R.id.sw_haptic_vibe)
        val swIncognito = findViewById<SwitchMaterial>(R.id.sw_incognito)

        swAutoCorrect.isChecked = prefs.getBoolean("pref_auto_correct", true)
        val savedPct = prefs.getInt("pref_kb_height_pct", 100).coerceIn(75, 140)
        sbHeight.progress = savedPct
        tvHeightPct.text = "Keyboard Height: ${savedPct}%"
        swNumberRow.isChecked = prefs.getBoolean("pref_number_row", true)
        swKeySound.isChecked = prefs.getBoolean("pref_key_sound", false)
        swHaptic.isChecked = prefs.getBoolean("pref_haptic", true)
        swIncognito.isChecked = prefs.getBoolean("pref_incognito", false)

        sbHeight.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                tvHeightPct.text = "Keyboard Height: ${progress}%"
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        val spLang = findViewById<Spinner>(R.id.sp_kb_lang)
        val langs = listOf("සිංහල + English", "English QWERTY", "Singlish Phonetic")
        spLang.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, langs)
        val savedLang = prefs.getString("pref_kb_lang", langs.first())
        spLang.setSelection(langs.indexOf(savedLang).coerceAtLeast(0))

        findViewById<Button>(R.id.btn_save_apply).setOnClickListener {
            val chosenTheme = when (rgTheme.checkedRadioButtonId) {
                R.id.rb_th_shadow_dark -> "Shadow Dark"
                R.id.rb_th_midnight -> "Midnight Purple"
                R.id.rb_th_matrix -> "Matrix Green"
                R.id.rb_th_photo -> "Custom Photo Background"
                else -> "Neon Cyberpunk"
            }
            prefs.edit()
                .putString("pref_kb_theme", chosenTheme)
                .putBoolean("pref_auto_correct", swAutoCorrect.isChecked)
                .putInt("pref_kb_height_pct", sbHeight.progress)
                .putBoolean("pref_number_row", swNumberRow.isChecked)
                .putBoolean("pref_key_sound", swKeySound.isChecked)
                .putBoolean("pref_haptic", swHaptic.isChecked)
                .putString("pref_kb_lang", spLang.selectedItem.toString())
                .putBoolean("pref_incognito", swIncognito.isChecked)
                .apply()
            Toast.makeText(this, "Saved & applied settings!", Toast.LENGTH_SHORT).show()
        }

        // More tab tools & support
        listOf(
            R.id.tool_ai to "AI Assistant ready.",
            R.id.tool_translate to "Singlish converter active: 'ayubowan' -> ${SinglishConverter.convertWord("ayubowan")}",
            R.id.tool_fancy to "Fancy text styles enabled.",
            R.id.tool_sticker to "Emoji & sticker bar enabled on keyboard.",
            R.id.tool_clipboard to latestClipboardSummary(),
            R.id.tool_calc to "Tap 🧮 on the keyboard top bar to open calculator.",
            R.id.btn_help to "1. Enable Shadow Keyboard -> 2. Select Shadow -> 3. Type in any app.",
            R.id.btn_feedback to "Feedback noted for Shadow Keyboard v2.1.",
            R.id.btn_privacy to "Incognito Mode keeps typing private on your device.",
            R.id.btn_terms to "Shadow Keyboard v2.1 — Standard usage terms apply.",
            R.id.btn_upgrade to "All core themes & tools unlocked in v2.1!"
        ).forEach { (id, info) ->
            findViewById<Button>(id).setOnClickListener {
                Toast.makeText(this, info, Toast.LENGTH_SHORT).show()
            }
        }

        // About tab actions
        findViewById<Button>(R.id.btn_share_app).setOnClickListener {
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(
                    Intent.EXTRA_TEXT,
                    "Try Shadow Keyboard — Sinhala & English multi-functional keyboard with Neon themes, Emojis, Numbers & Symbols!"
                )
            }
            startActivity(Intent.createChooser(shareIntent, "Share Shadow Keyboard"))
        }

        findViewById<Button>(R.id.btn_rate_app).setOnClickListener {
            try {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName")))
            } catch (_: Exception) {
                Toast.makeText(this, "Thank you for rating Shadow Keyboard 5 stars!", Toast.LENGTH_SHORT).show()
            }
        }

        // Bottom navigation switching
        val secMenu = findViewById<LinearLayout>(R.id.section_menu)
        val secThemes = findViewById<LinearLayout>(R.id.section_themes)
        val secSettings = findViewById<LinearLayout>(R.id.section_settings)
        val secAbout = findViewById<LinearLayout>(R.id.section_about)
        val secMore = findViewById<LinearLayout>(R.id.section_more)

        val navButtons = listOf(
            "MENU" to findViewById<Button>(R.id.nav_menu),
            "THEMES" to findViewById<Button>(R.id.nav_themes),
            "SETTINGS" to findViewById<Button>(R.id.nav_settings),
            "ABOUT" to findViewById<Button>(R.id.nav_about),
            "MORE" to findViewById<Button>(R.id.nav_more)
        )

        fun openTab(tab: String) {
            secMenu.visibility = if (tab == "MENU") View.VISIBLE else View.GONE
            secThemes.visibility = if (tab == "THEMES") View.VISIBLE else View.GONE
            secSettings.visibility = if (tab == "SETTINGS") View.VISIBLE else View.GONE
            secAbout.visibility = if (tab == "ABOUT") View.VISIBLE else View.GONE
            secMore.visibility = if (tab == "MORE") View.VISIBLE else View.GONE

            navButtons.forEach { (name, btn) ->
                val active = name == tab
                btn.setBackgroundColor(if (active) 0xFF9333EA.toInt() else 0xFF221244.toInt())
                btn.setTextColor(if (active) 0xFF00FFFF.toInt() else 0xFFFFFFFF.toInt())
            }
        }

        openTab("SETTINGS")

        navButtons.forEach { (name, btn) ->
            btn.setOnClickListener { openTab(name) }
        }
    }

    override fun onResume() {
        super.onResume()
        updateImeStatus(findViewById(R.id.tv_ime_status))
    }

    private fun latestClipboardSummary(): String {
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val txt = cm.primaryClip?.getItemAt(0)?.coerceToText(this)?.toString()
        return if (txt.isNullOrBlank()) "Clipboard is empty" else "Clipboard: $txt"
    }

    private fun isShadowEnabled(): Boolean {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        val target = ComponentName(this, ShadowIME::class.java).flattenToString()
        return imm.enabledInputMethodList.any { it.id == target }
    }

    private fun isShadowSelected(): Boolean {
        val current = Settings.Secure.getString(contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
        val target = ComponentName(this, ShadowIME::class.java).flattenToString()
        return current == target
    }

    private fun updateImeStatus(tv: TextView) {
        val enabled = isShadowEnabled()
        val selected = isShadowSelected()
        when {
            enabled && selected -> {
                tv.text = "● Status: Shadow Keyboard is ENABLED & ACTIVE"
                tv.setTextColor(0xFF00FFFF.toInt())
            }
            enabled -> {
                tv.text = "● Status: Enabled — Tap '2. SELECT SHADOW' to switch"
                tv.setTextColor(0xFFFBBF24.toInt())
            }
            else -> {
                tv.text = "● Status: Not enabled yet"
                tv.setTextColor(0xFFFF79C6.toInt())
            }
        }
    }

    private fun launchVoice() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "si-LK")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "සිංහලෙන් හෝ ඉංග්‍රීසියෙන් කතා කරන්න...")
        }
        try {
            voiceLauncher.launch(intent)
        } catch (_: Exception) {
            Toast.makeText(this, "Voice input unavailable (${Locale.getDefault()})", Toast.LENGTH_SHORT).show()
        }
    }

    private fun deriveNameFromEmail(email: String): String {
        val localPart = email.substringBefore("@").trim()
        if (localPart.isEmpty()) return email
        return localPart
            .replace('.', ' ')
            .replace('_', ' ')
            .replace('-', ' ')
            .split(" ")
            .filter { it.isNotBlank() }
            .joinToString(" ") { part ->
                part.replaceFirstChar { ch -> ch.uppercase() }
            }
    }

    private fun saveAndShowAccountName(email: String, displayName: String? = null) {
        val cleanName = when {
            !displayName.isNullOrBlank() -> displayName.trim()
            email.isNotBlank() -> deriveNameFromEmail(email)
            else -> "Guest Account"
        }
        val prefs = getSharedPreferences("shadow_kb_prefs", android.content.Context.MODE_PRIVATE)
        prefs.edit()
            .putString("account_email", email.trim())
            .putString("account_display_name", cleanName)
            .apply()

        findViewById<android.widget.TextView>(R.id.tv_account_name)?.text =
            if (email.isNotBlank()) "$cleanName (${email.trim()})" else cleanName
    }

    private fun loadSavedAccountName() {
        val prefs = getSharedPreferences("shadow_kb_prefs", android.content.Context.MODE_PRIVATE)
        val savedName = prefs.getString("account_display_name", null)
        val savedEmail = prefs.getString("account_email", null)
        val tv = findViewById<android.widget.TextView>(R.id.tv_account_name) ?: return

        if (!savedName.isNullOrBlank()) {
            tv.text = if (!savedEmail.isNullOrBlank()) "$savedName ($savedEmail)" else savedName
        } else {
            tv.text = "Guest Account"
        }
    }


    // --- Added from Shadow Keyboard UI Settings ---
    private fun readKeyboardUiSettings(): Map<String, Any> {
        val prefs = getSharedPreferences("shadow_kb_prefs", android.content.Context.MODE_PRIVATE)
        return mapOf(
            "size_preset" to (prefs.getString("pref_size_preset", "Medium") ?: "Medium"),
            "key_height_factor" to (prefs.getFloat("pref_key_height_factor", 1.0f).coerceIn(0.75f, 1.45f)),
            "font_size_factor" to (prefs.getFloat("pref_font_size_factor", 1.0f).coerceIn(0.75f, 1.35f)),
            "key_spacing_dp" to (prefs.getInt("pref_key_spacing_dp", 2).coerceIn(0, 10)),
            "nav_bar_distance_dp" to (prefs.getInt("pref_nav_bar_distance_dp", 48).coerceIn(0, 80)),
            "letter_symbol_color" to (prefs.getString("pref_letter_symbol_color", "#FFFFFF") ?: "#FFFFFF"),
            "font_style_family" to (prefs.getString("pref_font_style_family", "Default") ?: "Default"),
            "sinhala_layout_engine" to (prefs.getString("pref_sinhala_layout_engine", "Smart Phonetic") ?: "Smart Phonetic"),
            "emoji_bar_suggestions" to prefs.getBoolean("pref_emoji_bar_suggestions", true),
            "action_keys_box" to prefs.getBoolean("pref_action_keys_box", false),
            "wallpaper_sync" to prefs.getBoolean("pref_wallpaper_sync", false),
            "sound_pack" to (prefs.getString("pref_sound_pack", "Mechanical") ?: "Mechanical")
        )
    }

    private fun resetAllKeyboardUiSettings() {
        val prefs = getSharedPreferences("shadow_kb_prefs", android.content.Context.MODE_PRIVATE)
        prefs.edit()
            .putString("pref_size_preset", "Medium")
            .putFloat("pref_key_height_factor", 1.0f)
            .putFloat("pref_font_size_factor", 1.0f)
            .putInt("pref_key_spacing_dp", 2)
            .putInt("pref_nav_bar_distance_dp", 48)
            .putString("pref_letter_symbol_color", "#FFFFFF")
            .putString("pref_font_style_family", "Default")
            .putString("pref_sinhala_layout_engine", "Smart Phonetic")
            .putBoolean("pref_emoji_bar_suggestions", true)
            .putBoolean("pref_action_keys_box", false)
            .putBoolean("pref_wallpaper_sync", false)
            .putString("pref_sound_pack", "Mechanical")
            .apply()
    }


    private fun saveNewKeyboardSettings(
        keySize: String = "Medium",
        heightPct: Int = 100,
        fontFactor: Float = 1.0f,
        spacingDp: Int = 2,
        roundnessDp: Int = 10,
        rgbBrightness: Int = 80,
        animSpeed: String = "Normal",
        soundVolumePct: Int = 70,
        vibrationPct: Int = 60,
        languageSelection: String = "Sinhala + English",
        numberRow: Boolean = false,
        autoCorrection: Boolean = true,
        emojiSuggestions: Boolean = true,
        batterySaver: Boolean = false
    ) {
        val prefs = getSharedPreferences("shadow_kb_prefs", android.content.Context.MODE_PRIVATE)
        prefs.edit()
            .putString("pref_key_size", keySize)
            .putInt("pref_keyboard_height_pct", heightPct.coerceIn(75, 140))
            .putFloat("pref_font_size_factor", fontFactor.coerceIn(0.75f, 1.35f))
            .putInt("pref_key_spacing_dp", spacingDp.coerceIn(0, 8))
            .putInt("pref_key_roundness_dp", roundnessDp.coerceIn(0, 24))
            .putInt("pref_rgb_brightness", rgbBrightness.coerceIn(0, 100))
            .putString("pref_animation_speed", animSpeed)
            .putInt("pref_sound_volume_pct", soundVolumePct.coerceIn(0, 100))
            .putInt("pref_vibration_strength_pct", vibrationPct.coerceIn(0, 100))
            .putString("pref_language_selection", languageSelection)
            .putString("pref_kb_lang", languageSelection)
            .putBoolean("pref_number_row", numberRow)
            .putBoolean("pref_auto_correction", autoCorrection)
            .putBoolean("pref_emoji_suggestions", emojiSuggestions)
            .putBoolean("pref_battery_saver_mode", batterySaver)
            .apply()
    }


    // --- Shadow Keyboard Super Advanced Features & Helpers ---
    private fun loadAdvancedKeyboardFeatures(): Map<String, Any> {
        val prefs = getSharedPreferences("shadow_kb_prefs", android.content.Context.MODE_PRIVATE)
        val incognito = prefs.getBoolean("pref_incognito_mode", false)
        return mapOf(
            "emoji_prediction" to prefs.getBoolean("pref_emoji_prediction", true),
            "emoji_mix" to prefs.getBoolean("pref_emoji_mix", true),
            "voice_typing" to prefs.getBoolean("pref_voice_typing", true),
            "fancy_fonts_style" to (prefs.getString("pref_fancy_fonts_style", "Normal") ?: "Normal"),
            "text_translator_target" to (prefs.getString("pref_text_translator_target", "si") ?: "si"),
            "funny_kb_theme" to prefs.getBoolean("pref_funny_kb_theme", false),
            "diy_photo_enabled" to prefs.getBoolean("pref_diy_photo_enabled", false),
            "music_kb_enabled" to prefs.getBoolean("pref_music_kb_enabled", false),
            "ai_auto_reply" to (!incognito && prefs.getBoolean("pref_ai_auto_reply", false)),
            "ai_grammar_fix" to (!incognito && prefs.getBoolean("pref_ai_grammar_fix", true)),
            "clipboard_history_enabled" to (!incognito && prefs.getBoolean("pref_clipboard_history", true)),
            "custom_key_layout" to (prefs.getString("pref_custom_key_layout", "Default") ?: "Default"),
            "swipe_typing" to prefs.getBoolean("pref_swipe_typing", true),
            "number_row" to prefs.getBoolean("pref_number_row", false),
            "one_hand_mode" to (prefs.getString("pref_one_hand_mode", "Off") ?: "Off"),
            "floating_keyboard" to prefs.getBoolean("pref_floating_keyboard", false),
            "incognito_mode" to incognito,
            "gif_sticker_panel" to prefs.getBoolean("pref_gif_sticker_panel", true)
        )
    }

    private fun suggestEmojiForWord(word: String): String {
        val w = word.trim().lowercase()
        return when {
            w.contains("happy") || w.contains("smile") || w.contains("haha") || w.contains("lol") -> "😂"
            w.contains("love") || w.contains("heart") || w.contains("adare") -> "❤️"
            w.contains("sad") || w.contains("cry") -> "😢"
            w.contains("fire") || w.contains("lit") || w.contains("supiri") -> "🔥"
            w.contains("ok") || w.contains("good") || w.contains("hari") -> "👍"
            w.contains("thanks") || w.contains("thank") || w.contains("pin") -> "🙏"
            w.contains("cat") || w.contains("pusek") -> "🐱"
            w.contains("music") || w.contains("song") -> "🎵"
            else -> "✨"
        }
    }

    private fun mixTwoEmojis(first: String, second: String): String {
        val a = first.trim()
        val b = second.trim()
        if (a.isEmpty()) return b
        if (b.isEmpty()) return a
        return "$a$b"
    }

    private fun applyFancyFontStyle(text: String, style: String): String {
        return when (style) {
            "Brackets" -> "『$text』"
            "Stars" -> "✦ $text ✦"
            "Sparkles" -> "✨ $text ✨"
            else -> text
        }
    }

    private fun fixBasicGrammar(text: String): String {
        val trimmed = text.trim().replace(Regex("\s+"), " ")
        if (trimmed.isEmpty()) return ""
        val capitalized = trimmed.replaceFirstChar { it.uppercase() }
        return if (capitalized.last() in listOf('.', '!', '?')) capitalized else "$capitalized."
    }

    private fun buildQuickAutoReply(incoming: String): String {
        val lower = incoming.lowercase()
        return when {
            lower.contains("?") || lower.contains("koheda") || lower.contains("mokada") ->
                "මම දැන් බලන්නම්, විස්තර එවන්නම්."
            lower.contains("hi") || lower.contains("hello") || lower.contains("ayubowan") ->
                "ආයුබෝවන්! කොහොමද?"
            else -> "හරි, තේරුණා 👍"
        }
    }

    private fun triggerQuickFeatureAction(actionName: String) {
        val ic = currentInputConnection ?: return
        when (actionName) {
            "EMOJI_MIX" -> ic.commitText(mixTwoEmojis("😂", "🔥"), 1)
            "AI_REPLY" -> ic.commitText(buildQuickAutoReply("hi"), 1)
            "FANCY_TAG" -> ic.commitText(applyFancyFontStyle("Shadow", "Sparkles"), 1)
            "INC_TOGGLE" -> {
                val prefs = getSharedPreferences("shadow_kb_prefs", android.content.Context.MODE_PRIVATE)
                val nextVal = !prefs.getBoolean("pref_incognito_mode", false)
                prefs.edit().putBoolean("pref_incognito_mode", nextVal).apply()
            }
        }
    }

}
