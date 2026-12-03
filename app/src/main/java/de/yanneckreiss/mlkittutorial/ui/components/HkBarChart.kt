package de.yanneckreiss.mlkittutorial.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.yanneckreiss.mlkittutorial.ui.theme.HkColors
import de.yanneckreiss.mlkittutorial.ui.theme.HkTheme
import de.yanneckreiss.mlkittutorial.ui.theme.HouseKeeperTheme

/*
 * Daily-usage bar chart (design-system.html › Charts & stats; hk.css `.bars`, `.axis`).
 * One bar per day: grey normal, gas-red anomaly, hatched projected, ink selected, and a dashed
 * average line. Daily usage is always a bar chart.
 */

enum class HkBarKind { Normal, Anomaly, Projected }

/**
 * One slot in the chart. A null [value] leaves the slot empty (no data, never an invented bar).
 * [color] fills a solid bar in its own colour instead of the kind's (the gas chart's "today" bar
 * in the cylinder's colour); selection still wins.
 */
@Immutable
data class HkBar(val value: Double?, val kind: HkBarKind = HkBarKind.Normal, val color: Color? = null)

/** Fill for a bar; [hatched] draws `--bar` stripes 3 dp on / 3 dp off instead of a solid fill. */
@Immutable
internal data class HkBarStyle(val color: Color, val hatched: Boolean)

internal fun hkBarStyle(colors: HkColors, kind: HkBarKind, selected: Boolean, color: Color? = null): HkBarStyle = when {
    selected -> HkBarStyle(colors.text, hatched = false)
    color != null -> HkBarStyle(color, hatched = false)
    kind == HkBarKind.Anomaly -> HkBarStyle(colors.gas, hatched = false)
    kind == HkBarKind.Projected -> HkBarStyle(colors.bar, hatched = true)
    else -> HkBarStyle(colors.bar, hatched = false)
}

/** Which slot an x position (px) falls in, for [count] slots across [width] px. */
internal fun hkBarIndexAt(x: Float, width: Float, count: Int): Int? {
    if (count <= 0 || width <= 0f || x < 0f || x > width) return null
    return (x / width * count).toInt().coerceIn(0, count - 1)
}

/** Bar heights are relative to the tallest value (and the average), with 8% headroom. */
internal fun hkBarScaleMax(bars: List<HkBar>, average: Double?): Double {
    val max = maxOf(bars.maxOfOrNull { it.value ?: 0.0 } ?: 0.0, average ?: 0.0)
    return if (max <= 0.0) 1.0 else max * 1.08
}

/**
 * Bars only (104 dp tall and 3 dp gaps by default, 3 dp top corners). Tap a bar to select it; tap it again
 * to clear. Put it in a card with a header and [HkBarAxis], or use a screen-level wrapper.
 *
 * @param description read by TalkBack for the whole chart, e.g. "Daily kWh in November.
 *   Average 12.4 a day, highest 19.0 on the 18th."
 */
@Composable
fun HkBarChart(
    bars: List<HkBar>,
    description: String,
    modifier: Modifier = Modifier,
    average: Double? = null,
    selectedIndex: Int? = null,
    onSelect: ((Int?) -> Unit)? = null,
    scaleMax: Double = hkBarScaleMax(bars, average),
    height: Dp = 104.dp,
    gap: Dp = 3.dp,
) {
    val tokens = HkTheme.colors
    Canvas(
        modifier
            .fillMaxWidth()
            .height(height)
            .semantics { contentDescription = description }
            .then(
                if (onSelect != null) {
                    Modifier.pointerInput(bars.size, selectedIndex) {
                        detectTapGestures { pos ->
                            val i = hkBarIndexAt(pos.x, size.width.toFloat(), bars.size) ?: return@detectTapGestures
                            if (bars[i].value == null) return@detectTapGestures
                            onSelect(if (i == selectedIndex) null else i)
                        }
                    }
                } else Modifier,
            ),
    ) {
        if (bars.isEmpty()) return@Canvas
        val gapPx = gap.toPx()
        val slot = size.width / bars.size
        val barWidth = (slot - gapPx).coerceAtLeast(1f)
        bars.forEachIndexed { i, bar ->
            val v = bar.value ?: return@forEachIndexed
            val h = (v / scaleMax * size.height).toFloat().coerceAtLeast(2.dp.toPx())
            val style = hkBarStyle(tokens, bar.kind, i == selectedIndex, bar.color)
            drawBar(Offset(i * slot + gapPx / 2, size.height - h), Size(barWidth, h), style)
        }
        if (average != null && average > 0) {
            val y = size.height - (average / scaleMax * size.height).toFloat()
            drawLine(
                color = tokens.text2.copy(alpha = 0.6f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx())),
            )
        }
    }
}

