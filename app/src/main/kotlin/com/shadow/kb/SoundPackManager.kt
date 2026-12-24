package com.shadow.kb

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator

object SoundPackManager {
    private var toneGen: ToneGenerator? = null

    fun playKeySound(context: Context, pack: String, enabled: Boolean) {
        if (!enabled || pack == "Mute") return
        try {
            if (toneGen == null) {
                toneGen = ToneGenerator(AudioManager.STREAM_SYSTEM, 35)
            }
            val tone = when (pack) {
                "Gaming Mechanical" -> ToneGenerator.TONE_PROP_BEEP
                "Typewriter" -> ToneGenerator.TONE_PROP_BEEP2
                else -> ToneGenerator.TONE_PROP_ACK
            }
            toneGen?.startTone(tone, 22)
        } catch (_: Exception) {
            // Ignore audio device locks on restricted devices
        }
    }

    fun release() {
        toneGen?.release()
        toneGen = null
    }
}
