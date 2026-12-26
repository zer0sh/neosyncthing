package net.syncthing.android.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// ==============================================================================
// COLORES SEMANTICOS DE ESTADO
//
// Fijos por significado (sincronizado, pendiente, error…) en todos los temas, pero
// con variante clara y oscura: los tonos oscuros caian por debajo de 3:1 sobre
// superficies claras. Cumplen 4.5:1 sobre surface, surfaceContainerHigh/Highest y
// sobre su propio tinte al 12-15 % en todos los esquemas de ColorSchemes.kt.
// ==============================================================================

@Immutable
data class SyncStateColors(
    val green: Color,
    val amber: Color,
    val red: Color,
    val gray: Color,
    val blue: Color
)

val LightSyncStateColors = SyncStateColors(
    green = Color(0xFF116329),
    amber = Color(0xFF7D4E00),
    red = Color(0xFFA40E26),
    gray = Color(0xFF4E5761),
    blue = Color(0xFF0550AE)
)

val DarkSyncStateColors = SyncStateColors(
    green = Color(0xFF56D364),
    amber = Color(0xFFE3B341),
    red = Color(0xFFFF8E87),
    gray = Color(0xFFA5ADB7),
    blue = Color(0xFF79C0FF)
)

val LocalSyncStateColors = staticCompositionLocalOf { DarkSyncStateColors }

val SyncStateGreen: Color
    @Composable @ReadOnlyComposable get() = LocalSyncStateColors.current.green

val SyncStateAmber: Color
    @Composable @ReadOnlyComposable get() = LocalSyncStateColors.current.amber

val SyncStateRed: Color
    @Composable @ReadOnlyComposable get() = LocalSyncStateColors.current.red

val SyncStateGray: Color
    @Composable @ReadOnlyComposable get() = LocalSyncStateColors.current.gray

val SyncStateBlue: Color
    @Composable @ReadOnlyComposable get() = LocalSyncStateColors.current.blue

// Alias historicos: ahora resuelven a roles del esquema activo
val SyncTextPrimary: Color
    @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.onSurface

val SyncTextSecondary: Color
    @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.onSurfaceVariant

val SyncTextTertiary: Color
    @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.outline

val SyncSurfaceVariant: Color
    @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.surfaceContainerHigh
