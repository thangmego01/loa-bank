package com.loabank.app

import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.speech.tts.TextToSpeech
import java.util.Locale

class BankNotificationListener : NotificationListenerService(), TextToSpeech.OnInitListener {

    companion object {
        private val BANK_PACKAGES = setOf(
            "com.vietcombank.mobilebanking", "com.techcombank.mobile", "vn.com.mbbank.mobile",
            "com.vib.mobilebanking", "com.acb.mobile", "com.sacombank.retail",
            "com.bidv.smartbanking", "com.agribank.mobile", "com.tpb.mobile",
            "com.vpbank.mobile", "com.hdbank.mobile", "com.shinhan.sbv",
            "com.msb.mbanking", "com.seabank.mobile", "com.ocb.mobile",
            "com.lienvietpostbank.lpb", "com.ncbbank.mobile", "com.bvbank.smartone",
            "com.cake.vn", "com.timo.vn"
        )
    }

    private var tts: TextToSpeech? = null
    private var ready = false
    private val mainHandler = Handler(Looper.getMainLooper())
    private val lastSpoken = mutableMapOf<String, Long>()

    override fun onCreate() {
        super.onCreate()
        tts = TextToSpeech(this, this)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val res = tts?.setLanguage(Locale("vi", "VN"))
            ready = res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED
            if (!ready) {
                tts?.language = Locale("vi")
                ready = true
            }
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        val pkg = sbn.packageName ?: return
        if (pkg !in BANK_PACKAGES) {
            val rawCheck = sbn.notification?.extras?.getCharSequence("android.text")?.toString() ?: return
            if (!looksLikeBank(rawCheck)) return
        }
        val text = sbn.notification?.extras?.getCharSequence("android.text")?.toString() ?: return
        val amount = extractAmount(text) ?: return
        val dedupeKey = "$pkg|$amount"
        val now = System.currentTimeMillis()
        if ((lastSpoken[dedupeKey] ?: 0L) > now - 5_000L) return
        lastSpoken[dedupeKey] = now
        val say = "Bạn đã nhận ${NumberToWords.toVietnamese(amount)} đồng"
        mainHandler.post { speak(say) }
    }

    private fun looksLikeBank(text: String): Boolean {
        val keywords = listOf("nhận", "ghi có", "biến động", "số dư", "vnd", "vnđ", "chuyển khoản", "giao dịch", "tk", "tài khoản")
        return keywords.any { text.contains(it, ignoreCase = true) } && Regex("""\d{3,}""").containsMatchIn(text)
    }

    private fun speak(text: String) {
        val tone = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 90)
        tone.startTone(ToneGenerator.TONE_PROP_BEEP2, 200)
        mainHandler.postDelayed({ tone.release() }, 260)
        
        mainHandler.postDelayed({
            // Thêm điều kiện kiểm tra âm lượng truyền thông
            if (ready) {
                tts?.speak(text, TextToSpeech.QUEUE_ADD, null, "txn")
            }
        }, 300)
    }

    private fun extractAmount(raw: String): Long? {
        val strongRegex = Regex("""(?:\+|nhận|ghi có|biến động tăng|credit)[^\d]{0,15}(\d[\d.,]*)\s*(?:đ|vnd|vnđ|₫)""", RegexOption.IGNORE_CASE)
        val weakRegex = Regex("""(\d[\d.,]*)\s*(?:đ|vnd|vnđ|₫)\b""", RegexOption.IGNORE_CASE)
        val match = strongRegex.find(raw) ?: weakRegex.find(raw) ?: return null
        val rawNum = match.groupValues[1]
        if (!rawNum.contains(".") && !rawNum.contains(",")) {
            if (rawNum.startsWith("0") || rawNum.startsWith("84")) {
                if (rawNum.length in 9..12) return null
            }
        }
        val digits = rawNum.replace(".", "").replace(",", "")
        if (digits.length < 3 || digits.length > 15) return null
        return digits.toLongOrNull()
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}
