package de.yanneckreiss.mlkittutorial.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.North
import androidx.compose.material.icons.filled.South
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.foundation.clickable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.yanneckreiss.mlkittutorial.ui.theme.HkColors
import de.yanneckreiss.mlkittutorial.ui.theme.HkRadius
import de.yanneckreiss.mlkittutorial.ui.theme.HkTheme
import de.yanneckreiss.mlkittutorial.ui.theme.HouseKeeperTheme

/*
 * Stat grid (design-system.html › Charts & stats; hk.css `.stat-grid`, `.delta`, `.t-num-l`).
 * Each cell pairs a mono number with its change, its confidence, or a short note.
 * "—" (faint) when there isn't enough data: never a made-up number.
 */

enum class HkDeltaDirection { Up, Down, Flat }

/** What sits under a stat's number. */
sealed interface HkStatFooter {
    /** "↑ 4% vs Oct". Usage going up is bad by default ([upIsGood] = false → danger). */
    data class Delta(val text: String, val direction: HkDeltaDirection, val upIsGood: Boolean = false) : HkStatFooter

    /** Muted note: "R642 so far", "Needs 3 readings", "Set a tariff". */
    data class Note(val text: String) : HkStatFooter

    /** Link-coloured action: "Set a tariff" (prototype `.link`). Pair it with [HkStat.onClick]. */
    data class Link(val text: String) : HkStatFooter

    /** Confidence badge; null [confidence] shows the neutral "Not enough data" badge. */
    data class Confidence(val confidence: HkConfidence?, val readings: Int? = null) : HkStatFooter
}

/** One cell. A null [value] renders a faint "—". */
@Immutable
data class HkStat(
    val label: String,
    val value: String?,
    val unit: String? = null,
    val footer: HkStatFooter? = null,
    /** Makes the whole cell a button (e.g. Month-end cost opens the tariffs sheet). */
    val onClick: (() -> Unit)? = null,
)

internal fun hkDeltaColor(colors: HkColors, direction: HkDeltaDirection, upIsGood: Boolean): Color = when (direction) {
    HkDeltaDirection.Flat -> colors.text2
    HkDeltaDirection.Up -> if (upIsGood) colors.success else colors.danger
    HkDeltaDirection.Down -> if (upIsGood) colors.danger else colors.success
}

/**
 * 2-column grid of [stats] with 1 dp hairlines between cells and a 1 dp border, 16 dp corners.
 * [loading] shows skeleton cells instead (same count).
 */
@Composable
fun HkStatGrid(stats: List<HkStat>, modifier: Modifier = Modifier, loading: Boolean = false) {
    val tokens = HkTheme.colors
    val shape = RoundedCornerShape(HkRadius.lg)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            // The line-coloured background shows through 1 dp gaps: outer border and hairlines.
            .background(tokens.line)
            .padding(1.dp),
        verticalArrangement = Arrangement.spacedBy(1.dp),
    ) {
        stats.chunked(2).forEach { row ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                row.forEach { stat ->
                    val cell = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(tokens.surface)
                        .padding(horizontal = 12.dp, vertical = 11.dp)
                    if (loading) HkStatSkeleton(cell) else HkStatCell(stat, cell)
                }
                if (row.size == 1) Spacer(Modifier.weight(1f).fillMaxHeight().background(tokens.surface))
            }
        }
    }
}

