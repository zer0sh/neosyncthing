package net.syncthing.android.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val SyncFlowColorScheme = darkColorScheme(
    primary = SyncPrimary,
    onPrimary = SyncOnPrimary,
    primaryContainer = SyncHeroContainer,
    onPrimaryContainer = SyncTextPrimary,
    surface = SyncSurface,
    onSurface = SyncTextPrimary,
    surfaceVariant = SyncSurfaceVariant,
    onSurfaceVariant = SyncTextSecondary,
    background = SyncSurface,
    onBackground = SyncTextPrimary,
    outline = SyncCardBorder,
    outlineVariant = SyncHeroBorder,
)

@Composable
fun SyncthingTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = SyncFlowColorScheme,
        typography = Typography,
        content = content
    )
}
