package com.allankariuki.budgettracker.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * All design tokens live here. To match a reference design, change these values only.
 */
@Immutable
data class BudgetColors(
    val bg: Color,
    val surface: Color,
    val surfaceAlt: Color,
    val ink: Color,
    val inkMuted: Color,
    val heroBg: Color,
    val heroBg2: Color,
    val heroFg: Color,
    val heroMuted: Color,
    val accent: Color,
    val onAccent: Color,
    val accent2: Color,
    val income: Color,
    val expense: Color,
    val warning: Color,
    val navBg: Color,
    val navFg: Color,
    val divider: Color,
)

private val LightTokens = BudgetColors(
    bg = Color(0xFFF4F6FC),
    surface = Color(0xFFFFFFFF),
    surfaceAlt = Color(0xFFEBEFF8),
    ink = Color(0xFF0E1A3B),
    inkMuted = Color(0xFF8A92A6),
    heroBg = Color(0xFF4F7CF6),
    heroBg2 = Color(0xFF8EC5E8),
    heroFg = Color(0xFFFFFFFF),
    heroMuted = Color(0xFFE3ECFF),
    accent = Color(0xFF4F7CF6),
    onAccent = Color(0xFFFFFFFF),
    accent2 = Color(0xFFDCE6FF),
    income = Color(0xFF22A06B),
    expense = Color(0xFFE5484D),
    warning = Color(0xFFF2A93B),
    navBg = Color(0xFFFFFFFF),
    navFg = Color(0xFFA3AAB9),
    divider = Color(0xFFE4E8F2),
)

private val DarkTokens = BudgetColors(
    bg = Color(0xFF0B1020),
    surface = Color(0xFF151B2E),
    surfaceAlt = Color(0xFF1F2740),
    ink = Color(0xFFEEF2FF),
    inkMuted = Color(0xFF8E97B0),
    heroBg = Color(0xFF3D63D8),
    heroBg2 = Color(0xFF5C9CC9),
    heroFg = Color(0xFFFFFFFF),
    heroMuted = Color(0xFFD6E2FF),
    accent = Color(0xFF6B92FF),
    onAccent = Color(0xFFFFFFFF),
    accent2 = Color(0xFF2A3760),
    income = Color(0xFF4FD08F),
    expense = Color(0xFFFF6B6F),
    warning = Color(0xFFF7B955),
    navBg = Color(0xFF151B2E),
    navFg = Color(0xFF6F7894),
    divider = Color(0xFF232B44),
)

val LocalBudgetColors = staticCompositionLocalOf { LightTokens }

object BT {
    val colors: BudgetColors @Composable get() = LocalBudgetColors.current
    val cardShape = RoundedCornerShape(28.dp)
    val chipShape = RoundedCornerShape(50)
    val tileShape = RoundedCornerShape(18.dp)
}

private val Sans = FontFamily.SansSerif

private val AppTypography = Typography(
    displayLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 40.sp, letterSpacing = (-1.2).sp),
    displaySmall = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 30.sp, letterSpacing = (-0.8).sp),
    headlineSmall = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, letterSpacing = (-0.4).sp),
    titleLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 18.sp),
    titleMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 15.sp),
    bodyLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Normal, fontSize = 15.sp),
    bodyMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Normal, fontSize = 14.sp),
    bodySmall = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Normal, fontSize = 12.sp),
    labelLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 14.sp),
    labelMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 12.sp),
    labelSmall = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 11.sp),
)

@Composable
fun BudgetTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val t = if (dark) DarkTokens else LightTokens
    val scheme = if (dark) {
        darkColorScheme(primary = t.accent, onPrimary = t.onAccent, background = t.bg, surface = t.surface, onSurface = t.ink, onBackground = t.ink, surfaceVariant = t.surfaceAlt, secondary = t.accent2)
    } else {
        lightColorScheme(primary = t.accent, onPrimary = t.onAccent, background = t.bg, surface = t.surface, onSurface = t.ink, onBackground = t.ink, surfaceVariant = t.surfaceAlt, secondary = t.accent2)
    }
    CompositionLocalProvider(LocalBudgetColors provides t) {
        MaterialTheme(
            colorScheme = scheme,
            typography = AppTypography,
            shapes = Shapes(medium = RoundedCornerShape(18.dp), large = RoundedCornerShape(28.dp)),
            content = content,
        )
    }
}
