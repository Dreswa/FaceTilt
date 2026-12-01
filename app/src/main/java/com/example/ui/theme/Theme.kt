package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Immutable
data class FaceTiltSemanticColors(
    val locked: Color,
    val pending: Color,
    val warning: Color,
    val bezelOverlay: Color
)

val LocalFaceTiltColors = staticCompositionLocalOf {
    FaceTiltSemanticColors(
        locked = HorizonMint,
        pending = HorizonAmber,
        warning = HorizonCoral,
        bezelOverlay = Obsidian900
    )
}

private val DarkColorScheme = darkColorScheme(
    primary = HorizonCyan,
    onPrimary = Obsidian950,
    primaryContainer = HorizonCyanContainerDark,
    onPrimaryContainer = HorizonCyanContainerLight,
    secondary = HorizonMint,
    onSecondary = Obsidian950,
    secondaryContainer = Color(0xFF0A3D2A),
    onSecondaryContainer = Color(0xFFA7F5D1),
    tertiary = HorizonAmber,
    onTertiary = Obsidian950,
    background = Obsidian950,
    onBackground = TextPrimaryDark,
    surface = Obsidian900,
    onSurface = TextPrimaryDark,
    surfaceVariant = Obsidian850,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = Obsidian950,
    surfaceContainerLow = Obsidian900,
    surfaceContainer = Obsidian850,
    surfaceContainerHigh = Obsidian800,
    surfaceContainerHighest = Obsidian700,
    outline = Color(0xFF334559),
    outlineVariant = Color(0xFF223040),
    error = HorizonCoral,
    onError = Obsidian950
)

private val LightColorScheme = lightColorScheme(
    primary = HorizonCyanDark,
    onPrimary = Color.White,
    primaryContainer = HorizonCyanContainerLight,
    onPrimaryContainer = Color(0xFF001F28),
    secondary = HorizonMintDark,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFC2F7DE),
    onSecondaryContainer = Color(0xFF002114),
    tertiary = HorizonAmberDark,
    onTertiary = Color.White,
    background = Mist50,
    onBackground = TextPrimaryLight,
    surface = Color.White,
    onSurface = TextPrimaryLight,
    surfaceVariant = Mist100,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Mist50,
    surfaceContainer = Mist100,
    surfaceContainerHigh = Mist200,
    surfaceContainerHighest = Color(0xFFC9D6E3),
    outline = Color(0xFF8FA3B7),
    outlineVariant = Color(0xFFD0DCE7),
    error = HorizonCoralDark,
    onError = Color.White
)

private val FaceTiltShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun FaceTiltTheme(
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

    val semanticColors = if (darkTheme) {
        FaceTiltSemanticColors(
            locked = HorizonMint,
            pending = HorizonAmber,
            warning = HorizonCoral,
            bezelOverlay = Obsidian900.copy(alpha = 0.82f)
        )
    } else {
        FaceTiltSemanticColors(
            locked = HorizonMintDark,
            pending = HorizonAmberDark,
            warning = HorizonCoralDark,
            bezelOverlay = TextPrimaryLight.copy(alpha = 0.78f)
        )
    }

    CompositionLocalProvider(LocalFaceTiltColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = FaceTiltTypography,
            shapes = FaceTiltShapes,
            content = content
        )
    }
}
