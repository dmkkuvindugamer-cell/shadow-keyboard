package com.shadow.kb

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class UserProfileActivity : AppCompatActivity() {

    private val prefs by lazy {
        getSharedPreferences("shadow_kb_prefs", Context.MODE_PRIVATE)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        renderProfile()
    }

    private fun renderProfile() {
        val username = prefs.getString("pref_username", "ShadowLegend") ?: "ShadowLegend"
        val userId = prefs.getString("pref_user_id", "SHD-804921") ?: "SHD-804921"
        val isPro = prefs.getBoolean("pref_is_pro", false)
        val rewardPoints = prefs.getInt("pref_reward_points", 470)
        val achievementsCount = prefs.getInt("pref_achievements_count", 12)
        val myThemes = prefs.getString("pref_my_themes", "Shadow Obsidian, Crimson Pulse") ?: "Shadow Obsidian"
        val myRgbPresets = prefs.getString("pref_my_rgb_presets", "Breathing #FF2A3C, Color Cycle") ?: "Breathing #FF2A3C"
        val favouriteItems = prefs.getString("pref_favourite_items", "🔥, ✨, Shadow Signature") ?: "🔥"
        val totalTaps = prefs.getString("pref_stat_taps", "12.5K") ?: "12.5K"
        val accuracy = prefs.getString("pref_stat_accuracy", "98%") ?: "98%"
        val lastBackup = prefs.getString("pref_last_backup", "Synced Today • Cloud Ready") ?: "Synced Today"
        val twoFactorEnabled = prefs.getBoolean("pref_2fa_enabled", true)

        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#070204"))
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20, 20, 20, 40)
        }

        // Top Bar
        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        topBar.addView(Button(this).apply {
            text = "← Back"
            setTextColor(Color.WHITE)
            textSize = 12f
            background = neonBox("#FF2A3C", "#160408", 14f)
            setOnClickListener { finish() }
        })
        topBar.addView(TextView(this).apply {
            text = "USER PROFILE"
            setTextColor(Color.WHITE)
            textSize = 19f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(16, 0, 0, 0)
        })
        root.addView(topBar)

        // 1. Profile Photo, 2. Username, 3. User ID, 4. Shadow PRO Status
        val identityCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(20, 20, 20, 20)
            background = neonBox("#FF2A3C", "#140407", 22f)
        }

        val avatarView = TextView(this).apply {
            text = "🕶️"
            textSize = 36f
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#26060C"))
                setStroke(4, Color.parseColor("#FF2A3C"))
            }
        }
        identityCard.addView(avatarView, LinearLayout.LayoutParams(140, 140))

        identityCard.addView(TextView(this).apply {
            text = "👤 $username"
            setTextColor(Color.WHITE)
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(0, 10, 0, 2)
        })
        identityCard.addView(TextView(this).apply {
            text = "🆔 ID: $userId"
            setTextColor(Color.LTGRAY)
            textSize = 12f
            gravity = Gravity.CENTER
        })
        identityCard.addView(TextView(this).apply {
            text = if (isPro) "👑 Shadow PRO: ACTIVE" else "👑 Shadow PRO: STANDARD (Tap to Toggle)"
            setTextColor(if (isPro) Color.parseColor("#FFD600") else Color.parseColor("#FF6B78"))
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(0, 8, 0, 0)
            setOnClickListener {
                prefs.edit().putBoolean("pref_is_pro", !isPro).apply()
                renderProfile()
            }
        })

        root.addView(
            identityCard,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = 14
            }
        )

        // 5. Reward Points & 6. Achievements Row
        val rewardsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        rewardsRow.addView(
            infoTile("💎 Reward Points", "$rewardPoints PTS", "Earn via typing & rewards") {
                val nextPts = rewardPoints + 25
                prefs.edit().putInt("pref_reward_points", nextPts).apply()
                renderProfile()
            },
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { rightMargin = 6 }
        )
        rewardsRow.addView(
            infoTile("🏆 Achievements", "$achievementsCount Unlocked", "Shadow Milestones") {
                Toast.makeText(this, "$achievementsCount Shadow Achievements unlocked", Toast.LENGTH_SHORT).show()
            },
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { leftMargin = 6 }
        )
        root.addView(
            rewardsRow,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = 12
            }
        )

        // 7. My Themes, 8. My RGB Presets, 9. Favourite Items
        val collectionsCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 16, 16, 16)
            background = neonBox("#FF2A3C", "#140407", 20f)
        }
        collectionsCard.addView(detailRow("🎨 My Themes", myThemes))
        collectionsCard.addView(detailRow("🌈 My RGB Presets", myRgbPresets))
        collectionsCard.addView(detailRow("❤️ Favourite Items", favouriteItems))

        val btnOpenRgb = Button(this).apply {
            text = "Open RGB Studio & Presets"
            setTextColor(Color.WHITE)
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            background = neonBox("#FF2A3C", "#2A060D", 14f)
            setOnClickListener {
                startActivity(Intent(this@UserProfileActivity, RgbStudioActivity::class.java))
            }
        }
        collectionsCard.addView(
            btnOpenRgb,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = 10
            }
        )
        root.addView(
            collectionsCard,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = 12
            }
        )

        // 10. Typing Statistics & 11. Cloud Backup Status
        val statsBackupCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 16, 16, 16)
            background = neonBox("#FF2A3C", "#140407", 20f)
        }
        statsBackupCard.addView(detailRow("📊 Typing Statistics", "Taps: $totalTaps • Accuracy: $accuracy"))
        statsBackupCard.addView(detailRow("☁️ Cloud Backup Status", lastBackup))

        val btnBackupNow = Button(this).apply {
            text = "Sync Cloud Backup Now"
            setTextColor(Color.WHITE)
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            background = neonBox("#FF2A3C", "#2A060D", 14f)
            setOnClickListener {
                val stamp = "Backed up just now • Secure"
                prefs.edit().putString("pref_last_backup", stamp).apply()
                Toast.makeText(this@UserProfileActivity, "Cloud backup updated", Toast.LENGTH_SHORT).show()
                renderProfile()
            }
        }
        statsBackupCard.addView(
            btnBackupNow,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = 10
            }
        )
        root.addView(
            statsBackupCard,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = 12
            }
        )

        // 12. Account Security & 13. Profile Settings
        val settingsCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 16, 16, 16)
            background = neonBox("#FF2A3C", "#140407", 20f)
        }

        val swSecurity = Switch(this).apply {
            text = "🔐 Account Security (2FA & App Lock)"
            setTextColor(Color.WHITE)
            textSize = 13f
            isChecked = twoFactorEnabled
            setOnCheckedChangeListener { _, checked ->
                prefs.edit().putBoolean("pref_2fa_enabled", checked).apply()
            }
        }
        settingsCard.addView(swSecurity)

        val btnEditProfile = Button(this).apply {
            text = "⚙️ Profile Settings (Edit Username)"
            setTextColor(Color.WHITE)
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            background = neonBox("#FF2A3C", "#24050B", 14f)
            setOnClickListener { showEditUsernameDialog(username) }
        }
        settingsCard.addView(
            btnEditProfile,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = 12
            }
        )
        root.addView(
            settingsCard,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = 12
            }
        )

        // 14. Logout / Delete Account
        val accountActionsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        val btnLogout = Button(this).apply {
            text = "🚪 Logout"
            setTextColor(Color.WHITE)
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            background = neonBox("#FF2A3C", "#1C0409", 14f)
            setOnClickListener {
                Toast.makeText(this@UserProfileActivity, "Logged out of $username", Toast.LENGTH_SHORT).show()
                finish()
            }
        }
        val btnDelete = Button(this).apply {
            text = "🗑️ Delete Account"
            setTextColor(Color.parseColor("#FF6B78"))
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            background = neonBox("#FF1E2D", "#2B0308", 14f)
            setOnClickListener { confirmDeleteAccount() }
        }
        accountActionsRow.addView(
            btnLogout,
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { rightMargin = 6 }
        )
        accountActionsRow.addView(
            btnDelete,
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { leftMargin = 6 }
        )
        root.addView(
            accountActionsRow,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = 14
            }
        )

        scroll.addView(root)
        setContentView(scroll)
    }

    private fun infoTile(title: String, value: String, sub: String, onClick: () -> Unit): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(14, 14, 14, 14)
            background = neonBox("#FF2A3C", "#140407", 18f)
            setOnClickListener { onClick() }
            addView(TextView(this@UserProfileActivity).apply {
                text = title
                setTextColor(Color.LTGRAY)
                textSize = 12f
            })
            addView(TextView(this@UserProfileActivity).apply {
                text = value
                setTextColor(Color.WHITE)
                textSize = 16f
                typeface = Typeface.DEFAULT_BOLD
                setPadding(0, 4, 0, 2)
            })
            addView(TextView(this@UserProfileActivity).apply {
                text = sub
                setTextColor(Color.GRAY)
                textSize = 10f
            })
        }
    }

    private fun detailRow(label: String, value: String): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 6, 0, 6)
            addView(TextView(this@UserProfileActivity).apply {
                text = label
                setTextColor(Color.parseColor("#FF5A68"))
                textSize = 12f
                typeface = Typeface.DEFAULT_BOLD
            })
            addView(TextView(this@UserProfileActivity).apply {
                text = value
                setTextColor(Color.WHITE)
                textSize = 13f
                setPadding(0, 2, 0, 0)
            })
        }
    }

    private fun showEditUsernameDialog(currentName: String) {
        val input = EditText(this).apply {
            setText(currentName)
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#180509"))
            setPadding(16, 16, 16, 16)
        }
        AlertDialog.Builder(this)
            .setTitle("⚙️ Edit Username")
            .setView(input)
            .setPositiveButton("Save") { _, _ ->
                val updated = input.text.toString().trim().ifEmpty { "ShadowLegend" }
                prefs.edit().putString("pref_username", updated).apply()
                renderProfile()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun confirmDeleteAccount() {
        AlertDialog.Builder(this)
            .setTitle("Delete Account?")
            .setMessage("This will clear local profile data and preferences.")
            .setPositiveButton("Delete") { _, _ ->
                prefs.edit().clear().apply()
                Toast.makeText(this, "Account data cleared", Toast.LENGTH_SHORT).show()
                finish()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun neonBox(strokeHex: String, fillHex: String, radius: Float): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radius
            setColor(Color.parseColor(fillHex))
            setStroke(3, Color.parseColor(strokeHex))
        }
    }
}
