package com.kongeskog.inkai

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mudita.mmd.components.divider.HorizontalDividerMMD
import androidx.compose.foundation.lazy.LazyColumn
import com.mudita.mmd.components.radio_button.RadioButtonMMD
import com.mudita.mmd.components.switcher.SwitchMMD
import com.mudita.mmd.components.text.TextMMD

@Composable
fun ModelScreen(onBack: () -> Unit, onKey: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        AppBar(title = {}, onBack = onBack)
        Row(
            Modifier.fillMaxWidth().height(72.dp).clickable { Store.toggleWebSearch() }.padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextMMD("Web search", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, maxLines = 1)
            SwitchMMD(checked = Store.webSearch, onCheckedChange = { Store.toggleWebSearch() })
        }
        HorizontalDividerMMD(thickness = 1.dp)
        Row(
            Modifier.fillMaxWidth().height(72.dp).clickable(onClick = onKey).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextMMD("API key", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, maxLines = 1)
            // Says only whether there is one; the key itself is never shown outside its own page.
            TextMMD(if (Store.key.isBlank()) "Not set" else "Set", style = MaterialTheme.typography.bodyLarge, maxLines = 1)
        }
        HorizontalDividerMMD()
        // Equal rows, dragged like the message list, so lines land in the same places.
        NoOverscroll { LazyColumn(Modifier.fillMaxSize()) {
            items(MODELS.size, key = { MODELS[it].id }) { i ->
                val m = MODELS[i]
                Row(
                    Modifier.fillMaxWidth().height(72.dp).clickable { Store.selectModel(m.id) }.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButtonMMD(selected = Store.model == m.id, onClick = { Store.selectModel(m.id) })
                    Spacer(Modifier.width(8.dp))
                    Column {
                        TextMMD(m.name, style = MaterialTheme.typography.bodyLarge, maxLines = 1)
                        TextMMD(m.note, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                    }
                }
                HorizontalDividerMMD(thickness = 1.dp)
            }
        } }
    }
}
