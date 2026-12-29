package com.lumen.radio.ui.theme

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
import com.lumen.radio.data.ThemeMode

private val Indigo = Color(0xFF3D4DDB)
private val Gold = Color(0xFFE0A84A)
private val Teal = Color(0xFF1F8A84)

private val LightColors = lightColorScheme(
    primary = Indigo,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDDE1FF),
    onPrimaryContainer = Color(0xFF10164A),
    secondary = Teal,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFC8F3EF),
    tertiary = Gold,
    onTertiary = Color(0xFF3A2A00),
    background = Color(0xFFF6F4FF),
    surface = Color(0xFFFBF8FF),
    surfaceVariant = Color(0xFFE4E1F2),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFB8C0FF),
    onPrimary = Color(0xFF1A2270),
    primaryContainer = Color(0xFF2A348F),
    onPrimaryContainer = Color(0xFFDDE1FF),
    secondary = Color(0xFF7ED9D2),
    onSecondary = Color(0xFF003734),
    secondaryContainer = Color(0xFF145E59),
    tertiary = Color(0xFFF0C36A),
    onTertiary = Color(0xFF3F2E00),
    background = Color(0xFF12121A),
    surface = Color(0xFF1A1A24),
    surfaceVariant = Color(0xFF2A2A38),
)

@Composable
fun LumenTheme(
    themeMode: ThemeMode,
    dynamicColor: Boolean,
    content: @Composable () -> Unit,
) {
    val dark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val context = LocalContext.current
    val colors = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        dark -> DarkColors
        else -> LightColors
    }
    MaterialTheme(colorScheme = colors, content = content)
}
