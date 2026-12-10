package ai.deepseek.dsh.mobile.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.channelFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

enum class Role { USER, ASSISTANT }

data class ChatMessage(val role: Role, val text: String)

sealed interface StreamEvent {
    data class Delta(val text: String) : StreamEvent
    data class Failed(val message: String) : StreamEvent
    data object Done : StreamEvent
}

/**
 * Talks to Gemini, Anthropic and any OpenAI-compatible endpoint (OpenAI, OpenCode,
 * OpenRouter, Ollama, LM Studio, …) using plain OkHttp + Server-Sent Events.
 */
class ChatApi {

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.SECONDS) // streaming: never time out mid-reply
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    // ---------------------------------------------------------------- models

    suspend fun fetchModels(profile: ApiProfile): List<ModelOption> = withContext(Dispatchers.IO) {
        val base = profile.baseUrl.trim().trimEnd('/')
        if (base.isBlank()) throw IOException("Base URL is empty")
        if (profile.apiKey.isBlank()) throw IOException("API key is empty")

        val builder = when (profile.provider) {
            ApiProvider.GEMINI -> Request.Builder()
                .url("$base/v1beta/models?key=" + enc(profile.apiKey) + "&pageSize=200")

            ApiProvider.ANTHROPIC -> Request.Builder()
                .url("$base/v1/models?limit=1000")
                .header("x-api-key", profile.apiKey)
                .header("anthropic-version", "2023-06-01")

            ApiProvider.OPENAI -> Request.Builder()
                .url("$base/models")
                .header("Authorization", "Bearer ${profile.apiKey}")
        }

        client.newCall(builder.get().build()).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) throw IOException(httpError(response.code, body))
            parseModels(profile.provider, body)
        }
    }

    private fun parseModels(provider: ApiProvider, body: String): List<ModelOption> {
        val root = JSONObject(body)
        val ids = mutableListOf<String>()

        if (provider == ApiProvider.GEMINI) {
            val models = root.optJSONArray("models") ?: JSONArray()
            for (i in 0 until models.length()) {
                val o = models.optJSONObject(i) ?: continue
                val name = o.optString("name").removePrefix("models/")
                if (name.isBlank()) continue
                val methods = o.optJSONArray("supportedGenerationMethods")
                var supported = methods == null
                if (methods != null) {
                    for (j in 0 until methods.length()) {
                        if (methods.optString(j) == "generateContent") {
                            supported = true
                            break
                        }
                    }
                }
                if (supported) ids += name
            }
        } else {
            val data = root.optJSONArray("data") ?: JSONArray()
            for (i in 0 until data.length()) {
                val id = data.optJSONObject(i)?.optString("id").orEmpty()
                if (id.isNotBlank()) ids += id
            }
        }

        return ids.distinct()
            .map { ModelOption(it, isFree(it)) }
            .sortedWith(compareBy({ !it.free }, { it.id }))
    }

    private fun isFree(id: String): Boolean {
        val lower = id.lowercase()
        return lower.contains(":free") || lower.contains("-free") || lower.contains("/free")
    }

    // ---------------------------------------------------------------- chat

    fun streamChat(profile: ApiProfile, history: List<ChatMessage>): Flow<StreamEvent> = channelFlow {
        val request = try {
            buildRequest(profile, history)
        } catch (e: Exception) {
            send(StreamEvent.Failed(e.message ?: "Could not build the request"))
            return@channelFlow
        }

        val call = client.newCall(request)
        try {
            val response = withContext(Dispatchers.IO) { call.execute() }
            if (!response.isSuccessful) {
                val err = withContext(Dispatchers.IO) { response.body?.string().orEmpty() }
                send(StreamEvent.Failed(httpError(response.code, err)))
                return@channelFlow
            }

            val source = response.body?.source()
            if (source == null) {
                send(StreamEvent.Failed("Empty response from the provider"))
                return@channelFlow
            }

            while (isActive) {
                val line = withContext(Dispatchers.IO) { source.readUtf8Line() } ?: break
                if (!line.startsWith("data:")) continue
                val payload = line.removePrefix("data:").trim()
                if (payload.isEmpty() || payload == "[DONE]") continue
                val delta = extractDelta(profile.provider, payload) ?: continue
                if (delta.isNotEmpty()) send(StreamEvent.Delta(delta))
            }
            send(StreamEvent.Done)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            send(StreamEvent.Failed(e.message ?: "Connection failed"))
        } finally {
            call.cancel()
        }
    }

    private fun buildRequest(profile: ApiProfile, history: List<ChatMessage>): Request {
        val base = profile.baseUrl.trim().trimEnd('/')
        if (base.isBlank()) throw IOException("Base URL is empty")
        val model = profile.model.trim()
        if (model.isBlank()) throw IOException("No model selected")

        return when (profile.provider) {
            ApiProvider.GEMINI -> {
                val contents = JSONArray()
                history.forEach { m ->
                    contents.put(
                        JSONObject().apply {
                            put("role", if (m.role == Role.USER) "user" else "model")
                            put(
                                "parts",
                                JSONArray().put(JSONObject().put("text", m.text)),
                            )
                        },
                    )
                }
                val body = JSONObject().put("contents", contents)
                Request.Builder()
                    .url(
                        "$base/v1beta/models/${enc(model)}:streamGenerateContent" +
                            "?alt=sse&key=${enc(profile.apiKey)}",
                    )
                    .post(body.toString().toRequestBody(jsonMedia))
                    .build()
            }

            ApiProvider.ANTHROPIC -> {
                val body = JSONObject()
                    .put("model", model)
                    .put("max_tokens", 8192)
                    .put("stream", true)
                    .put("messages", messagesArray(history))
                Request.Builder()
                    .url("$base/v1/messages")
                    .header("x-api-key", profile.apiKey)
                    .header("anthropic-version", "2023-06-01")
                    .post(body.toString().toRequestBody(jsonMedia))
                    .build()
            }

            ApiProvider.OPENAI -> {
                val body = JSONObject()
                    .put("model", model)
                    .put("stream", true)
                    .put("messages", messagesArray(history))
                Request.Builder()
                    .url("$base/chat/completions")
                    .header("Authorization", "Bearer ${profile.apiKey}")
                    .post(body.toString().toRequestBody(jsonMedia))
                    .build()
            }
        }
    }

    private fun messagesArray(history: List<ChatMessage>): JSONArray {
        val array = JSONArray()
        history.forEach { m ->
            array.put(
                JSONObject()
                    .put("role", if (m.role == Role.USER) "user" else "assistant")
                    .put("content", m.text),
            )
        }
        return array
    }

    private fun extractDelta(provider: ApiProvider, payload: String): String? = try {
        val o = JSONObject(payload)
        when (provider) {
            ApiProvider.GEMINI -> {
                val parts = o.optJSONArray("candidates")
                    ?.optJSONObject(0)
                    ?.optJSONObject("content")
                    ?.optJSONArray("parts")
                if (parts == null) null else buildString {
                    for (i in 0 until parts.length()) {
                        append(parts.optJSONObject(i)?.optString("text").orEmpty())
                    }
                }
            }

            ApiProvider.ANTHROPIC -> {
                when (o.optString("type")) {
                    "content_block_delta" -> o.optJSONObject("delta")?.optString("text")
                    "error" -> o.optJSONObject("error")?.optString("message")
                    else -> null
                }
            }

            ApiProvider.OPENAI -> {
                o.optJSONArray("choices")
                    ?.optJSONObject(0)
                    ?.optJSONObject("delta")
                    ?.optString("content")
            }
        }
    } catch (_: Exception) {
        null
    }

    private fun httpError(code: Int, body: String): String {
        val detail = runCatching {
            val o = JSONObject(body)
            o.optJSONObject("error")?.optString("message")
                ?: o.optString("message")
                ?: o.optString("error")
        }.getOrNull().orEmpty()
        val clean = detail.ifBlank { body }.replace(Regex("\\s+"), " ").take(300)
        return "HTTP $code: $clean".trim().trimEnd(':')
    }

    private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")
}
