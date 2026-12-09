package com.example.voxforge.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R

val StudioObsidian = Color(0xFF0B0E14)
val StudioRack = Color(0xFF131822)
val StudioPanel = Color(0xFF1A2130)
val StudioPanelElevated = Color(0xFF222B3D)
val StudioBorder = Color(0xFF2C374D)

val TextPrimary = Color(0xFFF1F5F9)
val TextSecondary = Color(0xFF94A3B8)
val TextMuted = Color(0xFF64748B)

val RecordCoral = Color(0xFFFF4D4D)
val RecordCoralContainer = Color(0xFF3E151B)
val CyanSignal = Color(0xFF00D4FF)
val CyanContainer = Color(0xFF0E303D)
val EmeraldSafe = Color(0xFF22C55E)
val EmeraldContainer = Color(0xFF123222)
val AmberCaution = Color(0xFFF59E0B)
val AmberContainer = Color(0xFF3A280C)

val SpaceGroteskFamily = FontFamily(
    Font(R.font.space_grotesk, FontWeight.Normal),
    Font(R.font.space_grotesk, FontWeight.Medium),
    Font(R.font.space_grotesk, FontWeight.SemiBold),
    Font(R.font.space_grotesk, FontWeight.Bold)
)

val InterFamily = FontFamily(
    Font(R.font.inter, FontWeight.Normal),
    Font(R.font.inter, FontWeight.Medium),
    Font(R.font.inter, FontWeight.SemiBold)
)

val JetBrainsMonoFamily = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium),
    Font(R.font.jetbrains_mono, FontWeight.Bold)
)

private val AudioStudioTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = JetBrainsMonoFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        fontFeatureSettings = "tnum"
    ),
    headlineSmall = TextStyle(
        fontFamily = SpaceGroteskFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp
    ),
    titleMedium = TextStyle(
        fontFamily = SpaceGroteskFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontFamily = InterFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = InterFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = InterFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = JetBrainsMonoFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontFeatureSettings = "tnum"
    ),
    labelSmall = TextStyle(
        fontFamily = InterFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)

private val AudioStudioColorScheme = darkColorScheme(
    primary = CyanSignal,
    onPrimary = StudioObsidian,
    primaryContainer = CyanContainer,
    onPrimaryContainer = CyanSignal,
    secondary = RecordCoral,
    onSecondary = TextPrimary,
    secondaryContainer = RecordCoralContainer,
    onSecondaryContainer = RecordCoral,
    tertiary = EmeraldSafe,
    onTertiary = StudioObsidian,
    tertiaryContainer = EmeraldContainer,
    onTertiaryContainer = EmeraldSafe,
    background = StudioObsidian,
    onBackground = TextPrimary,
    surface = StudioRack,
    onSurface = TextPrimary,
    surfaceVariant = StudioPanel,
    onSurfaceVariant = TextSecondary,
    surfaceContainerHigh = StudioPanelElevated,
    outline = StudioBorder,
    outlineVariant = StudioBorder,
    error = RecordCoral,
    onError = TextPrimary,
    errorContainer = RecordCoralContainer,
    onErrorContainer = RecordCoral
)

private val AudioStudioShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun AudioStudioTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AudioStudioColorScheme,
        typography = AudioStudioTypography,
        shapes = AudioStudioShapes,
        content = content
    )
}
