package net.syncthing.android.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color

// ==============================================================================
// BASE TOKENS (NEOSYNCTHING AMOLED PREDETERMINADO)
// ==============================================================================
val SyncSurface = Color(0xFF111318)
val SyncSurfaceVariant = Color(0xFF1D2024)
val SyncCardBorder = Color(0xFF2C3036)
val SyncPrimary = Color(0xFF388BFD)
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
// PALETAS MATERIAL DESIGN 3 POR PRESET
// ==============================================================================

// 1. AMOLED Neutro (Negro OLED puro)
val AmoledColorScheme = darkColorScheme(
    primary = Color(0xFF388BFD),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF17365D),
    onPrimaryContainer = Color(0xFFF0F6FC),
    surface = Color(0xFF111318),
    onSurface = Color(0xFFF0F6FC),
    surfaceVariant = Color(0xFF1D2024),
    onSurfaceVariant = Color(0xFF8B949E),
    background = Color(0xFF111318),
    onBackground = Color(0xFFF0F6FC),
    outline = Color(0xFF2C3036),
    outlineVariant = Color(0xFF224E85)
)

// 2. Midnight Indigo (Azul medianoche elegante)
val IndigoColorScheme = darkColorScheme(
    primary = Color(0xFF818CF8),
    onPrimary = Color(0xFF0F172A),
    primaryContainer = Color(0xFF312E81),
    onPrimaryContainer = Color(0xFFEEF2FF),
    surface = Color(0xFF0F172A),
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF1E293B),
    onSurfaceVariant = Color(0xFF94A3B8),
    background = Color(0xFF0A0F1D),
    onBackground = Color(0xFFF8FAFC),
    outline = Color(0xFF334155),
    outlineVariant = Color(0xFF4338CA)
)

// 3. Emerald Forest (Verde bosque sereno)
val EmeraldColorScheme = darkColorScheme(
    primary = Color(0xFF34D399),
    onPrimary = Color(0xFF064E3B),
    primaryContainer = Color(0xFF065F46),
    onPrimaryContainer = Color(0xFFECFDF5),
    surface = Color(0xFF0A1F18),
    onSurface = Color(0xFFF0FDF4),
    surfaceVariant = Color(0xFF122C23),
    onSurfaceVariant = Color(0xFF86EFAC),
    background = Color(0xFF071712),
    onBackground = Color(0xFFF0FDF4),
    outline = Color(0xFF1E3E33),
    outlineVariant = Color(0xFF059669)
)

// 4. Cyber Violet (Estetica neon espacial)
val VioletColorScheme = darkColorScheme(
    primary = Color(0xFFC084FC),
    onPrimary = Color(0xFF3B0764),
    primaryContainer = Color(0xFF581C87),
    onPrimaryContainer = Color(0xFFFAF5FF),
    surface = Color(0xFF181024),
    onSurface = Color(0xFFFAF5FF),
    surfaceVariant = Color(0xFF251A38),
    onSurfaceVariant = Color(0xFFD8B4FE),
    background = Color(0xFF110A1A),
    onBackground = Color(0xFFFAF5FF),
    outline = Color(0xFF3B2D54),
    outlineVariant = Color(0xFF7E22CE)
)
