package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class AppPalette(
    val isDark: Boolean,
    val bgTop: Color,
    val bgBottom: Color,
    val cardTop: Color,
    val cardBottom: Color,
    val cardElevated: Color,
    val cardBorder: Color,
    val glassSpecular: Color,
    val glassSheen: Color,
    val modalBgTop: Color,
    val modalBgBottom: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val divider: Color,
    val navBar: Color,
    val income: Color,
    val expense: Color,
    val savings: Color,
    val spending: Color,
    val debt: Color
)

val DarkAppPalette = AppPalette(
    isDark = true,
    bgTop = Color(0xFF091233),
    bgBottom = DeepNavy,
    cardTop = Color(0xCC162558),
    cardBottom = Color(0xD90D173C),
    cardElevated = ElevatedNavy,
    cardBorder = Color.White.copy(alpha = 0.20f),
    glassSpecular = Color.White.copy(alpha = 0.34f),
    glassSheen = Color.White.copy(alpha = 0.08f),
    modalBgTop = Color(0xF0152459),
    modalBgBottom = Color(0xF50B1435),
    textPrimary = TextPrimaryDark,
    textSecondary = TextSecondaryDark,
    textMuted = TextMutedDark,
    divider = DividerSubtleDark,
    navBar = Color(0xEE0A1230),
    income = IncomeGreenBright,
    expense = ExpenseRedBright,
    savings = SavingsBlueBright,
    spending = SpendingOrangeBright,
    debt = DebtPurpleBright
)

val LightAppPalette = AppPalette(
    isDark = false,
    bgTop = FrostSlateTop,
    bgBottom = FrostSlateBottom,
    cardTop = FrostCardTop,
    cardBottom = FrostCardBottom,
    cardElevated = FrostCardAlt,
    cardBorder = Color(0x363A4FFF),
    glassSpecular = Color.White.copy(alpha = 0.90f),
    glassSheen = Color(0x143A4FFF),
    modalBgTop = Color(0xF7FFFFFF),
    modalBgBottom = Color(0xF2EEF3FF),
    textPrimary = TextPrimaryLight,
    textSecondary = TextSecondaryLight,
    textMuted = TextMutedLight,
    divider = DividerSubtleLight,
    navBar = Color(0xEBFFFFFF),
    income = Color(0xFF059669),
    expense = Color(0xFFE11D48),
    savings = Color(0xFF2563EB),
    spending = Color(0xFFD97706),
    debt = Color(0xFF7C3AED)
)

val LocalAppPalette = staticCompositionLocalOf { DarkAppPalette }

private val DarkScheme = darkColorScheme(
    primary = IndigoAccent,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF1D2C6E),
    onPrimaryContainer = Color(0xFFDEE4FF),
    secondary = PurpleAccent,
    onSecondary = Color.White,
    tertiary = CyanHighlight,
    onTertiary = DeepNavy,
    background = DeepNavy,
    onBackground = TextPrimaryDark,
    surface = MidnightBlue,
    onSurface = TextPrimaryDark,
    surfaceVariant = ElevatedNavy,
    onSurfaceVariant = TextSecondaryDark,
    outline = GlassBorder,
    error = ExpenseRed,
    onError = Color.White
)

private val LightScheme = lightColorScheme(
    primary = IndigoAccent,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0E7FF),
    onPrimaryContainer = Color(0xFF101B52),
    secondary = PurpleAccent,
    onSecondary = Color.White,
    tertiary = Color(0xFF0891B2),
    onTertiary = Color.White,
    background = FrostSlateTop,
    onBackground = TextPrimaryLight,
    surface = FrostCardTop,
    onSurface = TextPrimaryLight,
    surfaceVariant = FrostCardAlt,
    onSurfaceVariant = TextSecondaryLight,
    outline = Color(0x363A4FFF),
    error = Color(0xFFE11D48),
    onError = Color.White
)

val FinansijeShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun FinansijeRiaTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) DarkAppPalette else LightAppPalette
    val colorScheme = if (darkTheme) DarkScheme else LightScheme
    CompositionLocalProvider(LocalAppPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = FinansijeShapes,
            content = content
        )
    }
}
