package com.gayatripatel.accountdashboard.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Light = lightColorScheme(
    primary = Color(0xFF0F5C4C), onPrimary = Color.White,
    primaryContainer = Color(0xFFD3EBE3), onPrimaryContainer = Color(0xFF06392E),
    secondaryContainer = Color(0xFFD3EBE3), onSecondaryContainer = Color(0xFF06392E),
    tertiaryContainer = Color(0xFFFCE9C2), onTertiaryContainer = Color(0xFF4D3500),
    background = Color(0xFFF5F7F5), onBackground = Color(0xFF17201D),
    surface = Color(0xFFF5F7F5), onSurface = Color(0xFF17201D), onSurfaceVariant = Color(0xFF55625D),
    surfaceContainer = Color.White, surfaceContainerHighest = Color.White, outlineVariant = Color(0xFFDCE3DF),
)

private val Dark = darkColorScheme(
    primary = Color(0xFF7FD1BA), onPrimary = Color(0xFF00382D),
    primaryContainer = Color(0xFF13463B), onPrimaryContainer = Color(0xFFCDEFE4),
    secondaryContainer = Color(0xFF13463B), onSecondaryContainer = Color(0xFFCDEFE4),
    tertiaryContainer = Color(0xFF4D3A10), onTertiaryContainer = Color(0xFFFCE9C2),
    background = Color(0xFF101614), onBackground = Color(0xFFE3EAE7),
    surface = Color(0xFF101614), onSurface = Color(0xFFE3EAE7), onSurfaceVariant = Color(0xFFA5B3AD),
    surfaceContainer = Color(0xFF1A2320), surfaceContainerHighest = Color(0xFF1A2320), outlineVariant = Color(0xFF2E3A35),
)

@Composable
fun DashboardTheme(dark: Boolean, content: @Composable () -> Unit) =
    MaterialTheme(colorScheme = if (dark) Dark else Light, content = content)
