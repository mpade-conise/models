package com.example.engine.voice

import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Binder
import android.os.IBinder
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentLinkedQueue

/**
 * Represents an individual utterance item in the speech queue.
 */
data class SpeechQueueItem(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val queueMode: Int = TextToSpeech.QUEUE_ADD, // QUEUE_ADD or QUEUE_FLUSH
    val pitch: Float = 1.0f,
    val speechRate: Float = 1.0f,
    val onStart: (() -> Unit)? = null,
    val onDone: (() -> Unit)? = null,
    val onError: ((String) -> Unit)? = null,
    val timestamp: Long = System.currentTimeMillis()
)

/**
 * Standalone TextToSpeech Engine Service with a prioritized, thread-safe queue-based system.
 * Ensures uninterrupted, smooth, and fluent spoken responses across ongoing conversations.
 */
class KoniTtsService : Service(), TextToSpeech.OnInitListener {

    companion object {
        private const val TAG = "KoniTtsService"

        const val ACTION_SPEAK = "com.example.engine.voice.ACTION_SPEAK"
        const val ACTION_STOP = "com.example.engine.voice.ACTION_STOP"
        const val ACTION_CLEAR_QUEUE = "com.example.engine.voice.ACTION_CLEAR_QUEUE"
        const val ACTION_SET_PARAMS = "com.example.engine.voice.ACTION_SET_PARAMS"

        const val EXTRA_TEXT = "extra_text"
        const val EXTRA_QUEUE_MODE = "extra_queue_mode"
        const val EXTRA_PITCH = "extra_pitch"
        const val EXTRA_RATE = "extra_rate"

        // Singleton state access for UI components and background engines
        private val _isSpeaking = MutableStateFlow(false)
        val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

        private val _isEngineReady = MutableStateFlow(false)
        val isEngineReady: StateFlow<Boolean> = _isEngineReady.asStateFlow()

        private val _queueSize = MutableStateFlow(0)
        val queueSize: StateFlow<Int> = _queueSize.asStateFlow()

        private val _currentSpokenText = MutableStateFlow<String?>(null)
        val currentSpokenText: StateFlow<String?> = _currentSpokenText.asStateFlow()

        private val _availableVoices = MutableStateFlow<List<Voice>>(emptyList())
        val availableVoices: StateFlow<List<Voice>> = _availableVoices.asStateFlow()

        @Volatile
        private var instance: KoniTtsService? = null

        fun getInstance(): KoniTtsService? = instance

        /**
         * Helper to send a speech command directly to the standalone TTS service.
         */
        fun speak(
            context: Context,
            text: String,
            queueMode: Int = TextToSpeech.QUEUE_ADD,
            pitch: Float = 1.0f,
            rate: Float = 1.0f
        ) {
            val service = instance
            if (service != null && service.isInitialized) {
                service.enqueueSpeech(
                    SpeechQueueItem(
                        text = text,
                        queueMode = queueMode,
                        pitch = pitch,
                        speechRate = rate
                    )
                )
            } else {
                val intent = Intent(context, KoniTtsService::class.java).apply {
                    action = ACTION_SPEAK
                    putExtra(EXTRA_TEXT, text)
                    putExtra(EXTRA_QUEUE_MODE, queueMode)
                    putExtra(EXTRA_PITCH, pitch)
                    putExtra(EXTRA_RATE, rate)
                }
                try {
                    context.startService(intent)
                } catch (e: Exception) {
                    Log.e(TAG, "Error starting TTS Service", e)
                }
            }
        }

        fun stop(context: Context) {
            val service = instance
            if (service != null) {
                service.stopPlaybackAndClearQueue()
            } else {
                val intent = Intent(context, KoniTtsService::class.java).apply {
                    action = ACTION_STOP
                }
                try {
                    context.startService(intent)
                } catch (e: Exception) {
                    Log.e(TAG, "Error stopping TTS Service", e)
                }
            }
        }
    }

    private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var textToSpeech: TextToSpeech? = null
    var isInitialized = false
        private set

    private val speechQueue = ConcurrentLinkedQueue<SpeechQueueItem>()
    private var currentItem: SpeechQueueItem? = null

