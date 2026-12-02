package de.yanneckreiss.mlkittutorial.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.yanneckreiss.mlkittutorial.reports.domain.util.RunOutCalculator
import de.yanneckreiss.mlkittutorial.reports.domain.util.RunOutOutlook
import de.yanneckreiss.mlkittutorial.reports.domain.util.RunOutUrgency
import de.yanneckreiss.mlkittutorial.ui.components.HkButton
import de.yanneckreiss.mlkittutorial.ui.components.HkButtonVariant
import de.yanneckreiss.mlkittutorial.ui.components.HkCard
import de.yanneckreiss.mlkittutorial.ui.components.HkIconBadge
import de.yanneckreiss.mlkittutorial.ui.components.HkIconTone
import de.yanneckreiss.mlkittutorial.ui.components.HkProgressBar
import de.yanneckreiss.mlkittutorial.ui.components.HkSkeleton
import de.yanneckreiss.mlkittutorial.ui.theme.HkColors
import de.yanneckreiss.mlkittutorial.ui.theme.HkRadius
import de.yanneckreiss.mlkittutorial.ui.theme.HkTheme
import de.yanneckreiss.mlkittutorial.ui.theme.HouseKeeperTheme
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import java.time.format.TextStyle
import java.util.Locale

/*
 * Electricity run-out hero (prototype `#home` `.hero`, progress 1.2): days left in large mono,
 * the kWh and rate behind it, a 20-segment gauge and the top-up action.
 * "Buy electricity" (critical only) needs the preferred prepaid vendor (spec › "Buy electricity shortcut"), which
 * doesn't exist yet, so it isn't shown.
 */

/** Countdown number colour: danger under 3 days, success from 7, electricity amber between. */
internal fun runOutDisplayColor(colors: HkColors, urgency: RunOutUrgency): Color = when (urgency) {
    RunOutUrgency.Critical -> colors.danger
    RunOutUrgency.Warning -> colors.elec
    RunOutUrgency.Ok -> colors.success
}

/** Lit gauge segments: gas red when low (hk.css `.gauge.is-low`), success when ok. */
internal fun runOutGaugeColor(colors: HkColors, urgency: RunOutUrgency): Color = when (urgency) {
    RunOutUrgency.Critical -> colors.gas
    RunOutUrgency.Warning -> colors.elec
    RunOutUrgency.Ok -> colors.success
}

/** "Mon 3 Dec" */
internal fun weekdayDate(date: LocalDate): String =
    date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH) + " " + shortDate(date)

/** "36.2 kWh at 12.5 kWh/day · lasts until about Mon 3 Dec" (or "empty around …" when critical). */
internal fun runOutCaption(e: RunOutOutlook.Estimate, unit: String): String {
    val rate = "${formatPerDay(e.perDay)} $unit/day"
    return when {
        e.unitsLeft <= 0.0 -> "Probably ran out around ${weekdayDate(e.emptyOn)} at $rate"
        e.urgency == RunOutUrgency.Critical -> "${formatMeter(e.unitsLeft)} $unit at $rate · empty around ${weekdayDate(e.emptyOn)}"
        else -> "${formatMeter(e.unitsLeft)} $unit at $rate · lasts until about ${weekdayDate(e.emptyOn)}"
    }
}

/** Second caption line when the estimate leans on an old reading; null when it's recent. */
internal fun runOutStaleNote(e: RunOutOutlook.Estimate, today: LocalDate): String? =
    if (e.lastReadingOn.daysUntil(today) >= 2) "Estimated from your ${shortDate(e.lastReadingOn)} reading · scan to update" else null

@Composable
fun RunOutCard(
    outlook: RunOutOutlook,
    today: LocalDate,
    onOpenDetails: (() -> Unit)?,
    onTopUp: () -> Unit,
    modifier: Modifier = Modifier,
    unit: String = "kWh",
) {
    HkCard(modifier) {
        when (outlook) {
            is RunOutOutlook.Estimate -> RunOutEstimate(outlook, today, unit, onOpenDetails, onTopUp)
            is RunOutOutlook.NeedsReadings -> NeedsReadingsHero(outlook, "Electricity left", "predict the run-out date", onOpenDetails)
        }
    }
}

@Composable
private fun HeroHeader(label: String, onOpenDetails: (() -> Unit)?) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label.uppercase(), style = HkTheme.type.label, color = HkTheme.colors.text2)
        if (onOpenDetails != null) Text(
            "Details",
            style = HkTheme.type.body.copy(fontSize = 13.sp, fontWeight = FontWeight.Medium),
            color = HkTheme.colors.primaryText,
            modifier = Modifier
                .clip(RoundedCornerShape(HkRadius.xs))
                .clickable(role = Role.Button, onClickLabel = "Open electricity details", onClick = onOpenDetails)
                .padding(horizontal = 4.dp, vertical = 2.dp),
        )
    }
}

