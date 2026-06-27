package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = DefaultPrimary,
    secondary = DefaultSecondary,
    background = DeepSlateDark,
    surface = DeepSlateSurface,
    onPrimary = Color.White,
    onSecondary = Color.White,
    onBackground = Color(0xFFF1F5F9), // Slate 100
    onSurface = Color(0xFFF1F5F9),
    outline = DeepSlateBorder
)

private val LightColorScheme = lightColorScheme(
    primary = DefaultPrimary,
    secondary = DefaultPrimaryLight,
    background = SoftLightBg,
    surface = SoftLightSurface,
    onPrimary = Color.White,
    onSecondary = Color.White,
    onBackground = Color(0xFF0F172A), // Slate 900
    onSurface = Color(0xFF0F172A),
    outline = SoftLightBorder
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    customPrimaryHex: String? = null,
    content: @Composable () -> Unit
) {
    // Dynamically adjust color palette based on customized brand color
    val parsedPrimary = try {
        if (customPrimaryHex != null && customPrimaryHex.startsWith("#")) {
            Color(android.graphics.Color.parseColor(customPrimaryHex))
        } else {
            DefaultPrimary
        }
    } catch (e: Exception) {
        DefaultPrimary
    }

    val colorScheme = if (darkTheme) {
        DarkColorScheme.copy(
            primary = parsedPrimary,
            secondary = parsedPrimary.copy(alpha = 0.8f)
        )
    } else {
        LightColorScheme.copy(
            primary = parsedPrimary,
            secondary = parsedPrimary.copy(alpha = 0.8f)
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
