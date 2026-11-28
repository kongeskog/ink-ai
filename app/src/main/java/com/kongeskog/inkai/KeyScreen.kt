package com.kongeskog.inkai

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.mudita.mmd.components.buttons.OutlinedButtonMMD
import com.mudita.mmd.components.text.TextMMD
import com.mudita.mmd.components.text_field.TextFieldMMD

/**
 * Where the OpenRouter key is typed or pasted. It shows only a key entered here, never one the build came
 * with. Saving an empty field goes back to the built-in key, if there is one.
 */
@Composable
fun KeyScreen(onBack: () -> Unit) {
    var value by remember { mutableStateOf(Store.apiKey) }
    Column(Modifier.fillMaxSize()) {
        AppBar(title = { TextMMD("API key", style = MaterialTheme.typography.titleLarge, maxLines = 1) }, onBack = onBack)
        Column(Modifier.padding(16.dp)) {
            TextFieldMMD(
                value = value,
                onValueChange = { value = it },
                modifier = Modifier.fillMaxWidth(),
                textStyle = MaterialTheme.typography.bodyLarge,
                placeholder = { TextMMD("sk-or-…", style = MaterialTheme.typography.bodyLarge) },
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None, autoCorrectEnabled = false,
                    keyboardType = KeyboardType.Password, imeAction = ImeAction.Done,
                ),
                maxLines = 3,
            )
            Spacer(Modifier.height(24.dp))
            OutlinedButtonMMD(
                onClick = {
                    Store.saveApiKey(value)
                    onBack()
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
            ) { TextMMD("Save", style = MaterialTheme.typography.bodyLarge) }
        }
    }
}
