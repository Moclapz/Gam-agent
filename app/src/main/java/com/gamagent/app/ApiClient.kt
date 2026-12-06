package com.gamagent.app

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Minimal client for an OpenAI-compatible chat-completions endpoint.
 * The base URL, API key and model come from Settings on the phone.
 * Nothing secret is ever stored in code.
 */
class ApiClient(
    private val baseUrl: String,
    private val apiKey: String,
    private val model: String,
) {
    private val http = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .build()

    fun chat(systemPrompt: String, history: List<ChatMessage>): Result<String> {
        val url = baseUrl.trimEnd('/') + "/chat/completions"
        val messages = JSONArray()
        messages.put(JSONObject().put("role", "system").put("content", systemPrompt))
        for (m in history) {
            messages.put(JSONObject().put("role", m.role).put("content", m.text))
        }
        val body = JSONObject()
            .put("model", model)
            .put("messages", messages)
            .toString()
            .toRequestBody("application/json".toMediaType())

        val request = Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer $apiKey")
            .addHeader("Content-Type", "application/json")
            .post(body)
            .build()

        return runCatching {
            http.newCall(request).execute().use { response ->
                val text = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw RuntimeException("Server ${response.code}: ${text.take(200)}")
                }
                val choices = JSONObject(text).optJSONArray("choices")
                    ?: throw RuntimeException("No answer in response")
                choices.getJSONObject(0)
                    .getJSONObject("message")
                    .getString("content")
                    .trim()
            }
        }
    }
}

data class ChatMessage(val role: String, val text: String)
