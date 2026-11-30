package de.yanneckreiss.mlkittutorial.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import de.yanneckreiss.cameraxtutorial.R

/** Roboto: all words. It's the Android system sans, so nothing is bundled. */
val Roboto: FontFamily = FontFamily.SansSerif

/**
 * Roboto Mono: anything read off a meter (readings, units, rand, countdowns, join codes) and
 * uppercase labels. Bundled as static 400/500 files (Apache 2.0, see THIRD_PARTY_NOTICES.md).
 * Only these two weights exist; don't ask for Bold.
 */
val RobotoMono: FontFamily = FontFamily(
    Font(R.font.roboto_mono_regular, FontWeight.Normal),
    Font(R.font.roboto_mono_medium, FontWeight.Medium),
)

/**
 * HouseKeeper type scale, mirroring `design/hk.css` (`.t-display`, `.t-headline`, …).
 *
 * [label] is designed as UPPERCASE: Compose has no text-transform, so callers pass
 * `text.uppercase()`.
 */
@Immutable
data class HkType(
    /** Run-out countdown. Mono 500, 52/52, −2 tracking. */
    val display: TextStyle,
    /** Screen titles. 500, 20/28. */
    val headline: TextStyle,
    /** Card, list and dialog titles. 500, 16/22. */
    val title: TextStyle,
    /** Default text. 400, 14/20. */
    val body: TextStyle,
    /** Explanations, "based on" lines. 400, 12.5/18. */
    val bodySmall: TextStyle,
    /** Supporting lines, timestamps (pair with text2). 400, 11.5/16. */
    val caption: TextStyle,
    /** Section and stat labels, uppercase. Mono 500, 11/14, +0.1em. */
    val label: TextStyle,
    /** Stat values. Mono 500, 20/26. */
    val numberLarge: TextStyle,
    /** List values and readings. Mono 500, 16/22. */
    val numberMedium: TextStyle,
    /** Activity feed, codes in running text. Mono 400, 12/18. */
    val monoSmall: TextStyle,
)

val AmberDaylightType = HkType(
    display = TextStyle(fontFamily = RobotoMono, fontWeight = FontWeight.Medium, fontSize = 52.sp, lineHeight = 52.sp, letterSpacing = (-2).sp),
    headline = TextStyle(fontFamily = Roboto, fontWeight = FontWeight.Medium, fontSize = 20.sp, lineHeight = 28.sp),
    title = TextStyle(fontFamily = Roboto, fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 22.sp),
    body = TextStyle(fontFamily = Roboto, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontFamily = Roboto, fontWeight = FontWeight.Normal, fontSize = 12.5.sp, lineHeight = 18.sp),
    caption = TextStyle(fontFamily = Roboto, fontWeight = FontWeight.Normal, fontSize = 11.5.sp, lineHeight = 16.sp),
    label = TextStyle(fontFamily = RobotoMono, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 1.1.sp),
    numberLarge = TextStyle(fontFamily = RobotoMono, fontWeight = FontWeight.Medium, fontSize = 20.sp, lineHeight = 26.sp),
    numberMedium = TextStyle(fontFamily = RobotoMono, fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 22.sp),
    monoSmall = TextStyle(fontFamily = RobotoMono, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 18.sp),
)

internal val LocalHkType = staticCompositionLocalOf { AmberDaylightType }

/**
 * Material 3 slots mapped to the HouseKeeper scale so existing `MaterialTheme.typography` calls
 * follow the design. Display slots use Roboto Mono because they're only used for big numbers.
 */
internal fun HkType.toMaterialTypography(): Typography = Typography(
    displayLarge = display.copy(fontSize = 57.sp, lineHeight = 64.sp),
    displayMedium = display.copy(fontSize = 45.sp, lineHeight = 52.sp, letterSpacing = (-1).sp),
    displaySmall = display.copy(fontSize = 36.sp, lineHeight = 44.sp, letterSpacing = (-1).sp),
    headlineLarge = headline.copy(fontSize = 28.sp, lineHeight = 36.sp),
    headlineMedium = headline.copy(fontSize = 24.sp, lineHeight = 32.sp),
    headlineSmall = headline,
    titleLarge = headline,
    titleMedium = title,
    titleSmall = body.copy(fontWeight = FontWeight.Medium),
    bodyLarge = TextStyle(fontFamily = Roboto, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = body,
    bodySmall = bodySmall,
    labelLarge = body.copy(fontWeight = FontWeight.Medium),
    labelMedium = TextStyle(fontFamily = Roboto, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = caption.copy(fontWeight = FontWeight.Medium),
)
