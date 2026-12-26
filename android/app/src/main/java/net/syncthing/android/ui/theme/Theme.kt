package net.syncthing.android.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext

/** OLED es siempre oscuro; el resto sigue el modo del sistema. */
fun AppTheme.isDark(systemDark: Boolean): Boolean = this == AppTheme.AMOLED || systemDark

@Composable
fun AppTheme.colorScheme(systemDark: Boolean = isSystemInDarkTheme()): ColorScheme {
    val dark = isDark(systemDark)
    return when (this) {
        AppTheme.DYNAMIC -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val context = LocalContext.current
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        } else {
            // Sin Material You (< Android 12): azul de sistema estilo Pixel
            if (dark) PixelDarkColorScheme else PixelLightColorScheme
        }
        AppTheme.AMOLED -> OledColorScheme
        AppTheme.TERRACOTTA -> if (dark) TerracottaDarkColorScheme else TerracottaLightColorScheme
        AppTheme.LAVENDER -> if (dark) LavenderDarkColorScheme else LavenderLightColorScheme
        AppTheme.SAGE -> if (dark) SageDarkColorScheme else SageLightColorScheme
        AppTheme.GRAPHITE -> if (dark) GraphiteDarkColorScheme else GraphiteLightColorScheme
    }
}

/** Muestras para los selectores de tema: lienzo, acento principal y acento terciario. */
@Composable
fun AppTheme.previewColors(): List<Color> = colorScheme().let { listOf(it.surface, it.primary, it.tertiary) }

@Composable
fun NeoSyncthingTheme(
    selectedTheme: AppTheme? = null,
    content: @Composable () -> Unit
) {
    val currentThemeFromManager by ThemeManager.currentTheme.collectAsState()
    val colorScheme = (selectedTheme ?: currentThemeFromManager).colorScheme()
    // Material You puede ser claro u oscuro: se decide por la superficie real
    val stateColors = if (colorScheme.surface.luminance() > 0.5f) LightSyncStateColors else DarkSyncStateColors

    CompositionLocalProvider(LocalSyncStateColors provides stateColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}

// Alias de compatibilidad
@Composable
fun SyncthingTheme(
    content: @Composable () -> Unit
) {
    NeoSyncthingTheme(content = content)
}
