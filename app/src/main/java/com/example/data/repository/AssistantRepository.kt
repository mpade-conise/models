package com.example.data.repository

import com.example.data.local.ConversationDao
import com.example.data.local.InteractionLogDao
import com.example.data.local.MemoryDao
import com.example.data.local.PreferencesManager
import com.example.data.model.ChatMessage
import com.example.data.model.InteractionType
import com.example.data.model.MemoryEntity
import com.example.data.model.MessageSender
import com.example.data.model.UserInteractionLogEntity
import kotlinx.coroutines.flow.Flow

class AssistantRepository(
    private val conversationDao: ConversationDao,
    private val memoryDao: MemoryDao,
    private val interactionLogDao: InteractionLogDao,
    val preferencesManager: PreferencesManager
) {
    val allMessages: Flow<List<ChatMessage>> = conversationDao.getAllMessages()
    val allMemories: Flow<List<MemoryEntity>> = memoryDao.getAllMemories()
    val allInteractionLogs: Flow<List<UserInteractionLogEntity>> = interactionLogDao.getAllLogs()
    val recentInteractionLogs: Flow<List<UserInteractionLogEntity>> = interactionLogDao.getRecentLogs(50)
    val totalLogsCount: Flow<Int> = interactionLogDao.getTotalLogsCount()
    val successfulLogsCount: Flow<Int> = interactionLogDao.getSuccessfulLogsCount()
    val averageLatencyMs: Flow<Double?> = interactionLogDao.getAverageLatencyMs()
    val messageCount: Flow<Int> = conversationDao.getMessageCount()
    val settings = preferencesManager.settings

    suspend fun addMessage(message: ChatMessage): Long {
        return conversationDao.insertMessage(message)
    }

    suspend fun updateMessage(message: ChatMessage) {
        conversationDao.updateMessage(message)
    }

    suspend fun getRecentMessages(limit: Int = 10): List<ChatMessage> {
        return conversationDao.getRecentMessages(limit)
    }

    fun searchChatHistory(query: String): Flow<List<ChatMessage>> {
        return conversationDao.searchMessages(query)
    }

    fun getMessagesBySender(sender: MessageSender): Flow<List<ChatMessage>> {
        return conversationDao.getMessagesBySender(sender)
    }

    suspend fun clearHistory() {
        conversationDao.clearAllMessages()
    }

    suspend fun deleteMessage(id: Long) {
        conversationDao.deleteMessageById(id)
    }

    // --- Interaction Logs ---
    suspend fun logInteraction(
        type: InteractionType,
        triggerSource: String,
        promptText: String,
        responseText: String? = null,
        actionTarget: String? = null,
        isSuccess: Boolean = true,
        latencyMs: Long = 0L,
        errorMessage: String? = null,
        category: String = "GENERAL"
    ): Long {
        val log = UserInteractionLogEntity(
            interactionType = type,
            triggerSource = triggerSource,
            promptText = promptText,
            responseText = responseText,
            actionTarget = actionTarget,
            isSuccess = isSuccess,
            latencyMs = latencyMs,
            errorMessage = errorMessage,
            timestamp = System.currentTimeMillis(),
            category = category
        )
        return interactionLogDao.insertLog(log)
    }

    fun searchInteractionLogs(query: String): Flow<List<UserInteractionLogEntity>> {
        return interactionLogDao.searchLogs(query)
    }

    fun getLogsByType(type: InteractionType): Flow<List<UserInteractionLogEntity>> {
        return interactionLogDao.getLogsByType(type)
    }

    suspend fun clearInteractionLogs() {
        interactionLogDao.clearAllLogs()
    }

    suspend fun deleteOldLogs(cutoffTimestamp: Long) {
        interactionLogDao.deleteOldLogs(cutoffTimestamp)
    }

    // --- Memory Operations ---
    suspend fun addMemory(key: String, value: String, category: String = "general"): Long {
        val existing = memoryDao.getMemoryByKey(key)
        return if (existing != null) {
            val updated = existing.copy(value = value, category = category, updatedAt = System.currentTimeMillis())
            memoryDao.updateMemory(updated)
            existing.id
        } else {
            memoryDao.insertMemory(
                MemoryEntity(
                    key = key,
                    value = value,
                    category = category
                )
            )
        }
    }

    suspend fun deleteMemory(id: Long) {
        memoryDao.deleteMemoryById(id)
    }

    suspend fun clearMemories() {
        memoryDao.clearAllMemories()
    }

    suspend fun getMemoryByKey(key: String): MemoryEntity? {
        return memoryDao.getMemoryByKey(key)
    }

    suspend fun searchMemories(query: String): List<MemoryEntity> {
        return memoryDao.searchMemories(query)
    }
}
