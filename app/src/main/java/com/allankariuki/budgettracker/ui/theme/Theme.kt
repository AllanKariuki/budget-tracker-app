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

private val Lime = Color(0xFFC6F24E)
private val Ink = Color(0xFF111210)

private val LightTokens = BudgetColors(
    bg = Color(0xFFF3F4EF),
    surface = Color(0xFFFFFFFF),
    surfaceAlt = Color(0xFFE9EBE3),
    ink = Ink,
    inkMuted = Color(0xFF6E7168),
    heroBg = Ink,
    heroFg = Color(0xFFF7F8F3),
    heroMuted = Color(0xFF9EA197),
    accent = Lime,
    onAccent = Ink,
    accent2 = Color(0xFFBDB2F7),
    income = Color(0xFF1F9D63),
    expense = Color(0xFFE5533D),
    warning = Color(0xFFF2A93B),
    navBg = Ink,
    navFg = Color(0xFF9EA197),
    divider = Color(0xFFE2E4DC),
)

private val DarkTokens = BudgetColors(
    bg = Color(0xFF0E0F0D),
    surface = Color(0xFF1A1B18),
    surfaceAlt = Color(0xFF262822),
    ink = Color(0xFFF3F4EF),
    inkMuted = Color(0xFF9A9D93),
    heroBg = Lime,
    heroFg = Ink,
    heroMuted = Color(0xFF4C5A22),
    accent = Lime,
    onAccent = Ink,
    accent2 = Color(0xFFA99BF2),
    income = Color(0xFF4FD08F),
    expense = Color(0xFFFF7A66),
    warning = Color(0xFFF7B955),
    navBg = Color(0xFF1F211C),
    navFg = Color(0xFF8D9086),
    divider = Color(0xFF2A2C26),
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
        lightColorScheme(primary = t.ink, onPrimary = t.bg, background = t.bg, surface = t.surface, onSurface = t.ink, onBackground = t.ink, surfaceVariant = t.surfaceAlt, secondary = t.accent2)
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
