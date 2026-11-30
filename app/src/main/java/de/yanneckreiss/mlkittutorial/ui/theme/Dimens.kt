package de.yanneckreiss.mlkittutorial.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/** Corner radii from `design/hk.css` (`--r-xs` … `--r-full`). */
object HkRadius {
    /** Badges. */
    val xs = 6.dp
    /** Chips, avatars. */
    val sm = 10.dp
    /** Buttons, inputs, icon buttons. */
    val md = 12.dp
    /** Cards. */
    val lg = 16.dp
    /** Sheets, dialogs. */
    val xl = 24.dp
    /** Switches, pills. */
    val full = 999.dp
}

/** Material shape slots mapped to [HkRadius]. */
val HkShapes = Shapes(
    extraSmall = RoundedCornerShape(HkRadius.xs),
    small = RoundedCornerShape(HkRadius.sm),
    medium = RoundedCornerShape(HkRadius.md),
    large = RoundedCornerShape(HkRadius.lg),
    extraLarge = RoundedCornerShape(HkRadius.xl),
)

/** 4 pt spacing grid (`--s1` … `--s8`). */
object HkSpacing {
    val s1 = 4.dp
    val s2 = 8.dp
    val s3 = 12.dp
    val s4 = 16.dp
    val s5 = 20.dp
    val s6 = 24.dp
    val s8 = 32.dp

    /** Side padding of every screen. */
    val gutter = s4

    /** Minimum touch target. */
    val minTouch = 48.dp
}

/**
 * Elevation. Prefer a 1 dp [HkColors.line] border over a shadow. Shadows are only for things that
 * float: the Scan button and snackbars ([raised]), sheets and dialogs ([overlay]).
 */
object HkElevation {
    val none = 0.dp
    /** Selected segment or tile (`--sh-1`). */
    val low = 1.dp
    /** Scan FAB, snackbar (`--sh-2`). */
    val raised = 4.dp
    /** Bottom sheet, dialog (`--sh-3`). */
    val overlay = 12.dp
}

/** Motion (`--ease`, `--dur`). Respect the system "Remove animations" setting. */
object HkMotion {
    val easing: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    const val durationMs = 180
    const val shimmerMs = 1200

    /** Snackbar that offers UNDO. */
    const val snackbarWithUndoMs = 6_000L
    const val snackbarMs = 4_000L
}
