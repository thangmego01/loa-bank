package com.loabank.app

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.speech.tts.TextToSpeech
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import java.util.Locale

class MainActivity : Activity() {
    private var testTts: TextToSpeech? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Khởi tạo TTS cho nút Nghe Thử
        testTts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val result = testTts?.setLanguage(Locale("vi", "VN"))
                if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                    Toast.makeText(this, "⚠️ Máy chưa cài giọng nói Tiếng Việt!", Toast.LENGTH_LONG).show()
                }
            } else {
                Toast.makeText(this, "❌ Lỗi khởi tạo âm thanh!", Toast.LENGTH_SHORT).show()
            }
        }

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(64, 120, 64, 64)
        }
        val title = TextView(this).apply {
            text = "🔊 LOA BANK 💰"
            textSize = 28f
            setPadding(0, 0, 0, 24)
        }
        val tv = TextView(this).apply {
            text = "Ứng dụng đang chạy ngầm.\n\n" +
                   "Khi có tiền vào tài khoản, Loa Bank sẽ đọc to:\n" +
                   "\"Bạn đã nhận một trăm nghìn đồng\"\n\n" +
                   "Hãy cấp quyền đọc thông báo để app hoạt động."
            textSize = 16f
            setPadding(0, 0, 0, 32)
        }
        val btn = Button(this).apply {
            text = "🔔 Bật quyền đọc thông báo"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            }
        }
        val btnTest = Button(this).apply {
            text = "🔊 Nghe thử"
            setOnClickListener {
                if (testTts != null) {
                    testTts?.speak("Bạn đã nhận một trăm nghìn đồng", TextToSpeech.QUEUE_FLUSH, null, "test")
                } else {
                    Toast.makeText(this@MainActivity, "Đang khởi tạo, thử lại sau 1 giây...", Toast.LENGTH_SHORT).show()
                }
            }
        }
        
        // Thêm nút mở cài đặt giọng nói của máy để phòng hờ
        val btnTtsSetting = Button(this).apply {
            text = "⚙️ Cài đặt giọng nói (nếu không nghe)"
            setOnClickListener {
                startActivity(Intent("com.android.settings.TTS_SETTINGS"))
            }
        }

        layout.addView(title)
        layout.addView(tv)
        layout.addView(btn)
        layout.addView(btnTest)
        layout.addView(btnTtsSetting)
        setContentView(layout)
    }

    override fun onDestroy() {
        testTts?.stop()
        testTts?.shutdown()
        super.onDestroy()
    }
}
