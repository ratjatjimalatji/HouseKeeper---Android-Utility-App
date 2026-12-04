package de.yanneckreiss.mlkittutorial.reports.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import de.yanneckreiss.mlkittutorial.entry.data.local.UtilityType
import de.yanneckreiss.mlkittutorial.export.ExportFormat
import de.yanneckreiss.mlkittutorial.gas.ui.CylinderDatePickerDialog
import de.yanneckreiss.mlkittutorial.reports.domain.util.PeriodEstimate
import de.yanneckreiss.mlkittutorial.reports.domain.util.PeriodPreset
import de.yanneckreiss.mlkittutorial.reports.domain.util.PeriodSelection
import de.yanneckreiss.mlkittutorial.reports.domain.util.ReportConfidence
import de.yanneckreiss.mlkittutorial.ui.components.HkBottomSheet
import de.yanneckreiss.mlkittutorial.ui.components.HkButton
import de.yanneckreiss.mlkittutorial.ui.components.HkButtonSize
import de.yanneckreiss.mlkittutorial.ui.components.HkChip
import de.yanneckreiss.mlkittutorial.ui.components.HkConfidence
import de.yanneckreiss.mlkittutorial.ui.components.HkSegment
import de.yanneckreiss.mlkittutorial.ui.components.HkSegmentedControl
import de.yanneckreiss.mlkittutorial.ui.components.HkStat
import de.yanneckreiss.mlkittutorial.ui.components.HkStatFooter
import de.yanneckreiss.mlkittutorial.ui.components.HkStatGrid
import de.yanneckreiss.mlkittutorial.tariff.UnitRate
import de.yanneckreiss.mlkittutorial.tariff.formatRand
import de.yanneckreiss.mlkittutorial.ui.components.shortName
import de.yanneckreiss.mlkittutorial.ui.theme.HkTheme
import kotlinx.datetime.LocalDate
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale

/**
 * Custom period sheet (prototype `#period`): presets or picked dates → expected use, confidence
 * and what it's based on, plus the cost when a tariff is set. There's no weather adjustment yet,
 * so the copy says what the estimate really is.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomPeriodSheet(
    utility: UtilityType,
    selection: PeriodSelection,
    estimate: PeriodEstimate?,
    today: LocalDate,
    rate: UnitRate?,
    onSelect: (PeriodSelection) -> Unit,
    onDismiss: () -> Unit,
) {
    var picking by remember { mutableStateOf<PickStep?>(null) }
    var pickedStart by remember { mutableStateOf<LocalDate?>(null) }

    HkBottomSheet(
        onDismissRequest = onDismiss,
        title = "Custom period",
        subtitle = "Expected ${utility.shortName().lowercase()} use${if (rate != null) " and cost" else ""} for any dates",
    ) {
        FlowRow(
            Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PeriodPreset.entries.forEach { p ->
                HkChip(p.label, selection == PeriodSelection.Preset(p), { onSelect(PeriodSelection.Preset(p)) })
            }
            HkChip(
                text = "Pick dates",
                selected = selection is PeriodSelection.Dates,
                onClick = { picking = PickStep.Start },
                leadingIcon = Icons.Default.Event,
            )
        }

        HkStatGrid(periodStatCells(utility, estimate, rate))
        Text(
            periodBasis(utility, estimate),
            style = HkTheme.type.caption,
            color = HkTheme.colors.text2,
            modifier = Modifier.padding(top = 10.dp, bottom = 14.dp),
        )
        HkButton(
            text = "Done",
            onClick = onDismiss,
            size = HkButtonSize.Large,
            modifier = Modifier.fillMaxWidth(),
        )
    }

    when (picking) {
        PickStep.Start -> CylinderDatePickerDialog(
            initialDate = (selection as? PeriodSelection.Dates)?.start ?: today,
            onDateSelected = { pickedStart = it; picking = PickStep.End },
            onDismiss = { picking = null },
            earliest = today,
            title = "Period starts",
        )
        PickStep.End -> {
            val start = pickedStart ?: today
            CylinderDatePickerDialog(
                initialDate = maxOf((selection as? PeriodSelection.Dates)?.end ?: start, start),
                onDateSelected = { onSelect(PeriodSelection.Dates(start, it)); picking = null },
                onDismiss = { picking = null },
                earliest = start,
                title = "Period ends",
            )
        }
        null -> Unit
    }
}

private enum class PickStep { Start, End }

/** "3 Dec – 16 Dec" (with years when they differ from the start's). */
internal fun periodRangeLabel(start: LocalDate, end: LocalDate): String {
    fun d(x: LocalDate) = "${x.dayOfMonth} ${Month.of(x.monthNumber).getDisplayName(TextStyle.SHORT, Locale.ENGLISH)}"
    return if (start.year == end.year) "${d(start)} – ${d(end)}" else "${d(start)} ${start.year} – ${d(end)} ${end.year}"
}

