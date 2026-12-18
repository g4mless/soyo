package io.github.g4mless.soyo.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val SoyoGreen = Color(0xFF1E7A6B)
private val SoyoGreenDark = Color(0xFF57B8A2)

private val LightColors = lightColorScheme(
    primary = SoyoGreen,
    background = Color(0xFFFBFCFB),
    surface = Color(0xFFFBFCFB)
)

private val DarkColors = darkColorScheme(
    primary = SoyoGreenDark,
    background = Color(0xFF101312),
    surface = Color(0xFF101312)
)

@Composable
fun SoyoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
