package de.yanneckreiss.mlkittutorial.ui.components

import android.provider.Settings
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.progressSemantics
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Divider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import de.yanneckreiss.mlkittutorial.ui.theme.HkColors
import de.yanneckreiss.mlkittutorial.ui.theme.HkMotion
import de.yanneckreiss.mlkittutorial.ui.theme.HkRadius
import de.yanneckreiss.mlkittutorial.ui.theme.HkTheme
import de.yanneckreiss.mlkittutorial.ui.theme.HouseKeeperTheme

/*
 * Loading & skeletons (design-system.html › Loading & skeletons, hk.css `.progress`, `.spin`, `.sk`).
 *
 * - Skeletons in the shape of the content for first loads. Cached data shows straight away.
 * - A spinner only inside the control that is busy (HkButton, HkTextField already use [HkSpinner]).
 * - Indeterminate bars for sync and uploads where the size is unknown.
 * All animations stop when the system "Remove animations" setting is on.
 */

// ---------------------------------------------------------------------------------------------
// Motion helpers
// ---------------------------------------------------------------------------------------------

/** True when the user turned animations off (Settings › Accessibility › Remove animations). */
@Composable
internal fun rememberReducedMotion(): Boolean {
    val resolver = LocalContext.current.contentResolver
    return remember(resolver) {
        runCatching { Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
            .getOrDefault(false)
    }
}

/**
 * Where the indeterminate segment sits for an animation [fraction] (0..1), as a start..end
 * fraction of the track, clipped to the track. Mirrors `@keyframes hk-indet`: a 40% wide
 * segment moving its left edge from -40% to 100%.
 */
internal fun indeterminateSegment(fraction: Float): ClosedFloatingPointRange<Float> {
    val left = -IndeterminateWidth + (1f + IndeterminateWidth) * fraction.coerceIn(0f, 1f)
    return left.coerceIn(0f, 1f)..(left + IndeterminateWidth).coerceIn(0f, 1f)
}

private const val IndeterminateWidth = 0.4f

/**
 * Left edge of the shimmer gradient for an animation [fraction] (0..1) on an element [width]
 * px wide. The gradient is twice the element's width, like `background-size:200%`, and slides
 * left to right, like `hk-shimmer` going from `200%` to `-200%`.
 */
internal fun shimmerStart(fraction: Float, width: Float): Float = -2f * width + 4f * width * fraction

/** The three gradient stops of a skeleton: `--surface-2`, highlight, `--surface-2`. */
internal fun hkSkeletonColors(colors: HkColors): List<Color> =
    listOf(colors.surface2, colors.skeletonHighlight, colors.surface2)

// ---------------------------------------------------------------------------------------------
// Progress bar
// ---------------------------------------------------------------------------------------------

/**
 * 4 dp linear progress bar (hk.css `.progress`).
 *
 * Pass [progress] (0..1) for a known amount, e.g. a model download, or `null` for an
 * indeterminate bar, e.g. "Syncing 2 readings…". Always show the amount or the activity in a
 * caption next to it: amber on grey is below 3:1, so the bar alone is not enough.
 */
@Composable
fun HkProgressBar(progress: Float?, modifier: Modifier = Modifier) {
    val tokens = HkTheme.colors
    val reduced = rememberReducedMotion()
    val fraction = if (progress == null && !reduced) {
        val transition = rememberInfiniteTransition(label = "hk-indet")
        val f by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(HkMotion.shimmerMs, easing = HkMotion.easing), RepeatMode.Restart),
            label = "hk-indet-fraction",
        )
        f
    } else 0.5f
    val shape = RoundedCornerShape(2.dp)

    Canvas(
        modifier
            .fillMaxWidth()
            .height(4.dp)
            .then(if (progress != null) Modifier.progressSemantics(progress.coerceIn(0f, 1f)) else Modifier.progressSemantics())
            .clip(shape)
            .background(tokens.surface2),
    ) {
        val (start, end) = if (progress != null) {
            0f to progress.coerceIn(0f, 1f)
        } else {
            indeterminateSegment(fraction).let { it.start to it.endInclusive }
        }
        if (end > start) {
            drawRect(tokens.primary, topLeft = Offset(start * size.width, 0f), size = Size((end - start) * size.width, size.height))
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Spinner
// ---------------------------------------------------------------------------------------------

enum class HkSpinnerSize(val diameter: Dp, val stroke: Dp) {
    /** Inside buttons, fields and rows. */
    Small(16.dp, 2.dp),

    /** On its own, e.g. in the middle of a sheet that is busy. */
    Large(28.dp, 3.dp),
}

/**
 * Three-quarter ring that turns every 0.8 s (hk.css `.spin`). Use [color] to match the busy
 * control's content colour; on its own it is `--primary-text`.
 */
@Composable
fun HkSpinner(
    modifier: Modifier = Modifier,
    size: HkSpinnerSize = HkSpinnerSize.Small,
    color: Color = HkTheme.colors.primaryText,
) {
    val reduced = rememberReducedMotion()
    val angle = if (reduced) 0f else {
        val transition = rememberInfiniteTransition(label = "hk-spin")
        val a by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(800, easing = LinearEasing)),
            label = "hk-spin-angle",
        )
        a
    }
    Canvas(
        modifier
            .size(size.diameter)
            .progressSemantics()
            .graphicsLayer { rotationZ = angle },
    ) {
        val stroke = size.stroke.toPx()
        val inset = stroke / 2
        drawArc(
            color = color,
            // The CSS border leaves the right quarter transparent: draw from 3 o'clock + 45°.
            startAngle = 45f,
            sweepAngle = 270f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = Size(this.size.width - stroke, this.size.height - stroke),
            style = Stroke(width = stroke, cap = StrokeCap.Butt),
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Skeletons
// ---------------------------------------------------------------------------------------------

/**
 * Paints this element as a shimmering skeleton block (hk.css `.sk`). Skeletons are hidden
 * from TalkBack; give the block that contains them one description, e.g.
 * `Modifier.semantics { contentDescription = "Loading readings" }`.
 */
fun Modifier.hkSkeleton(shape: Shape = RoundedCornerShape(HkRadius.xs)): Modifier = composed {
    val stops = hkSkeletonColors(HkTheme.colors)
    val reduced = rememberReducedMotion()
    val fraction = if (reduced) 0.5f else {
        val transition = rememberInfiniteTransition(label = "hk-shimmer")
        val f by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(HkMotion.shimmerMs, easing = LinearEasing)),
            label = "hk-shimmer-fraction",
        )
        f
    }
    this
        .clearAndSetSemantics {}
        .clip(shape)
        .drawBehind {
            val start = shimmerStart(fraction, size.width)
            drawRect(Brush.horizontalGradient(stops, startX = start, endX = start + 2 * size.width))
        }
}

/** A single skeleton block of a fixed size. */
@Composable
fun HkSkeleton(width: Dp, height: Dp, modifier: Modifier = Modifier, shape: Shape = RoundedCornerShape(HkRadius.xs)) {
    Box(modifier.size(width, height).hkSkeleton(shape))
}

/** Paragraph placeholder: a 14 dp title line and shorter 11 dp lines (60%, 90%, 75%…). */
@Composable
fun HkSkeletonText(modifier: Modifier = Modifier, lines: Int = 3) {
    val widths = listOf(0.6f, 0.9f, 0.75f)
    Column(modifier.fillMaxWidth()) {
        repeat(lines.coerceAtLeast(1)) { i ->
            if (i > 0) Spacer(Modifier.height(if (i == 1) 8.dp else 6.dp))
            Box(
                Modifier
                    .fillMaxWidth(widths[i % widths.size])
                    .height(if (i == 0) 14.dp else 11.dp)
                    .hkSkeleton(),
            )
        }
    }
}

/**
 * Placeholder for one [HkListRow] in a flush [HkCard]: icon square, two text lines and a
 * trailing value, with the same padding so nothing jumps when the real row arrives.
 * Vary [titleWidth] and [supportingWidth] between rows so the list doesn't look stamped.
 */
@Composable
fun HkSkeletonListRow(
    modifier: Modifier = Modifier,
    titleWidth: Dp = 120.dp,
    supportingWidth: Dp = 80.dp,
    showTrailing: Boolean = true,
    showDivider: Boolean = false,
) {
    Column(modifier) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            HkSkeleton(34.dp, 34.dp, shape = RoundedCornerShape(HkRadius.sm))
            Column(Modifier.weight(1f)) {
                HkSkeleton(titleWidth, 12.dp)
                Spacer(Modifier.height(6.dp))
                HkSkeleton(supportingWidth, 10.dp)
            }
            if (showTrailing) HkSkeleton(40.dp, 16.dp)
        }
        if (showDivider) Divider(color = HkTheme.colors.line, thickness = 1.dp)
    }
}