    private var defaultPitch = 1.0f
    private var defaultSpeechRate = 1.0f

    inner class LocalBinder : Binder() {
        fun getService(): KoniTtsService = this@KoniTtsService
    }

    private val binder = LocalBinder()

    override fun onCreate() {
        super.onCreate()
        instance = this
        initializeTtsEngine()
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_SPEAK -> {
                val text = intent.getStringExtra(EXTRA_TEXT) ?: ""
                val queueMode = intent.getIntExtra(EXTRA_QUEUE_MODE, TextToSpeech.QUEUE_ADD)
                val pitch = intent.getFloatExtra(EXTRA_PITCH, defaultPitch)
                val rate = intent.getFloatExtra(EXTRA_RATE, defaultSpeechRate)

                if (text.isNotBlank()) {
                    enqueueSpeech(
                        SpeechQueueItem(
                            text = text,
                            queueMode = queueMode,
                            pitch = pitch,
                            speechRate = rate
                        )
                    )
                }
            }
            ACTION_STOP, ACTION_CLEAR_QUEUE -> {
                stopPlaybackAndClearQueue()
            }
            ACTION_SET_PARAMS -> {
                defaultPitch = intent.getFloatExtra(EXTRA_PITCH, defaultPitch)
                defaultSpeechRate = intent.getFloatExtra(EXTRA_RATE, defaultSpeechRate)
                textToSpeech?.setPitch(defaultPitch)
                textToSpeech?.setSpeechRate(defaultSpeechRate)
            }
        }
        return START_NOT_STICKY
    }

    private fun initializeTtsEngine() {
        textToSpeech = TextToSpeech(applicationContext, this)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            textToSpeech?.let { tts ->
                val result = tts.setLanguage(Locale.US)
                if (result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED) {
                    isInitialized = true
                    _isEngineReady.value = true
                    tts.setPitch(defaultPitch)
                    tts.setSpeechRate(defaultSpeechRate)

                    // Find and configure optimal voice
                    try {
                        val voices = tts.voices?.toList() ?: emptyList()
                        _availableVoices.value = voices
                        val naturalVoice = voices.firstOrNull { v ->
                            v.locale.language == Locale.US.language &&
                                    !v.isNetworkConnectionRequired &&
                                    v.quality >= Voice.QUALITY_NORMAL
                        }
                        if (naturalVoice != null) {
                            tts.voice = naturalVoice
                        }
                    } catch (e: Exception) {
                        Log.w(TAG, "Custom voice selection error, using system default", e)
                    }

                    setupUtteranceListener(tts)

                    // Process any speech items queued while initializing
                    processNextQueueItem()
                } else {
                    Log.e(TAG, "Language US not supported or missing data: $result")
                }
            }
        } else {
            Log.e(TAG, "TTS Initialization failed with code $status")
        }
    }

    private fun setupUtteranceListener(tts: TextToSpeech) {
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                serviceScope.launch {
                    _isSpeaking.value = true
                    _currentSpokenText.value = currentItem?.text
                    currentItem?.onStart?.invoke()
                }
            }

            override fun onDone(utteranceId: String?) {
                serviceScope.launch {
                    currentItem?.onDone?.invoke()
                    currentItem = null
                    _currentSpokenText.value = null
                    updateQueueState()
                    processNextQueueItem()
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                handleSpeechError(utteranceId, "Unknown error")
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                handleSpeechError(utteranceId, "Error code: $errorCode")
            }
        })
    }

    private fun handleSpeechError(utteranceId: String?, message: String) {
        serviceScope.launch {
            Log.w(TAG, "TTS Utterance error [$utteranceId]: $message")
            currentItem?.onError?.invoke(message)
            currentItem = null
            _currentSpokenText.value = null
            updateQueueState()
            processNextQueueItem()
        }
    }

    /**
     * Sanitizes raw text into clean speech by removing Markdown, symbols, and formatting noise.
     */
    private fun sanitizeText(raw: String): String {
        return raw
            .replace(Regex("""```[\s\S]*?```"""), "Code snippet omitted.") // code blocks
            .replace(Regex("""`[^`]*`"""), "") // inline code
            .replace(Regex("""\[(.*?)\]\(.*?\)"""), "$1") // markdown links
            .replace(Regex("""[*#_~>|]"""), "") // markdown markup
            .replace(Regex("""\n+"""), ". ") // replace multiple linebreaks with sentence pause
            .trim()
    }

    /**
     * Enqueues an utterance into the queue system.
     */
    fun enqueueSpeech(item: SpeechQueueItem) {
        val sanitized = sanitizeText(item.text)
        if (sanitized.isBlank()) return

        val cleanItem = item.copy(text = sanitized)

        if (item.queueMode == TextToSpeech.QUEUE_FLUSH) {
            // Immediate flush: wipe pending queue, stop ongoing playback, queue current
            speechQueue.clear()
            textToSpeech?.stop()
            currentItem = null
            speechQueue.add(cleanItem)
            updateQueueState()
            processNextQueueItem()
        } else {
            // Queue Add: enqueue and process if currently idle
            speechQueue.add(cleanItem)
            updateQueueState()
            if (!_isSpeaking.value && currentItem == null) {
                processNextQueueItem()
            }
        }
    }

    /**
     * Splits long text into natural sentence-based utterances for streaming conversational audio.
     */
    fun enqueueSentences(fullText: String, queueMode: Int = TextToSpeech.QUEUE_ADD) {
        val sanitized = sanitizeText(fullText)
        if (sanitized.isBlank()) return

        val sentences = sanitized.split(Regex("""(?<=[.!?])\s+""")).filter { it.isNotBlank() }
        if (sentences.isEmpty()) return

        if (queueMode == TextToSpeech.QUEUE_FLUSH) {
            stopPlaybackAndClearQueue()
        }

        sentences.forEach { sentence ->
            speechQueue.add(
                SpeechQueueItem(
                    text = sentence.trim(),
                    queueMode = TextToSpeech.QUEUE_ADD,
                    pitch = defaultPitch,
                    speechRate = defaultSpeechRate
                )
            )
        }
        updateQueueState()
        if (!_isSpeaking.value && currentItem == null) {
            processNextQueueItem()
        }
    }

    @Synchronized
    private fun processNextQueueItem() {
        if (!isInitialized || textToSpeech == null) return

        if (currentItem != null && _isSpeaking.value) {
            return // Currently speaking
        }

        val nextItem = speechQueue.poll()
        if (nextItem == null) {
            _isSpeaking.value = false
            _currentSpokenText.value = null
            updateQueueState()
            return
        }

        currentItem = nextItem
        updateQueueState()

        textToSpeech?.let { tts ->
            tts.setPitch(nextItem.pitch)
            tts.setSpeechRate(nextItem.speechRate)
            tts.speak(nextItem.text, TextToSpeech.QUEUE_FLUSH, null, nextItem.id)
        }
    }

    fun stopPlaybackAndClearQueue() {
        speechQueue.clear()
        try {
            textToSpeech?.stop()
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping TTS", e)
        }
        currentItem = null
        _isSpeaking.value = false
        _currentSpokenText.value = null
        updateQueueState()
    }

    fun setSpeechPitch(pitch: Float) {
        defaultPitch = pitch.coerceIn(0.5f, 2.0f)
        textToSpeech?.setPitch(defaultPitch)
    }

    fun setSpeechRate(rate: Float) {
        defaultSpeechRate = rate.coerceIn(0.5f, 2.0f)
        textToSpeech?.setSpeechRate(defaultSpeechRate)
    }

    private fun updateQueueState() {
        _queueSize.value = speechQueue.size + (if (currentItem != null) 1 else 0)
    }

    override fun onDestroy() {
        super.onDestroy()
        stopPlaybackAndClearQueue()
        try {
            textToSpeech?.shutdown()
        } catch (e: Exception) {
            Log.e(TAG, "Error shutting down TTS", e)
        }
        textToSpeech = null
        isInitialized = false
        _isEngineReady.value = false
        _isSpeaking.value = false
        instance = null
        serviceScope.cancel()
    }
}