@Composable
private fun HkStatCell(stat: HkStat, modifier: Modifier) {
    val tokens = HkTheme.colors
    val spoken = buildString {
        append(stat.label).append(": ")
        append(stat.value?.let { v -> listOfNotNull(v, stat.unit).joinToString(" ") } ?: "no estimate yet")
        when (val f = stat.footer) {
            is HkStatFooter.Delta -> append(". ").append(f.text.replace("vs", "compared with"))
            is HkStatFooter.Note -> append(". ").append(f.text)
            is HkStatFooter.Link -> append(". ").append(f.text)
            is HkStatFooter.Confidence -> append(". ").append(f.confidence?.let { "${it.name} confidence" } ?: "Not enough data")
            null -> Unit
        }
    }
    val tappable = stat.onClick?.let { Modifier.clickable(role = Role.Button, onClick = it) } ?: Modifier
    Column(modifier.then(tappable).clearAndSetSemantics {
        contentDescription = spoken
        if (stat.onClick != null) {
            role = Role.Button
            onClick { stat.onClick.invoke(); true }
        }
    }) {
        Text(stat.label.uppercase(), style = HkTheme.type.label, color = tokens.text2, maxLines = 1)
        Text(
            buildAnnotatedString {
                append(stat.value ?: "—")
                if (stat.value != null && stat.unit != null) {
                    withStyle(SpanStyle(fontSize = 12.sp, color = tokens.text2)) { append(" ${stat.unit}") }
                }
            },
            style = HkTheme.type.numberLarge,
            color = if (stat.value == null) tokens.text3 else tokens.text,
            modifier = Modifier.padding(top = 4.dp),
            maxLines = 1,
        )
        when (val f = stat.footer) {
            is HkStatFooter.Delta -> HkDelta(f, Modifier.padding(top = 3.dp))
            is HkStatFooter.Note -> Text(
                f.text,
                style = HkTheme.type.label.copy(letterSpacing = 0.sp),
                color = tokens.text2,
                modifier = Modifier.padding(top = 3.dp),
                maxLines = 1,
            )
            is HkStatFooter.Link -> Text(
                f.text,
                style = HkTheme.type.bodySmall,
                color = tokens.primaryText,
                modifier = Modifier.padding(top = 3.dp),
                maxLines = 1,
            )
            is HkStatFooter.Confidence -> {
                val badge = Modifier.padding(top = 4.dp)
                if (f.confidence == null) HkBadge("Not enough data", HkBadgeTone.Neutral, badge)
                else HkConfidenceBadge(f.confidence, badge, f.readings)
            }
            null -> Unit
        }
    }
}

/** hk.css `.delta`: mono 11 sp with a 13 dp north/south arrow. */
@Composable
fun HkDelta(delta: HkStatFooter.Delta, modifier: Modifier = Modifier) {
    val color = hkDeltaColor(HkTheme.colors, delta.direction, delta.upIsGood)
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        when (delta.direction) {
            HkDeltaDirection.Up -> Icon(Icons.Default.North, null, tint = color, modifier = Modifier.size(13.dp))
            HkDeltaDirection.Down -> Icon(Icons.Default.South, null, tint = color, modifier = Modifier.size(13.dp))
            HkDeltaDirection.Flat -> Unit
        }
        Text(delta.text, style = HkTheme.type.label.copy(letterSpacing = 0.sp), color = color, maxLines = 1)
    }
}

@Composable
private fun HkStatSkeleton(modifier: Modifier) {
    Column(modifier) {
        HkSkeleton(70.dp, 10.dp)
        HkSkeleton(90.dp, 20.dp, Modifier.padding(top = 8.dp))
        HkSkeleton(60.dp, 10.dp, Modifier.padding(top = 6.dp))
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF5F6F7, widthDp = 360, heightDp = 640)
@Composable
private fun HkStatGridPreview() {
    HouseKeeperTheme {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            HkStatGrid(
                listOf(
                    HkStat("Next 7 days", "87.5", "kWh", HkStatFooter.Confidence(HkConfidence.High)),
                    HkStat("Month-end use", "386", "kWh", HkStatFooter.Delta("4% vs Oct", HkDeltaDirection.Up)),
                    HkStat("Month-end cost", "R1 080", footer = HkStatFooter.Note("R642 so far")),
                    HkStat("Based on", "14", "readings", HkStatFooter.Note("R2.89 / kWh")),
                ),
            )
            HkStatGrid(
                listOf(
                    HkStat("Next 7 days", null, footer = HkStatFooter.Confidence(null)),
                    HkStat("Month-end use", null, footer = HkStatFooter.Note("Needs 3 readings")),
                    HkStat("Month-end cost", null, footer = HkStatFooter.Note("Set a tariff")),
                    HkStat("Based on", "1", "reading", HkStatFooter.Note("Today")),
                ),
            )
            HkStatGrid(List(4) { HkStat("", null) }, loading = true)
        }
    }
}
