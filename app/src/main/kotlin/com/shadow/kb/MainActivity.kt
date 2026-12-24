package com.shadow.kb

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.switchmaterial.SwitchMaterial
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private val themeOptions = listOf(
        "Shadow Neon",
        "Crimson Shadow",
        "Cyber Violet",
        "Custom Photo"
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
            findViewById<TextView>(R.id.tv_custom_photo_status).text = "Selected: $uri"
            findViewById<Spinner>(R.id.sp_kb_theme).setSelection(themeOptions.indexOf("Custom Photo"))
            Toast.makeText(this, "Custom photo theme applied", Toast.LENGTH_SHORT).show()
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
                findViewById<TextView>(R.id.tv_section_body).text =
                    "Voice recognized & copied:\n$spoken"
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

        val accountCard = findViewById<LinearLayout>(R.id.card_account)
        val customPhotoCard = findViewById<LinearLayout>(R.id.card_custom_photo)
        val coreSettingsCard = findViewById<LinearLayout>(R.id.card_core_settings)
        val tvPhotoStatus = findViewById<TextView>(R.id.tv_custom_photo_status)
        val tvBody = findViewById<TextView>(R.id.tv_section_body)

        val savedPhoto = prefs.getString("custom_photo_uri", null)
        tvPhotoStatus.text = if (savedPhoto != null) "Selected: $savedPhoto" else "No custom photo selected"

        val spTheme = findViewById<Spinner>(R.id.sp_kb_theme)
        spTheme.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, themeOptions)
        val savedTheme = prefs.getString("pref_kb_theme", "Shadow Neon") ?: "Shadow Neon"
        spTheme.setSelection(themeOptions.indexOf(savedTheme).coerceAtLeast(0))

        findViewById<Button>(R.id.btn_pick_photo).setOnClickListener {
            pickImageLauncher.launch("image/*")
        }

        findViewById<Button>(R.id.btn_clear_photo).setOnClickListener {
            prefs.edit()
                .remove("custom_photo_uri")
                .putString("pref_kb_theme", "Shadow Neon")
                .apply()
            spTheme.setSelection(0)
            tvPhotoStatus.text = "No custom photo selected"
            Toast.makeText(this, "Reset to Shadow Neon theme", Toast.LENGTH_SHORT).show()
        }

        val spSize = findViewById<Spinner>(R.id.sp_kb_size)
        val sizes = listOf("Normal (100%)", "Compact (85%)", "Large (120%)")
        spSize.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, sizes)
        val savedSize = prefs.getString("pref_kb_size", sizes.first())
        spSize.setSelection(sizes.indexOf(savedSize).coerceAtLeast(0))

        val swNumberRow = findViewById<SwitchMaterial>(R.id.sw_number_row)
        val swSinglish = findViewById<SwitchMaterial>(R.id.sw_singlish_mode)
        val swClipboard = findViewById<SwitchMaterial>(R.id.sw_clipboard_save)

        swNumberRow.isChecked = prefs.getBoolean("pref_number_row", true)
        swSinglish.isChecked = prefs.getBoolean("pref_singlish_mode", true)
        swClipboard.isChecked = prefs.getBoolean("pref_clipboard_save", true)

        findViewById<Button>(R.id.btn_save_core).setOnClickListener {
            val selectedTheme = spTheme.selectedItem.toString()
            prefs.edit()
                .putString("pref_kb_theme", selectedTheme)
                .putString("pref_kb_size", spSize.selectedItem.toString())
                .putBoolean("pref_number_row", swNumberRow.isChecked)
                .putBoolean("pref_singlish_mode", swSinglish.isChecked)
                .putBoolean("pref_clipboard_save", swClipboard.isChecked)
                .apply()
            Toast.makeText(this, "Saved theme: $selectedTheme", Toast.LENGTH_SHORT).show()
        }

        fun getLatestClipboardText(): String {
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val item = cm.primaryClip?.getItemAt(0)
            return item?.coerceToText(this)?.toString() ?: "(Empty clipboard)"
        }

        fun showTab(tab: String) {
            accountCard.visibility = if (tab == "MORE") View.VISIBLE else View.GONE
            customPhotoCard.visibility = if (tab == "THEMES" || tab == "SETTINGS") View.VISIBLE else View.GONE
            coreSettingsCard.visibility = if (tab == "SETTINGS" || tab == "THEMES") View.VISIBLE else View.GONE

            val activeTheme = prefs.getString("pref_kb_theme", "Shadow Neon")
            val lastVoice = prefs.getString("last_voice_text", "(None)")
            tvBody.text = when (tab) {
                "MENU" -> "Menu:\n• Active Theme: $activeTheme\n• Last Voice Text: $lastVoice\n• Latest Clipboard: ${getLatestClipboardText()}"
                "THEMES" -> "Themes:\n• Choose Shadow Neon, Crimson Shadow, Cyber Violet, or Custom Photo above\n• Tap Save Settings to apply"
                "SETTINGS" -> "Active Config:\n• Theme: $activeTheme\n• Number Row: ${if (swNumberRow.isChecked) "ON" else "OFF"}\n• Singlish Converter: ${if (swSinglish.isChecked) "ON" else "OFF"}"
                "ABOUT" -> "Shadow Keyboard (Sinhala + English)\nThemes, Voice, Swipe, Calculator, Note Pad"
                else -> "Account details displayed above.\nSample Singlish ('kohomada'): ${SinglishConverter.convertWord("kohomada")}"
            }
        }

        showTab("THEMES")

        findViewById<Button>(R.id.tab_menu).setOnClickListener { showTab("MENU") }
        findViewById<Button>(R.id.tab_themes).setOnClickListener { showTab("THEMES") }
        findViewById<Button>(R.id.tab_settings).setOnClickListener { showTab("SETTINGS") }
        findViewById<Button>(R.id.tab_about).setOnClickListener { showTab("ABOUT") }
        findViewById<Button>(R.id.tab_more).setOnClickListener { showTab("MORE") }
    }

    private fun launchVoiceTyping() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "si-LK")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "si-LK")
            putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "සිංහලෙන් හෝ ඉංග්‍රීසියෙන් කතා කරන්න...")
        }
        try {
            voiceLauncher.launch(intent)
        } catch (_: Exception) {
            Toast.makeText(
                this,
                "Speech recognition service unavailable on device (${Locale.getDefault()})",
                Toast.LENGTH_SHORT
            ).show()
        }
    }
}
