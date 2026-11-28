package com.kongeskog.inkai

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

/** No overscroll stretch on plain lists, as in Kalmer. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NoOverscroll(content: @Composable () -> Unit) =
    CompositionLocalProvider(LocalOverscrollConfiguration provides null, content = content)
