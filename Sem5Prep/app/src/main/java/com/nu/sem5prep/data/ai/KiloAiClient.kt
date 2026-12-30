package com.nu.sem5prep.data.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

data class AiChatMessage(
    val role: String, // "user" or "assistant"
    val content: String,
    val modelUsed: String = ""
)

sealed class KiloResult {
    data class Success(val reply: String, val model: String) : KiloResult()
    data class Error(val message: String) : KiloResult()
}

object KiloAiClient {
    private const val ENDPOINT = "https://ai-gateway.kilo.ai/api/v1/chat/completions"

    // Free models supported anonymously on Kilo AI Gateway (no API key required)
    private val FREE_MODELS = listOf(
        "kilo-auto/free"
    )

    suspend fun ask(
        history: List<AiChatMessage>,
        systemPrompt: String
    ): KiloResult = withContext(Dispatchers.IO) {
        val messagesJson = JSONArray().apply {
            put(
                JSONObject()
                    .put("role", "system")
                    .put("content", systemPrompt)
            )
            // Keep the last 10 messages so context stays focused and fast
            history.takeLast(10).forEach { msg ->
                put(
                    JSONObject()
                        .put("role", msg.role)
                        .put("content", msg.content)
                )
            }
        }

        var lastError = "Could not reach Kilo AI."

        for (model in FREE_MODELS) {
            var conn: HttpURLConnection? = null
            try {
                val url = URL(ENDPOINT)
                conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 15_000
                    readTimeout = 35_000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("X-KiloCode-Version", "sem5prep-v2")
                }

                val payload = JSONObject()
                    .put("model", model)
                    .put("messages", messagesJson)
                    .put("temperature", 0.5)
                    .put("max_tokens", 800)

                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                    writer.write(payload.toString())
                    writer.flush()
                }

                val code = conn.responseCode
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val body = stream?.let {
                    BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { r -> r.readText() }
                } ?: ""

                if (code in 200..299) {
                    val json = JSONObject(body)
                    val choices = json.optJSONArray("choices")
                    // optString turns a JSON null into the text "null"
                    val content = choices
                        ?.optJSONObject(0)
                        ?.optJSONObject("message")
                        ?.takeUnless { it.isNull("content") }
                        ?.optString("content", "")
                        ?.trim()
                        .orEmpty()

                    if (content.isNotEmpty()) {
                        return@withContext KiloResult.Success(content, model)
                    } else {
                        lastError = "Empty response from $model."
                    }
                } else {
                    val errMsg = try {
                        JSONObject(body).optJSONObject("error")?.optString("message").orEmpty()
                    } catch (_: Exception) {
                        ""
                    }
                    lastError = when (code) {
                        429 -> "Rate limit reached on free tier ($model). Trying next model..."
                        401, 403 -> "Free model $model refused anonymous access ($code)."
                        else -> if (errMsg.isNotBlank()) "$errMsg ($code)" else "HTTP $code from $model"
                    }
                }
            } catch (e: Exception) {
                lastError = "Network error: ${e.localizedMessage ?: "Check your internet connection."}"
            } finally {
                conn?.disconnect()
            }
        }

        KiloResult.Error(lastError)
    }
}
