package de.yanneckreiss.mlkittutorial.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * HouseKeeper colour tokens: "Amber Daylight".
 *
 * Mirrors `design/hk.css` one to one (`--primary` → [primary], `--text-2` → [text2], …).
 * Change both together; the design is the source of truth.
 *
 * Rules (see `design/design-system.html` › Colour):
 * - [primary] amber is a **fill** only (buttons, Scan FAB, switches, selected states) with
 *   [onPrimary] ink on top. Amber used as text or an icon on a light surface is [primaryText].
 * - Utility colours ([elec], [water], [gas]) are for icons, charts and large display numbers
 *   (≥ 3:1). Small text uses [text], [text2] or a status colour.
 */
@Immutable
data class HkColors(
    // Neutrals
    val bg: Color,
    val surface: Color,
    val surface2: Color,
    /** Middle stop of the skeleton shimmer (hk.css `--sk-highlight`). */
    val skeletonHighlight: Color,
    val line: Color,
    val lineStrong: Color,
    val text: Color,
    val text2: Color,
    val text3: Color,
    // Brand
    val primary: Color,
    val primaryPressed: Color,
    val onPrimary: Color,
    val primaryText: Color,
    val primarySoft: Color,
    val primarySoftPressed: Color,
    // Utilities
    val elec: Color,
    val elecSoft: Color,
    val water: Color,
    val waterSoft: Color,
    /** Small text on [waterSoft] (avatar initials): 4.8:1. [water] itself is for icons. */
    val waterInk: Color,
    val gas: Color,
    val gasSoft: Color,
    /** Small text on [gasSoft] (avatar initials): 4.7:1. [gas] itself is for icons. */
    val gasInk: Color,
    // Status
    val success: Color,
    val successSoft: Color,
    val warning: Color,
    val warningSoft: Color,
    val danger: Color,
    val dangerSoft: Color,
    val dangerPressed: Color,
    val info: Color,
    val infoSoft: Color,
    // Inverse & special
    val inverse: Color,
    val onInverse: Color,
    val inversePrimary: Color,
    /** Success icon on [inverse] (snackbars). */
    val successOnInverse: Color,
    /** Error icon on [inverse] (snackbars). */
    val dangerOnInverse: Color,
    val camera: Color,
    val lcd: Color,
    val bar: Color,
    val scrim: Color,
    val focus: Color,
)

/** The approved light palette. There is no dark palette yet (progress.md 0.17). */
val AmberDaylight = HkColors(
    bg = Color(0xFFF5F6F7),
    surface = Color(0xFFFFFFFF),
    surface2 = Color(0xFFEEF0F2),
    skeletonHighlight = Color(0xFFF8F9FA),
    line = Color(0xFFE0E3E7),
    lineStrong = Color(0xFFC9CED4),
    text = Color(0xFF15191C),
    text2 = Color(0xFF5C666E),
    text3 = Color(0xFF9AA3AA),

    primary = Color(0xFFFFB020),
    primaryPressed = Color(0xFFE89A00),
    onPrimary = Color(0xFF241800),
    primaryText = Color(0xFF8F5600),
    primarySoft = Color(0xFFFFF1D2),
    primarySoftPressed = Color(0xFFFFE3A6),

    elec = Color(0xFFB86E00),
    elecSoft = Color(0xFFFFF1D2),
    water = Color(0xFF0A7C96),
    waterSoft = Color(0xFFDDF3F8),
    waterInk = Color(0xFF09728A),
    gas = Color(0xFFC9402A),
    gasSoft = Color(0xFFFDE4DE),
    gasInk = Color(0xFFB93B27),

    success = Color(0xFF1C7943),
    successSoft = Color(0xFFDDF3E5),
    warning = Color(0xFF8F5600),
    warningSoft = Color(0xFFFFF1D2),
    danger = Color(0xFFB3261E),
    dangerSoft = Color(0xFFF9DEDC),
    dangerPressed = Color(0xFF8C1D18),
    info = Color(0xFF3E5BA9),
    infoSoft = Color(0xFFE3E9FA),

    inverse = Color(0xFF1E2326),
    onInverse = Color(0xFFF1F3F4),
    inversePrimary = Color(0xFFFFB020),
    successOnInverse = Color(0xFF6FD49A),
    dangerOnInverse = Color(0xFFF2B8B5),
    camera = Color(0xFF1C1F1D),
    lcd = Color(0xFF9FAE8A),
    bar = Color(0xFFC9CED4),
    scrim = Color(0x7315191C), // #15191C at 45%
    focus = Color(0xFF8F5600),
)

internal val LocalHkColors = staticCompositionLocalOf { AmberDaylight }

/**
 * Maps the tokens onto Material 3 so the existing screens, which read `MaterialTheme.colorScheme`,
 * pick up Amber Daylight without changes.
 *
 * Material's `primary` is used for text, icons and links across the app, so it maps to
 * **[HkColors.primaryText]** (legible), not the amber fill. The amber fill is
 * `primaryContainer` / [HkColors.primary]. New components should read [HkTheme.colors] directly.
 */
internal fun HkColors.toMaterialColorScheme(): ColorScheme = lightColorScheme(
    primary = primaryText,
    onPrimary = Color.White,
    primaryContainer = primary,
    onPrimaryContainer = onPrimary,
    inversePrimary = inversePrimary,
    secondary = text2,
    onSecondary = Color.White,
    secondaryContainer = primarySoft,
    onSecondaryContainer = primaryText,
    tertiary = info,
    onTertiary = Color.White,
    tertiaryContainer = infoSoft,
    onTertiaryContainer = info,
    background = bg,
    onBackground = text,
    surface = surface,
    onSurface = text,
    surfaceVariant = surface2,
    onSurfaceVariant = text2,
    // No tonal tint: elevated surfaces stay white instead of turning brown.
    surfaceTint = surface,
    inverseSurface = inverse,
    inverseOnSurface = onInverse,
    error = danger,
    onError = Color.White,
    errorContainer = dangerSoft,
    onErrorContainer = danger,
    outline = lineStrong,
    outlineVariant = line,
    scrim = scrim,
)