@Composable
private fun RunOutEstimate(
    e: RunOutOutlook.Estimate,
    today: LocalDate,
    unit: String,
    onOpenDetails: (() -> Unit)?,
    onTopUp: () -> Unit,
) {
    val tokens = HkTheme.colors
    val caption = runOutCaption(e, unit)
    val stale = runOutStaleNote(e, today)
    val days = formatMeter(e.daysLeft)
    HeroHeader("Electricity left", onOpenDetails)
    Column(Modifier.clearAndSetSemantics { contentDescription = listOfNotNull("Electricity left: about $days days", caption, stale).joinToString(". ") }) {
        Text(
            buildAnnotatedString {
                append(days)
                withStyle(SpanStyle(fontSize = 17.sp, letterSpacing = 0.sp, color = tokens.text)) { append(" days") }
            },
            style = HkTheme.type.display,
            color = runOutDisplayColor(tokens, e.urgency),
            modifier = Modifier.padding(top = 6.dp, bottom = 4.dp),
            maxLines = 1,
        )
        Text(caption, style = HkTheme.type.caption, color = tokens.text2)
        if (stale != null) Text(stale, style = HkTheme.type.caption, color = tokens.text2)
        RunOutGauge(e.gaugeSegments, runOutGaugeColor(tokens, e.urgency), Modifier.padding(vertical = 12.dp))
    }
    // 2.9 (log a top-up) isn't built: scanning the meter after a top-up records the new balance.
    HkButton(
        "Log top-up",
        onTopUp,
        Modifier.fillMaxWidth(),
        variant = HkButtonVariant.Secondary,
        leadingIcon = Icons.Default.Add,
    )
}

/** hk.css `.gauge`: 20 segments, 12 dp tall, 3 dp gaps, 2 dp corners. */
@Composable
private fun RunOutGauge(lit: Int, color: Color, modifier: Modifier = Modifier) {
    val off = HkTheme.colors.surface2
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        repeat(20) { i ->
            Box(
                Modifier
                    .weight(1f)
                    .height(12.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (i < lit) color else off),
            )
        }
    }
}

/**
 * Prototype `#eUsage` hero: what's missing and how far along the household is.
 * [goal] finishes "We'll … after 3 readings": "predict the run-out date" / "show daily use".
 */
@Composable
fun NeedsReadingsCard(n: RunOutOutlook.NeedsReadings, label: String, goal: String, modifier: Modifier = Modifier) {
    HkCard(modifier) { NeedsReadingsHero(n, label, goal, null) }
}

@Composable
private fun NeedsReadingsHero(n: RunOutOutlook.NeedsReadings, label: String, goal: String, onOpenDetails: (() -> Unit)?) {
    val more = n.need - n.have
    HeroHeader(label, onOpenDetails)
    Column(Modifier.semantics(mergeDescendants = true) {}) {
        Row(Modifier.padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            HkIconBadge(Icons.Default.HourglassTop, HkIconTone.Neutral, size = 44.dp)
            Column {
                Text(
                    "Needs $more more reading${if (more == 1) "" else "s"}",
                    style = HkTheme.type.title,
                    color = HkTheme.colors.text,
                )
                Text(
                    "We'll $goal after ${n.need} readings, a day apart.",
                    style = HkTheme.type.caption,
                    color = HkTheme.colors.text2,
                )
            }
        }
        HkProgressBar(n.have.toFloat() / n.need)
        Text(
            "${n.have} of ${n.need} readings",
            style = HkTheme.type.caption,
            color = HkTheme.colors.text2,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

/** Prototype home loading: label, big number, caption, gauge and button blocks. */
@Composable
fun RunOutCardSkeleton(modifier: Modifier = Modifier) {
    HkCard(modifier) {
        HkSkeleton(110.dp, 11.dp)
        HkSkeleton(150.dp, 48.dp, Modifier.padding(top = 10.dp, bottom = 8.dp))
        HkSkeleton(240.dp, 11.dp)
        Box(Modifier.padding(vertical = 14.dp)) { HkSkeleton(1000.dp, 12.dp, Modifier.fillMaxWidth()) }
        HkSkeleton(1000.dp, 44.dp, Modifier.fillMaxWidth(), RoundedCornerShape(HkRadius.md))
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF5F6F7, widthDp = 360, heightDp = 900)
@Composable
private fun RunOutCardPreview() {
    val today = LocalDate(2026, 11, 30)
    fun est(left: Double) = RunOutOutlook.Estimate(
        unitsLeft = left, perDay = 12.5, daysLeft = left / 12.5,
        emptyOn = LocalDate(2026, 12, 3), lastReadingOn = today,
        urgency = RunOutCalculator.urgencyFor(left / 12.5),
    )
    HouseKeeperTheme {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            RunOutCard(est(36.2), today, {}, {})
            RunOutCard(est(20.0), today, {}, {})
            RunOutCard(est(120.0), today, {}, {})
            RunOutCard(RunOutOutlook.NeedsReadings(1), today, {}, {})
            RunOutCardSkeleton()
        }
    }
}
