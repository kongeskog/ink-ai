package com.kongeskog.inkai

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mudita.mmd.components.buttons.OutlinedButtonMMD
import com.mudita.mmd.components.divider.HorizontalDividerMMD
import androidx.compose.foundation.lazy.LazyColumn
import com.mudita.mmd.components.text.TextMMD
import com.mudita.mmd.components.text_field.TextFieldDefaultsMMD
import com.mudita.mmd.components.text_field.TextFieldMMD
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val TO_END = 1_000_000 // an offset past any reply; the list clamps it to the bottom

@Composable
fun ChatScreen(chat: Chat, onHistory: () -> Unit, onModel: () -> Unit) {
    val messages = chat.current.messages
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var shownId by remember { mutableStateOf<Long?>(null) }
    var height by remember { mutableIntStateOf(0) }
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = LocalFocusManager.current
    // A tap on the messages closes the keyboard; a drag still scrolls.
    val tapToDismiss = Modifier.pointerInput(Unit) {
        detectTapGestures {
            keyboard?.hide()
            focus.clearFocus()
        }
    }

    LaunchedEffect(chat.current.id, messages.size) {
        val last = messages.lastIndex
        if (last >= 0) {
            // A reply starts at its first line; a short one is clamped to the bottom by the list.
            val atReply = shownId == chat.current.id && !messages[last].fromUser
            list.scrollToItem(last, if (atReply) 0 else TO_END)
        }
        shownId = chat.current.id
    }

    Column(Modifier.fillMaxSize()) {
        AppBar(
            title = { BarTitle(chat.current.title) },
            onBack = onHistory, // as in Messages, back from a thread is the conversation list
            actions = {
                IconButton(onClick = chat::startNew) { Icon(NewIcon, "New chat", Modifier.size(30.dp)) }
                IconButton(onClick = onModel) { Icon(SettingsIcon, "Settings", Modifier.size(30.dp)) }
            },
        )
        if (messages.isEmpty()) {
            Spacer(Modifier.weight(1f).fillMaxWidth().then(tapToDismiss))
        } else {
            // A plain list that flings like Kalmer's; MMD's list stops dead on release. Drag is the only scroll control, which is a deliberate
            // departure from "always show UI controls" to match the Messages app.
            NoOverscroll { LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth().then(tapToDismiss).onSizeChanged { size ->
                    // The keyboard takes height from the bottom; keep the newest text in view.
                    val lost = height - size.height
                    height = size.height
                    if (lost > 0) scope.launch { list.scrollBy(lost.toFloat()) }
                },
                state = list,
                contentPadding = PaddingValues(12.dp, 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.Bottom),
            ) {
                items(messages.size, key = { messages[it].at }) { Bubble(messages[it]) }
            } }
        }
        HorizontalDividerMMD()
        Composer(chat)
        HorizontalDividerMMD()
    }
}

@Composable
private fun Bubble(m: Message) {
    val style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 25.sp, letterSpacing = 0.2.sp)
    val shape = if (m.fromUser) RoundedCornerShape(12.dp, 12.dp, 0.dp, 12.dp) else RoundedCornerShape(12.dp)
    val blocks = remember(m.text) { if (m.fromUser) emptyList() else parseReply(m.text) }
    Column(
        Modifier.fillMaxWidth().padding(start = if (m.fromUser) 30.dp else 0.dp),
        horizontalAlignment = if (m.fromUser) Alignment.End else Alignment.Start,
    ) {
        Column(
            Modifier.border(if (m.fromUser) 2.dp else 1.dp, Color.Black, shape).padding(10.dp, 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (m.fromUser) {
                TextMMD(m.text, style = style)
            } else {
                blocks.forEach { block ->
                    when (block) {
                        is Block.Prose -> TextMMD(block.text, style = style)
                        is Block.Code -> TextMMD(
                            block.text,
                            Modifier.fillMaxWidth().border(1.dp, Color.Black).padding(8.dp),
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        TextMMD(age(m.at), Modifier.padding(horizontal = 4.dp), style = MaterialTheme.typography.bodySmall)
    }
}

/** Waiting and failure replace the input in place, so the message list above never moves. */
@Composable
private fun Composer(chat: Chat) {
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = LocalFocusManager.current
    val error = chat.error
    // A newly opened chat shows a blinking cursor like Messages. It is drawn, not real focus,
    // because real focus always raises the keyboard. Gone after a send, so reading stays still.
    var justOpened by remember(chat.current.id) { mutableStateOf(true) }
    var focused by remember { mutableStateOf(false) }

    when {
        chat.busy -> Row(
            Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(start = 16.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextMMD("Thinking…", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            SquareButton(StopIcon, "Stop", chat::takeBack)
        }
        error != null -> Column(Modifier.fillMaxWidth().padding(16.dp, 12.dp)) {
            TextMMD(error, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(8.dp))
            Row {
                ActionButton("Retry", chat::retry, Modifier.weight(1f))
                Spacer(Modifier.width(8.dp))
                ActionButton("Edit", chat::takeBack, Modifier.weight(1f))
            }
        }
        else -> Row(
            Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                TextFieldMMD(
                    value = chat.draft,
                    onValueChange = { chat.draft = it },
                    modifier = Modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused },
                    textStyle = MaterialTheme.typography.bodyLarge,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    maxLines = 4,
                    // Borderless, like Messages: the divider above already bounds the composer.
                    colors = TextFieldDefaultsMMD.colors(
                        focusedIndicatorColor = Color.White,
                        unfocusedIndicatorColor = Color.White,
                    ),
                )
                if (justOpened && !focused && chat.draft.isEmpty()) DrawnCursor()
            }
            Spacer(Modifier.width(8.dp))
            val send = {
                if (chat.draft.isNotBlank()) {
                    keyboard?.hide()
                    focus.clearFocus()
                    justOpened = false
                    chat.send()
                }
            }
            SquareButton(SendIcon, "Send", send)
        }
    }
}

/** Matches the text field's own cursor. Takes no touches, so a tap reaches the field below. */
@Composable
private fun DrawnCursor() {
    var on by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(500)
            on = !on
        }
    }
    if (on) Box(Modifier.padding(start = 16.dp).size(2.dp, 25.dp).background(Color.Black))
}

/** A 40dp outlined box like the Messages send button, inside a full 48dp tap target. */
@Composable
private fun SquareButton(icon: ImageVector, description: String, onClick: () -> Unit) {
    Box(Modifier.size(48.dp).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Box(
            Modifier.size(40.dp).border(2.dp, Color.Black, RoundedCornerShape(11.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, description, Modifier.size(24.dp))
        }
    }
}

@Composable
private fun ActionButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    OutlinedButtonMMD(onClick, modifier.widthIn(min = 80.dp).height(48.dp)) {
        TextMMD(text, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
    }
}
