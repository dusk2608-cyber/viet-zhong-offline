package com.vietzhong.offline.tts

import android.content.Context
import android.content.Intent
import android.speech.tts.TextToSpeech
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.Locale

data class TtsStatus(
    val initialized: Boolean = false,
    val chineseAvailable: Boolean = false,
    val vietnameseAvailable: Boolean = false
)

class OfflineTtsManager(private val context: Context) {

    private var tts: TextToSpeech? = null
    private val _status = MutableStateFlow(TtsStatus())
    val status: StateFlow<TtsStatus> = _status

    init {
        tts = TextToSpeech(context.applicationContext) { initStatus ->
            if (initStatus == TextToSpeech.SUCCESS) {
                val zhRes = tts?.isLanguageAvailable(Locale.SIMPLIFIED_CHINESE) ?: TextToSpeech.LANG_NOT_SUPPORTED
                val viRes = tts?.isLanguageAvailable(Locale("vi", "VN")) ?: TextToSpeech.LANG_NOT_SUPPORTED
                _status.value = TtsStatus(
                    initialized = true,
                    chineseAvailable = zhRes >= TextToSpeech.LANG_AVAILABLE,
                    vietnameseAvailable = viRes >= TextToSpeech.LANG_AVAILABLE
                )
            }
        }
    }

    fun speakChinese(text: String) {
        val engine = tts ?: return
        if (text.isBlank()) return
        engine.language = Locale.SIMPLIFIED_CHINESE
        engine.setSpeechRate(0.92f)
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "zh_${System.currentTimeMillis()}")
    }

    fun speakVietnamese(text: String) {
        val engine = tts ?: return
        if (text.isBlank()) return
        engine.language = Locale("vi", "VN")
        engine.setSpeechRate(1.0f)
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "vi_${System.currentTimeMillis()}")
    }

    fun stop() {
        tts?.stop()
    }

    fun openTtsSettings() {
        val intent = Intent("com.android.settings.TTS_SETTINGS").apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            // Ignore if device lacks standard TTS settings action
        }
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
