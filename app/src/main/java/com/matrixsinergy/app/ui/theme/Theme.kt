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
    val userBubble: Color,
    val codeBg: Color,
    val accent: Color,
    val accentStrong: Color,
    val muted: Color,
    val border: Color,
    val text: Color,
    val amber: Color,
    val error: Color,
    val isLight: Boolean,
)

private val PaletteMatrix = MatrixPalette(
    bg = Color(0xFF070B09),
    surface = Color(0xFF0E1512),
    card = Color(0xFF141F1A),
    userBubble = Color(0xFF122C21),
    codeBg = Color(0xFF0A100D),
    accent = Color(0xFF34D399),
    accentStrong = Color(0xFF10B981),
    muted = Color(0xFF83A492),
    border = Color(0xFF213E30),
    text = Color(0xFFEEF7F2),
    amber = Color(0xFFF59E0B),
    error = Color(0xFFF87171),
    isLight = false,
)

// Negro Puro OLED (#000000 real, sin gris simulado)
private val PaletteOledBlack = MatrixPalette(
    bg = Color(0xFF000000),
    surface = Color(0xFF030504),
    card = Color(0xFF0C0F0E),
    userBubble = Color(0xFF112119),
    codeBg = Color(0xFF070908),
    accent = Color(0xFF34D399),
    accentStrong = Color(0xFF10B981),
    muted = Color(0xFF8C9E94),
    border = Color(0xFF1E2923),
    text = Color(0xFFFFFFFF),
    amber = Color(0xFFF59E0B),
    error = Color(0xFFF87171),
    isLight = false,
)

// Blanco Claro real (#FFFFFF limpio estilo Edge Gallery)
private val PaletteLight = MatrixPalette(
    bg = Color(0xFFFFFFFF),
    surface = Color(0xFFF6F9F7),
    card = Color(0xFFEDF3F0),
    userBubble = Color(0xFFDEF3E8),
    codeBg = Color(0xFFECF1EE),
    accent = Color(0xFF059669),
    accentStrong = Color(0xFF047857),
    muted = Color(0xFF51665B),
    border = Color(0xFFD2E0D9),
    text = Color(0xFF0E1712),
    amber = Color(0xFFD97706),
    error = Color(0xFFDC2626),
    isLight = true,
)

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
    val pal = when (mode) {
        AppThemeMode.MATRIX -> PaletteMatrix
        AppThemeMode.OLED_BLACK -> PaletteOledBlack
        AppThemeMode.LIGHT -> PaletteLight
    }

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