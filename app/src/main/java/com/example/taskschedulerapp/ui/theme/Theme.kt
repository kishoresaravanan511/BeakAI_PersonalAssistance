package com.example.taskschedulerapp.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = PostmanOrange,
    secondary = LightOrange,
    tertiary = ActiveGreen,
    background = PureBlack,
    surface = DarkGrey,
    onPrimary = Color.White,
    onSecondary = Color.White,
    onTertiary = Color.White,
    onBackground = Color.White,
    onSurface = Color.White,
    outline = PostmanOrange,
    surfaceVariant = SurfaceGrey,
    onSurfaceVariant = White70
)

private val LightColorScheme = lightColorScheme(
    primary = PostmanOrange,
    secondary = PostmanDeep,
    tertiary = ActiveGreen,
    background = Color.White,
    surface = Color.White,
    onPrimary = Color.White,
    onSecondary = Color.White,
    onTertiary = Color.White,
    onBackground = Color(0xFF212121),
    onSurface = Color(0xFF212121),
    outline = PostmanOrange,
    surfaceVariant = Color(0xFFFFF3EE),
    onSurfaceVariant = Color(0xFF616161)
)

@Composable
fun TaskSchedulerAppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
