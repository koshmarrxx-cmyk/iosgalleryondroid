package com.example.iosgallery.ui.theme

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

private val LightColors = lightColorScheme(
    primary = IosBlue,
    onPrimary = Color.White,
    background = Color.White,
    onBackground = Color.Black,
    surface = Color.White,
    onSurface = Color.Black,
    surfaceVariant = IosGroupedLight,
    onSurfaceVariant = IosSecondaryLabelLight,
    surfaceContainerLow = IosGroupedLight,
    outlineVariant = IosSeparatorLight,
    error = IosRed,
)

private val DarkColors = darkColorScheme(
    primary = IosBlueDark,
    onPrimary = Color.White,
    background = Color.Black,
    onBackground = Color.White,
    surface = Color.Black,
    onSurface = Color.White,
    surfaceVariant = IosGroupedDark,
    onSurfaceVariant = IosSecondaryLabelDark,
    surfaceContainerLow = IosGroupedDark,
    outlineVariant = IosSeparatorDark,
    error = IosRedDark,
)

@Composable
fun IosGalleryTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val base = if (darkTheme) DarkColors else LightColors
    val scheme = if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val context = LocalContext.current
        val dynamic = if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        // Акцент берём из обоев (Material You), а фоны и подписи оставляем «iOS-чистыми»
        base.copy(primary = dynamic.primary)
    } else {
        base
    }
    MaterialTheme(colorScheme = scheme, typography = IosTypography, content = content)
}
