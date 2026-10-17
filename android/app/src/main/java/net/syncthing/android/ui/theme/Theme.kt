package net.syncthing.android.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext

@Composable
fun NeoSyncthingTheme(
    selectedTheme: AppTheme? = null,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val currentThemeFromManager by ThemeManager.currentTheme.collectAsState()
    val activeTheme = selectedTheme ?: currentThemeFromManager
    val isDark = isSystemInDarkTheme()

    val colorScheme: ColorScheme = when (activeTheme) {
        AppTheme.DYNAMIC -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            } else {
                AmoledColorScheme
            }
        }
        AppTheme.AMOLED -> AmoledColorScheme
        AppTheme.INDIGO -> IndigoColorScheme
        AppTheme.EMERALD -> EmeraldColorScheme
        AppTheme.VIOLET -> VioletColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}

// Alias de compatibilidad
@Composable
fun SyncthingTheme(
    content: @Composable () -> Unit
) {
    NeoSyncthingTheme(content = content)
}
