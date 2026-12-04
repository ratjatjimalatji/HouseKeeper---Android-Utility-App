package de.yanneckreiss.mlkittutorial.reports.ui

import de.yanneckreiss.mlkittutorial.ui.components.showHkSnackbar
import de.yanneckreiss.mlkittutorial.ui.components.HkSnackbarTone
import de.yanneckreiss.mlkittutorial.ui.components.HkSnackbarHost
import de.yanneckreiss.mlkittutorial.tariff.TariffSheet
import kotlinx.coroutines.launch
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.material3.SnackbarHostState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PropaneTank
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.yanneckreiss.mlkittutorial.entry.data.local.UtilityType
import de.yanneckreiss.mlkittutorial.export.ReportExporter
import de.yanneckreiss.mlkittutorial.reports.domain.model.MonthOption
import de.yanneckreiss.mlkittutorial.reports.domain.model.ReportsUiState
import de.yanneckreiss.mlkittutorial.reports.domain.util.DayKind
import de.yanneckreiss.mlkittutorial.reports.domain.util.ReportStatsCalculator
import de.yanneckreiss.mlkittutorial.reports.ui.components.CustomPeriodSheet
import de.yanneckreiss.mlkittutorial.reports.ui.components.DailyUsageChart
import de.yanneckreiss.mlkittutorial.reports.ui.components.ExportSheet
import de.yanneckreiss.mlkittutorial.reports.ui.components.GasReportStatGrid
import de.yanneckreiss.mlkittutorial.reports.ui.components.ReportStatGrid
import de.yanneckreiss.mlkittutorial.reports.ui.components.formatAmount
import de.yanneckreiss.mlkittutorial.reports.viewmodel.ReportsViewModel
import de.yanneckreiss.mlkittutorial.ui.components.HkAppBar
import de.yanneckreiss.mlkittutorial.ui.components.HkButton
import de.yanneckreiss.mlkittutorial.ui.components.HkButtonVariant
import de.yanneckreiss.mlkittutorial.ui.components.HkCard
import de.yanneckreiss.mlkittutorial.ui.components.HkChip
import de.yanneckreiss.mlkittutorial.ui.components.HkEmpty
import de.yanneckreiss.mlkittutorial.ui.components.HkIconButton
import de.yanneckreiss.mlkittutorial.ui.components.HkSkeleton
import de.yanneckreiss.mlkittutorial.ui.theme.HkRadius
import androidx.compose.foundation.shape.RoundedCornerShape
import de.yanneckreiss.mlkittutorial.ui.components.HkSkeletonTile
import de.yanneckreiss.mlkittutorial.ui.components.HkUtilityTile
import de.yanneckreiss.mlkittutorial.ui.theme.HkSpacing
import de.yanneckreiss.mlkittutorial.ui.theme.HkTheme

/**
 * Monthly report (prototype `#reports`, empty `#eReports`): the Home utility tiles pick the
 * utility and show each one's month-end estimate, month chips + Custom, the stat grid, the daily
 * bar chart with its explanation, and Custom period / Export.
 */
