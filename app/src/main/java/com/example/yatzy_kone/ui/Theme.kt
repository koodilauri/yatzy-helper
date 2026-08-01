package com.example.yatzy_kone.ui

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val FeltGreen = Color(0xFF2E6B4F)
private val FeltGreenLight = Color(0xFF7FD1A6)

private val LightColors = lightColorScheme(
    primary = FeltGreen,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFB7F0CE),
    onPrimaryContainer = Color(0xFF00210F),
    secondary = Color(0xFF4E6355),
    tertiary = Color(0xFF8C5000),
    tertiaryContainer = Color(0xFFFFDCBE),
    onTertiaryContainer = Color(0xFF2D1600),
)

private val DarkColors = darkColorScheme(
    primary = FeltGreenLight,
    onPrimary = Color(0xFF003823),
    primaryContainer = Color(0xFF005235),
    onPrimaryContainer = Color(0xFF9BF6C1),
    secondary = Color(0xFFB5CCBB),
    tertiary = Color(0xFFFFB86B),
    tertiaryContainer = Color(0xFF693C00),
    onTertiaryContainer = Color(0xFFFFDCBE),
)

@Composable
fun YatzyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colors = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColors
        else -> LightColors
    }
    MaterialTheme(colorScheme = colors, content = content)
}
