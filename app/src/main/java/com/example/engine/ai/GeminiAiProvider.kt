package com.example.engine.ai

import com.example.BuildConfig
import com.example.data.model.ChatMessage
import com.example.data.model.MemoryEntity
import com.example.data.model.MessageSender
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class GeminiAiProvider(
    private val customApiKey: String? = null,
    private val modelName: String = "gemini-3.5-flash"
) : AiServiceProvider {

    override val providerName: String = "Gemini Flash AI ($modelName)"
    override val isOnline: Boolean = true

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    override suspend fun generateResponse(
        prompt: String,
        conversationHistory: List<ChatMessage>,
        memories: List<MemoryEntity>
    ): Flow<AiStreamState> = flow {
        emit(AiStreamState.Loading("Synthesizing response via Gemini..."))

        val activeKey = if (!customApiKey.isNullOrBlank()) customApiKey else BuildConfig.GEMINI_API_KEY
        if (activeKey.isBlank() || activeKey == "MY_GEMINI_API_KEY") {
            emit(
                AiStreamState.Error(
                    "Gemini API key is not configured.",
                    fallbackText = "I'm ready to use Gemini, but an API key needs to be configured in Settings or the Secrets panel. I can still perform all your offline commands like launching apps, calls, flashlight, timers, alarms, and math calculations!"
                )
            )
            return@flow
        }

        try {
            // Build system prompt with Koni persona and memory injection
            val memoryContext = if (memories.isNotEmpty()) {
                "User Memories & Facts:\n" + memories.joinToString("\n") { "- ${it.key}: ${it.value}" }
            } else ""

            val systemInstruction = """
                You are Koni, an ultra-fast, intelligent, futuristic virtual assistant with a sleek cybernetic persona.
                You are conversational, helpful, and concise. 
                Keep voice responses scannable and direct (1-3 sentences for basic queries, structured bullets if detailed information is requested).
                $memoryContext
            """.trimIndent()

            // Build request payload
            val rootJson = JSONObject()

            // System Instruction
            val sysInstructionObj = JSONObject()
            val sysPartsArr = JSONArray()
            sysPartsArr.put(JSONObject().put("text", systemInstruction))
            sysInstructionObj.put("parts", sysPartsArr)
            rootJson.put("systemInstruction", sysInstructionObj)

            // Conversation Contents
            val contentsArr = JSONArray()

            // Take last 6 messages for context
            val recentTurns = conversationHistory.takeLast(6)
            for (msg in recentTurns) {
                if (msg.sender == MessageSender.SYSTEM) continue
                val role = if (msg.sender == MessageSender.USER) "user" else "model"
                val contentObj = JSONObject()
                contentObj.put("role", role)
                val parts = JSONArray()
                parts.put(JSONObject().put("text", msg.text))
                contentObj.put("parts", parts)
                contentsArr.put(contentObj)
            }

            // Append current prompt
            val currentTurn = JSONObject()
            currentTurn.put("role", "user")
            val currentParts = JSONArray()
            currentParts.put(JSONObject().put("text", prompt))
            currentTurn.put("parts", currentParts)
            contentsArr.put(currentTurn)

            rootJson.put("contents", contentsArr)

            // Generation config
            val genConfig = JSONObject()
            genConfig.put("temperature", 0.7)
            genConfig.put("maxOutputTokens", 800)
            rootJson.put("generationConfig", genConfig)

            val url = "https://generativelanguage.googleapis.com/v1beta/models/$modelName:generateContent?key=$activeKey"
            val requestBody = rootJson.toString().toRequestBody("application/json; charset=utf-8".toMediaType())

            val request = Request.Builder()
                .url(url)
                .post(requestBody)
                .build()

            val response = httpClient.newCall(request).execute()
            val responseBody = response.body?.string()

            if (!response.isSuccessful || responseBody.isNullOrBlank()) {
                val errorMsg = "Gemini API error (code ${response.code}): ${response.message}"
                emit(AiStreamState.Error(errorMsg, fallbackText = "I encountered a network issue communicating with Gemini ($errorMsg)."))
                return@flow
            }

            val responseJson = JSONObject(responseBody)
            val candidates = responseJson.optJSONArray("candidates")
            if (candidates != null && candidates.length() > 0) {
                val firstCand = candidates.getJSONObject(0)
                val content = firstCand.optJSONObject("content")
                val parts = content?.optJSONArray("parts")
                val text = parts?.optJSONObject(0)?.optString("text", "") ?: ""

                if (text.isNotBlank()) {
                    emit(AiStreamState.Success(text))
                } else {
                    emit(AiStreamState.Error("Received empty response from Gemini."))
                }
            } else {
                val promptFeedback = responseJson.optJSONObject("promptFeedback")
                val blockReason = promptFeedback?.optString("blockReason")
                emit(AiStreamState.Error("Response blocked or unavailable: $blockReason"))
            }
        } catch (e: Exception) {
            emit(
                AiStreamState.Error(
                    e.message ?: "Failed to contact Gemini API",
                    fallbackText = "I couldn't connect to Gemini cloud right now (${e.localizedMessage}). You can still use all offline commands without internet!"
                )
            )
        }
    }.flowOn(Dispatchers.IO)
}
