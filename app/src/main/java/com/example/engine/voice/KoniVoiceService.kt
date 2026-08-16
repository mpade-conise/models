package com.example.engine.voice

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.data.local.AppDatabase
import com.example.data.local.PreferencesManager
import com.example.data.model.ChatMessage
import com.example.data.model.CommandType
import com.example.data.model.InteractionType
import com.example.data.model.MessageSender
import com.example.data.repository.AssistantRepository
import com.example.engine.ai.AiProviderFactory
import com.example.engine.ai.AiStreamState
import com.example.engine.offline.DeviceActionExecutor
import com.example.engine.offline.OfflineCommandParser
import com.example.engine.offline.ParsedCommand
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Locale

class KoniVoiceService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var speechRecognizer: SpeechRecognizer? = null

    private lateinit var repository: AssistantRepository
    private lateinit var actionExecutor: DeviceActionExecutor

    private val mainHandler = Handler(Looper.getMainLooper())
    private var isListeningLoopActive = false
    private var isCurrentlySpeaking = false

    companion object {
        const val TAG = "KoniVoiceService"
        const val CHANNEL_ID = "koni_voice_channel"
        const val NOTIFICATION_ID = 1001

        const val ACTION_START = "com.example.action.START_VOICE_SERVICE"
        const val ACTION_STOP = "com.example.action.STOP_VOICE_SERVICE"
        const val ACTION_TRIGGER_VOICE = "com.example.action.TRIGGER_VOICE"

        private val _isRunning = MutableStateFlow(false)
        val isRunning = _isRunning.asStateFlow()

        private val _latestResponse = MutableStateFlow("")
        val latestResponse = _latestResponse.asStateFlow()

        fun start(context: Context) {
            val intent = Intent(context, KoniVoiceService::class.java).apply {
                action = ACTION_START
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, KoniVoiceService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }

    override fun onCreate() {
        super.onCreate()
        val db = AppDatabase.getDatabase(this)
        val prefManager = PreferencesManager(this)
        repository = AssistantRepository(
            conversationDao = db.conversationDao(),
            memoryDao = db.memoryDao(),
            interactionLogDao = db.interactionLogDao(),
            preferencesManager = prefManager
        )
        actionExecutor = DeviceActionExecutor(this)
        createNotificationChannel()

        // Monitor TTS speaking state to pause/resume listening loop cleanly
        serviceScope.launch {
            KoniTtsService.isSpeaking.collect { speaking ->
                isCurrentlySpeaking = speaking
                if (!speaking && isListeningLoopActive) {
                    mainHandler.postDelayed({
                        if (isListeningLoopActive && !isCurrentlySpeaking) {
                            startContinuousListeningLoop()
                        }
                    }, 400)
                }
            }
        }

        _isRunning.value = true
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopListeningCycle()
                KoniTtsService.stop(this)
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                _isRunning.value = false
                return START_NOT_STICKY
            }
            ACTION_TRIGGER_VOICE -> {
                speakAloud("I'm listening. How can I help you?")
                startSingleVoiceCapture()
            }
            else -> {
                startForeground(NOTIFICATION_ID, buildForegroundNotification("Listening for \"Hey Con\"..."))
                startContinuousListeningLoop()
            }
        }
        return START_STICKY
    }

    private fun startContinuousListeningLoop() {
        if (isCurrentlySpeaking) return
        isListeningLoopActive = true

        mainHandler.post {
            try {
                if (speechRecognizer == null) {
                    speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this).apply {
                        setRecognitionListener(createBackgroundRecognitionListener())
                    }
                }

                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
                }

                speechRecognizer?.startListening(intent)
            } catch (e: Exception) {
                Log.e(TAG, "Error in continuous listening", e)
                scheduleRestartListening(2000)
            }
        }
    }

    private fun startSingleVoiceCapture() {
        mainHandler.post {
            try {
                speechRecognizer?.stopListening()
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                }
                speechRecognizer?.startListening(intent)
            } catch (e: Exception) {
                Log.e(TAG, "Failed single voice capture", e)
            }
        }
    }

    private fun createBackgroundRecognitionListener() = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {}
        override fun onBeginningOfSpeech() {}
        override fun onRmsChanged(rmsdB: Float) {}
        override fun onBufferReceived(buffer: ByteArray?) {}
        override fun onEndOfSpeech() {}

        override fun onError(error: Int) {
            if (isListeningLoopActive && !isCurrentlySpeaking) {
                val delay = if (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) 300L else 1500L
                scheduleRestartListening(delay)
            }
        }

        override fun onResults(results: Bundle?) {
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val text = matches?.firstOrNull() ?: ""

            if (text.isNotBlank()) {
                handleRecognizedSpeech(text)
            } else if (isListeningLoopActive && !isCurrentlySpeaking) {
                scheduleRestartListening(300)
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val text = matches?.firstOrNull() ?: ""
            if (text.isNotBlank()) {
                val match = HotwordDetector.evaluate(text)
                if (match.isMatched) {
                    updateNotification("⚡ Detected \"${match.matchedKeyword}\" (Confidence: ${(match.confidence * 100).toInt()}%)")
                }
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) {}
    }

    private fun handleRecognizedSpeech(rawText: String) {
        val match = HotwordDetector.evaluate(rawText)

        if (match.isMatched || !isListeningLoopActive) {
            val prompt = if (match.isMatched) match.cleanedPrompt else rawText

            if (prompt.isBlank()) {
                speakAloud("Hey! I'm here. How can I help you?")
                updateNotification("Active: Listening for your command...")
            } else {
                executePrompt(prompt)
            }
        } else {
            scheduleRestartListening(400)
        }
    }

    private fun executePrompt(prompt: String) {
        serviceScope.launch {
            val startTime = System.currentTimeMillis()
            updateNotification("Processing: \"$prompt\"")
            val settings = repository.settings.first()

            // Save user message to database
            repository.addMessage(
                ChatMessage(
                    text = prompt,
                    sender = MessageSender.USER,
                    commandType = CommandType.NONE
                )
            )

            // 1. Try Offline / Device Command First
            val parsed = OfflineCommandParser.parse(prompt)
            if (parsed !is ParsedCommand.Unhandled) {
                val result = actionExecutor.execute(parsed)
                val latency = System.currentTimeMillis() - startTime
                repository.addMessage(
                    ChatMessage(
                        text = result.displayText,
                        sender = MessageSender.ASSISTANT,
                        commandType = CommandType.NONE,
                        isActionExecuted = true,
                        actionDetail = result.actionDetail
                    )
                )

                // Log interaction in Room
                repository.logInteraction(
                    type = InteractionType.OFFLINE_DEVICE_ACTION,
                    triggerSource = "HEY_CON_HOTWORD",
                    promptText = prompt,
                    responseText = result.displayText,
                    actionTarget = result.actionDetail,
                    isSuccess = result.isSuccess,
                    latencyMs = latency,
                    category = "OFFLINE_ACTION"
                )

                _latestResponse.value = result.displayText
                updateNotification(result.spokenResponse.ifBlank { result.displayText })

                if (result.spokenResponse.isNotBlank()) {
                    speakAloud(result.spokenResponse)
                } else {
                    scheduleRestartListening(1000)
                }
                return@launch
            }

            // 2. Not an offline command -> Send to Gemini Flash AI
            val activeProvider = AiProviderFactory.createProvider(settings)
            val history = repository.getRecentMessages(6)
            val memories = repository.allMemories.first()

            activeProvider.generateResponse(prompt, history, memories).collect { streamState ->
                when (streamState) {
                    is AiStreamState.Success -> {
                        val latency = System.currentTimeMillis() - startTime
                        repository.addMessage(
                            ChatMessage(
                                text = streamState.fullText,
                                sender = MessageSender.ASSISTANT,
                                commandType = CommandType.NONE,
                                isActionExecuted = true,
                                actionDetail = activeProvider.providerName
                            )
                        )
                        repository.logInteraction(
                            type = InteractionType.AI_QUERY,
                            triggerSource = "HEY_CON_HOTWORD",
                            promptText = prompt,
                            responseText = streamState.fullText,
                            actionTarget = activeProvider.providerName,
                            isSuccess = true,
                            latencyMs = latency,
                            category = "AI_QUERY"
                        )
                        _latestResponse.value = streamState.fullText
                        updateNotification("Koni: ${streamState.fullText.take(50)}...")
                        speakAloud(streamState.fullText)
                    }
                    is AiStreamState.Error -> {
                        val latency = System.currentTimeMillis() - startTime
                        val errorMsg = "Sorry, I couldn't reach the AI service: ${streamState.message}"
                        repository.addMessage(
                            ChatMessage(
                                text = errorMsg,
                                sender = MessageSender.ASSISTANT,
                                commandType = CommandType.NONE,
                                isActionExecuted = false,
                                actionDetail = "AI Error"
                            )
                        )
                        repository.logInteraction(
                            type = InteractionType.AI_QUERY,
                            triggerSource = "HEY_CON_HOTWORD",
                            promptText = prompt,
                            responseText = errorMsg,
                            actionTarget = activeProvider.providerName,
                            isSuccess = false,
                            latencyMs = latency,
                            errorMessage = streamState.message,
                            category = "AI_QUERY"
                        )
                        _latestResponse.value = errorMsg
                        updateNotification("Error: ${streamState.message}")
                        speakAloud(errorMsg)
                    }
                    else -> {}
                }
            }
        }
    }

    private fun speakAloud(text: String) {
        if (text.isNotBlank()) {
            stopListeningCycle()
            KoniTtsService.speak(this, text, TextToSpeech.QUEUE_FLUSH)
        } else {
            scheduleRestartListening(1000)
        }
    }

    private fun scheduleRestartListening(delayMs: Long) {
        mainHandler.postDelayed({
            if (isListeningLoopActive && !isCurrentlySpeaking) {
                startContinuousListeningLoop()
            }
        }, delayMs)
    }

    private fun stopListeningCycle() {
        mainHandler.post {
            try {
                speechRecognizer?.stopListening()
            } catch (e: Exception) {
                Log.e(TAG, "Error stopping recognizer", e)
            }
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Koni Siri Voice Activation",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Background voice activation listening for 'Hey Con'"
                setShowBadge(false)
            }
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildForegroundNotification(contentText: String): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingOpen = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0)
        )

        val stopIntent = Intent(this, KoniVoiceService::class.java).apply {
            action = ACTION_STOP
        }
        val pendingStop = PendingIntent.getService(
            this,
            1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0)
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Koni Siri Voice Assistant")
            .setContentText(contentText)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentIntent(pendingOpen)
            .addAction(android.R.drawable.ic_media_pause, "Stop Listening", pendingStop)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
        }

    private fun updateNotification(text: String) {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(NOTIFICATION_ID, buildForegroundNotification(text))
    }

    override fun onDestroy() {
        super.onDestroy()
        isListeningLoopActive = false
        _isRunning.value = false
        stopListeningCycle()
        speechRecognizer?.destroy()
        KoniTtsService.stop(this)
        serviceScope.cancel()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
