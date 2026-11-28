package com.kongeskog.inkai

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** The open conversation and its one in-flight request. Outlives the sub-screens. */
class Chat(private val scope: CoroutineScope) {
    var current by mutableStateOf(Store.conversations.firstOrNull() ?: blank())
        private set
    var draft by mutableStateOf("")
    var busy by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    private var job: Job? = null

    private fun blank() = Conversation(System.currentTimeMillis(), emptyList())

    fun send() {
        val text = draft.trim()
        if (text.isEmpty() || busy) return
        draft = ""
        put(current.copy(messages = current.messages + Message(Message.USER, text, System.currentTimeMillis())))
        request()
    }

    fun retry() {
        if (!busy) request()
    }

    /** Takes the unanswered message back into the composer, for Stop and after a failure. */
    fun takeBack() {
        job?.cancel()
        busy = false
        error = null
        val last = current.messages.lastOrNull()?.takeIf { it.fromUser } ?: return
        if (draft.isBlank()) draft = last.text
        val rest = current.copy(messages = current.messages.dropLast(1))
        if (rest.messages.isEmpty()) {
            Store.delete(rest.id)
            current = rest
        } else {
            put(rest)
        }
    }

    fun startNew() = switchTo(blank())

    fun open(c: Conversation) = switchTo(c)

    /** Called after a deletion: the open conversation may be the one that went. */
    fun forget(id: Long) {
        if (current.id == id) switchTo(Store.conversations.firstOrNull() ?: blank())
    }

    private fun switchTo(c: Conversation) {
        if (busy || error != null) takeBack()
        draft = ""
        current = c
    }

    private fun put(c: Conversation) {
        current = c
        Store.save(c)
    }

    private fun request() {
        error = null
        busy = true
        val conversation = current
        job = scope.launch {
            try {
                val reply = OpenRouter.complete(Store.model, conversation.messages)
                put(conversation.copy(messages = conversation.messages + Message(Message.AI, reply, System.currentTimeMillis())))
                busy = false
            } catch (e: CancellationException) {
                throw e // whoever cancelled has already reset the state
            } catch (e: Exception) {
                error = (e as? ApiError)?.message ?: "Something went wrong with that request."
                busy = false
            }
        }
    }
}
