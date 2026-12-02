package de.yanneckreiss.mlkittutorial.usage

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.yanneckreiss.mlkittutorial.entry.data.local.UtilityType
import de.yanneckreiss.mlkittutorial.home.NeedsReadingsCard
import de.yanneckreiss.mlkittutorial.home.RunOutCard
import de.yanneckreiss.mlkittutorial.home.RunOutCardSkeleton
import de.yanneckreiss.mlkittutorial.home.formatMeter
import de.yanneckreiss.mlkittutorial.home.formatPerDay
import de.yanneckreiss.mlkittutorial.home.shortDate
import de.yanneckreiss.mlkittutorial.reports.domain.util.RunOutCalculator
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import de.yanneckreiss.mlkittutorial.home.weekdayDate
import de.yanneckreiss.mlkittutorial.reports.domain.model.MonthOption
import de.yanneckreiss.mlkittutorial.reports.domain.util.DailyUsage
import de.yanneckreiss.mlkittutorial.reports.domain.util.ReportStatsCalculator
import de.yanneckreiss.mlkittutorial.reports.ui.components.DailyUsageChart
import de.yanneckreiss.mlkittutorial.reports.ui.components.changeFooter
import de.yanneckreiss.mlkittutorial.reports.ui.components.formatAmount
import de.yanneckreiss.mlkittutorial.ui.components.HkAppBar
import de.yanneckreiss.mlkittutorial.ui.components.HkButtonVariant
import de.yanneckreiss.mlkittutorial.ui.components.HkCard
import de.yanneckreiss.mlkittutorial.ui.components.HkEmpty
import de.yanneckreiss.mlkittutorial.ui.components.HkIconBadge
import de.yanneckreiss.mlkittutorial.ui.components.HkIconButton
import de.yanneckreiss.mlkittutorial.ui.components.HkListRow
import de.yanneckreiss.mlkittutorial.ui.components.HkSkeletonListRow
import de.yanneckreiss.mlkittutorial.ui.components.HkStat
import de.yanneckreiss.mlkittutorial.ui.components.HkStatFooter
import de.yanneckreiss.mlkittutorial.ui.components.HkStatGrid
import de.yanneckreiss.mlkittutorial.ui.components.icon
import de.yanneckreiss.mlkittutorial.ui.components.iconTone
import de.yanneckreiss.mlkittutorial.ui.theme.HkRadius
import de.yanneckreiss.mlkittutorial.ui.theme.HkTheme
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale

/**
 * Usage detail for electricity or water (prototype `#usageE`, `#usageW`, `#eUsage`; progress 3.1/3.2):
 * the run-out hero (prepaid electricity) or per-day stats, this month's daily bars with the
 * biggest spike explained, and the latest readings.
 */
@Composable
fun UsageScreen(
    onNavigateBack: () -> Unit,
    onScan: (UtilityType) -> Unit,
    /** Opens this utility's reading history; null hides the history icon and "See all". */
    onOpenHistory: ((UtilityType) -> Unit)?,
    onTopUp: () -> Unit,
    viewModel: UsageViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    UsageContent(state, onNavigateBack, { onScan(state.utility) }, onOpenHistory?.let { open -> { open(state.utility) } }, onTopUp)
}

@Composable
internal fun UsageContent(
    state: UsageUiState,
    onNavigateBack: () -> Unit,
    onScan: () -> Unit,
    onOpenHistory: (() -> Unit)?,
    onTopUp: () -> Unit = onScan,
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(HkTheme.colors.bg)
            .verticalScroll(rememberScrollState()),
    ) {
        HkAppBar(
            state.utility.displayName,
            onBack = onNavigateBack,
            actions = { if (onOpenHistory != null) HkIconButton(Icons.Default.History, "Reading history", onOpenHistory) },
        )
        Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)) {
            // No early returns here (Compose 1.5 group-stack crash, memory.md).
            if (state.loading || state.month == null || state.dailyUsage == null || state.today == null) {
                UsageLoading()
            } else {
                UsageLoaded(state, state.month, state.dailyUsage, onScan, onOpenHistory, onTopUp)
            }
        }
    }
}

