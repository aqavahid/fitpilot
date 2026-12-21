package com.fitpilot.fitness.voice

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import androidx.core.content.ContextCompat
import java.util.Locale

class VoiceCoachManager(private val context: Context) : TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var speechRecognizer: SpeechRecognizer? = null

    var audioEnabled: Boolean = true
    var speechRate: Float = 1.0f
    var preferMale: Boolean = false

    init {
        try {
            tts = TextToSpeech(context.applicationContext, this)
        } catch (_: Exception) {
            ttsReady = false
        }
    }

    override fun onInit(status: Int) {
        ttsReady = status == TextToSpeech.SUCCESS
    }

    fun hasRecordPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun isSpeechRecognitionAvailable(): Boolean {
        return try {
            SpeechRecognizer.isRecognitionAvailable(context)
        } catch (_: Exception) {
            false
        }
    }

    fun speak(text: String, isFa: Boolean) {
        if (!audioEnabled || !ttsReady || text.isBlank()) return
        val engine = tts ?: return
        val targetLocale = if (isFa) Locale("fa", "IR") else Locale.US
        engine.language = targetLocale
        engine.setSpeechRate(speechRate.coerceIn(0.6f, 1.5f))

        try {
            val voices = engine.voices.orEmpty()
            val matching = voices.filter { v ->
                v.locale.language.equals(targetLocale.language, ignoreCase = true)
            }
            val chosen = matching.firstOrNull { v ->
                val n = v.name.lowercase()
                if (preferMale) ("male" in n || "#male" in n || "m1" in n) else ("female" in n || "#female" in n || "f1" in n)
            } ?: matching.firstOrNull()
            if (chosen != null) {
                engine.voice = chosen
            }
        } catch (_: Exception) {
            // Fallback to default device voice silently
        }

        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "fito_utterance")
    }

    fun stopSpeaking() {
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
    }

    fun startListening(
        isFa: Boolean,
        onResult: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        if (!hasRecordPermission()) {
            onError(if (isFa) "دسترسی میکروفون لازم است." else "Microphone permission required.")
            return
        }
        if (!isSpeechRecognitionAvailable()) {
            onError(if (isFa) "تشخیص گفتار در این دستگاه در دسترس نیست." else "Speech recognition unavailable on this device.")
            return
        }
        stopListening()
        try {
            val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
            speechRecognizer = recognizer
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) = Unit
                override fun onBeginningOfSpeech() = Unit
                override fun onRmsChanged(rmsdB: Float) = Unit
                override fun onBufferReceived(buffer: ByteArray?) = Unit
                override fun onEndOfSpeech() = Unit
                override fun onPartialResults(partialResults: Bundle?) = Unit
                override fun onEvent(eventType: Int, params: Bundle?) = Unit
                override fun onError(error: Int) {
                    onError(if (isFa) "صدایی دریافت نشد، دوباره تلاش کنید." else "Could not capture speech, please try again.")
                }
                override fun onResults(results: Bundle?) {
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val top = matches?.firstOrNull().orEmpty()
                    if (top.isNotBlank()) onResult(top)
                    else onError(if (isFa) "متنی تشخیص داده نشد." else "No speech recognized.")
                }
            })
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (isFa) "fa-IR" else "en-US")
            }
            recognizer.startListening(intent)
        } catch (_: Exception) {
            onError(if (isFa) "تشخیص گفتار روی این دستگاه فعال نشد." else "Speech recognition could not start on this device.")
        }
    }

    fun stopListening() {
        try {
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        } catch (_: Exception) {
        }
        speechRecognizer = null
    }

    fun release() {
        stopListening()
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {
        }
        tts = null
    }
}
