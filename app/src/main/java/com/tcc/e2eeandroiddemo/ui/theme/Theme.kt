package com.tcc.e2eeandroiddemo.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

// Custom dark color scheme for security-focused UI
private val E2EEDarkColorScheme = darkColorScheme(
    primary = AccentCyan,
    onPrimary = DeepNavy,
    primaryContainer = SlateBlue,
    onPrimaryContainer = LightSteelBlue,
    secondary = AccentGreen,
    onSecondary = DeepNavy,
    secondaryContainer = MidnightBlue,
    onSecondaryContainer = LightSteelBlue,
    tertiary = AccentOrange,
    onTertiary = DeepNavy,
    tertiaryContainer = SlateBlue,
    onTertiaryContainer = LightSteelBlue,
    error = ErrorRed,
    onError = Color.White,
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = DeepNavy,
    onBackground = LightSteelBlue,
    surface = MidnightBlue,
    onSurface = LightSteelBlue,
    surfaceVariant = SlateBlue,
    onSurfaceVariant = SteelBlue,
    outline = SteelBlue,
    outlineVariant = SlateBlue,
    scrim = Color.Black,
    inverseSurface = LightSteelBlue,
    inverseOnSurface = DeepNavy,
    inversePrimary = SlateBlue
)

// Light scheme (less commonly used for security apps, but available)
private val E2EELightColorScheme = lightColorScheme(
    primary = SlateBlue,
    onPrimary = Color.White,
    primaryContainer = SteelBlue,
    onPrimaryContainer = DeepNavy,
    secondary = AccentGreen,
    onSecondary = DeepNavy,
    secondaryContainer = Color(0xFFD7FFE3),
    onSecondaryContainer = DeepNavy,
    tertiary = AccentOrange,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFDDD1),
    onTertiaryContainer = DeepNavy,
    error = ErrorRed,
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = LightSteelBlue,
    onBackground = DeepNavy,
    surface = Color.White,
    onSurface = DeepNavy,
    surfaceVariant = Color(0xFFE7E0EC),
    onSurfaceVariant = SlateBlue,
    outline = SteelBlue,
    outlineVariant = Color(0xFFCAC4D0),
    scrim = Color.Black,
    inverseSurface = DeepNavy,
    inverseOnSurface = LightSteelBlue,
    inversePrimary = AccentCyan
)

// Legacy color schemes (kept for reference)
private val DarkColorScheme = darkColorScheme(
    primary = Purple80,
    secondary = PurpleGrey80,
    tertiary = Pink80
)

private val LightColorScheme = lightColorScheme(
    primary = Purple40,
    secondary = PurpleGrey40,
    tertiary = Pink40
)

@Composable
fun E2EEAndroidDemoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Dynamic color is available on Android 12+
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        // Use our custom E2EE theme
        darkTheme -> E2EEDarkColorScheme
        else -> E2EELightColorScheme
    }
    
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            // Set status bar and navigation bar colors for consistent dark theme
            @Suppress("DEPRECATION")
            window.statusBarColor = DeepNavy.toArgb()
            @Suppress("DEPRECATION")
            window.navigationBarColor = DeepNavy.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
            WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = false
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
