package com.example.engine.ai

import com.example.data.local.AiProviderType
import com.example.data.local.AssistantSettings

object AiProviderFactory {
    fun createProvider(settings: AssistantSettings): AiServiceProvider {
        if (settings.isOfflineOnlyMode) {
            return OfflineRuleBasedProvider()
        }

        return when (settings.aiProvider) {
            AiProviderType.OFFLINE_RULE_BASED -> OfflineRuleBasedProvider()
            AiProviderType.GEMINI_FLASH -> GeminiAiProvider(
                customApiKey = settings.geminiApiKey.ifBlank { null },
                modelName = "gemini-3.5-flash"
            )
            AiProviderType.GEMINI_PRO -> GeminiAiProvider(
                customApiKey = settings.geminiApiKey.ifBlank { null },
                modelName = "gemini-3.1-pro-preview"
            )
            AiProviderType.OPENAI_COMPATIBLE -> OpenAiCompatibleProvider(
                endpointUrl = settings.customApiEndpoint,
                apiKey = settings.customApiKey,
                modelName = settings.customModelName.ifBlank { "gpt-4o-mini" },
                providerName = "OpenAI (${settings.customModelName})"
            )
            AiProviderType.GROK -> OpenAiCompatibleProvider(
                endpointUrl = "https://api.x.ai/v1/",
                apiKey = settings.customApiKey,
                modelName = "grok-beta",
                providerName = "xAI Grok"
            )
            AiProviderType.LOCAL_MODEL -> OpenAiCompatibleProvider(
                endpointUrl = settings.customApiEndpoint.ifBlank { "http://10.0.2.2:11434/v1/" },
                apiKey = settings.customApiKey.ifBlank { "ollama" },
                modelName = settings.customModelName.ifBlank { "llama3.2" },
                providerName = "Local Model (${settings.customModelName})"
            )
        }
    }
}
