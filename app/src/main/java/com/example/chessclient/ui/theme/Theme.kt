package com.example.chessclient.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable

private val Light = lightColorScheme(primary = androidx.compose.ui.graphics.Color(0xFF6B4F2E))
private val Dark = darkColorScheme(primary = androidx.compose.ui.graphics.Color(0xFFD4A96A))

@Composable
fun ChessTheme(dark: Boolean? = null, content: @Composable () -> Unit) {
    val d = dark ?: isSystemInDarkTheme()
    MaterialTheme(colorScheme = if (d) Dark else Light, content = content)
}