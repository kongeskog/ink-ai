package com.kongeskog.inkai

import kotlinx.coroutines.suspendCancellableCoroutine
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import kotlin.concurrent.thread

/** A failure with a message that is ready to show. */
class ApiError(message: String) : Exception(message)

data class Model(val id: String, val name: String, val note: String)

val MODELS = listOf(
    Model("anthropic/claude-haiku-5.5", "Claude Haiku 5.5", "\$0.10 in, \$0.50 out per M"),
    Model("deepseek/deepseek-v4.1-flash", "DeepSeek V4.1 Flash", "\$0.05 in, \$0.57 out per M"),
    Model("openai/gpt-6-luna", "GPT-6 Luna", "\$0.10 in, \$0.50 out per M"),
    Model("anthropic/claude-sonnet-5.5", "Claude Sonnet 5.5", "\$2 in, \$10 out per M"),
    Model("openai/gpt-6.1-sol", "GPT-6.1 Sol", "\$2 in, \$10 out per M"),
    Model("x-ai/grok-4.7", "Grok 4.7", "\$2 in, \$6 out per M"),
    Model("anthropic/claude-opus-5.5", "Claude Opus 5.5", "\$4 in, \$20 out per M"),
)

object OpenRouter {
    private const val URL_CHAT = "https://openrouter.ai/api/v1/chat/completions"
    private const val MAX_TOKENS = 4000 // reasoning counts against this, so it can't be tight
    private const val SEARCH_RESULTS = 3
    private const val MAX_SOURCES = 3
    private const val MAX_HISTORY = 40

    private const val SYSTEM_PROMPT =
        "You are Ink AI, on a small black-and-white e-ink phone about 30 characters wide. " +
            "Answer briefly, in short paragraphs of plain text. " +
            "Never use tables, images or emoji. Use lists and headings only when they really help."

    /**
     * One complete reply, deliberately not streamed: on e-ink each token would be a redraw.
     * The blocking socket runs on its own thread so that cancelling can close it straight away.
     */
    suspend fun complete(model: String, history: List<Message>): String =
        suspendCancellableCoroutine { cont ->
            var connection: HttpURLConnection? = null
            thread(isDaemon = true) {
                val result = runCatching {
                    val c = URL(URL_CHAT).openConnection() as HttpURLConnection
                    connection = c
                    request(c, model, history)
                }
                if (cont.isActive) cont.resumeWith(result)
            }
            cont.invokeOnCancellation {
                thread(isDaemon = true) { runCatching { connection?.disconnect() } }
            }
        }

    private fun request(c: HttpURLConnection, model: String, history: List<Message>): String {
        val key = Store.key
        if (key.isBlank()) throw ApiError("Add your OpenRouter API key in settings.")
        val system = "$SYSTEM_PROMPT Today is ${java.time.LocalDate.now()}."
        val messages = JSONArray().put(JSONObject().put("role", "system").put("content", system))
        history.takeLast(MAX_HISTORY).forEach {
            messages.put(JSONObject().put("role", it.role).put("content", it.text))
        }
        val body = JSONObject()
            .put("model", model)
            .put("stream", false)
            .put("max_tokens", MAX_TOKENS)
            .put("messages", messages)
        // A server tool: the model searches only when a question needs it, so plain chat costs nothing extra.
        if (Store.webSearch) {
            val search = JSONObject()
                .put("type", "openrouter:web_search")
                .put("parameters", JSONObject().put("max_results", SEARCH_RESULTS))
            body.put("tools", JSONArray().put(search))
        }

        try {
            c.requestMethod = "POST"
            c.connectTimeout = 20_000
            c.readTimeout = 120_000
            c.doOutput = true
            c.setRequestProperty("Authorization", "Bearer $key")
            c.setRequestProperty("Content-Type", "application/json")
            c.setRequestProperty("X-Title", "Ink AI")
            c.outputStream.use { it.write(body.toString().toByteArray()) }

            val code = c.responseCode
            if (code !in 200..299) throw ApiError(messageFor(code))
            return parse(c.inputStream.bufferedReader().use { it.readText() })
        } catch (e: IOException) {
            throw ApiError("Couldn't reach OpenRouter. Check your connection.")
        } finally {
            c.disconnect()
        }
    }

    private fun parse(text: String): String {
        val root = try {
            JSONObject(text)
        } catch (e: org.json.JSONException) {
            throw ApiError("OpenRouter sent a reply that couldn't be read.")
        }
        // Provider failures can arrive inside a 200 response.
        root.optJSONObject("error")?.let { throw ApiError(messageFor(it.optInt("code"))) }
        val choice = root.optJSONArray("choices")?.optJSONObject(0)
            ?: throw ApiError("The model didn't send a reply.")
        choice.optJSONObject("error")?.let { throw ApiError(messageFor(it.optInt("code"))) }
        val message = choice.optJSONObject("message")
        val content = message?.optString("content").orEmpty().trim()
        if (content.isEmpty()) throw ApiError("The model sent an empty reply.")
        val cut = if (choice.optString("finish_reason") == "length") "\n\n(Reply cut off at the length limit.)" else ""
        return content + cut + sources(message?.optJSONArray("annotations"))
    }

    /** Where a searched answer came from, as bare site names: links can't be followed here. */
    private fun sources(annotations: JSONArray?): String {
        if (annotations == null) return ""
        val hosts = (0 until annotations.length()).mapNotNull { i ->
            val url = annotations.optJSONObject(i)?.optJSONObject("url_citation")?.optString("url")
            runCatching { URI(url).host?.removePrefix("www.") }.getOrNull()
        }.distinct().take(MAX_SOURCES)
        return if (hosts.isEmpty()) "" else "\n\nSources: ${hosts.joinToString(", ")}"
    }

    private fun messageFor(code: Int) = when (code) {
        401, 403 -> "OpenRouter rejected the API key."
        402 -> "Your OpenRouter account is out of credit."
        408 -> "The model took too long to answer."
        429 -> "Too many requests. Wait a moment."
        in 500..599 -> "The model is unavailable right now."
        else -> "OpenRouter couldn't answer that."
    }
}
