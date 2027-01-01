package com.cantoneseenglishtravelhandbook.tts

import android.content.Context
import android.speech.tts.TextToSpeech
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

data class TtsState(
    val isInitialized: Boolean = false,
    val isCantoneseSupported: Boolean = false,
    val isGoogleTtsInstalled: Boolean = true,
)

class CantoneseTtsManager(context: Context) {

    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null

    private val _state = MutableStateFlow(TtsState())
    val state: StateFlow<TtsState> = _state.asStateFlow()

    init {
        initializeTts()
    }

    private fun initializeTts() {
        tts = TextToSpeech(appContext, { status ->
            val engine = tts
            if (status == TextToSpeech.SUCCESS && engine != null) {
                val googleTtsInstalled = engine.engines.any { it.name == GOOGLE_TTS_PACKAGE }
                val supported = configureCantoneseLocale(engine)
                engine.setSpeechRate(0.8f)
                _state.value = TtsState(
                    isInitialized = true,
                    isCantoneseSupported = supported,
                    isGoogleTtsInstalled = googleTtsInstalled,
                )
            } else {
                _state.value = TtsState(
                    isInitialized = false,
                    isCantoneseSupported = false,
                    isGoogleTtsInstalled = false,
                )
            }
        }, GOOGLE_TTS_PACKAGE)
    }

    private fun configureCantoneseLocale(engine: TextToSpeech): Boolean {
        val candidates = listOf(
            Locale.Builder().setLanguage("yue").setRegion("HK").build(),
            Locale.Builder().setLanguage("zh").setRegion("HK").build(),
            Locale.TRADITIONAL_CHINESE,
        )
        for (locale in candidates) {
            val result = engine.setLanguage(locale)
            if (result != TextToSpeech.LANG_MISSING_DATA &&
                result != TextToSpeech.LANG_NOT_SUPPORTED
            ) {
                return true
            }
        }
        return false
    }

    fun speak(rawText: String): Boolean {
        val engine = tts ?: return false
        if (!_state.value.isInitialized || !_state.value.isCantoneseSupported) return false
        val cleaned = sanitizeForSpeech(rawText)
        if (cleaned.isEmpty()) return false
        engine.speak(cleaned, TextToSpeech.QUEUE_FLUSH, null, "phrase_${System.currentTimeMillis()}")
        return true
    }

    fun stop() {
        tts?.stop()
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
    }

    companion object {
        const val GOOGLE_TTS_PACKAGE = "com.google.android.tts"

        fun sanitizeForSpeech(text: String): String =
            text.replace("_", " ").trim()
    }
}
