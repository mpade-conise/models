package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Types of user interactions logged locally by Koni.
 */
enum class InteractionType {
    HOTWORD_TRIGGER,
    VOICE_ORB_TAP,
    TEXT_COMMAND,
    OFFLINE_DEVICE_ACTION,
    AI_QUERY,
    VISION_SCAN,
    OCR_SCAN,
    PERMISSION_EVENT,
    ERROR_EVENT
}

/**
 * Entity representing an individual user interaction telemetry log.
 * Stored locally in Room for auditing, debugging, and local analytics.
 */
@Entity(tableName = "user_interaction_logs")
data class UserInteractionLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val interactionType: InteractionType,
    val triggerSource: String, // e.g. "HEY_CON_HOTWORD", "VOICE_ORB", "BOTTOM_INPUT", "BACKGROUND_SERVICE", "QUICK_ACTION"
    val promptText: String,
    val responseText: String? = null,
    val actionTarget: String? = null, // e.g. "com.google.android.apps.maps", "CALL_PHONE", "Gemini Flash AI"
    val isSuccess: Boolean = true,
    val latencyMs: Long = 0L,
    val errorMessage: String? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val category: String = "GENERAL"
)
