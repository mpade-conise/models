package com.example.engine.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

sealed class SpeechRecognitionState {
    object Idle : SpeechRecognitionState()
    object Listening : SpeechRecognitionState()
    object Processing : SpeechRecognitionState()
    data class Success(val recognizedText: String) : SpeechRecognitionState()
    data class Error(val message: String, val errorCode: Int) : SpeechRecognitionState()
}

class SpeechToTextManager(
    private val context: Context,
    private val onResult: (String) -> Unit,
    private val onWakeWordDetected: (() -> Unit)? = null
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var speechRecognizer: SpeechRecognizer? = null

    private val _state = MutableStateFlow<SpeechRecognitionState>(SpeechRecognitionState.Idle)
    val state: StateFlow<SpeechRecognitionState> = _state.asStateFlow()

    private val _partialText = MutableStateFlow("")
    val partialText: StateFlow<String> = _partialText.asStateFlow()

    private val _audioRmsDb = MutableStateFlow(0f)
    val audioRmsDb: StateFlow<Float> = _audioRmsDb.asStateFlow()

    private var isListeningActive = false
    private var wakeWord = "hey koni"
    private var preferOffline = false

    fun setWakeWord(word: String) {
        wakeWord = word.trim().lowercase()
    }

    fun setPreferOffline(offline: Boolean) {
        preferOffline = offline
    }

    init {
        mainHandler.post {
            initializeRecognizer()
        }
    }

    private fun initializeRecognizer() {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            try {
                speechRecognizer?.destroy()
                speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                    setRecognitionListener(createListener())
                }
            } catch (e: Exception) {
                _state.value = SpeechRecognitionState.Error("Failed to init SpeechRecognizer: ${e.localizedMessage}", -1)
            }
        } else {
            _state.value = SpeechRecognitionState.Error("Speech recognition is not available on this device", -1)
        }
    }

    private fun createListener() = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            _state.value = SpeechRecognitionState.Listening
        }

        override fun onBeginningOfSpeech() {
            _state.value = SpeechRecognitionState.Listening
        }

        override fun onRmsChanged(rmsdB: Float) {
            _audioRmsDb.value = rmsdB.coerceIn(0f, 10f)
        }

        override fun onBufferReceived(buffer: ByteArray?) {}

        override fun onEndOfSpeech() {
            _state.value = SpeechRecognitionState.Processing
        }

        override fun onError(error: Int) {
            val errorMessage = when (error) {
                SpeechRecognizer.ERROR_AUDIO -> "Audio recording error"
                SpeechRecognizer.ERROR_CLIENT -> "Client side error"
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Audio record permission required"
                SpeechRecognizer.ERROR_NETWORK -> "Network connection error"
                SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network timeout"
                SpeechRecognizer.ERROR_NO_MATCH -> "No speech recognized"
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Recognition service busy"
                SpeechRecognizer.ERROR_SERVER -> "Server error"
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech detected"
                else -> "Speech error ($error)"
            }
            _state.value = SpeechRecognitionState.Error(errorMessage, error)
            isListeningActive = false
            _audioRmsDb.value = 0f
        }

        override fun onResults(results: Bundle?) {
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val text = matches?.firstOrNull() ?: ""
            _audioRmsDb.value = 0f
            isListeningActive = false

            if (text.isNotBlank()) {
                _partialText.value = ""
                _state.value = SpeechRecognitionState.Success(text)

                // Check if hotword triggered using HotwordDetector
                val match = HotwordDetector.evaluate(text, customHotword = wakeWord)

                if (match.isMatched) {
                    onWakeWordDetected?.invoke()
                    if (match.isImmediateCommand && match.cleanedPrompt.isNotBlank()) {
                        onResult(match.cleanedPrompt)
                    } else {
                        // User just said "Hey con" without command
                        onResult("")
                    }
                } else {
                    onResult(text)
                }
            } else {
                _state.value = SpeechRecognitionState.Idle
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val text = matches?.firstOrNull() ?: ""
            if (text.isNotBlank()) {
                _partialText.value = text
                val match = HotwordDetector.evaluate(text, customHotword = wakeWord)
                if (match.isMatched) {
                    onWakeWordDetected?.invoke()
                }
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) {}
    }

    fun startListening() {
        mainHandler.post {
            if (speechRecognizer == null) {
                initializeRecognizer()
            }

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
                if (preferOffline) {
                    putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                }
            }

            try {
                speechRecognizer?.startListening(intent)
                isListeningActive = true
                _partialText.value = ""
                _state.value = SpeechRecognitionState.Listening
            } catch (e: Exception) {
                _state.value = SpeechRecognitionState.Error(e.message ?: "Failed to start listening", -1)
            }
        }
    }

    fun stopListening() {
        mainHandler.post {
            try {
                speechRecognizer?.stopListening()
                isListeningActive = false
                _state.value = SpeechRecognitionState.Idle
                _audioRmsDb.value = 0f
            } catch (e: Exception) {
                // Ignore
            }
        }
    }

    fun cancel() {
        mainHandler.post {
            try {
                speechRecognizer?.cancel()
                isListeningActive = false
                _state.value = SpeechRecognitionState.Idle
                _audioRmsDb.value = 0f
            } catch (e: Exception) {
                // Ignore
            }
        }
    }

    fun destroy() {
        mainHandler.post {
            try {
                speechRecognizer?.destroy()
                speechRecognizer = null
            } catch (e: Exception) {
                // Ignore
            }
        }
    }
}