@Composable
private fun UsageLoaded(
    state: UsageUiState,
    month: MonthOption,
    daily: DailyUsage,
    onScan: () -> Unit,
    onOpenHistory: (() -> Unit)?,
    onTopUp: () -> Unit,
) {
    val unit = state.utility.defaultUnit
    when (val top = state.top) {
        is UsageTop.RunOut -> RunOutCard(top.estimate, state.today!!, onOpenDetails = null, onTopUp = onTopUp, unit = unit)
        is UsageTop.NeedsReadings -> NeedsReadingsCard(
            top.needs,
            label = if (state.utility == UtilityType.ELECTRICITY) "Electricity left" else "Daily ${state.utility.displayName.lowercase()} use",
            goal = if (state.utility == UtilityType.ELECTRICITY) "predict the run-out date" else "show daily use",
        )
        is UsageTop.Stats -> HkStatGrid(usageStatCells(top, unit, month, state.today!!))
        null -> Unit
    }

    if (daily.hasEnoughData) {
        DailyUsageChart(daily, state.utility, month, Modifier.padding(top = 10.dp))
        state.anomaly?.let { AnomalyNote(it, unit, state.utility) }
    } else {
        val (title, message) = emptyChartCopy(state.lastReadingOn, month)
        HkCard(Modifier.padding(top = 10.dp), contentPadding = PaddingValues(0.dp)) {
            HkEmpty(
                icon = Icons.Default.BarChart,
                title = title,
                message = message,
                actionLabel = "Scan ${state.utility.displayName.lowercase()} meter",
                actionIcon = Icons.Default.DocumentScanner,
                actionVariant = HkButtonVariant.Primary,
                onAction = onScan,
            )
        }
    }

    if (state.latest.isNotEmpty()) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 16.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("LATEST READINGS", style = HkTheme.type.label, color = HkTheme.colors.text2)
            if (onOpenHistory != null) Text(
                "See all",
                style = HkTheme.type.body.copy(fontSize = 13.sp, fontWeight = FontWeight.Medium),
                color = HkTheme.colors.primaryText,
                modifier = Modifier
                    .clip(RoundedCornerShape(HkRadius.xs))
                    .clickable(role = Role.Button, onClickLabel = "Open reading history", onClick = onOpenHistory)
                    .padding(horizontal = 4.dp, vertical = 2.dp),
            )
        }
        HkCard(contentPadding = PaddingValues(0.dp)) {
            state.latest.forEachIndexed { i, r ->
                HkListRow(
                    title = "${formatMeter(r.value)} $unit",
                    supportingText = "${r.whenText} · You",
                    leading = { HkIconBadge(state.utility.icon(), state.utility.iconTone()) },
                    showDivider = i < state.latest.lastIndex,
                    monoTitle = true,
                )
            }
        }
    }
}

/** Water, or electricity that isn't prepaid: per day (recent week) and month-end use (prototype `#usageW`). */
internal fun usageStatCells(top: UsageTop.Stats, unit: String, month: MonthOption, today: LocalDate): List<HkStat> {
    val prevShort = Month.of(if (month.month == 1) 12 else month.month - 1).getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
    val perDay = HkStat(
        label = "Per day",
        value = top.recent?.perDay?.let(::formatPerDay),
        unit = unit,
        footer = HkStatFooter.Note(top.recent?.let { perDayWindow(it, today) } ?: "No use measured yet"),
    )
    val stats = top.month
    val needs = (ReportStatsCalculator.MIN_READINGS - stats.readingsInMonth).coerceAtLeast(1)
    val monthEnd = HkStat(
        label = "Month-end use",
        value = stats.monthUse?.let(::formatAmount),
        unit = unit,
        footer = when {
            stats.monthUse == null -> HkStatFooter.Note("Needs $needs more this month")
            stats.changeVsPrevious != null -> changeFooter(stats.changeVsPrevious, prevShort)
            else -> HkStatFooter.Note("No $prevShort data to compare")
        },
    )
    return listOf(perDay, monthEnd)
}

/** "Last 8 days" when the rate is current, "13 days to 28 Oct" when the newest reading is older. */
internal fun perDayWindow(r: RunOutCalculator.RecentRate, today: LocalDate): String {
    val days = "${r.days} day${if (r.days == 1) "" else "s"}"
    return if (r.until.daysUntil(today) <= 2) "Last $days" else "$days to ${shortDate(r.until)}"
}

/** Empty chart copy: no readings at all, or none yet this month. */
internal fun emptyChartCopy(lastReading: LocalDate?, month: MonthOption): Pair<String, String> {
    val monthName = month.displayName.substringBefore(' ')
    return if (lastReading == null || lastReading.monthNumber == month.month && lastReading.year == month.year) {
        "No daily usage yet" to "Daily bars appear once there are 2 readings on different days."
    } else {
        "No readings in $monthName yet" to "Your last reading was ${shortDate(lastReading)}. Scan the meter to see $monthName's daily use."
    }
}

/** "Higher than usual around Wed 18 Nov: 19.0 kWh a day, 62% above your 11.7 average." */
internal fun anomalyText(a: UsageAnomaly, unit: String): String =
    "Higher than usual around ${weekdayDate(a.date)}: ${formatPerDay(a.value)} $unit a day, " +
        "${a.percentAbove}% above your ${formatPerDay(a.average)} average."

@Composable
private fun AnomalyNote(a: UsageAnomaly, unit: String, utility: UtilityType) {
    Row(
        Modifier
            .padding(top = 10.dp, start = 4.dp, end = 4.dp)
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            if (utility == UtilityType.ELECTRICITY) Icons.Default.Warning else Icons.Default.Info,
            contentDescription = null,
            tint = HkTheme.colors.text2,
            modifier = Modifier.size(18.dp),
        )
        Text(anomalyText(a, unit), style = HkTheme.type.bodySmall, color = HkTheme.colors.text2)
    }
}

@Composable
private fun UsageLoading() {
    Column(Modifier.semantics { contentDescription = "Loading usage" }) {
        RunOutCardSkeleton()
        DailyUsageChart(
            DailyUsage(emptyList(), null),
            UtilityType.ELECTRICITY,
            MonthOption("", "", 2000, 1),
            Modifier.padding(top = 10.dp),
            loading = true,
        )
        HkCard(Modifier.padding(top = 26.dp), contentPadding = PaddingValues(0.dp)) {
            HkSkeletonListRow(showDivider = true)
            HkSkeletonListRow(showDivider = true)
            HkSkeletonListRow()
        }
    }
}
