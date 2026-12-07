package com.loabank.app

import android.media.AudioAttributes
import android.media.ToneGenerator
import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.speech.tts.TextToSpeech
import java.util.Locale

class BankNotificationListener : NotificationListenerService(), TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = null
    private var ready = false
    private val mainHandler = Handler(Looper.getMainLooper())

    override fun onCreate() {
        super.onCreate()
        tts = TextToSpeech(this, this)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val res = tts?.setLanguage(Locale("vi", "VN"))
            ready = res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val text = sbn?.notification?.extras?.getCharSequence("android.text")?.toString() ?: return
        val amount = extractAmount(text) ?: return
        val say = "Nhận $amount đồng"

        mainHandler.post {
            val tone = ToneGenerator(ToneGenerator.STREAM_NOTIFICATION, 85)
            tone.startTone(ToneGenerator.TONE_PROP_BEEP, 160)
            mainHandler.postDelayed({ tone.release() }, 220)

            if (ready) {
                tts?.speak(say, TextToSpeech.QUEUE_ADD, null, null)
            }
        }
    }

    private fun extractAmount(raw: String): String? {
        val match = Regex("""(?:\+|nhận\s*)([\d.,]+)\s*(?:đ|vnd|vnđ)?""", RegexOption.IGNORE_CASE)
            .find(raw) ?: return null
        val digits = match.groupValues[1].replace(".", "").replace(",", "")
        return if (digits.length >= 3) digits else null
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}
