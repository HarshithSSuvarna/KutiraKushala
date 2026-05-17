package com.kutirakushala.marketplace.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

@Composable
fun KutiraTheme(content: @Composable () -> Unit) {
    val scheme = darkColorScheme(
        primary = NeonBlue,
        secondary = NeonPurple,
        tertiary = NeonCyan,
        background = DarkBg,
        surface = Color(0xFF161B22),
        onPrimary = Color.White,
        onBackground = Color.White,
        onSurface = Color.White
    )

    MaterialTheme(
        colorScheme = scheme,
        typography = Typography,
        content = content
    )
}