@Composable
fun ReportsScreen(
    onNavigateBack: (() -> Unit)?,
    onLogReading: (UtilityType) -> Unit = {},
    viewModel: ReportsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var sheet by rememberSaveable { mutableStateOf<ReportsSheet?>(null) }
    val isGas = state.selectedUtility == UtilityType.PROPANE
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Scaffold(
        containerColor = HkTheme.colors.bg,
        snackbarHost = { HkSnackbarHost(snackbar) },
        topBar = {
            HkAppBar(title = "Reports", onBack = onNavigateBack) {
                HkIconButton(Icons.Default.DateRange, "Custom period", { sheet = ReportsSheet.Period })
                // Gas has no readings to export yet (cylinder history isn't in the export).
                if (!isGas) HkIconButton(Icons.Default.IosShare, "Export", { sheet = ReportsSheet.Export })
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = HkSpacing.gutter, end = HkSpacing.gutter, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item { UtilityTiles(state) { viewModel.setUtilityFilter(it) } }
            item {
                if (state.isLoading) {
                    // Prototype Reports loading: three chip-sized blocks.
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        repeat(3) { HkSkeleton(80.dp, 32.dp, shape = RoundedCornerShape(HkRadius.sm)) }
                    }
                } else MonthChips(
                    months = state.availableMonths,
                    selected = state.selectedMonth,
                    onSelect = viewModel::setSelectedMonth,
                    onCustom = { sheet = ReportsSheet.Period },
                )
            }
            item {
                val openTariffs = { sheet = ReportsSheet.Tariffs }
                if (isGas) GasReportStatGrid(state.gas, state.selectedMonth, loading = state.isLoading, rate = state.rate, onTariff = openTariffs)
                else ReportStatGrid(
                    state.stats, state.selectedUtility, state.selectedMonth,
                    loading = state.isLoading, rate = state.rate, daily = state.dailyUsage, onTariff = openTariffs,
                )
            }
            item {
                if (!state.isLoading && !hasEnoughData(state)) {
                    NotEnoughDataCard(state) { onLogReading(state.selectedUtility) }
                } else {
                    DailyUsageChart(
                        usage = if (isGas) state.gas.daily else state.dailyUsage,
                        utility = state.selectedUtility,
                        month = state.selectedMonth,
                        loading = state.isLoading,
                        footnote = chartFootnote(state),
                    )
                }
            }
            // The prototype's loading state has no actions: there's nothing to act on yet.
            if (!state.isLoading) item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HkButton(
                        text = "Custom period",
                        onClick = { sheet = ReportsSheet.Period },
                        variant = HkButtonVariant.Secondary,
                        leadingIcon = Icons.Default.Event,
                        modifier = Modifier.weight(1f),
                    )
                    if (!isGas) {
                        HkButton(
                            text = "Export",
                            onClick = { sheet = ReportsSheet.Export },
                            variant = HkButtonVariant.Secondary,
                            leadingIcon = Icons.Default.PictureAsPdf,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }

    when (sheet) {
        ReportsSheet.Period -> CustomPeriodSheet(
            utility = state.selectedUtility,
            selection = state.period,
            estimate = state.periodEstimate,
            today = state.today,
            rate = state.rate,
            onSelect = viewModel::setPeriod,
            onDismiss = { sheet = null },
        )
        ReportsSheet.Export -> ExportSheet(
            utility = state.selectedUtility,
            monthName = state.selectedMonth.displayName,
            readings = state.exportRows.size,
            onShare = { format ->
                ReportExporter.share(context, state.export, format)
                sheet = null
            },
            onDismiss = { sheet = null },
        )
        ReportsSheet.Tariffs -> TariffSheet(
            initialUtility = state.selectedUtility,
            onDismiss = { sheet = null },
            onSaved = {
                sheet = null
                scope.launch { snackbar.showHkSnackbar("Tariff saved. Costs updated.", icon = Icons.Default.CheckCircle, tone = HkSnackbarTone.Success) }
            },
        )
        null -> Unit
    }
}

private enum class ReportsSheet { Period, Export, Tariffs }

/** Same tiles as Home (progress 4.1): the value is each utility's month-end (or month) use. */
@Composable
private fun UtilityTiles(state: ReportsUiState, onSelect: (UtilityType) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(UtilityType.ELECTRICITY, UtilityType.WATER, UtilityType.PROPANE).forEach { u ->
            if (state.isLoading) {
                HkSkeletonTile(Modifier.weight(1f))
            } else {
                HkUtilityTile(
                    utility = u,
                    supportingText = state.tileValues[u]?.let { "${formatAmount(it)} ${u.defaultUnit}" } ?: "—",
                    onClick = { onSelect(u) },
                    modifier = Modifier
                        .weight(1f)
                        .semantics {
                            role = Role.Tab
                            selected = state.selectedUtility == u
                        },
                    selected = state.selectedUtility == u,
                    supportingIsValue = true,
                )
            }
        }
    }
}

@Composable
private fun MonthChips(
    months: List<MonthOption>,
    selected: MonthOption,
    onSelect: (MonthOption) -> Unit,
    onCustom: () -> Unit,
) {
    // A plain scrolling Row: a LazyRow keyed on months jumps to "Custom" when the months load.
    Row(
        Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        months.forEach { m ->
            HkChip(
                text = "${m.displayName.substringBefore(' ').take(3)} ${m.year}",
                selected = m.monthKey == selected.monthKey,
                onClick = { onSelect(m) },
            )
        }
        HkChip(text = "Custom", selected = false, onClick = onCustom, leadingIcon = Icons.Default.Event)
    }
}

private fun hasEnoughData(state: ReportsUiState): Boolean =
    if (state.selectedUtility == UtilityType.PROPANE) state.gas.daily.hasEnoughData
    else state.dailyUsage.hasEnoughData

/** `#eReports`: what's missing and the one action that fixes it. */
@Composable
private fun NotEnoughDataCard(state: ReportsUiState, onLog: () -> Unit) {
    HkCard(contentPadding = PaddingValues(0.dp)) {
        if (state.selectedUtility == UtilityType.PROPANE) {
            HkEmpty(
                icon = Icons.Outlined.Insights,
                title = if (state.gas.finishedCylinders == 0) "Gas reports need a used-up cylinder" else "No gas cylinder in use this month",
                message = "Gas use is estimated from cylinder swaps. When a cylinder runs out, mark it used up and log the new one.",
                actionLabel = "Open gas tracker",
                actionIcon = Icons.Default.PropaneTank,
                onAction = onLog,
            )
        } else {
            val n = state.stats.readingsInMonth
            val month = state.selectedMonth.displayName.substringBefore(' ')
            val more = (ReportStatsCalculator.MIN_READINGS - n).coerceAtLeast(1)
            HkEmpty(
                icon = Icons.Outlined.Insights,
                title = "Reports need a few more readings",
                message = when (n) {
                    0 -> "No ${state.selectedUtility.displayName.lowercase()} readings in $month. Log ${ReportStatsCalculator.MIN_READINGS}, a day apart, to see daily usage and a month-end estimate."
                    1 -> "You have 1 reading in $month. Log $more more, a day apart, to see daily usage and a month-end estimate."
                    else -> "You have $n readings in $month, all on the same day. Log another on a different day to see daily usage."
                },
                actionLabel = "Log a reading",
                actionIcon = Icons.Default.DocumentScanner,
                onAction = onLog,
            )
        }
    }
}

/** Under the chart: gas says how it's estimated; readings say whether anything was unusual. */
private fun chartFootnote(state: ReportsUiState): (@Composable () -> Unit)? {
    if (state.isLoading) return null
    return when {
        state.selectedUtility == UtilityType.PROPANE -> {
            { ChartNote(Icons.Outlined.Info, "Estimated from cylinder swaps.", "Gas use is spread evenly between swaps, so daily changes aren't shown.") }
        }
        else -> {
            val unusual = state.dailyUsage.days.count { it.kind == DayKind.Anomaly }
            if (unusual > 0) {
                { ChartNote(Icons.Outlined.WarningAmber, "Unusual use on $unusual ${if (unusual == 1) "day" else "days"}.", "Tap a red bar to see the day.") }
            } else {
                { ChartNote(Icons.Outlined.Info, "No unusual use this month.", "Every measured day is within the normal range.") }
            }
        }
    }
}

@Composable
private fun ChartNote(icon: ImageVector, lead: String, rest: String) {
    val tokens = HkTheme.colors
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
        Icon(icon, null, tint = tokens.text2, modifier = Modifier.size(18.dp))
        Text(
            buildAnnotatedString {
                pushStyle(SpanStyle(color = tokens.text, fontWeight = FontWeight.SemiBold))
                append(lead)
                pop()
                append(" ")
                append(rest)
            },
            style = HkTheme.type.bodySmall,
            color = tokens.text2,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
