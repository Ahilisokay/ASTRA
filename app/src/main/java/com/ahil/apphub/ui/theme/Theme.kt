package com.ahil.apphub.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** Refined obsidian tonal hierarchy for ASTRA. */
object HubColors {
    val Background = Color(0xFF0B0C0E)
    val Surface = Color(0xFF14161A)
    val SurfaceElevated = Color(0xFF1C1F26)
    val HairlineDivider = Color(0xFF23262F)
    val PrimaryAccent = Color(0xFF2F6FED)
    val SuccessTint = Color(0xFF10B981)
    val Warning = Color(0xFFF59E0B)
    val Danger = Color(0xFFEF4444)
    val TextPrimary = Color(0xFFF3F4F6)
    val TextSecondary = Color(0xFF8E95A5)
    val TextMuted = Color(0xFF5C6372)
    val TonalButton = Color(0xFF1E222B)

    // Compatibility aliases
    val Border = HairlineDivider
    val Accent = PrimaryAccent
    val Success = SuccessTint
    val TextTertiary = TextMuted
}

private val HubDarkScheme = darkColorScheme(
    primary = HubColors.PrimaryAccent,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF172542),
    onPrimaryContainer = HubColors.TextPrimary,
    secondary = HubColors.SuccessTint,
    onSecondary = Color(0xFF04120A),
    tertiary = HubColors.Warning,
    onTertiary = Color(0xFF1B1202),
    background = HubColors.Background,
    onBackground = HubColors.TextPrimary,
    surface = HubColors.Surface,
    onSurface = HubColors.TextPrimary,
    surfaceVariant = HubColors.SurfaceElevated,
    onSurfaceVariant = HubColors.TextSecondary,
    outline = HubColors.HairlineDivider,
    outlineVariant = HubColors.HairlineDivider,
    error = HubColors.Danger,
    onError = Color(0xFFFFFFFF),
    scrim = Color(0xCC000000),
)

private val HubTypography = Typography(
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        letterSpacing = (-0.4).sp,
        lineHeight = 28.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        fontFeatureSettings = "tnum",
        lineHeight = 16.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        letterSpacing = 0.5.sp,
        lineHeight = 14.sp,
    ),
)

@Composable
fun AppHubTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = HubDarkScheme,
        typography = HubTypography,
        content = content,
    )
}
