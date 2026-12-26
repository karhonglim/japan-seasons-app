package io.github.karhonglim.japanseasons

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** The site's papers and inks: each season has its own, by day and by night. */
class Tone(val paper: Color, val ink: Color, val accent: Color)

fun Season.tone(dark: Boolean) = if (dark) when (this) {
    Season.SPRING -> Tone(Color(0xFF1F3340), Color(0xFFFFE9EE), Color(0xFFF3C1CD))
    Season.SUMMER -> Tone(Color(0xFF2A2148), Color(0xFFECE6FF), Color(0xFFC3BBF2))
    Season.AUTUMN -> Tone(Color(0xFF2A1810), Color(0xFFFFE0AE), Color(0xFFE8A655))
    Season.WINTER -> Tone(Color(0xFF1B1F2B), Color(0xFFE6EBF4), Color(0xFFB9C6DE))
} else when (this) {
    Season.SPRING -> Tone(Color(0xFFFBEDF0), Color(0xFF1F3340), Color(0xFFA83F5E))
    Season.SUMMER -> Tone(Color(0xFFEDEAFB), Color(0xFF2A2148), Color(0xFF5B48B0))
    Season.AUTUMN -> Tone(Color(0xFFF8E8CD), Color(0xFF2A1810), Color(0xFF9A4410))
    Season.WINTER -> Tone(Color(0xFFE9EDF4), Color(0xFF262B3A), Color(0xFF3E5788))
}

private fun Tone.scheme(dark: Boolean): ColorScheme {
    val quiet = lerp(paper, ink, .74f); val line = lerp(paper, ink, .18f); val raised = lerp(paper, ink, .07f)
    val base = if (dark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = accent, onPrimary = if (dark) paper else Color.White, background = paper, onBackground = ink, surface = paper, onSurface = ink,
        onSurfaceVariant = quiet, surfaceVariant = raised, outline = lerp(paper, ink, .5f), outlineVariant = line,
        secondary = ink, onSecondary = paper,
        primaryContainer = lerp(paper, accent, .2f), onPrimaryContainer = ink,
        secondaryContainer = lerp(paper, accent, .2f), onSecondaryContainer = ink,
        surfaceContainer = raised, surfaceContainerLow = raised, surfaceContainerHigh = raised, surfaceContainerHighest = line,
    )
}

val Mincho = FontFamily(Font(R.font.mincho))
@OptIn(ExperimentalTextApi::class)
private fun mplus(w: Int) = Font(R.font.mplus, FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w)))
val Mplus = FontFamily(mplus(400), mplus(500), mplus(700))

private val type = Typography(
    displayLarge = TextStyle(fontFamily = Mincho, fontSize = 46.sp, lineHeight = 52.sp),
    headlineMedium = TextStyle(fontFamily = Mincho, fontSize = 28.sp, lineHeight = 34.sp),
    headlineSmall = TextStyle(fontFamily = Mincho, fontSize = 23.sp, lineHeight = 29.sp),
    titleMedium = TextStyle(fontFamily = Mplus, fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.Medium),
    bodyLarge = TextStyle(fontFamily = Mplus, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = Mplus, fontSize = 14.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(fontFamily = Mplus, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
    labelMedium = TextStyle(fontFamily = Mplus, fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Medium),
    labelSmall = TextStyle(fontFamily = Mplus, fontSize = 12.sp, lineHeight = 16.sp),
)

@Composable
fun SeasonTheme(season: Season, dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) =
    MaterialTheme(season.tone(dark).scheme(dark), typography = type, content = content)
