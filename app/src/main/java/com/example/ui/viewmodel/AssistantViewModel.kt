package com.example.ui.viewmodel

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.AssistantSettings
import com.example.data.local.PreferencesManager
import com.example.data.model.ChatMessage
import com.example.data.model.CommandType
import com.example.data.model.InteractionType
import com.example.data.model.MemoryEntity
import com.example.data.model.MessageSender
import com.example.data.model.UserInteractionLogEntity
import com.example.data.repository.AssistantRepository
import com.example.engine.ai.AiProviderFactory
import com.example.engine.ai.AiStreamState
import com.example.engine.offline.DeviceActionExecutor
import com.example.engine.offline.OfflineCommandParser
import com.example.engine.offline.ParsedCommand
import com.example.engine.voice.KoniVoiceService
import com.example.engine.voice.SpeechRecognitionState
import com.example.engine.voice.SpeechToTextManager
import com.example.engine.voice.TextToSpeechManager
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AssistantStatus(val label: String) {
    IDLE("Ready"),
    LISTENING("Listening..."),
    PROCESSING("Thinking..."),
    SPEAKING("Speaking..."),
    OFFLINE("Offline Mode"),
    ERROR("Standby")
}

data class AssistantUiState(
    val status: AssistantStatus = AssistantStatus.IDLE,
    val inputText: String = "",
    val partialTranscript: String = "",
    val latestVoiceResponse: String = "",
    val audioRmsDb: Float = 0f,
    val isSpeaking: Boolean = false,
    val isListening: Boolean = false,
    val isSiriOverlayVisible: Boolean = false,
    val activeProviderName: String = "Gemini Flash AI",
    val wakeWordDetectedPulse: Boolean = false,
    val pendingActionIntent: Intent? = null,
    val isFlashlightActive: Boolean = false,
    val chatSearchQuery: String = "",
    val logSearchQuery: String = "",
    val ttsQueueSize: Int = 0,
    val currentSpokenText: String? = null,
    val ttsEngineReady: Boolean = false
)

class AssistantViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val preferencesManager = PreferencesManager(application)
    val repository = AssistantRepository(
        conversationDao = db.conversationDao(),
        memoryDao = db.memoryDao(),
        interactionLogDao = db.interactionLogDao(),
        preferencesManager = preferencesManager
    )

    private val actionExecutor = DeviceActionExecutor(application)
    private var ttsManager: TextToSpeechManager? = null
    private var sttManager: SpeechToTextManager? = null

    val conversationHistory: StateFlow<List<ChatMessage>> = repository.allMessages.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val interactionLogs: StateFlow<List<UserInteractionLogEntity>> = repository.allInteractionLogs.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val totalLogsCount: StateFlow<Int> = repository.totalLogsCount.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0
    )

    val successfulLogsCount: StateFlow<Int> = repository.successfulLogsCount.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0
    )

    val averageLatencyMs: StateFlow<Double?> = repository.averageLatencyMs.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    val memories: StateFlow<List<MemoryEntity>> = repository.allMemories.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val settings: StateFlow<AssistantSettings> = repository.settings

    private val _uiState = MutableStateFlow(AssistantUiState())
    val uiState: StateFlow<AssistantUiState> = _uiState.asStateFlow()

    private val _pendingIntentEvent = MutableSharedFlow<Intent>()
    val pendingIntentEvent: SharedFlow<Intent> = _pendingIntentEvent.asSharedFlow()

    init {
        initSpeechEngines()
        observeSettings()
        checkSeedWelcomeMessage()
    }

    private fun checkSeedWelcomeMessage() {
        viewModelScope.launch {
            val count = repository.getRecentMessages(1)
            if (count.isEmpty()) {
                repository.addMessage(
                    ChatMessage(
                        text = "Greetings! I'm Koni, your modular AI voice assistant. Say \"Hey Koni\" or tap the glowing mic orb. I can execute offline commands (apps, calls, SMS, alarms, timers, flashlight, math) and answer with Gemini AI!",
                        sender = MessageSender.ASSISTANT,
                        commandType = CommandType.NONE,
                        isActionExecuted = true,
                        actionDetail = "System Online"
                    )
                )
            }
        }
    }

    private fun initSpeechEngines() {
        ttsManager = TextToSpeechManager(getApplication()) {
            ttsManager?.setSpeechPitch(settings.value.speechPitch)
            ttsManager?.setSpeechRate(settings.value.speechRate)
        }

        sttManager = SpeechToTextManager(
            context = getApplication(),
            onResult = { recognizedText ->
                processUserPrompt(recognizedText, isFromVoice = true)
            },
            onWakeWordDetected = {
                viewModelScope.launch {
                    _uiState.value = _uiState.value.copy(
                        wakeWordDetectedPulse = true,
                        isSiriOverlayVisible = true
                    )
                }
            }
        )
        sttManager?.setWakeWord(settings.value.wakeWord)

        // Observe STT & TTS flows
        viewModelScope.launch {
            sttManager?.state?.collect { state ->
                when (state) {
                    is SpeechRecognitionState.Listening -> {
                        _uiState.value = _uiState.value.copy(
                            status = AssistantStatus.LISTENING,
                            isListening = true
                        )
                    }
                    is SpeechRecognitionState.Processing -> {
                        _uiState.value = _uiState.value.copy(
                            status = AssistantStatus.PROCESSING,
                            isListening = false
                        )
                    }
                    is SpeechRecognitionState.Idle -> {
                        if (!_uiState.value.isSpeaking) {
                            _uiState.value = _uiState.value.copy(
                                status = if (settings.value.isOfflineOnlyMode) AssistantStatus.OFFLINE else AssistantStatus.IDLE,
                                isListening = false
                            )
                        }
                    }
                    is SpeechRecognitionState.Error -> {
                        _uiState.value = _uiState.value.copy(
                            status = AssistantStatus.ERROR,
                            isListening = false
                        )
                    }
                    is SpeechRecognitionState.Success -> {
                        _uiState.value = _uiState.value.copy(isListening = false)
                    }
                }
            }
        }

        viewModelScope.launch {
            sttManager?.partialText?.collect { partial ->
                _uiState.value = _uiState.value.copy(partialTranscript = partial)
            }
        }

        viewModelScope.launch {
            sttManager?.audioRmsDb?.collect { rms ->
                _uiState.value = _uiState.value.copy(audioRmsDb = rms)
            }
        }

        viewModelScope.launch {
            ttsManager?.isSpeaking?.collect { speaking ->
                _uiState.value = _uiState.value.copy(
                    isSpeaking = speaking,
                    status = if (speaking) AssistantStatus.SPEAKING
                    else (if (_uiState.value.isListening) AssistantStatus.LISTENING
                    else if (settings.value.isOfflineOnlyMode) AssistantStatus.OFFLINE
                    else AssistantStatus.IDLE)
                )
            }
        }

        viewModelScope.launch {
            ttsManager?.queueSize?.collect { size ->
                _uiState.value = _uiState.value.copy(ttsQueueSize = size)
            }
        }

        viewModelScope.launch {
            ttsManager?.currentSpokenText?.collect { text ->
                _uiState.value = _uiState.value.copy(currentSpokenText = text)
            }
        }

        viewModelScope.launch {
            ttsManager?.isEngineReady?.collect { ready ->
                _uiState.value = _uiState.value.copy(ttsEngineReady = ready)
            }
        }
    }

    private fun observeSettings() {
        viewModelScope.launch {
            settings.collect { s ->
                val provider = AiProviderFactory.createProvider(s)
                _uiState.value = _uiState.value.copy(
                    activeProviderName = provider.providerName,
                    status = if (s.isOfflineOnlyMode) AssistantStatus.OFFLINE else _uiState.value.status
                )
                sttManager?.setWakeWord(s.wakeWord)
                sttManager?.setPreferOffline(s.isOfflineOnlyMode)
                ttsManager?.setSpeechPitch(s.speechPitch)
                ttsManager?.setSpeechRate(s.speechRate)
            }
        }
    }

    val isBackgroundServiceRunning: StateFlow<Boolean> = KoniVoiceService.isRunning

    fun toggleBackgroundService(enable: Boolean) {
        val updated = settings.value.copy(isBackgroundVoiceServiceEnabled = enable)
        preferencesManager.updateSettings(updated)
        val context = getApplication<Application>()
        if (enable) {
            KoniVoiceService.start(context)
        } else {
            KoniVoiceService.stop(context)
        }
    }

    fun onInputTextChanged(newText: String) {
        _uiState.value = _uiState.value.copy(inputText = newText)
    }

    fun openVoiceActivation() {
        ttsManager?.stop()
        _uiState.value = _uiState.value.copy(
            isSiriOverlayVisible = true,
            latestVoiceResponse = "",
            partialTranscript = ""
        )
        sttManager?.startListening()
    }

    fun closeVoiceActivation() {
        sttManager?.stopListening()
        ttsManager?.stop()
        _uiState.value = _uiState.value.copy(isSiriOverlayVisible = false)
    }

    fun toggleListening() {
        if (_uiState.value.isListening) {
            sttManager?.stopListening()
        } else {
            ttsManager?.stop()
            sttManager?.startListening()
        }
    }

    fun stopSpeaking() {
        ttsManager?.stop()
    }

    fun replaySpeech(text: String) {
        ttsManager?.speak(text)
    }

    fun processUserPrompt(prompt: String, isFromVoice: Boolean = false) {
        val trimmed = prompt.trim()
        if (trimmed.isBlank()) return

        val startTime = System.currentTimeMillis()
        val triggerSource = if (isFromVoice) "VOICE_INPUT" else "TEXT_INPUT"

        _uiState.value = _uiState.value.copy(
            inputText = "",
            partialTranscript = "",
            status = AssistantStatus.PROCESSING
        )

        viewModelScope.launch {
            // 1. Save user message to Room database
            val userMsg = ChatMessage(
                text = trimmed,
                sender = MessageSender.USER,
                commandType = CommandType.NONE
            )
            repository.addMessage(userMsg)

            // 2. Parse offline / device commands locally FIRST!
            val parsedCommand = OfflineCommandParser.parse(trimmed)

            // Handle Memory Actions specifically
            if (parsedCommand is ParsedCommand.MemoryAction) {
                handleMemoryAction(parsedCommand, isFromVoice, startTime, triggerSource)
                return@launch
            }

            // If it's a known offline device command or device calculation
            if (parsedCommand !is ParsedCommand.Unhandled) {
                val result = actionExecutor.execute(parsedCommand)
                val latency = System.currentTimeMillis() - startTime
                val cmdType = when (parsedCommand) {
                    is ParsedCommand.OpenApp -> CommandType.OPEN_APP
                    is ParsedCommand.MakeCall -> CommandType.MAKE_CALL
                    is ParsedCommand.SendSms -> CommandType.SEND_SMS
                    is ParsedCommand.SetAlarm -> CommandType.SET_ALARM
                    is ParsedCommand.SetTimer -> CommandType.SET_TIMER
                    is ParsedCommand.CreateCalendarEvent -> CommandType.CREATE_CALENDAR_EVENT
                    is ParsedCommand.ToggleFlashlight -> CommandType.TOGGLE_FLASHLIGHT
                    is ParsedCommand.OpenCamera -> CommandType.OPEN_CAMERA
                    is ParsedCommand.PlayMusic -> CommandType.PLAY_MUSIC
                    is ParsedCommand.Calculation -> CommandType.CALCULATION
                    is ParsedCommand.DeviceInfo -> CommandType.DEVICE_INFO
                    is ParsedCommand.Help -> CommandType.NONE
                    else -> CommandType.NONE
                }

                if (parsedCommand is ParsedCommand.ToggleFlashlight) {
                    _uiState.value = _uiState.value.copy(
                        isFlashlightActive = parsedCommand.turnOn ?: !_uiState.value.isFlashlightActive
                    )
                }

                // Save assistant message to Room
                repository.addMessage(
                    ChatMessage(
                        text = result.displayText,
                        sender = MessageSender.ASSISTANT,
                        commandType = cmdType,
                        isActionExecuted = result.isSuccess,
                        actionDetail = result.actionDetail
                    )
                )

                // Log interaction in Room
                repository.logInteraction(
                    type = InteractionType.OFFLINE_DEVICE_ACTION,
                    triggerSource = triggerSource,
                    promptText = trimmed,
                    responseText = result.displayText,
                    actionTarget = result.actionDetail,
                    isSuccess = result.isSuccess,
                    latencyMs = latency,
                    category = "OFFLINE_ACTION"
                )

                _uiState.value = _uiState.value.copy(
                    latestVoiceResponse = result.displayText
                )

                // Speak response if auto-speak is enabled
                if (settings.value.isAutoSpeakEnabled && result.spokenResponse.isNotBlank()) {
                    ttsManager?.speak(result.spokenResponse)
                }

                _uiState.value = _uiState.value.copy(
                    status = if (settings.value.isOfflineOnlyMode) AssistantStatus.OFFLINE else AssistantStatus.IDLE
                )
                return@launch
            }

            // 3. If offline command didn't match, route to pluggable AI Service Provider (Gemini API)
            val activeProvider = AiProviderFactory.createProvider(settings.value)
            val history = repository.getRecentMessages(6)
            val currentMemories = memories.value

            activeProvider.generateResponse(trimmed, history, currentMemories).collect { streamState ->
                when (streamState) {
                    is AiStreamState.Loading -> {
                        _uiState.value = _uiState.value.copy(status = AssistantStatus.PROCESSING)
                    }
                    is AiStreamState.Streaming -> {
                        _uiState.value = _uiState.value.copy(
                            status = AssistantStatus.PROCESSING,
                            latestVoiceResponse = streamState.partialText
                        )
                    }
                    is AiStreamState.Success -> {
                        val latency = System.currentTimeMillis() - startTime
                        repository.addMessage(
                            ChatMessage(
                                text = streamState.fullText,
                                sender = MessageSender.ASSISTANT,
                                commandType = CommandType.AI_QUERY,
                                isActionExecuted = true,
                                actionDetail = activeProvider.providerName
                            )
                        )
                        repository.logInteraction(
                            type = InteractionType.AI_QUERY,
                            triggerSource = triggerSource,
                            promptText = trimmed,
                            responseText = streamState.fullText,
                            actionTarget = activeProvider.providerName,
                            isSuccess = true,
                            latencyMs = latency,
                            category = "AI_QUERY"
                        )
                        _uiState.value = _uiState.value.copy(
                            latestVoiceResponse = streamState.fullText
                        )
                        if (settings.value.isAutoSpeakEnabled) {
                            ttsManager?.speak(streamState.fullText)
                        }
                        _uiState.value = _uiState.value.copy(
                            status = if (settings.value.isOfflineOnlyMode) AssistantStatus.OFFLINE else AssistantStatus.IDLE
                        )
                    }
                    is AiStreamState.Error -> {
                        val latency = System.currentTimeMillis() - startTime
                        val responseText = streamState.fallbackText
                            ?: "I encountered an error: ${streamState.message}"
                        repository.addMessage(
                            ChatMessage(
                                text = responseText,
                                sender = MessageSender.ASSISTANT,
                                commandType = CommandType.AI_QUERY,
                                isActionExecuted = false,
                                actionDetail = "Provider Error"
                            )
                        )
                        repository.logInteraction(
                            type = InteractionType.AI_QUERY,
                            triggerSource = triggerSource,
                            promptText = trimmed,
                            responseText = responseText,
                            actionTarget = activeProvider.providerName,
                            isSuccess = false,
                            latencyMs = latency,
                            errorMessage = streamState.message,
                            category = "AI_QUERY"
                        )
                        _uiState.value = _uiState.value.copy(
                            latestVoiceResponse = responseText
                        )
                        if (settings.value.isAutoSpeakEnabled) {
                            ttsManager?.speak(responseText)
                        }
                        _uiState.value = _uiState.value.copy(
                            status = if (settings.value.isOfflineOnlyMode) AssistantStatus.OFFLINE else AssistantStatus.IDLE
                        )
                    }
                }
            }
        }
    }

    private suspend fun handleMemoryAction(
        command: ParsedCommand.MemoryAction,
        isFromVoice: Boolean,
        startTime: Long = System.currentTimeMillis(),
        triggerSource: String = "MANUAL"
    ) {
        val latency = System.currentTimeMillis() - startTime
        when (command.actionType) {
            ParsedCommand.MemoryAction.MemoryActionType.STORE -> {
                val key = command.key ?: "Fact"
                val value = command.value ?: ""
                repository.addMemory(key, value, "user_preference")
                val response = "I will remember that $key is \"$value\"."
                repository.addMessage(
                    ChatMessage(
                        text = "🧠 **Stored Memory**: Remembered that `$key` = \"$value\"",
                        sender = MessageSender.ASSISTANT,
                        commandType = CommandType.MEMORY_STORE,
                        isActionExecuted = true,
                        actionDetail = "Saved Memory"
                    )
                )
                repository.logInteraction(
                    type = InteractionType.OFFLINE_DEVICE_ACTION,
                    triggerSource = triggerSource,
                    promptText = "Remember that $key is $value",
                    responseText = response,
                    actionTarget = "MemoryStore",
                    isSuccess = true,
                    latencyMs = latency,
                    category = "MEMORY"
                )
                if (settings.value.isAutoSpeakEnabled) ttsManager?.speak(response)
            }
            ParsedCommand.MemoryAction.MemoryActionType.RETRIEVE -> {
                val key = command.key ?: ""
                val memory = repository.getMemoryByKey(key)
                val response = if (memory != null) {
                    "Your $key is \"${memory.value}\"."
                } else {
                    "I don't have anything stored in memory for \"$key\"."
                }
                repository.addMessage(
                    ChatMessage(
                        text = "🧠 $response",
                        sender = MessageSender.ASSISTANT,
                        commandType = CommandType.MEMORY_RETRIEVE,
                        isActionExecuted = memory != null,
                        actionDetail = "Memory Query"
                    )
                )
                repository.logInteraction(
                    type = InteractionType.OFFLINE_DEVICE_ACTION,
                    triggerSource = triggerSource,
                    promptText = "Query memory: $key",
                    responseText = response,
                    actionTarget = "MemoryRetrieve",
                    isSuccess = memory != null,
                    latencyMs = latency,
                    category = "MEMORY"
                )
                if (settings.value.isAutoSpeakEnabled) ttsManager?.speak(response)
            }
            ParsedCommand.MemoryAction.MemoryActionType.LIST_ALL -> {
                val all = memories.value
                val text = if (all.isNotEmpty()) {
                    "Here is what I currently remember:\n" + all.joinToString("\n") { "• **${it.key}**: ${it.value}" }
                } else {
                    "My memory database is currently empty. Tell me \"Remember that...\" to save facts."
                }
                repository.addMessage(
                    ChatMessage(
                        text = text,
                        sender = MessageSender.ASSISTANT,
                        commandType = CommandType.MEMORY_RETRIEVE,
                        isActionExecuted = true,
                        actionDetail = "All Memories"
                    )
                )
                repository.logInteraction(
                    type = InteractionType.OFFLINE_DEVICE_ACTION,
                    triggerSource = triggerSource,
                    promptText = "List all memories",
                    responseText = text,
                    actionTarget = "MemoryList",
                    isSuccess = true,
                    latencyMs = latency,
                    category = "MEMORY"
                )
                if (settings.value.isAutoSpeakEnabled) {
                    ttsManager?.speak(if (all.isNotEmpty()) "Here are the ${all.size} facts in my memory bank." else "My memory database is currently empty.")
                }
            }
            ParsedCommand.MemoryAction.MemoryActionType.CLEAR -> {
                repository.clearMemories()
                val text = "All stored memories and facts have been cleared from local storage."
                repository.addMessage(
                    ChatMessage(
                        text = "🗑️ $text",
                        sender = MessageSender.ASSISTANT,
                        commandType = CommandType.MEMORY_STORE,
                        isActionExecuted = true,
                        actionDetail = "Memory Cleared"
                    )
                )
                repository.logInteraction(
                    type = InteractionType.OFFLINE_DEVICE_ACTION,
                    triggerSource = triggerSource,
                    promptText = "Clear all memories",
                    responseText = text,
                    actionTarget = "MemoryClear",
                    isSuccess = true,
                    latencyMs = latency,
                    category = "MEMORY"
                )
                if (settings.value.isAutoSpeakEnabled) ttsManager?.speak(text)
            }
        }
        _uiState.value = _uiState.value.copy(
            status = if (settings.value.isOfflineOnlyMode) AssistantStatus.OFFLINE else AssistantStatus.IDLE
        )
    }

    fun updateSettings(newSettings: AssistantSettings) {
        preferencesManager.updateSettings(newSettings)
    }

    fun clearChatHistory() {
        viewModelScope.launch {
            repository.clearHistory()
        }
    }

    fun clearInteractionLogs() {
        viewModelScope.launch {
            repository.clearInteractionLogs()
        }
    }

    fun deleteInteractionLog(id: Long) {
        viewModelScope.launch {
            db.interactionLogDao().deleteLogById(id)
        }
    }

    fun onChatSearchQueryChanged(query: String) {
        _uiState.value = _uiState.value.copy(chatSearchQuery = query)
    }

    fun onLogSearchQueryChanged(query: String) {
        _uiState.value = _uiState.value.copy(logSearchQuery = query)
    }

    fun addManualMemory(key: String, value: String, category: String) {
        viewModelScope.launch {
            repository.addMemory(key, value, category)
        }
    }

    fun deleteMemory(id: Long) {
        viewModelScope.launch {
            repository.deleteMemory(id)
        }
    }

    // --- Standalone TTS Queue System Controls ---
    fun speakQueuedUtterance(text: String, flushPrevious: Boolean = false) {
        ttsManager?.speak(text, flushPrevious = flushPrevious)
    }

    fun enqueueSentenceChain(fullText: String) {
        ttsManager?.enqueueSentences(fullText, flushPrevious = false)
    }

    fun stopTtsPlayback() {
        ttsManager?.stop()
    }

    fun testTtsConversationQueue() {
        // Queues 3 distinct dialog responses sequentially to verify zero collision and seamless chaining
        val testUtterances = listOf(
            "First utterance loaded into the standalone queue.",
            "Second utterance executing seamlessly without collision.",
            "Queue completed smoothly during ongoing conversation."
        )
        testUtterances.forEachIndexed { index, phrase ->
            if (index == 0) {
                ttsManager?.speak(phrase, flushPrevious = true)
            } else {
                ttsManager?.speak(phrase, flushPrevious = false)
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        sttManager?.destroy()
        ttsManager?.shutdown()
    }
}
