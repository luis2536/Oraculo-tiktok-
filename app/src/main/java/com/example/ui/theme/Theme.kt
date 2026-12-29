package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MyApplicationTheme(
    accentPrimary: Color = NeonPurple,
    accentSecondary: Color = NeonCyan,
    accentTertiary: Color = CyberGold,
    content: @Composable () -> Unit,
) {
    val colorScheme = darkColorScheme(
        primary = accentPrimary,
        secondary = accentSecondary,
        tertiary = accentTertiary,
        background = DarkBackground,
        surface = SurfaceElevated,
        surfaceVariant = SurfaceGlass,
        onPrimary = VoidBlack,
        onSecondary = VoidBlack,
        onTertiary = VoidBlack,
        onBackground = TextWhite,
        onSurface = TextWhite,
        onSurfaceVariant = TextMuted,
        outline = BorderSubtle,
        error = StatusOffline
    )

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = AppShapes,
        content = content
    )
}
