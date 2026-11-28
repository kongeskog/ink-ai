package com.kongeskog.inkai

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mudita.mmd.components.divider.HorizontalDividerMMD
import com.mudita.mmd.components.text.TextMMD

/** Age in the Messages app's style, such as "8 min". Computed on draw; it never ticks. */
fun age(epochMillis: Long): String {
    val m = ((System.currentTimeMillis() - epochMillis) / 60_000).coerceAtLeast(0)
    return when {
        m < 1 -> "now"
        m < 60 -> "$m min"
        m < 1440 -> "${m / 60} h"
        else -> "${m / 1440} d"
    }
}

private fun lineIcon(name: String, draw: PathBuilder.() -> Unit): ImageVector =
    ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)
        .path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathBuilder = draw,
        )
        .build()

/** Open outlines, matching the icons in Mudita's Messages app. */
val MoreIcon = lineIcon("More") {
    listOf(3f, 10f, 17f).forEach { x ->
        moveTo(x, 12f)
        arcToRelative(2f, 2f, 0f, true, true, 4f, 0f)
        arcToRelative(2f, 2f, 0f, true, true, -4f, 0f)
        close()
    }
}

val SendIcon = lineIcon("Send") {
    moveTo(3f, 4f)
    lineTo(21f, 12f)
    lineTo(3f, 20f)
    lineTo(6f, 12f)
    close()
    moveTo(6f, 12f)
    lineTo(13f, 12f)
}

val StopIcon = lineIcon("Stop") {
    moveTo(7f, 7f)
    lineTo(17f, 7f)
    lineTo(17f, 17f)
    lineTo(7f, 17f)
    close()
}

val SettingsIcon = lineIcon("Settings") {
    listOf(6f to 15f, 12f to 7f, 18f to 13f).forEach { (y, knob) ->
        moveTo(3f, y)
        lineTo(knob - 2f, y)
        moveTo(knob + 2f, y)
        lineTo(21f, y)
        moveTo(knob - 2f, y)
        arcToRelative(2f, 2f, 0f, true, true, 4f, 0f)
        arcToRelative(2f, 2f, 0f, true, true, -4f, 0f)
        close()
    }
}

val NewIcon = lineIcon("New") {
    moveTo(12f, 5f)
    lineTo(12f, 19f)
    moveTo(5f, 12f)
    lineTo(19f, 12f)
}

/** Built by hand to match Messages: its heavy line and large bold title. */
@Composable
fun AppBar(
    title: @Composable () -> Unit,
    onBack: (() -> Unit)? = null,
    actions: @Composable () -> Unit = {},
) {
    Row(
        Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back", Modifier.size(30.dp))
            }
            Spacer(Modifier.width(4.dp))
        } else {
            Spacer(Modifier.width(12.dp))
        }
        Box(Modifier.weight(1f)) { title() }
        actions()
    }
    HorizontalDividerMMD()
}

/** The bold screen or conversation title. */
@Composable
fun BarTitle(text: String) {
    TextMMD(
        text,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}