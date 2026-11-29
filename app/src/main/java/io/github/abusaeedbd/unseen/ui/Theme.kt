package io.github.abusaeedbd.unseen.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import io.github.abusaeedbd.unseen.R

// v0.3.5 "dot + violet": black, greys, one violet for "protection on", red only for danger.
val IosBlack = Color(0xFF000000)
val Grouped = Color(0xFF1C1C1E)
val Elevated = Color(0xFF2C2C2E)
val Tertiary = Color(0xFF3A3A3C)
val SwitchOff = Color(0xFF3A3A3C)
val Label2 = Color(0xFF9A9A9A)
val Label3 = Color(0xFF6E6E73)
val Paper = Color(0xFFE8E8E8)       // the light tile
val Danger = Color(0xFFE5242C)      // the only red
val SoftWhite = Color(0xFFBDBDBD)

// Older names, mapped onto the new palette so every screen follows it.
val IosGreen = Color(0xFFBDBDBD)    // "good" is calm grey now, not green
val IosOrange = Color(0xFFE5242C)
val IosRed = Danger
val IosBlue = Color(0xFFBDBDBD)
val IosCyan = Color(0xFFBDBDBD)
val IosYellow = Color(0xFFBDBDBD)
val Hairline = Color(0xFF2C2C2E)
val CardBorder = Color(0x00000000)

// Unseen brand
val Accent = Color(0xFF8B6CFF)
val AccentSoft = Color(0xFFA78BFA)
val BrandInk = Color(0xFF12152A)

val Ink = IosBlack
val CardBg = Grouped
val Muted = Label2
val Warning = Danger
val Good = SoftWhite
val Bad = Danger

val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
    Font(R.font.inter_bold, FontWeight.ExtraBold),
)

/** Labels, counts and tags: the technical mono voice. */
val Mono = FontFamily(
    Font(R.font.mono_regular, FontWeight.Normal),
    Font(R.font.mono_bold, FontWeight.Bold),
)

private val colors = darkColorScheme(
    primary = Accent,
    onPrimary = Color.White,
    background = IosBlack,
    onBackground = Color.White,
    surface = Grouped,
    onSurface = Color.White,
    surfaceVariant = Elevated,
    onSurfaceVariant = Label2,
    surfaceContainerLow = Grouped,
    surfaceContainer = Grouped,
    error = Danger,
)

private val base = Typography()
private fun TextStyle.inter() = copy(fontFamily = Inter)
private val typography = Typography(
    displayLarge = base.displayLarge.inter(), displayMedium = base.displayMedium.inter(), displaySmall = base.displaySmall.inter(),
    headlineLarge = base.headlineLarge.inter(), headlineMedium = base.headlineMedium.inter(), headlineSmall = base.headlineSmall.inter(),
    titleLarge = base.titleLarge.inter(), titleMedium = base.titleMedium.inter(), titleSmall = base.titleSmall.inter(),
    bodyLarge = base.bodyLarge.inter(), bodyMedium = base.bodyMedium.inter(), bodySmall = base.bodySmall.inter(),
    labelLarge = base.labelLarge.inter(), labelMedium = base.labelMedium.inter(), labelSmall = base.labelSmall.inter(),
)

@Composable
fun UnseenTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colors, typography = typography, content = content)
}
