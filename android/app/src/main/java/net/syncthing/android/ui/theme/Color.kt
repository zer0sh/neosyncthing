package net.syncthing.android.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color

// ==============================================================================
// BASE TOKENS
// ==============================================================================
val SyncSurface = Color(0xFF111318)
val SyncSurfaceVariant = Color(0xFF1D2024)
val SyncCardBorder = Color(0xFF242424)
val SyncPrimary = Color(0xFF2979FF)
val SyncOnPrimary = Color(0xFFFFFFFF)

// Hero Card Tokens
val SyncHeroContainer = Color(0xFF17365D)
val SyncHeroBorder = Color(0xFF224E85)
val SyncHeroProgressTrack = Color(0xFF234975)

// Semantic State Tokens
val SyncStateGreen = Color(0xFF2EA043)
val SyncStateBlue = Color(0xFF388BFD)
val SyncStateAmber = Color(0xFFD29922)
val SyncStateGray = Color(0xFF7D8590)
val SyncStateRed = Color(0xFFF85149)

// Text and Icon Tokens
val SyncTextPrimary = Color(0xFFF0F6FC)
val SyncTextSecondary = Color(0xFF8B949E)
val SyncTextTertiary = Color(0xFF6E7681)

// Navigation Tokens
val SyncNavBackground = Color(0xFF111318)
val SyncNavIndicator = Color(0xFF234975)
val SyncNavSelectedIcon = Color(0xFF58A6FF)
val SyncNavUnselectedIcon = Color(0xFF8B949E)

// Container Squircle Icons
val SyncIconContainerBlue = Color(0xFF1C2D42)
val SyncIconContainerRed = Color(0xFF381F24)
val SyncIconContainerAmber = Color(0xFF382D1F)
val SyncIconContainerDefault = Color(0xFF24292F)

// ==============================================================================
// PALETAS MATERIAL DESIGN 3 PROFUNDAMENTE DIFERENCIADAS
// ==============================================================================

// 1. AMOLED Puro (Negro absoluto #000000 real para pantallas OLED con acentos azul electrico)
val AmoledColorScheme = darkColorScheme(
    primary = Color(0xFF2979FF),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF0039CB),
    onPrimaryContainer = Color(0xFFE3F2FD),
    secondary = Color(0xFF448AFF),
    onSecondary = Color(0xFF000000),
    secondaryContainer = Color(0xFF102A45),
    onSecondaryContainer = Color(0xFF82B1FF),
    surface = Color(0xFF000000),
    onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFF0D0D0D),
    onSurfaceVariant = Color(0xFFA0A0A0),
    surfaceContainer = Color(0xFF080808),
    surfaceContainerHigh = Color(0xFF121212),
    surfaceContainerHighest = Color(0xFF1C1C1C),
    surfaceContainerLow = Color(0xFF040404),
    surfaceContainerLowest = Color(0xFF000000),
    background = Color(0xFF000000),
    onBackground = Color(0xFFFFFFFF),
    outline = Color(0xFF282828),
    outlineVariant = Color(0xFF1A1A1A)
)

// 2. Midnight Indigo (Azul medianoche profundo y refinado)
val IndigoColorScheme = darkColorScheme(
    primary = Color(0xFF818CF8),
    onPrimary = Color(0xFF0F172A),
    primaryContainer = Color(0xFF312E81),
    onPrimaryContainer = Color(0xFFEEF2FF),
    secondary = Color(0xFFA5B4FC),
    onSecondary = Color(0xFF1E1B4B),
    secondaryContainer = Color(0xFF23255C),
    onSecondaryContainer = Color(0xFFC7D2FE),
    surface = Color(0xFF0B1120),
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF151E34),
    onSurfaceVariant = Color(0xFF94A3B8),
    surfaceContainer = Color(0xFF10192D),
    surfaceContainerHigh = Color(0xFF182440),
    surfaceContainerHighest = Color(0xFF202F54),
    surfaceContainerLow = Color(0xFF080D1A),
    surfaceContainerLowest = Color(0xFF050812),
    background = Color(0xFF070B16),
    onBackground = Color(0xFFF8FAFC),
    outline = Color(0xFF2E3D66),
    outlineVariant = Color(0xFF4338CA)
)

// 3. Emerald Forest (Verde bosque sereno de alta distincion)
val EmeraldColorScheme = darkColorScheme(
    primary = Color(0xFF10B981),
    onPrimary = Color(0xFF022C1D),
    primaryContainer = Color(0xFF065F46),
    onPrimaryContainer = Color(0xFFECFDF5),
    secondary = Color(0xFF34D399),
    onSecondary = Color(0xFF064E3B),
    secondaryContainer = Color(0xFF0D3B2C),
    onSecondaryContainer = Color(0xFFA7F3D0),
    surface = Color(0xFF061811),
    onSurface = Color(0xFFF0FDF4),
    surfaceVariant = Color(0xFF0D281E),
    onSurfaceVariant = Color(0xFF86EFAC),
    surfaceContainer = Color(0xFF092117),
    surfaceContainerHigh = Color(0xFF103325),
    surfaceContainerHighest = Color(0xFF174433),
    surfaceContainerLow = Color(0xFF04120D),
    surfaceContainerLowest = Color(0xFF020B08),
    background = Color(0xFF03100B),
    onBackground = Color(0xFFF0FDF4),
    outline = Color(0xFF1D5440),
    outlineVariant = Color(0xFF059669)
)

// 4. Cyber Violet (Púrpura espacial y cyberpunk con alto contraste)
val VioletColorScheme = darkColorScheme(
    primary = Color(0xFFC084FC),
    onPrimary = Color(0xFF3B0764),
    primaryContainer = Color(0xFF581C87),
    onPrimaryContainer = Color(0xFFFAF5FF),
    secondary = Color(0xFFD8B4FE),
    onSecondary = Color(0xFF4C1D95),
    secondaryContainer = Color(0xFF3B1863),
    onSecondaryContainer = Color(0xFFE9D5FF),
    surface = Color(0xFF130922),
    onSurface = Color(0xFFFAF5FF),
    surfaceVariant = Color(0xFF201037),
    onSurfaceVariant = Color(0xFFD8B4FE),
    surfaceContainer = Color(0xFF190C2C),
    surfaceContainerHigh = Color(0xFF24123E),
    surfaceContainerHighest = Color(0xFF311953),
    surfaceContainerLow = Color(0xFF0D0618),
    surfaceContainerLowest = Color(0xFF080310),
    background = Color(0xFF0C0516),
    onBackground = Color(0xFFFAF5FF),
    outline = Color(0xFF4C277D),
    outlineVariant = Color(0xFF7E22CE)
)
