package com.arc.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.em
import com.arc.app.R

/** Shared palette for the theme and future adaptive-background work. */
object ArcColors {
    val Ink = Color(0xFF171C1C)
    val Slate = Color(0xFF242C2C)
    val MutedInk = Color(0xFF52605E)
    val Paper = Color(0xFFF3F4EE)
    val LightSurface = Color(0xFFFFFFFF)
    val DarkBackground = Color(0xFF0B1020)
    val DarkSurface = Color(0xFF171E32)
    val LightText = Color(0xFFE9EFEB)
    val MutedLight = Color(0xFFBBC9C4)
    val Accent = Color(0xFF9D91FF)
    val AccentOnLight = Color(0xFF5945D7)
    val Error = Color(0xFFFFB4AB)
}

object ArcSpacing {
    val extraSmall = 4.dp
    val small = 8.dp
    val medium = 16.dp
    val large = 24.dp
    val extraLarge = 32.dp
}

object ArcShapes {
    val button = RoundedCornerShape(18.dp)
}

private val HeadingFont = FontFamily(
    Font(R.font.space_grotesk_500, FontWeight.Medium),
    Font(R.font.space_grotesk_600, FontWeight.SemiBold),
)

private val BodyFont = FontFamily(
    Font(R.font.inter_400, FontWeight.Normal),
    Font(R.font.inter_500, FontWeight.Medium),
)

private val MetricFont = FontFamily(Font(R.font.dm_mono_400, FontWeight.Normal))

object ArcTypography {
    val metric = TextStyle(
        fontFamily = MetricFont,
        fontWeight = FontWeight.Normal,
        fontSize = 48.sp,
        lineHeight = 56.sp,
        letterSpacing = (-1).sp,
    )
}

private val ArcTextStyles = Typography(
    headlineLarge = TextStyle(fontFamily = HeadingFont, fontWeight = FontWeight.SemiBold, fontSize = 32.sp, lineHeight = 40.sp),
    headlineSmall = TextStyle(fontFamily = HeadingFont, fontWeight = FontWeight.SemiBold, fontSize = 24.sp, lineHeight = 32.sp),
    titleMedium = TextStyle(fontFamily = HeadingFont, fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 24.sp),
    bodyLarge = TextStyle(fontFamily = BodyFont, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = BodyFont, fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontFamily = BodyFont, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.12.em),
)

internal val ArcDarkScheme = darkColorScheme(
    primary = ArcColors.Accent,
    onPrimary = ArcColors.Ink,
    background = ArcColors.DarkBackground,
    onBackground = ArcColors.LightText,
    surface = ArcColors.DarkSurface,
    onSurface = ArcColors.LightText,
    onSurfaceVariant = ArcColors.MutedLight,
    error = ArcColors.Error,
)

internal val ArcLightScheme = lightColorScheme(
    primary = ArcColors.AccentOnLight,
    onPrimary = Color.White,
    background = ArcColors.Paper,
    onBackground = ArcColors.Ink,
    surface = ArcColors.LightSurface,
    onSurface = ArcColors.Ink,
    onSurfaceVariant = ArcColors.MutedInk,
)

/** The caller can provide a complete scheme when adaptive colors are available. */
@Composable
fun ArcTheme(
    darkTheme: Boolean = true,
    colorScheme: ColorScheme = if (darkTheme) ArcDarkScheme else ArcLightScheme,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = colorScheme,
        typography = ArcTextStyles,
        content = content,
    )
}
