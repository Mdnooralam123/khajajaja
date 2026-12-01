package com.myra.ai.voice

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

/** Wraps Android TextToSpeech. Reports real speaking state from the engine's callbacks. */
class Speaker(context: Context) {

    private var tts: TextToSpeech? = null

    @Volatile
    private var ready = false

    private val _speaking = MutableStateFlow(false)
    val speaking: StateFlow<Boolean> = _speaking.asStateFlow()

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            ready = status == TextToSpeech.SUCCESS
            if (ready) {
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        _speaking.value = true
                    }

                    override fun onDone(utteranceId: String?) {
                        _speaking.value = false
                    }

                    override fun onError(utteranceId: String?) {
                        _speaking.value = false
                    }
                })
            }
        }
    }

    /** Returns false when TTS is not ready or the language is not installed on this device. */
    fun speak(text: String, language: String, rate: Float, pitch: Float): Boolean {
        val engine = tts ?: return false
        if (!ready) return false
        val result = engine.setLanguage(Locale.forLanguageTag(language))
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) return false
        engine.setSpeechRate(rate.coerceIn(0.5f, 1.5f))
        engine.setPitch(pitch.coerceIn(0.5f, 1.5f))
        return engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "myra-${System.nanoTime()}") ==
            TextToSpeech.SUCCESS
    }

    fun stop() {
        tts?.stop()
        _speaking.value = false
    }

    fun shutdown() {
        tts?.shutdown()
        tts = null
        ready = false
        _speaking.value = false
    }
}
