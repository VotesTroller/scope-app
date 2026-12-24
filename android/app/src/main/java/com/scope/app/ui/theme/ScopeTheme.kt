package com.scope.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object ScopeColors {
    val Background = Color(0xFF020617)      // slate-950
    val Surface = Color(0xFF0F172A)         // slate-900
    val SurfaceModal = Color(0xFF1E1E2E)    // cloud modal surface
    val SurfaceVariant = Color(0xFF1E293B)  // slate-800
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
    primaryContainer = ScopeColors.Indigo500.copy(alpha = 0.2f),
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
