package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class MessageSender {
    USER,
    ASSISTANT,
    SYSTEM
}

enum class CommandType {
    NONE,
    OPEN_APP,
    MAKE_CALL,
    SEND_SMS,
    SET_ALARM,
    SET_TIMER,
    CREATE_CALENDAR_EVENT,
    TOGGLE_FLASHLIGHT,
    OPEN_CAMERA,
    PLAY_MUSIC,
    CALCULATION,
    DEVICE_INFO,
    MEMORY_STORE,
    MEMORY_RETRIEVE,
    AI_QUERY,
    VISION_ANALYSIS,
    OCR_SCAN,
    WEB_SEARCH,
    SMART_HOME
}

@Entity(tableName = "chat_messages")
data class ChatMessage(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val text: String,
    val sender: MessageSender,
    val timestamp: Long = System.currentTimeMillis(),
    val commandType: CommandType = CommandType.NONE,
    val isActionExecuted: Boolean = false,
    val actionDetail: String? = null,
    val isSpoken: Boolean = false
)
