package com.kongeskog.inkai

import android.content.Context
import android.content.SharedPreferences
import android.util.AtomicFile
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class Message(val role: String, val text: String, val at: Long) {
    val fromUser get() = role == USER

    companion object {
        const val USER = "user"
        const val AI = "assistant"
    }
}

data class Conversation(val id: Long, val messages: List<Message>) {
    val updated get() = messages.lastOrNull()?.at ?: id
    val title get() = messages.firstOrNull { it.fromUser }?.text?.lineSequence()?.firstOrNull().orEmpty()
}

/** Conversations and the chosen model, in app-private storage. */
object Store {
    private const val MAX_CONVERSATIONS = 50
    private lateinit var file: AtomicFile
    private lateinit var prefs: SharedPreferences

    var conversations by mutableStateOf<List<Conversation>>(emptyList())
        private set
    var model by mutableStateOf(MODELS.first().id)
        private set
    var webSearch by mutableStateOf(false)
        private set
    /** The OpenRouter key typed into settings; empty if none was. */
    var apiKey by mutableStateOf("")
        private set
    /** The key requests are sent with: the one from settings, or failing that the one the build came with. */
    val key get() = apiKey.ifBlank { BuildConfig.OPENROUTER_API_KEY }

    fun init(c: Context) {
        if (::file.isInitialized) return
        file = AtomicFile(File(c.filesDir, "conversations.json"))
        prefs = c.getSharedPreferences("ink_ai", Context.MODE_PRIVATE)
        webSearch = prefs.getBoolean("web_search", false)
        apiKey = prefs.getString("api_key", "").orEmpty()
        prefs.getString("model", null)?.takeIf { id -> MODELS.any { it.id == id } }?.let { model = it }
        conversations = runCatching { decode(String(file.readFully())) }.getOrDefault(emptyList())
    }

    fun toggleWebSearch() {
        webSearch = !webSearch
        prefs.edit().putBoolean("web_search", webSearch).apply()
    }

    fun saveApiKey(value: String) {
        apiKey = value.trim()
        prefs.edit().putString("api_key", apiKey).apply()
    }

    fun selectModel(id: String) {
        model = id
        prefs.edit().putString("model", id).apply()
    }

    fun save(c: Conversation) {
        conversations = (listOf(c) + conversations.filter { it.id != c.id }).take(MAX_CONVERSATIONS)
        persist()
    }

    fun delete(id: Long) {
        conversations = conversations.filter { it.id != id }
        persist()
    }

    private fun persist() {
        val bytes = encode(conversations).toByteArray()
        val out = file.startWrite()
        try {
            out.write(bytes)
            file.finishWrite(out)
        } catch (e: Exception) {
            file.failWrite(out)
        }
    }

    private fun encode(list: List<Conversation>): String {
        val all = JSONArray()
        list.forEach { c ->
            val messages = JSONArray()
            c.messages.forEach {
                messages.put(JSONObject().put("role", it.role).put("text", it.text).put("at", it.at))
            }
            all.put(JSONObject().put("id", c.id).put("messages", messages))
        }
        return all.toString()
    }

    private fun decode(json: String): List<Conversation> {
        val all = JSONArray(json)
        return List(all.length()) { i ->
            val o = all.getJSONObject(i)
            val m = o.getJSONArray("messages")
            Conversation(
                o.getLong("id"),
                List(m.length()) { j ->
                    val x = m.getJSONObject(j)
                    Message(x.getString("role"), x.getString("text"), x.getLong("at"))
                },
            )
        }
    }
}
