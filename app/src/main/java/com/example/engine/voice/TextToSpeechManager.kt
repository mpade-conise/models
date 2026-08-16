package com.example.engine.voice

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * High-level manager that routes text-to-speech requests into the standalone [KoniTtsService]
 * queue-based system to ensure smooth, natural responses across ongoing conversational dialogs.
 */
class TextToSpeechManager(
    private val context: Context,
    private val onInitComplete: (() -> Unit)? = null
) {
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    // Forward states from KoniTtsService
    val isSpeaking: StateFlow<Boolean> = KoniTtsService.isSpeaking
    val isEngineReady: StateFlow<Boolean> = KoniTtsService.isEngineReady
    val queueSize: StateFlow<Int> = KoniTtsService.queueSize
    val currentSpokenText: StateFlow<String?> = KoniTtsService.currentSpokenText
    val availableVoices: StateFlow<List<Voice>> = KoniTtsService.availableVoices

    private var currentPitch = 1.0f
    private var currentRate = 1.0f

    init {
        // Ensure standalone TTS service is booted
        KoniTtsService.speak(context, "", TextToSpeech.QUEUE_ADD, currentPitch, currentRate)
        scope.launch {
            KoniTtsService.isEngineReady.collect { ready ->
                if (ready) {
                    onInitComplete?.invoke()
                }
            }
        }
    }

    fun setSpeechPitch(pitch: Float) {
        currentPitch = pitch.coerceIn(0.5f, 2.0f)
        KoniTtsService.getInstance()?.setSpeechPitch(currentPitch)
    }

    fun setSpeechRate(rate: Float) {
        currentRate = rate.coerceIn(0.5f, 2.0f)
        KoniTtsService.getInstance()?.setSpeechRate(currentRate)
    }

    /**
     * Speaks text using the queue system.
     * @param text The text to speak.
     * @param flushPrevious If true (default for new prompt answers), flushes prior speech before playing.
     * If false, appends smoothly to the queue.
     */
    fun speak(text: String, flushPrevious: Boolean = true) {
        val mode = if (flushPrevious) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
        KoniTtsService.speak(context, text, mode, currentPitch, currentRate)
    }

    /**
     * Queues streaming text chunk-by-chunk without interrupting the currently playing sentence.
     */
    fun enqueueChunk(chunk: String) {
        if (chunk.isBlank()) return
        val service = KoniTtsService.getInstance()
        if (service != null) {
            service.enqueueSpeech(
                SpeechQueueItem(
                    text = chunk,
                    queueMode = TextToSpeech.QUEUE_ADD,
                    pitch = currentPitch,
                    speechRate = currentRate
                )
            )
        } else {
            KoniTtsService.speak(context, chunk, TextToSpeech.QUEUE_ADD, currentPitch, currentRate)
        }
    }

    /**
     * Enqueues natural sentences parsed from a larger message.
     */
    fun enqueueSentences(fullText: String, flushPrevious: Boolean = true) {
        val service = KoniTtsService.getInstance()
        val mode = if (flushPrevious) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
        if (service != null) {
            service.enqueueSentences(fullText, mode)
        } else {
            KoniTtsService.speak(context, fullText, mode, currentPitch, currentRate)
        }
    }

    fun stop() {
        KoniTtsService.stop(context)
    }

    fun shutdown() {
        KoniTtsService.stop(context)
    }
}
