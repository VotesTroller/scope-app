package com.scope.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object ScopeColors {
    val Background = Color(0xFF03050C)      // Deep obsidian base for Liquid Glass refraction
    val Surface = Color(0xFF1A1B24)         // Tinted glass base
    val SurfaceModal = Color(0xFF1C1C26)    // Cloud/modal glass base
    val SurfaceVariant = Color(0xFF232530)  // Secondary glass surface

    // OpenBlast iOS 26 Liquid Glass Material Tokens (Dark Appearance)
    val GlassMaterialBg = Color(0xFF262628).copy(alpha = 0.52f)
    val GlassMaterialBgStrong = Color(0xFF1E1F28).copy(alpha = 0.72f)
    val GlassMaterialBgSubtle = Color(0xFF262628).copy(alpha = 0.34f)
    val GlassShadow = Color(0xFF000000).copy(alpha = 0.55f)
    val GlassRimTopLeft = Color(0x99FFFFFF)       // #fff9 primary specular lip
    val GlassRimBottomRight = Color(0x4DFFFFFF)   // #ffffff4d secondary bounce rim
    val GlassRimOuterHairline = Color(0x33000000) // Dark outer meniscus hairline
    val GlassInnerGlow = Color(0x14FFFFFF)        // #ffffff12 inner volume thickness glow
    val GlassTopWash = Color(0x1AFFFFFF)          // #ffffff1a top specular sheen
    val GlassPrismRose = Color(0x44FF7AA8)        // Subtle chromatic dispersion edge (R)
    val GlassPrismMint = Color(0x3D6BFFCF)        // Subtle chromatic dispersion edge (G)
    val GlassPrismBlue = Color(0x4475B2FF)        // Subtle chromatic dispersion edge (B)

    val Slate700 = Color(0xFF334155)
    val Slate600 = Color(0xFF475569)
    val Slate500 = Color(0xFF64748B)
    val Slate400 = Color(0xFF94A3B8)
    val Slate300 = Color(0xFFCBD5E1)
    val Slate200 = Color(0xFFE2E8F0)
    val Slate100 = Color(0xFFF1F5F9)
    val Slate50 = Color(0xFFF8FAFC)

    val Indigo600 = Color(0xFF4F46E5)
    val Indigo500 = Color(0xFF6366F1)
    val Indigo400 = Color(0xFF818CF8)
    val Indigo300 = Color(0xFFA5B4FC)
    val Indigo200 = Color(0xFFC7D2FE)

    val Emerald500 = Color(0xFF10B981)
    val Emerald400 = Color(0xFF34D399)
    val Emerald300 = Color(0xFF6EE7B7)
    val Green500 = Color(0xFF22C55E)
    val Green400 = Color(0xFF4ADE80)
    val Green300 = Color(0xFF86EFAC)

    val Yellow500 = Color(0xFFEAB308)
    val Yellow400 = Color(0xFFFACC15)
    val Yellow300 = Color(0xFFFDE047)
    val Amber700 = Color(0xFFB45309)
    val Amber600 = Color(0xFFD97706)
    val Amber500 = Color(0xFFF59E0B)
    val Amber400 = Color(0xFFFBBF24)
    val Amber200 = Color(0xFFFDE68A)

    val Red500 = Color(0xFFEF4444)
    val Red400 = Color(0xFFF87171)
    val Red300 = Color(0xFFFCA5A5)
    val Orange500 = Color(0xFFF97316)
    val Orange400 = Color(0xFFFB923C)
    val Blue500 = Color(0xFF3B82F6)
    val Blue400 = Color(0xFF60A5FA)
    val Purple600 = Color(0xFF9333EA)
    val Purple500 = Color(0xFFA855F7)
    val Purple400 = Color(0xFFC084FC)
    val Cyan400 = Color(0xFF22D3EE)
    val Cyan100 = Color(0xFFCFFAFE)
    val Pink500 = Color(0xFFEC4899)
    val PureBlack = Color(0xFF000000)
}

private val ScopeDarkScheme = darkColorScheme(
    primary = ScopeColors.Indigo600,
    onPrimary = Color.White,
    primaryContainer = ScopeColors.Indigo500.copy(alpha = 0.22f),
    onPrimaryContainer = ScopeColors.Indigo200,
    secondary = ScopeColors.Slate500,
    onSecondary = Color.White,
    background = ScopeColors.Background,
    onBackground = ScopeColors.Slate50,
    surface = ScopeColors.Surface,
    onSurface = ScopeColors.Slate50,
    surfaceVariant = ScopeColors.SurfaceVariant,
    onSurfaceVariant = ScopeColors.Slate400,
    error = ScopeColors.Red500,
    onError = Color.White,
    outline = ScopeColors.Slate700
)

@Composable
fun ScopeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ScopeDarkScheme,
        content = content
    )
}
