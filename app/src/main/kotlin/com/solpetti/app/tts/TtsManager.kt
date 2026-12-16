package com.solpetti.app.tts

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

enum class TtsAvailability { UNKNOWN, AVAILABLE_TAMIL, AVAILABLE_ENGLISH_ONLY, UNAVAILABLE }

/**
 * Thin wrapper around [TextToSpeech]. Engine availability varies wildly across devices/OEMs/
 * Android versions, so every public function here is defensive: a missing engine, a missing
 * Tamil voice, or an init failure all degrade to "pronunciation unavailable" rather than a
 * crash, matching the "handle unavailable TTS gracefully" requirement.
 */
class TtsManager(private val context: Context) {

    private var tts: TextToSpeech? = null
    private val _availability = MutableStateFlow(TtsAvailability.UNKNOWN)
    val availability: StateFlow<TtsAvailability> = _availability

    private var initStarted = false

    @Synchronized
    private fun ensureInitialized() {
        if (initStarted) return
        initStarted = true
        runCatching {
            tts = TextToSpeech(context) { status ->
                if (status != TextToSpeech.SUCCESS) {
                    _availability.value = TtsAvailability.UNAVAILABLE
                    return@TextToSpeech
                }
                _availability.value = determineAvailability()
            }
        }.onFailure {
            _availability.value = TtsAvailability.UNAVAILABLE
        }
    }

    private fun determineAvailability(): TtsAvailability {
        val engine = tts ?: return TtsAvailability.UNAVAILABLE
        return runCatching {
            val tamilResult = engine.isLanguageAvailable(Locale("ta", "IN"))
            val englishResult = engine.isLanguageAvailable(Locale.US)
            when {
                tamilResult >= TextToSpeech.LANG_AVAILABLE -> TtsAvailability.AVAILABLE_TAMIL
                englishResult >= TextToSpeech.LANG_AVAILABLE -> TtsAvailability.AVAILABLE_ENGLISH_ONLY
                else -> TtsAvailability.UNAVAILABLE
            }
        }.getOrDefault(TtsAvailability.UNAVAILABLE)
    }

    /** Speaks [text] in [lang] ("ta" or "en"). Silently no-ops if TTS/the requested voice is
     * unavailable - callers should still show the UI, just treat it as a no-op tap. */
    fun speak(text: String, lang: String) {
        if (text.isBlank()) return
        ensureInitialized()
        val engine = tts ?: return
        runCatching {
            val locale = if (lang == "ta") Locale("ta", "IN") else Locale.US
            if (engine.isLanguageAvailable(locale) < TextToSpeech.LANG_AVAILABLE) {
                // Fall back to whichever language IS available rather than staying silent,
                // since hearing *a* pronunciation is better than none for a learner.
                if (engine.isLanguageAvailable(Locale.US) >= TextToSpeech.LANG_AVAILABLE) {
                    engine.language = Locale.US
                } else {
                    return
                }
            } else {
                engine.language = locale
            }
            engine.stop()
            engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "solpetti_utterance")
        }
    }

    fun stop() {
        runCatching { tts?.stop() }
    }

    fun shutdown() {
        runCatching { tts?.shutdown() }
        tts = null
        initStarted = false
    }

    fun warmUp() = ensureInitialized()
}
