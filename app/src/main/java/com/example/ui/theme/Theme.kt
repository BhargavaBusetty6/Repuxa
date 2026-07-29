package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = MintEmeraldAccent,
    secondary = MintEmeraldDim,
    tertiary = ElegantAmber,
    background = SlateDark900,
    surface = SlateDark800,
    onPrimary = SoftSlateWhite,
    onSecondary = SoftSlateWhite,
    onTertiary = SlateDark900,
    onBackground = SoftSlateWhite,
    onSurface = SoftSlateWhite,
    surfaceVariant = SlateDark700,
    onSurfaceVariant = CarbonTextDim,
    error = LuxuryGold
)

private val LightColorScheme = lightColorScheme(
    primary = PrimaryTealBright,
    secondary = PrimaryTealDim,
    tertiary = ElegantAmber,
    background = MutedBackdrop,
    surface = WhitePrimary,
    onPrimary = SoftSlateWhite,
    onSecondary = SoftSlateWhite,
    onTertiary = WhitePrimary,
    onBackground = CharcoalDark,
    onSurface = CharcoalDark,
    surfaceVariant = BorderAsh,
    onSurfaceVariant = MutedSlateBody,
    error = LuxuryGold
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false, // Set false to prioritize our bespoke Rupexa wealth theme
    content: @Composable () -> Unit,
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
