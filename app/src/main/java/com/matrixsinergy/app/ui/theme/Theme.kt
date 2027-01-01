package com.matrixsinergy.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.matrixsinergy.app.storage.AppThemeMode

val MatrixDisplayFont = FontFamily.SansSerif

val MatrixMonoFont = FontFamily.Monospace

data class MatrixPalette(
    val bg: Color,
    val surface: Color,
    val card: Color,
    val cardElevated: Color,
    val userBubble: Color,
    val codeBg: Color,
    val accent: Color,
    val accentStrong: Color,
    val muted: Color,
    val border: Color,
    val borderStrong: Color,
    val text: Color,
    val amber: Color,
    val error: Color,
    val isLight: Boolean,
)

private val PaletteMatrix = MatrixPalette(
    bg = Color(0xFF060A08),
    surface = Color(0xFF0D1511),
    card = Color(0xFF131E19),
    cardElevated = Color(0xFF182720),
    userBubble = Color(0xFF123023),
    codeBg = Color(0xFF090F0C),
    accent = Color(0xFF34D399),
    accentStrong = Color(0xFF10B981),
    muted = Color(0xFF83A492),
    border = Color(0xFF1F3A2D),
    borderStrong = Color(0xFF2E5944),
    text = Color(0xFFEEF7F2),
    amber = Color(0xFFF59E0B),
    error = Color(0xFFF87171),
    isLight = false,
)

// Negro Puro OLED (#000000 real, sin gris simulado)
private val PaletteOledBlack = MatrixPalette(
    bg = Color(0xFF000000),
    surface = Color(0xFF040605),
    card = Color(0xFF0C100E),
    cardElevated = Color(0xFF131A16),
    userBubble = Color(0xFF10241A),
    codeBg = Color(0xFF060807),
    accent = Color(0xFF34D399),
    accentStrong = Color(0xFF10B981),
    muted = Color(0xFF8C9E94),
    border = Color(0xFF1E2923),
    borderStrong = Color(0xFF2C3E34),
    text = Color(0xFFFFFFFF),
    amber = Color(0xFFF59E0B),
    error = Color(0xFFF87171),
    isLight = false,
)

// Blanco Claro real (#FFFFFF limpio con contraste alto)
private val PaletteLight = MatrixPalette(
    bg = Color(0xFFFFFFFF),
    surface = Color(0xFFF4F8F6),
    card = Color(0xFFECF3EF),
    cardElevated = Color(0xFFE3ECE7),
    userBubble = Color(0xFFD7F2E4),
    codeBg = Color(0xFFE8EFEA),
    accent = Color(0xFF059669),
    accentStrong = Color(0xFF047857),
    muted = Color(0xFF4D6357),
    border = Color(0xFFCDE0D6),
    borderStrong = Color(0xFF9FBFAE),
    text = Color(0xFF0B1510),
    amber = Color(0xFFD97706),
    error = Color(0xFFDC2626),
    isLight = true,
)

fun paletteForTheme(mode: AppThemeMode): MatrixPalette = when (mode) {
    AppThemeMode.MATRIX -> PaletteMatrix
    AppThemeMode.OLED_BLACK -> PaletteOledBlack
    AppThemeMode.LIGHT -> PaletteLight
}

val LocalMatrixPalette = staticCompositionLocalOf { PaletteMatrix }

private val MatrixTypography = Typography(
    headlineSmall = TextStyle(fontFamily = MatrixDisplayFont, fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.4).sp),
    titleLarge = TextStyle(fontFamily = MatrixDisplayFont, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.25).sp),
    titleMedium = TextStyle(fontFamily = MatrixDisplayFont, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.1).sp),
    bodyLarge = TextStyle(fontFamily = MatrixDisplayFont, fontSize = 15.sp, lineHeight = 23.sp),
    bodyMedium = TextStyle(fontFamily = MatrixDisplayFont, fontSize = 14.sp, lineHeight = 21.sp),
    labelLarge = TextStyle(fontFamily = MatrixDisplayFont, fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
    labelMedium = TextStyle(fontFamily = MatrixDisplayFont, fontSize = 12.sp, fontWeight = FontWeight.Medium),
    labelSmall = TextStyle(fontFamily = MatrixMonoFont, fontSize = 11.sp, fontWeight = FontWeight.Medium),
)

@Composable
fun MatrixTheme(
    mode: AppThemeMode = AppThemeMode.MATRIX,
    content: @Composable () -> Unit,
) {
    val pal = paletteForTheme(mode)

    val scheme = if (pal.isLight) {
        lightColorScheme(
            primary = pal.accentStrong,
            onPrimary = Color.White,
            primaryContainer = pal.userBubble,
            onPrimaryContainer = pal.text,
            secondary = pal.accent,
            onSecondary = Color.White,
            background = pal.bg,
            onBackground = pal.text,
            surface = pal.surface,
            onSurface = pal.text,
            surfaceVariant = pal.card,
            onSurfaceVariant = pal.muted,
            outline = pal.border,
            error = pal.error,
            onError = Color.White,
        )
    } else {
        darkColorScheme(
            primary = pal.accent,
            onPrimary = Color.Black,
            primaryContainer = pal.userBubble,
            onPrimaryContainer = pal.text,
            secondary = pal.accentStrong,
            onSecondary = Color.Black,
            background = pal.bg,
            onBackground = pal.text,
            surface = pal.surface,
            onSurface = pal.text,
            surfaceVariant = pal.card,
            onSurfaceVariant = pal.muted,
            outline = pal.border,
            error = pal.error,
            onError = Color.Black,
        )
    }

    CompositionLocalProvider(LocalMatrixPalette provides pal) {
        MaterialTheme(
            colorScheme = scheme,
            typography = MatrixTypography,
            content = content
        )
    }
}
