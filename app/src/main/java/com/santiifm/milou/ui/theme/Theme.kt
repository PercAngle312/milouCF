package com.santiifm.milou.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val StoreColorScheme = darkColorScheme(
    primary = Color(0xFF40EBDC),
    onPrimary = Color(0xFF071B19),
    secondary = Color(0xFF78BFD5),
    tertiary = Color(0xFFF3B38F),
    background = Color(0xFF0D1019),
    onBackground = Color(0xFFF4F6F8),
    surface = Color(0xFF141927),
    onSurface = Color(0xFFF4F6F8),
    surfaceVariant = Color(0xFF21283A),
    onSurfaceVariant = Color(0xFFAAB5C2),
    surfaceContainer = Color(0xFF181F2D),
    surfaceContainerLow = Color(0xFF171D2B),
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
