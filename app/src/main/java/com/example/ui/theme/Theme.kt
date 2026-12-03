package com.example.ui.theme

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

private val DarkColorScheme = darkColorScheme(
    primary = NavTeal,
    onPrimary = Color.White,
    primaryContainer = NavTealDark,
    onPrimaryContainer = Color.White,
    secondary = NavCyan,
    onSecondary = NavNavy,
    background = NavNavy,
    onBackground = OnDarkPrimary,
    surface = NavSlate,
    onSurface = OnDarkPrimary,
    surfaceVariant = NavSlateLight,
    onSurfaceVariant = OnDarkSecondary,
    error = TrafficRed
)

private val LightColorScheme = lightColorScheme(
    primary = NavTeal,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCCFBF1),
    onPrimaryContainer = Color(0xFF0F766E),
    secondary = RouteBlue,
    onSecondary = Color.White,
    background = SurfaceLight,
    onBackground = OnLightPrimary,
    surface = SurfaceCardLight,
    onSurface = OnLightPrimary,
    surfaceVariant = SurfaceMutedLight,
    onSurfaceVariant = OnLightSecondary,
    error = TrafficRed
)

@Composable
fun RastaNavTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
