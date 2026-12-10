package com.example.chessclient.ui.theme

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
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Дополнительные токены дизайн-системы (градиенты, стекло, акценты),
 * которых нет в стандартной ColorScheme Material 3.
 * Доступ: MaterialTheme.chess
 */
@Immutable
class ChessColors(
    val isDark: Boolean,
    val bgTop: Color,
    val bgMid: Color,
    val bgBottom: Color,
    val accentStart: Color,
    val accentEnd: Color,
    val onAccent: Color,
    val cardTop: Color,
    val cardBottom: Color,
    val cardBorder: Color,
    val track: Color,
    val muted: Color,
    val glow: Color,
    val success: Color,
    val danger: Color
) {
    val backgroundBrush: Brush get() = Brush.verticalGradient(listOf(bgTop, bgMid, bgBottom))
    val accentBrush: Brush get() = Brush.linearGradient(listOf(accentStart, accentEnd))
    val cardBrush: Brush get() = Brush.verticalGradient(listOf(cardTop, cardBottom))
    val borderBrush: Brush get() = Brush.verticalGradient(listOf(cardBorder, cardBorder.copy(alpha = cardBorder.alpha * 0.35f)))
}

private val LightChess = ChessColors(
    isDark = false,
    bgTop = Color(0xFFFBF6EC),
    bgMid = Color(0xFFF3E8D4),
    bgBottom = Color(0xFFE5D2B0),
    accentStart = Color(0xFFD29A4A),
    accentEnd = Color(0xFF7A5230),
    onAccent = Color(0xFFFFFBF2),
    cardTop = Color(0xFFFFFFFF).copy(alpha = 0.88f),
    cardBottom = Color(0xFFFFF4DF).copy(alpha = 0.66f),
    cardBorder = Color(0xFFB58863).copy(alpha = 0.45f),
    track = Color(0xFF6B4F2E).copy(alpha = 0.10f),
    muted = Color(0xFF7D6A55),
    glow = Color(0xFFE6AE55),
    success = Color(0xFF3F9A57),
    danger = Color(0xFFC0453A)
)

private val DarkChess = ChessColors(
    isDark = true,
    bgTop = Color(0xFF14110E),
    bgMid = Color(0xFF1D1712),
    bgBottom = Color(0xFF2B2016),
    accentStart = Color(0xFFF0CB82),
    accentEnd = Color(0xFFC48A35),
    onAccent = Color(0xFF22160A),
    cardTop = Color(0xFFFFFFFF).copy(alpha = 0.10f),
    cardBottom = Color(0xFFFFFFFF).copy(alpha = 0.04f),
    cardBorder = Color(0xFFF0CB82).copy(alpha = 0.30f),
    track = Color(0xFFFFFFFF).copy(alpha = 0.07f),
    muted = Color(0xFFAE9C84),
    glow = Color(0xFFC48A35),
    success = Color(0xFF7FC97F),
    danger = Color(0xFFFF7B6B)
)

private val LocalChessColors = staticCompositionLocalOf { LightChess }

val MaterialTheme.chess: ChessColors
    @Composable @ReadOnlyComposable get() = LocalChessColors.current

private val Light = lightColorScheme(
    primary = Color(0xFF6B4F2E),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFF1DDBA),
    onPrimaryContainer = Color(0xFF3B2A14),
    secondary = Color(0xFFC58B3C),
    background = Color(0xFFFBF6EC),
    onBackground = Color(0xFF2B2118),
    surface = Color(0xFFFFFBF4),
    onSurface = Color(0xFF2B2118),
    surfaceVariant = Color(0xFFEDE0CB),
    onSurfaceVariant = Color(0xFF5E4F3E),
    outline = Color(0xFFB9A88F),
    error = Color(0xFFC0453A)
)

private val Dark = darkColorScheme(
    primary = Color(0xFFD4A96A),
    onPrimary = Color(0xFF2A1A08),
    primaryContainer = Color(0xFF4A3520),
    onPrimaryContainer = Color(0xFFF4DDB8),
    secondary = Color(0xFFF0CB82),
    background = Color(0xFF14110E),
    onBackground = Color(0xFFF3EBDD),
    surface = Color(0xFF1D1712),
    onSurface = Color(0xFFF3EBDD),
    surfaceVariant = Color(0xFF3A2F22),
    onSurfaceVariant = Color(0xFFD3C2A8),
    outline = Color(0xFF7A6A55),
    error = Color(0xFFFF7B6B)
)

private val base = Typography()
private val ChessTypography = base.copy(
    headlineLarge = base.headlineLarge.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp),
    headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.25).sp),
    headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.Bold),
    titleLarge = base.titleLarge.copy(fontWeight = FontWeight.SemiBold),
    titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    labelLarge = base.labelLarge.copy(fontWeight = FontWeight.SemiBold)
)

private val ChessShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp)
)

@Composable
fun ChessTheme(dark: Boolean? = null, content: @Composable () -> Unit) {
    val d = dark ?: isSystemInDarkTheme()
    CompositionLocalProvider(LocalChessColors provides (if (d) DarkChess else LightChess)) {
        MaterialTheme(
            colorScheme = if (d) Dark else Light,
            typography = ChessTypography,
            shapes = ChessShapes,
            content = content
        )
    }
}
