package com.example.engine.ai

import com.example.data.model.ChatMessage
import com.example.data.model.MemoryEntity
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.util.Locale

class OfflineRuleBasedProvider : AiServiceProvider {
    override val providerName: String = "Offline Local Core"
    override val isOnline: Boolean = false

    override suspend fun generateResponse(
        prompt: String,
        conversationHistory: List<ChatMessage>,
        memories: List<MemoryEntity>
    ): Flow<AiStreamState> = flow {
        emit(AiStreamState.Loading("Processing query in offline mode..."))
        delay(150)

        val trimmed = prompt.trim()
        val lower = trimmed.lowercase(Locale.ROOT)

        val response = when {
            lower in listOf("hi", "hello", "hey", "greetings", "hey koni") ->
                "Hello Commander. Koni local system online. All device controls and offline tools are active."
            lower.contains("who are you") || lower.contains("what is your name") ->
                "I am Koni, your modular cyberpunk AI virtual assistant. I operate offline device commands and can connect to advanced LLMs like Gemini or OpenAI."
            lower.contains("how are you") ->
                "Operating at peak efficiency. Core neural subsystems nominal and ready for commands."
            lower.contains("offline mode") || lower.contains("are you offline") ->
                "Yes, I am currently running on local offline intelligence. I can open apps, set alarms, manage timers, toggle flashlight, calculate math, dial calls, and compose SMS without sending data to the cloud."
            lower.contains("who created you") || lower.contains("who made you") ->
                "I was engineered as a modular, privacy-conscious virtual assistant for Android."
            lower.contains("thank") ->
                "You're welcome, Commander. Standing by for next command."
            memories.any { lower.contains(it.key.lowercase()) } -> {
                val matched = memories.first { lower.contains(it.key.lowercase()) }
                "According to my stored memory: ${matched.key} is \"${matched.value}\"."
            }
            else ->
                "I received: \"$trimmed\". In offline mode, I can execute system commands like opening apps, setting timers/alarms, dialing calls, sending texts, flashlight control, or calculations. Connect online with Gemini for deep reasoning!"
        }

        emit(AiStreamState.Success(response))
    }
}
