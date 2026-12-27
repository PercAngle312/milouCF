package com.santiifm.milou.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val StoreColorScheme = darkColorScheme(
    primary = Color(0xFF45D6C3),
    onPrimary = Color(0xFF071B19),
    secondary = Color(0xFF78BFD5),
    tertiary = Color(0xFFB7A1F4),
    background = Color(0xFF090D13),
    onBackground = Color(0xFFF4F6F8),
    surface = Color(0xFF101720),
    onSurface = Color(0xFFF4F6F8),
    surfaceVariant = Color(0xFF1A2430),
    onSurfaceVariant = Color(0xFFAAB5C2),
    surfaceContainer = Color(0xFF111923),
    surfaceContainerLow = Color(0xFF131D28),
    surfaceContainerHigh = Color(0xFF202B38)
)

@Composable
fun MilouTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = StoreColorScheme,
        content = content
    )
}
