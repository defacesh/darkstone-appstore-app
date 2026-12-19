package com.darkstone.appstore.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Darkstone tasarım jetonları: App Store esintili, saf koyu yüzeyler ve
 * ince saç çizgileri. Vurgu rengi yalnızca aksiyon haplarında ve aktif
 * sekmede kullanılır.
 */
object DarkstoneColors {
    val Obsidian = Color(0xFF000000)
    val Background = Color(0xFF070709)
    val Surface = Color(0xFF121216)
    val SurfaceElevated = Color(0xFF1A1A20)
    val Field = Color(0xFF1A1A20)
    val Hairline = Color(0x1AFFFFFF)
    val HairlineSoft = Color(0x0FFFFFFF)

    val Violet = Color(0xFF7C5CFF)
    val VioletSoft = Color(0xFFA68EFF)
    val VioletDeep = Color(0xFF241B4D)

    val Emerald = Color(0xFF34D399)
    val EmeraldBright = Color(0xFF34D399)
    val EmeraldDeep = Color(0xFF0B3B2E)
    val Amber = Color(0xFFF59E0B)
    val ProxyBlue = Color(0xFF7C5CFF)

    val TextPrimary = Color(0xFFF5F5F7)
    val TextSecondary = Color(0xFFA1A1AA)
    val TextMuted = Color(0xFF71717A)
}

/** Uygulama genelinde kullanılan marka gradyanları. */
object DarkstoneGradients {
    val background = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF070709),
            Color(0xFF000000),
            Color(0xFF070709)
        )
    )
    val hero = Brush.linearGradient(
        colors = listOf(
            Color(0xFF1A1A20),
            Color(0xFF121216)
        )
    )
    val accent = Brush.horizontalGradient(
        colors = listOf(
            Color(0xFF7C5CFF),
            Color(0xFFA68EFF)
        )
    )
    val navBar = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF121216),
            Color(0xFF0A0A0D)
        )
    )
}

private val DarkstoneColorScheme = darkColorScheme(
    primary = DarkstoneColors.Violet,
    onPrimary = Color.White,
    primaryContainer = DarkstoneColors.VioletDeep,
    onPrimaryContainer = Color(0xFFE8E2FF),
    secondary = DarkstoneColors.VioletSoft,
    onSecondary = Color(0xFF0B0614),
    secondaryContainer = Color(0xFF2B2350),
    onSecondaryContainer = Color(0xFFEDE8FF),
    tertiary = DarkstoneColors.Amber,
    onTertiary = Color(0xFF1A1200),
    background = DarkstoneColors.Obsidian,
    onBackground = DarkstoneColors.TextPrimary,
    surface = DarkstoneColors.Surface,
    onSurface = DarkstoneColors.TextPrimary,
    surfaceVariant = DarkstoneColors.SurfaceElevated,
    onSurfaceVariant = DarkstoneColors.TextSecondary,
    surfaceContainer = Color(0xFF101014),
    surfaceContainerHigh = DarkstoneColors.SurfaceElevated,
    outline = DarkstoneColors.Hairline,
    outlineVariant = DarkstoneColors.HairlineSoft,
    error = Color(0xFFFF6B6B),
    onError = Color(0xFF2A0808)
)

/**
 * Editoryal tipografi: büyük başlıklarda sıkı harf aralığı ve ağır ağırlık,
 * gövde metinlerinde cömert satır yüksekliği.
 */
private val DarkstoneTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Black,
        fontSize = 48.sp,
        lineHeight = 50.sp,
        letterSpacing = (-1.5).sp
    ),
    displayMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Black,
        fontSize = 44.sp,
        lineHeight = 47.sp,
        letterSpacing = (-1.2).sp
    ),
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Black,
        fontSize = 40.sp,
        lineHeight = 44.sp,
        letterSpacing = (-1).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 34.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.8).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 33.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 27.sp,
        letterSpacing = (-0.3).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 25.sp,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.1.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 21.sp,
        letterSpacing = 0.1.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.1.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.1.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.6.sp
    )
)

private val DarkstoneShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun DarkstoneTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkstoneColorScheme,
        typography = DarkstoneTypography,
        shapes = DarkstoneShapes,
        content = content
    )
}
