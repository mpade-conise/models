package com.example.engine.ai

import com.example.data.model.ChatMessage
import com.example.data.model.MemoryEntity
import kotlinx.coroutines.flow.Flow

sealed class AiStreamState {
    data class Loading(val initialStatus: String = "Connecting to neural net...") : AiStreamState()
    data class Streaming(val partialText: String) : AiStreamState()
    data class Success(val fullText: String) : AiStreamState()
    data class Error(val message: String, val fallbackText: String? = null) : AiStreamState()
}

interface AiServiceProvider {
    val providerName: String
    val isOnline: Boolean
    suspend fun generateResponse(
        prompt: String,
        conversationHistory: List<ChatMessage>,
        memories: List<MemoryEntity>
    ): Flow<AiStreamState>
}
