package de.yanneckreiss.mlkittutorial.ui.components

import androidx.compose.ui.graphics.Color
import de.yanneckreiss.mlkittutorial.ui.theme.AmberDaylight
import org.junit.Assert.assertEquals
import org.junit.Test

/** Progress, shimmer and skeleton maths must match hk.css `hk-indet` / `hk-shimmer` / `.sk`. */
class HkLoadingTest {

    private val eps = 1e-4f

    @Test
    fun indeterminateSegmentEntersAndLeavesTheTrack() {
        // Starts fully off the left edge (left = -40%).
        val start = indeterminateSegment(0f)
        assertEquals(0f, start.start, eps)
        assertEquals(0f, start.endInclusive, eps)
        // Halfway: left = -0.4 + 1.4 * 0.5 = 0.3, so 30%..70%.
        val mid = indeterminateSegment(0.5f)
        assertEquals(0.3f, mid.start, eps)
        assertEquals(0.7f, mid.endInclusive, eps)
        // Ends fully off the right edge (left = 100%).
        val end = indeterminateSegment(1f)
        assertEquals(1f, end.start, eps)
        assertEquals(1f, end.endInclusive, eps)
    }

    @Test
    fun indeterminateSegmentIsClippedNearEdges() {
        val entering = indeterminateSegment(0.1f) // left = -0.26
        assertEquals(0f, entering.start, eps)
        assertEquals(0.14f, entering.endInclusive, eps)
        val out = indeterminateSegment(5f) // clamped fraction
        assertEquals(1f, out.start, eps)
    }

    @Test
    fun shimmerSweepsLeftToRightAcrossTheBlock() {
        val w = 100f
        // Gradient is 2w wide; its highlight (centre) moves from -w to 3w.
        assertEquals(-200f, shimmerStart(0f, w), eps)
        assertEquals(0f, shimmerStart(0.5f, w), eps)   // highlight (centre) at the block's right edge
        assertEquals(200f, shimmerStart(1f, w), eps)
    }

    @Test
    fun skeletonUsesSurface2AndHighlight() {
        val c = AmberDaylight
        assertEquals(listOf(c.surface2, c.skeletonHighlight, c.surface2), hkSkeletonColors(c))
        assertEquals(Color(0xFFF8F9FA), c.skeletonHighlight)
    }
}
