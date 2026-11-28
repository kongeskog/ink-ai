package com.kongeskog.inkai

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mudita.mmd.components.buttons.OutlinedButtonMMD
import com.mudita.mmd.components.divider.HorizontalDividerMMD
import androidx.compose.foundation.lazy.LazyColumn
import com.mudita.mmd.components.text.TextMMD

@Composable
fun HistoryScreen(onNew: () -> Unit, onOpen: (Conversation) -> Unit, onDeleted: (Long) -> Unit) {
    var confirming by remember { mutableStateOf<Long?>(null) }
    val all = Store.conversations

    Column(Modifier.fillMaxSize()) {
        AppBar(
            title = {},
            actions = { IconButton(onClick = onNew) { Icon(NewIcon, "New chat", Modifier.size(30.dp)) } },
        )
            NoOverscroll { LazyColumn(Modifier.fillMaxSize()) {
                items(all.size, key = { all[it].id }) { i ->
                    val c = all[i]
                    Row(
                        Modifier.fillMaxWidth().height(72.dp).clickable { onOpen(c) }.padding(start = 16.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // The confirmation swaps inside the row, so no other line moves.
                        if (confirming == c.id) {
                            TextMMD("Delete?", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                            OutlinedButtonMMD({ confirming = null }, Modifier.height(48.dp)) { TextMMD("Keep") }
                            Spacer(Modifier.width(8.dp))
                            OutlinedButtonMMD(
                                {
                                    confirming = null
                                    Store.delete(c.id)
                                    onDeleted(c.id)
                                },
                                Modifier.height(48.dp).padding(end = 12.dp),
                            ) { TextMMD("Delete") }
                        } else {
                            Column(Modifier.weight(1f)) {
                                TextMMD(
                                    c.title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                TextMMD(age(c.updated), style = MaterialTheme.typography.bodySmall)
                            }
                            IconButton(onClick = { confirming = c.id }) { Icon(Icons.Outlined.Delete, "Delete") }
                        }
                    }
                    HorizontalDividerMMD(thickness = 1.dp)
                }
            } }
    }
}
