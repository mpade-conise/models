package com.example.data.local

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AiProviderType {
    OFFLINE_RULE_BASED,
    GEMINI_FLASH,
    GEMINI_PRO,
    OPENAI_COMPATIBLE,
    GROK,
    LOCAL_MODEL
}

data class AssistantSettings(
    val aiProvider: AiProviderType = AiProviderType.GEMINI_FLASH,
    val geminiApiKey: String = "",
    val customApiEndpoint: String = "https://api.openai.com/v1/",
    val customApiKey: String = "",
    val customModelName: String = "gpt-4o-mini",
    val wakeWord: String = "Hey Con",
    val isWakeWordEnabled: Boolean = true,
    val isContinuousListening: Boolean = false,
    val isBackgroundVoiceServiceEnabled: Boolean = true,
    val isAutoSpeakEnabled: Boolean = true,
    val speechRate: Float = 1.0f,
    val speechPitch: Float = 1.0f,
    val isOfflineOnlyMode: Boolean = false,
    val userName: String = "Commander"
)

class PreferencesManager(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("koni_assistant_prefs", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<AssistantSettings> = _settings.asStateFlow()

    private fun loadSettings(): AssistantSettings {
        val providerStr = prefs.getString("ai_provider", AiProviderType.GEMINI_FLASH.name)
        val provider = try {
            AiProviderType.valueOf(providerStr ?: AiProviderType.GEMINI_FLASH.name)
        } catch (e: Exception) {
            AiProviderType.GEMINI_FLASH
        }

        return AssistantSettings(
            aiProvider = provider,
            geminiApiKey = prefs.getString("gemini_api_key", "") ?: "",
            customApiEndpoint = prefs.getString("custom_api_endpoint", "https://api.openai.com/v1/") ?: "https://api.openai.com/v1/",
            customApiKey = prefs.getString("custom_api_key", "") ?: "",
            customModelName = prefs.getString("custom_model_name", "gpt-4o-mini") ?: "gpt-4o-mini",
            wakeWord = prefs.getString("wake_word", "Hey Con") ?: "Hey Con",
            isWakeWordEnabled = prefs.getBoolean("wake_word_enabled", true),
            isContinuousListening = prefs.getBoolean("continuous_listening", false),
            isBackgroundVoiceServiceEnabled = prefs.getBoolean("background_voice_service_enabled", true),
            isAutoSpeakEnabled = prefs.getBoolean("auto_speak_enabled", true),
            speechRate = prefs.getFloat("speech_rate", 1.0f),
            speechPitch = prefs.getFloat("speech_pitch", 1.0f),
            isOfflineOnlyMode = prefs.getBoolean("offline_only_mode", false),
            userName = prefs.getString("user_name", "Commander") ?: "Commander"
        )
    }

    fun updateSettings(newSettings: AssistantSettings) {
        prefs.edit()
            .putString("ai_provider", newSettings.aiProvider.name)
            .putString("gemini_api_key", newSettings.geminiApiKey)
            .putString("custom_api_endpoint", newSettings.customApiEndpoint)
            .putString("custom_api_key", newSettings.customApiKey)
            .putString("custom_model_name", newSettings.customModelName)
            .putString("wake_word", newSettings.wakeWord)
            .putBoolean("wake_word_enabled", newSettings.isWakeWordEnabled)
            .putBoolean("continuous_listening", newSettings.isContinuousListening)
            .putBoolean("background_voice_service_enabled", newSettings.isBackgroundVoiceServiceEnabled)
            .putBoolean("auto_speak_enabled", newSettings.isAutoSpeakEnabled)
            .putFloat("speech_rate", newSettings.speechRate)
            .putFloat("speech_pitch", newSettings.speechPitch)
            .putBoolean("offline_only_mode", newSettings.isOfflineOnlyMode)
            .putString("user_name", newSettings.userName)
            .apply()

        _settings.value = newSettings
    }

    fun setAiProvider(provider: AiProviderType) {
        updateSettings(_settings.value.copy(aiProvider = provider))
    }

    fun setOfflineOnly(enabled: Boolean) {
        updateSettings(_settings.value.copy(isOfflineOnlyMode = enabled))
    }
}
