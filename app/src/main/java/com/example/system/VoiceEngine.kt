package com.example.system

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.domain.model.AlexaLanguage
import com.example.domain.model.VoiceGender
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID
import kotlin.math.sin

private const val TAG = "VoiceEngine"

class VoiceEngine(
    context: Context,
    private val onRecognizedText: (text: String, fromWakeWordLoop: Boolean) -> Unit,
    private val onSpeechError: (message: String) -> Unit
) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var speechRecognizer: SpeechRecognizer? = null

    private var activeLanguage: AlexaLanguage = AlexaLanguage.EN
    private var activeGender: VoiceGender = VoiceGender.FEMALE
    private var wakeWordLoopActive = false
    private var isForeground = false
    private var speakingPulseJob: Job? = null
    private var onTtsCompleteCallback: (() -> Unit)? = null

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    private val _audioLevel = MutableStateFlow(0f)
    val audioLevel: StateFlow<Float> = _audioLevel.asStateFlow()

    val isRecognitionAvailable: Boolean
        get() = SpeechRecognizer.isRecognitionAvailable(appContext)

    init {
        initTts()
    }

    private fun initTts() {
        tts = TextToSpeech(appContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsReady = true
                applyVoiceProfile(activeLanguage, activeGender)
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        _isSpeaking.value = true
                        startSpeakingPulse()
                    }

                    override fun onDone(utteranceId: String?) {
                        stopSpeakingPulse()
                        _isSpeaking.value = false
                        mainHandler.post {
                            val cb = onTtsCompleteCallback
                            onTtsCompleteCallback = null
                            cb?.invoke()
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        stopSpeakingPulse()
                        _isSpeaking.value = false
                        mainHandler.post {
                            val cb = onTtsCompleteCallback
                            onTtsCompleteCallback = null
                            cb?.invoke()
                        }
                    }
                })
            } else {
                Log.w(TAG, "TTS initialization failed with status $status")
            }
        }
    }

    fun updateVoiceProfile(language: AlexaLanguage, gender: VoiceGender) {
        activeLanguage = language
        activeGender = gender
        if (ttsReady) {
            applyVoiceProfile(language, gender)
        }
    }

    private fun applyVoiceProfile(language: AlexaLanguage, gender: VoiceGender) {
        val engine = tts ?: return
        val locale = when (language) {
            AlexaLanguage.EN -> Locale.US
            AlexaLanguage.BN -> Locale.forLanguageTag("bn-BD")
            AlexaLanguage.HI -> Locale.forLanguageTag("hi-IN")
        }
        val res = engine.setLanguage(locale)
        if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
            if (language == AlexaLanguage.BN) {
                engine.setLanguage(Locale.forLanguageTag("bn-IN"))
            } else {
                engine.setLanguage(Locale.US)
            }
        }

        // Match natural male/female voice when available, plus subtle pitch contour
        val voices = runCatching { engine.voices }.getOrNull().orEmpty()
        val localeMatches = voices.filter { v ->
            v.locale.language == locale.language && !v.isNetworkConnectionRequired
        }
        val picked = if (gender == VoiceGender.MALE) {
            localeMatches.firstOrNull {
                val n = it.name.lowercase(Locale.US)
                "male" in n || "iom" in n || "iog" in n || "iol" in n || "tpd" in n || "enc" in n
            }
        } else {
            localeMatches.firstOrNull {
                val n = it.name.lowercase(Locale.US)
                "female" in n || "sfg" in n || "tpf" in n || "iob" in n || "iof" in n
            }
        }
        if (picked != null) {
            runCatching { engine.voice = picked }
        }

        runCatching {
            engine.setPitch(if (gender == VoiceGender.FEMALE) 1.07f else 0.85f)
            engine.setSpeechRate(0.98f)
        }
    }

    fun speak(
        text: String,
        language: AlexaLanguage = activeLanguage,
        onDone: (() -> Unit)? = null
    ) {
        if (!ttsReady || text.isBlank()) {
            onDone?.invoke()
            return
        }
        if (language != activeLanguage) {
            applyVoiceProfile(language, activeGender)
        }
        onTtsCompleteCallback = onDone
        val utteranceId = UUID.randomUUID().toString()
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
    }

    fun stopSpeaking() {
        tts?.stop()
        stopSpeakingPulse()
        _isSpeaking.value = false
        onTtsCompleteCallback = null
    }

    fun setForeground(foreground: Boolean) {
        isForeground = foreground
        if (!foreground) {
            stopListening()
        }
    }

    fun setWakeWordEnabled(enabled: Boolean) {
        wakeWordLoopActive = enabled
        if (enabled && isForeground && !_isListening.value && !_isSpeaking.value) {
            startListening(fromWakeWord = true)
        } else if (!enabled && _isListening.value) {
            stopListening()
        }
    }

    fun startListening(fromWakeWord: Boolean = false) {
        mainHandler.post {
            if (!isRecognitionAvailable) {
                if (!fromWakeWord) {
                    onSpeechError("Speech recognition service is not available on this device.")
                }
                return@post
            }
            if (_isSpeaking.value) {
                stopSpeaking()
            }
            destroyRecognizer()
            val recognizer = SpeechRecognizer.createSpeechRecognizer(appContext)
            speechRecognizer = recognizer

            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    _isListening.value = true
                    _partialTranscript.value = ""
                }

                override fun onBeginningOfSpeech() {}

                override fun onRmsChanged(rmsdB: Float) {
                    val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                    _audioLevel.value = normalized
                }

                override fun onBufferReceived(buffer: ByteArray?) {}

                override fun onEndOfSpeech() {
                    _audioLevel.value = 0f
                }

                override fun onError(error: Int) {
                    _isListening.value = false
                    _audioLevel.value = 0f
                    _partialTranscript.value = ""
                    if (fromWakeWord) {
                        if (wakeWordLoopActive && isForeground && !_isSpeaking.value) {
                            scope.launch {
                                delay(900)
                                if (wakeWordLoopActive && isForeground && !_isSpeaking.value) {
                                    startListening(fromWakeWord = true)
                                }
                            }
                        }
                        return
                    }
                    val message = when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH -> "I didn't catch that. Try speaking clearly."
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech detected."
                        SpeechRecognizer.ERROR_AUDIO -> "Audio recording error."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is required."
                        else -> "Voice input error ($error)."
                    }
                    onSpeechError(message)
                }

                override fun onResults(results: Bundle?) {
                    _isListening.value = false
                    _audioLevel.value = 0f
                    val text = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                        .orEmpty()
                    _partialTranscript.value = ""
                    if (text.isNotEmpty()) {
                        onRecognizedText(text, fromWakeWord)
                    } else if (fromWakeWord && wakeWordLoopActive && isForeground) {
                        scope.launch {
                            delay(500)
                            if (wakeWordLoopActive && isForeground && !_isSpeaking.value) {
                                startListening(fromWakeWord = true)
                            }
                        }
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        .orEmpty()
                    if (partial.isNotBlank()) {
                        _partialTranscript.value = partial
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })

            try {
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, activeLanguage.localeTag)
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                }
                recognizer.startListening(intent)
            } catch (e: Exception) {
                Log.w(TAG, "Failed to start speech recognizer", e)
                _isListening.value = false
                destroyRecognizer()
                if (!fromWakeWord) {
                    onSpeechError(e.localizedMessage ?: "Voice input could not start on this device.")
                }
            }
        }
    }

    fun stopListening() {
        mainHandler.post {
            _isListening.value = false
            _audioLevel.value = 0f
            _partialTranscript.value = ""
            destroyRecognizer()
        }
    }

    private fun destroyRecognizer() {
        runCatching {
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        }
        speechRecognizer = null
    }

    private fun startSpeakingPulse() {
        speakingPulseJob?.cancel()
        speakingPulseJob = scope.launch {
            var t = 0f
            while (_isSpeaking.value) {
                t += 0.28f
                _audioLevel.value = (0.45f + 0.4f * sin(t)).coerceIn(0.05f, 1f)
                delay(55)
            }
        }
    }

    private fun stopSpeakingPulse() {
        speakingPulseJob?.cancel()
        speakingPulseJob = null
        _audioLevel.value = 0f
    }

    fun release() {
        wakeWordLoopActive = false
        stopListening()
        stopSpeaking()
        tts?.shutdown()
        tts = null
    }
}
