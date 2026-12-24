package com.shadow.kb

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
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

class MainActivity : AppCompatActivity() {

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
            prefs.edit().putString("custom_photo_uri", uri.toString()).apply()
            findViewById<TextView>(R.id.tv_custom_photo_status).text = "Selected: $uri"
            Toast.makeText(this, "Custom photo theme saved", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val prefs = getSharedPreferences("shadow_kb_prefs", Context.MODE_PRIVATE)

        val accountCard = findViewById<LinearLayout>(R.id.card_account)
        val customPhotoCard = findViewById<LinearLayout>(R.id.card_custom_photo)
        val coreSettingsCard = findViewById<LinearLayout>(R.id.card_core_settings)
        val tvPhotoStatus = findViewById<TextView>(R.id.tv_custom_photo_status)
        val tvBody = findViewById<TextView>(R.id.tv_section_body)

        val savedPhoto = prefs.getString("custom_photo_uri", null)
        tvPhotoStatus.text = if (savedPhoto != null) "Selected: $savedPhoto" else "No custom photo selected"

        findViewById<Button>(R.id.btn_pick_photo).setOnClickListener {
            pickImageLauncher.launch("image/*")
        }

        findViewById<Button>(R.id.btn_clear_photo).setOnClickListener {
            prefs.edit().remove("custom_photo_uri").apply()
            tvPhotoStatus.text = "No custom photo selected"
            Toast.makeText(this, "Custom photo cleared", Toast.LENGTH_SHORT).show()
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
            prefs.edit()
                .putString("pref_kb_size", spSize.selectedItem.toString())
                .putBoolean("pref_number_row", swNumberRow.isChecked)
                .putBoolean("pref_singlish_mode", swSinglish.isChecked)
                .putBoolean("pref_clipboard_save", swClipboard.isChecked)
                .apply()
            Toast.makeText(this, "Settings saved", Toast.LENGTH_SHORT).show()
        }

        fun getLatestClipboardText(): String {
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val item = cm.primaryClip?.getItemAt(0)
            return item?.coerceToText(this)?.toString() ?: "(Empty clipboard)"
        }

        fun showTab(tab: String) {
            accountCard.visibility = if (tab == "MORE") View.VISIBLE else View.GONE
            customPhotoCard.visibility = if (tab == "THEMES" || tab == "SETTINGS") View.VISIBLE else View.GONE
            coreSettingsCard.visibility = if (tab == "SETTINGS") View.VISIBLE else View.GONE

            tvBody.text = when (tab) {
                "MENU" -> "Menu:\n• Enable Shadow in Phone Settings > Languages & Input\n• Current Size: ${prefs.getString("pref_kb_size", "Normal (100%)")}\n• Latest Clipboard: ${getLatestClipboardText()}"
                "THEMES" -> "Themes:\n• Pick a custom photo above for background\n• Neon HUD colors: #120B24, #A020F0, #00FFFF, #FF007F"
                "SETTINGS" -> "Active Config:\n• Number Row: ${if (swNumberRow.isChecked) "ON" else "OFF"}\n• Singlish Converter: ${if (swSinglish.isChecked) "ON" else "OFF"}\n• Clipboard Save: ${if (swClipboard.isChecked) "ON" else "OFF"}"
                "ABOUT" -> "Shadow Keyboard (Sinhala + English)\nBuild: Termux + GitHub Actions"
                else -> "Account details displayed above.\nSample Singlish test ('kohomada'): ${SinglishConverter.convertWord("kohomada")}"
            }
        }

        showTab("SETTINGS")

        findViewById<Button>(R.id.tab_menu).setOnClickListener { showTab("MENU") }
        findViewById<Button>(R.id.tab_themes).setOnClickListener { showTab("THEMES") }
        findViewById<Button>(R.id.tab_settings).setOnClickListener { showTab("SETTINGS") }
        findViewById<Button>(R.id.tab_about).setOnClickListener { showTab("ABOUT") }
        findViewById<Button>(R.id.tab_more).setOnClickListener { showTab("MORE") }
    }
}
