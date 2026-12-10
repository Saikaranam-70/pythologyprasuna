package com.kqm.jss.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val KqmWarmIvory = Color(0xFFF5F8FD)
val KqmPureWhite = Color(0xFFFFFFFF)
val KqmSubtleBeige = Color(0xFFEAF1FC)
val KqmDeepNavy = Color(0xFF0E1F3B)
val KqmCharcoal = Color(0xFF475569)
val KqmDeepRed = Color(0xFFB91C1C)
val KqmRichGold = Color(0xFFC99A3B)
val KqmRoyalBlue = Color(0xFF1D4ED8)
val KqmBorderGrey = Color(0xFFE2E8F0)
val KqmSoftBluePill = Color(0xFFDCE8FF)

val KqmDarkCanvas = Color(0xFF0B1424)
val KqmDarkSurface = Color(0xFF132036)
val KqmDarkSubtle = Color(0xFF1B2B47)
val KqmDarkIvoryText = Color(0xFFF4EFE6)
val KqmDarkCrimson = Color(0xFFDC3B46)
val KqmDarkGold = Color(0xFFDDB257)
val KqmDarkRoyal = Color(0xFF60A5FA)

private val LightColors = lightColorScheme(
    primary = KqmRoyalBlue,
    onPrimary = Color.White,
    primaryContainer = KqmSoftBluePill,
    onPrimaryContainer = KqmDeepNavy,
    secondary = KqmDeepRed,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFEE2E2),
    onSecondaryContainer = Color(0xFF7F1D1D),
    tertiary = KqmRichGold,
    onTertiary = Color.White,
    background = KqmWarmIvory,
    onBackground = KqmDeepNavy,
    surface = KqmPureWhite,
    onSurface = KqmDeepNavy,
    surfaceVariant = KqmSubtleBeige,
    onSurfaceVariant = KqmCharcoal,
    outline = KqmBorderGrey
)

private val DarkColors = darkColorScheme(
    primary = KqmDarkRoyal,
    onPrimary = KqmDarkCanvas,
    primaryContainer = Color(0xFF1E3A6E),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = KqmDarkCrimson,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF5C1921),
    onSecondaryContainer = Color(0xFFFECACA),
    tertiary = KqmDarkGold,
    onTertiary = KqmDarkCanvas,
    background = KqmDarkCanvas,
    onBackground = KqmDarkIvoryText,
    surface = KqmDarkSurface,
    onSurface = KqmDarkIvoryText,
    surfaceVariant = KqmDarkSubtle,
    onSurfaceVariant = Color(0xFFC2CBD8),
    outline = Color(0xFF25344E)
)

private val JssTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 19.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 14.sp,
        lineHeight = 20.sp
    )
)

@Composable
fun JssTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = JssTypography,
        content = content
    )
}
