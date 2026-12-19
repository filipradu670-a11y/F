package com.example.nova

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

data class ConversationTurn(
    val role: String,
    val content: String,
)

object OpenAiApi {
    private val client = OkHttpClient.Builder()
        .callTimeout(90, TimeUnit.SECONDS)
        .build()
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun reply(apiKey: String, history: List<ConversationTurn>): String {
        val turns = JSONArray().put(
            JSONObject()
                .put("role", "system")
                .put("content", "You are Nova, a helpful and thoughtful AI assistant.")
        )
        history.forEach { turn ->
            turns.put(JSONObject().put("role", turn.role).put("content", turn.content))
        }

        val payload = JSONObject()
            .put("model", "gpt-4o-mini")
            .put("messages", turns)
            .put("max_completion_tokens", 900)
        val response = post(apiKey, "https://api.openai.com/v1/chat/completions", payload)
        return response.optJSONArray("choices")
            ?.optJSONObject(0)
            ?.optJSONObject("message")
            ?.optString("content")
            ?.takeIf(String::isNotBlank)
            ?: throw IOException("The assistant returned an empty reply.")
    }

    suspend fun generateImage(apiKey: String, prompt: String): String {
        val payload = JSONObject()
            .put("model", "gpt-image-1")
            .put("prompt", prompt)
            .put("size", "1024x1024")
            .put("quality", "medium")
            .put("output_format", "png")
        val response = post(apiKey, "https://api.openai.com/v1/images/generations", payload)
        return response.optJSONArray("data")
            ?.optJSONObject(0)
            ?.optString("b64_json")
            ?.takeIf(String::isNotBlank)
            ?: throw IOException("The image service returned no image data.")
    }

    private suspend fun post(apiKey: String, url: String, payload: JSONObject): JSONObject =
        withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url(url)
                .header("Authorization", "Bearer $apiKey")
                .header("Content-Type", "application/json")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()

            client.newCall(request).execute().use { response ->
                val responseText = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val detail = try {
                        JSONObject(responseText)
                            .optJSONObject("error")
                            ?.optString("message")
                            ?.takeIf(String::isNotBlank)
                    } catch (_: JSONException) {
                        null
                    }
                    throw IOException(
                        detail ?: "The AI service returned HTTP ${response.code}."
                    )
                }

                try {
                    JSONObject(responseText)
                } catch (exception: JSONException) {
                    throw IOException("The AI service returned an invalid response.", exception)
                }
            }
        }
}
