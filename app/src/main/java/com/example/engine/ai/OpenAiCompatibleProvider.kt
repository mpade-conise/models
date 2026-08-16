package com.example.engine.ai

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

class OpenAiCompatibleProvider(
    private val endpointUrl: String = "https://api.openai.com/v1/",
    private val apiKey: String = "",
    private val modelName: String = "gpt-4o-mini",
    override val providerName: String = "Custom OpenAI / Grok ($modelName)"
) : AiServiceProvider {

    override val isOnline: Boolean = true

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    override suspend fun generateResponse(
        prompt: String,
        conversationHistory: List<ChatMessage>,
        memories: List<MemoryEntity>
    ): Flow<AiStreamState> = flow {
        emit(AiStreamState.Loading("Querying $providerName..."))

        if (apiKey.isBlank()) {
            emit(
                AiStreamState.Error(
                    "API key missing for $providerName",
                    fallbackText = "Please configure an API Key for $providerName in Settings."
                )
            )
            return@flow
        }

        try {
            val rootJson = JSONObject()
            rootJson.put("model", modelName)

            val messagesArr = JSONArray()

            // System prompt
            val memoryContext = if (memories.isNotEmpty()) {
                "Memories:\n" + memories.joinToString("\n") { "- ${it.key}: ${it.value}" }
            } else ""

            val sysMsg = JSONObject()
            sysMsg.put("role", "system")
            sysMsg.put("content", "You are Koni, a high-tech, futuristic assistant. Be concise and helpful for voice output.\n$memoryContext")
            messagesArr.put(sysMsg)

            // Previous messages
            for (msg in conversationHistory.takeLast(6)) {
                if (msg.sender == MessageSender.SYSTEM) continue
                val m = JSONObject()
                m.put("role", if (msg.sender == MessageSender.USER) "user" else "assistant")
                m.put("content", msg.text)
                messagesArr.put(m)
            }

            // Current prompt
            val userMsg = JSONObject()
            userMsg.put("role", "user")
            userMsg.put("content", prompt)
            messagesArr.put(userMsg)

            rootJson.put("messages", messagesArr)
            rootJson.put("temperature", 0.7)

            val baseUrl = if (endpointUrl.endsWith("/")) endpointUrl else "$endpointUrl/"
            val fullUrl = "${baseUrl}chat/completions"

            val body = rootJson.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
            val request = Request.Builder()
                .url(fullUrl)
                .addHeader("Authorization", "Bearer $apiKey")
                .post(body)
                .build()

            val response = httpClient.newCall(request).execute()
            val responseBody = response.body?.string()

            if (!response.isSuccessful || responseBody.isNullOrBlank()) {
                emit(AiStreamState.Error("HTTP error ${response.code}: ${response.message}"))
                return@flow
            }

            val respJson = JSONObject(responseBody)
            val choices = respJson.optJSONArray("choices")
            val firstChoice = choices?.optJSONObject(0)
            val messageObj = firstChoice?.optJSONObject("message")
            val content = messageObj?.optString("content", "") ?: ""

            if (content.isNotBlank()) {
                emit(AiStreamState.Success(content))
            } else {
                emit(AiStreamState.Error("Empty response received from $providerName."))
            }
        } catch (e: Exception) {
            emit(AiStreamState.Error(e.message ?: "Failed to connect to provider endpoint."))
        }
    }.flowOn(Dispatchers.IO)
}