private fun DrawScope.drawBar(topLeft: Offset, size: Size, style: HkBarStyle) {
    val r = minOf(3.dp.toPx(), size.width / 2)
    val path = Path().apply {
        addRoundRect(
            androidx.compose.ui.geometry.RoundRect(
                left = topLeft.x, top = topLeft.y, right = topLeft.x + size.width, bottom = topLeft.y + size.height,
                topLeftCornerRadius = CornerRadius(r), topRightCornerRadius = CornerRadius(r),
                bottomLeftCornerRadius = CornerRadius.Zero, bottomRightCornerRadius = CornerRadius.Zero,
            ),
        )
    }
    if (!style.hatched) {
        drawPath(path, style.color)
        return
    }
    clipPath(path) {
        val stripe = 3.dp.toPx()
        var y = topLeft.y
        while (y < topLeft.y + size.height) {
            drawRect(style.color, Offset(topLeft.x, y), Size(size.width, stripe))
            y += stripe * 2
        }
    }
}

/** Mono day labels under the chart, spread edge to edge (hk.css `.axis`), e.g. 01 10 20 30. */
@Composable
fun HkBarAxis(labels: List<String>, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        labels.forEach {
            Text(it, style = HkTheme.type.monoSmall.copy(fontSize = 10.sp), color = HkTheme.colors.text2)
        }
    }
}

/**
 * The design's chart card: label + readout header, bars, axis, and its two other states.
 *
 * @param label e.g. "Daily kWh · Nov" (uppercase mono label style).
 * @param readout right of the header: the selected day ("Tue 18 · 16.4") or the average.
 * @param emptyTitle / [emptyMessage] shown over faded placeholder bars when there's no data.
 */
@Composable
fun HkBarChartCard(
    label: String,
    bars: List<HkBar>,
    axisLabels: List<String>,
    description: String,
    modifier: Modifier = Modifier,
    readout: String? = null,
    average: Double? = null,
    selectedIndex: Int? = null,
    onSelect: ((Int?) -> Unit)? = null,
    loading: Boolean = false,
    hasData: Boolean = true,
    emptyTitle: String = "Not enough readings yet",
    emptyMessage: String = "Log 2 readings on different days to see daily usage.",
    /** Under the axis when there's data: the anomaly explanation or "Estimated from cylinder swaps". */
    footnote: (@Composable () -> Unit)? = null,
) {
    val tokens = HkTheme.colors
    HkCard(modifier) {
        if (loading) {
            HkSkeleton(120.dp, 11.dp)
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
                    .height(104.dp)
                    .semantics { contentDescription = "Loading daily usage" },
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                repeat(30) { i ->
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight((40 + (i * 37) % 45) / 100f)
                            .hkSkeleton(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp)),
                    )
                }
            }
            return@HkCard
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label.uppercase(), style = HkTheme.type.label, color = tokens.text2)
            if (hasData && readout != null) {
                Text(
                    readout.uppercase(),
                    style = HkTheme.type.label,
                    color = tokens.text,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
        }
        if (hasData) {
            HkBarChart(bars, description, Modifier.padding(top = 10.dp), average, selectedIndex, onSelect)
            HkBarAxis(axisLabels)
            footnote?.let { Box(Modifier.padding(top = 10.dp)) { it() } }
        } else {
            Box(Modifier.padding(top = 10.dp), contentAlignment = Alignment.Center) {
                HkBarChart(
                    // hk.css: 30 hatched bars at 40% height, faded to 35%.
                    bars = List(30) { HkBar(0.4, HkBarKind.Projected) },
                    description = "$emptyTitle. $emptyMessage",
                    modifier = Modifier.alpha(0.35f),
                    average = null,
                    scaleMax = 1.0,
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 16.dp)) {
                    Text(emptyTitle, style = HkTheme.type.title.copy(fontSize = 14.sp), color = tokens.text, textAlign = TextAlign.Center)
                    Text(emptyMessage, style = HkTheme.type.caption, color = tokens.text2, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF5F6F7, widthDp = 360, heightDp = 640)
@Composable
private fun HkBarChartPreview() {
    val heights = listOf(52, 61, 48, 70, 66, 58, 63, 55, 49, 72, 60, 57, 64, 59, 62, 66, 71, 90, 68, 58, 61, 54, 60, 63, 59)
    val bars = heights.mapIndexed { i, h -> HkBar(h.toDouble(), if (h > 80) HkBarKind.Anomaly else HkBarKind.Normal) } +
        List(5) { HkBar(60.0, HkBarKind.Projected) }
    HouseKeeperTheme {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            HkBarChartCard("Daily kWh · Nov", bars, listOf("01", "10", "20", "30"), "Daily kWh", readout = "Tue 18 · 16.4", average = 60.0, selectedIndex = 17)
            HkBarChartCard("Daily kWh · Nov", emptyList(), emptyList(), "", hasData = false)
            HkBarChartCard("Daily kWh · Nov", emptyList(), emptyList(), "", loading = true)
        }
    }
}
