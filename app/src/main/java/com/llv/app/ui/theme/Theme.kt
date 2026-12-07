package com.llv.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Blue40 = Color(0xFF1565C0)
private val Blue80 = Color(0xFF90CAF9)
private val BlueGrey40 = Color(0xFF546E7A)
private val BlueGrey80 = Color(0xFFB0BEC5)
private val Teal40 = Color(0xFF00695C)
private val Teal80 = Color(0xFF80CBC4)

private val LightColors = lightColorScheme(
    primary = Blue40,
    secondary = Teal40,
    tertiary = BlueGrey40
)

private val DarkColors = darkColorScheme(
    primary = Blue80,
    secondary = Teal80,
    tertiary = BlueGrey80
)

@Composable
fun LLVTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