/** Placeholder for one [HkUtilityTile]: the same white bordered shell with grey blocks inside. */
@Composable
fun HkSkeletonTile(modifier: Modifier = Modifier) {
    val tokens = HkTheme.colors
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier
            .background(tokens.surface, shape)
            .border(1.dp, tokens.line, shape)
            .padding(start = 6.dp, end = 6.dp, top = 10.dp, bottom = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        HkSkeleton(36.dp, 36.dp, shape = RoundedCornerShape(11.dp))
        HkSkeleton(60.dp, 11.dp, Modifier.padding(top = 4.dp))
        HkSkeleton(40.dp, 9.dp)
    }
}

// ---------------------------------------------------------------------------------------------
// Previews
// ---------------------------------------------------------------------------------------------

@Preview(showBackground = true, backgroundColor = 0xFFF5F6F7, widthDp = 360)
@Composable
private fun HkLoadingPreview() {
    HouseKeeperTheme {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            HkProgressBar(0.62f)
            HkProgressBar(null)
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                HkSpinner()
                HkSpinner(size = HkSpinnerSize.Large)
            }
            HkSkeletonText()
            HkCard(contentPadding = PaddingValues(0.dp)) {
                HkSkeletonListRow(showDivider = true)
                HkSkeletonListRow(titleWidth = 100.dp, supportingWidth = 140.dp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(3) { HkSkeletonTile(Modifier.weight(1f)) }
            }
        }
    }
}