internal fun periodStatCells(utility: UtilityType, estimate: PeriodEstimate?, rate: UnitRate? = null): List<HkStat> {
    val unit = utility.defaultUnit
    val range = estimate?.let { periodRangeLabel(it.start, it.end) } ?: "Period"
    val use = HkStat(
        label = range,
        value = estimate?.use?.let(::formatAmount),
        unit = unit,
        footer = HkStatFooter.Confidence(estimate?.rate?.confidence?.toHkConfidence()),
    )
    val cost = HkStat(
        label = "Expected cost",
        value = rate?.let { r -> estimate?.use?.let { formatRand(it * r.perUnit) } },
        footer = HkStatFooter.Note(rate?.let { "at ${it.label}" } ?: "Set a tariff"),
    )
    return listOf(use, cost)
}

internal fun periodBasis(utility: UtilityType, estimate: PeriodEstimate?): String {
    val rate = estimate?.rate
    val dayWord = if (estimate?.days == 1) "day" else "days"
    return when {
        rate == null && utility == UtilityType.PROPANE ->
            "Log a used-up cylinder to estimate gas for a period."
        rate == null -> "Log 2 readings on different days to estimate a period."
        rate.cylinders != null ->
            "${estimate.days} $dayWord at ${String.format(Locale.US, "%.2f", rate.perDay)} kg/day, " +
                "the average of ${rate.cylinders} used-up cylinder${if (rate.cylinders == 1) "" else "s"}."
        else ->
            "${estimate.days} $dayWord at ${formatAmount(rate.perDay)} ${utility.defaultUnit}/day, " +
                "your average over ${rate.measuredDays} days of readings" +
                (rate.until?.let { " up to ${it.dayOfMonth} ${Month.of(it.monthNumber).getDisplayName(TextStyle.SHORT, Locale.ENGLISH)}." } ?: ".")
    }
}

private fun ReportConfidence.toHkConfidence() = when (this) {
    ReportConfidence.Low -> HkConfidence.Low
    ReportConfidence.Medium -> HkConfidence.Medium
    ReportConfidence.High -> HkConfidence.High
}

/**
 * Export sheet (prototype `#export`): PDF report or CSV readings, shared through Android's share
 * sheet. "Copy link" needs the backend's expiring links (spec: S3), so it isn't offered yet.
 */
@Composable
fun ExportSheet(
    utility: UtilityType,
    monthName: String,
    readings: Int,
    onShare: (ExportFormat) -> Unit,
    onDismiss: () -> Unit,
) {
    var format by rememberSaveable { mutableStateOf(ExportFormat.Pdf) }
    HkBottomSheet(
        onDismissRequest = onDismiss,
        title = "Export ${monthName.substringBefore(' ')}",
        subtitle = "${utility.displayName} · $readings reading${if (readings == 1) "" else "s"}",
    ) {
        HkSegmentedControl(
            segments = listOf(
                HkSegment(ExportFormat.Pdf, "PDF report", Icons.Default.PictureAsPdf),
                HkSegment(ExportFormat.Csv, "CSV readings", Icons.Default.TableChart),
            ),
            selected = format,
            onSelect = { format = it },
        )
        Text(
            if (format == ExportFormat.Pdf) "Period, totals, daily chart and reading list."
            else "One row per reading: date, reading, change and unit.",
            style = HkTheme.type.bodySmall,
            color = HkTheme.colors.text2,
            modifier = Modifier.padding(top = 12.dp, bottom = 14.dp),
        )
        HkButton(
            text = "Share",
            onClick = { onShare(format) },
            leadingIcon = Icons.Default.Share,
            size = HkButtonSize.Large,
            modifier = Modifier.fillMaxWidth(),
            enabled = readings > 0,
        )
        if (readings == 0) {
            Text(
                "No readings in ${monthName.substringBefore(' ')} to export.",
                style = HkTheme.type.caption,
                color = HkTheme.colors.text2,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
            )
        }
    }
}
