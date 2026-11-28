package com.kongeskog.inkai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import com.mudita.mmd.ThemeMMD

private enum class Sub { HISTORY, MODEL, KEY }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Store.init(this)
        setContent { ThemeMMD { App() } }
    }
}

@Composable
private fun App() {
    val scope = rememberCoroutineScope()
    val chat = remember { Chat(scope) }
    val stack = remember { mutableStateListOf<Sub>() }
    fun pop() { stack.removeAt(stack.lastIndex) }

    BackHandler(stack.isNotEmpty()) { pop() }

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        when (stack.lastOrNull()) {
            Sub.HISTORY -> HistoryScreen(
                onNew = {
                    chat.startNew()
                    pop()
                },
                onOpen = {
                    chat.open(it)
                    pop()
                },
                onDeleted = chat::forget,
            )
            Sub.MODEL -> ModelScreen(::pop, onKey = { stack.add(Sub.KEY) })
            Sub.KEY -> KeyScreen(::pop)
            null -> ChatScreen(
                chat,
                onHistory = { stack.add(Sub.HISTORY) },
                onModel = { stack.add(Sub.MODEL) },
            )
        }
    }
}
