package de.yanneckreiss.mlkittutorial.home

import de.yanneckreiss.mlkittutorial.ui.components.HkIconTone
import de.yanneckreiss.mlkittutorial.tariff.formatRand as randText
import de.yanneckreiss.mlkittutorial.tariff.MonthCost
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.PropaneTank
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.yanneckreiss.mlkittutorial.entry.data.local.UtilityType
import de.yanneckreiss.mlkittutorial.gas.model.gasColorName
import de.yanneckreiss.mlkittutorial.gas.ui.MiniGasCylinder
import de.yanneckreiss.mlkittutorial.gas.ui.gasDaysLeftColor
import de.yanneckreiss.mlkittutorial.ui.components.HkAppBar
import de.yanneckreiss.mlkittutorial.ui.components.HkIconButton
import androidx.compose.material.icons.outlined.Notifications
import de.yanneckreiss.mlkittutorial.ui.components.HkAvatar
import de.yanneckreiss.mlkittutorial.ui.components.HkAvatarSize
import de.yanneckreiss.mlkittutorial.ui.components.HkAvatarTone
import de.yanneckreiss.mlkittutorial.ui.components.HkButtonVariant
import de.yanneckreiss.mlkittutorial.ui.components.HkCard
import de.yanneckreiss.mlkittutorial.ui.components.HkChevron
import de.yanneckreiss.mlkittutorial.ui.components.HkEmpty
import de.yanneckreiss.mlkittutorial.ui.components.HkEmptyArt
import de.yanneckreiss.mlkittutorial.ui.components.HkIconBadge
import de.yanneckreiss.mlkittutorial.ui.components.HkListRow
import de.yanneckreiss.mlkittutorial.ui.components.HkListValue
import de.yanneckreiss.mlkittutorial.ui.components.HkSkeletonListRow
import de.yanneckreiss.mlkittutorial.ui.components.HkSkeletonTile
import de.yanneckreiss.mlkittutorial.ui.components.HkTileState
import de.yanneckreiss.mlkittutorial.ui.components.HkUtilityTile
import de.yanneckreiss.mlkittutorial.ui.components.icon
import de.yanneckreiss.mlkittutorial.ui.components.iconTone
import de.yanneckreiss.mlkittutorial.ui.theme.HkTheme
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Home dashboard (prototype `#home`, `#eHome`): three tiles to log a reading, the gas and
 * electricity run-out hero, the meter rows, and recent activity in a card. The household
 * switcher (1.6) and offline banner (1.7) come later.
 */
@Composable
fun HomeScreen(
    onScanElectricity: () -> Unit,
    onScanWater: () -> Unit,
    onOpenGas: () -> Unit,
    onOpenUsage: (UtilityType) -> Unit,
    onTopUp: () -> Unit,
    onOpenNotifications: () -> Unit = {},
    hasUnreadAlerts: Boolean = false,
    onOpenReports: () -> Unit = {},
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    HomeContent(state, onScanElectricity, onScanWater, onOpenGas, onOpenUsage, onTopUp, onOpenNotifications, hasUnreadAlerts, onOpenReports)
}

@Composable
internal fun HomeContent(
    state: HomeUiState,
    onScanElectricity: () -> Unit,
    onScanWater: () -> Unit,
    onOpenGas: () -> Unit,
    onOpenUsage: (UtilityType) -> Unit,
    onTopUp: () -> Unit,
    onOpenNotifications: () -> Unit = {},
    hasUnreadAlerts: Boolean = false,
    onOpenReports: () -> Unit = {},
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(HkTheme.colors.bg)
            .verticalScroll(rememberScrollState()),
    ) {
        HkAppBar("House Check") {
            HkIconButton(
                icon = Icons.Outlined.Notifications,
                contentDescription = if (hasUnreadAlerts) "Notifications, new alerts" else "Notifications",
                onClick = onOpenNotifications,
                showBadge = hasUnreadAlerts,
            )
        }
        Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)) {
            // No early returns in here: return@Column breaks Compose 1.5's group stack (crash).
            when {
                state.loading -> HomeLoading()
                else -> HomeLoaded(state, onScanElectricity, onScanWater, onOpenGas, onOpenUsage, onTopUp, onOpenReports)
            }
        }
    }
}

@Composable
private fun HomeLoaded(
    state: HomeUiState,
    onScanElectricity: () -> Unit,
    onScanWater: () -> Unit,
    onOpenGas: () -> Unit,
    onOpenUsage: (UtilityType) -> Unit,
    onTopUp: () -> Unit,
    onOpenReports: () -> Unit,
) {
    // 1.1 Utility tiles
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        HkUtilityTile(
            UtilityType.ELECTRICITY,
            state.electricity?.lastLogged ?: "No readings",
            onScanElectricity,
            Modifier.weight(1f),
        )
        HkUtilityTile(
            UtilityType.WATER,
            state.water?.lastLogged ?: "No readings",
            onScanWater,
            Modifier.weight(1f),
        )
        HkUtilityTile(
            UtilityType.PROPANE,
            state.gas?.let { "Swapped ${shortDate(it.cylinder.usageStartDate)}" } ?: "No cylinder",
            onOpenGas,
            Modifier.weight(1f),
            state = if (state.gas == null) HkTileState.NotTracked else HkTileState.Default,
        )
    }

    if (state.isFirstRun) {
        // 8.1 New household
        HkCard(Modifier.padding(top = 10.dp), contentPadding = PaddingValues(0.dp)) {
            HkEmpty(
                icon = Icons.Default.FlashOn,
                title = "Log your first reading",
                message = "Point the camera at your electricity meter. After 3 readings we can tell you when units will run out.",
                art = HkEmptyArt.Amber,
                actionLabel = "Scan electricity meter",
                actionIcon = Icons.Default.DocumentScanner,
                actionVariant = HkButtonVariant.Primary,
                onAction = onScanElectricity,
            )
        }
    } else {
        // 1.2 Electricity run-out hero
        val runOut = state.electricityRunOut
        if (runOut != null && state.today != null) {
            RunOutCard(runOut, state.today, onOpenDetails = { onOpenUsage(UtilityType.ELECTRICITY) }, onTopUp = onTopUp, modifier = Modifier.padding(top = 10.dp))
        }
        HomeRows(state, onOpenGas, onOpenUsage, onOpenReports)
    }
}

@Composable
private fun HomeRows(state: HomeUiState, onOpenGas: () -> Unit, onOpenUsage: (UtilityType) -> Unit, onOpenReports: () -> Unit) {
    // 1.3 / 1.4 Meter rows
    val rows = buildList<@Composable (Boolean) -> Unit> {
        add { divider -> GasRow(state.gas, onOpenGas, divider) }
        // The hero replaces the electricity row (prototype `#home`); a meter that counts up keeps it.
        if (state.electricityRunOut == null) {
            state.electricity?.let { s -> add { divider -> MeterRow(s, { onOpenUsage(s.utility) }, divider) } }
        }
        state.water?.let { s -> add { divider -> MeterRow(s, { onOpenUsage(s.utility) }, divider) } }
        state.monthCost?.let { c -> add { divider -> MonthCostRow(c, onOpenReports, divider) } }
    }
    HkCard(Modifier.padding(top = 10.dp), contentPadding = PaddingValues(0.dp)) {
        rows.forEachIndexed { i, row -> row(i < rows.lastIndex) }
    }

    // 1.5 Recent activity
    if (state.recent.isNotEmpty()) {
        Text(
            "RECENT ACTIVITY",
            style = HkTheme.type.label,
            color = HkTheme.colors.text2,
            modifier = Modifier.padding(top = 16.dp, bottom = 8.dp),
        )
        HkCard(contentPadding = PaddingValues(0.dp)) {
            state.recent.forEachIndexed { i, item -> ActivityRow(item, showDivider = i < state.recent.lastIndex) }
        }
    }
}

@Composable
private fun GasRow(gas: GasSummary?, onClick: () -> Unit, showDivider: Boolean) {
    if (gas == null) {
        HkListRow(
            title = "Gas",
            supportingText = "No cylinder yet · tap to add",
            leading = { HkIconBadge(Icons.Default.PropaneTank, UtilityType.PROPANE.iconTone()) },
            trailing = { HkChevron() },
            onClick = onClick,
            showDivider = showDivider,
        )
        return
    }
    val c = gas.cylinder
    val p = gas.projection
    val pct = (p.level * 100).roundToInt()
    HkListRow(
        title = "Gas · ${c.sizeKg} kg",
        supportingText = "${gasColorName(c.color)} · $pct% left",
        leading = { MiniGasCylinder(c.color, c.sizeKg, p.level) },
        extra = { MiniBar(p.level.toFloat(), c.color) },
        trailing = {
            HkListValue(
                "${p.daysLeft} d",
                caption = "Order by ${shortDate(p.orderBy)}",
                captionColor = gasDaysLeftColor(p.daysLeft),
            )
        },
        onClick = onClick,
        showDivider = showDivider,
    )
}

/** 1.4 Month cost row: opens Reports, where tariffs are set. */
@Composable
private fun MonthCostRow(c: MonthCost, onClick: () -> Unit, showDivider: Boolean) {
    val change = c.changeVsPrevious
    HkListRow(
        title = c.monthName,
        supportingText = "Month-end est. ${randText(c.monthEnd)}",
        leading = { HkIconBadge(Icons.Outlined.Payments, HkIconTone.Success) },
        trailing = {
            HkListValue(
                randText(c.soFar ?: c.monthEnd),
                caption = monthCostCaption(c),
                captionColor = when {
                    change == null || change.roundToInt() == 0 -> null
                    change > 0 -> HkTheme.colors.danger
                    else -> HkTheme.colors.success
                },
            )
        },
        onClick = onClick,
        showDivider = showDivider,
    )
}

/** "+4% vs Oct", "−3% vs Oct", "so far" (no comparison), or "estimate" before any measured day. */
internal fun monthCostCaption(c: MonthCost): String {
    val change = c.changeVsPrevious
    return when {
        change != null -> {
            val pct = change.roundToInt()
            "${if (pct > 0) "+" else if (pct < 0) "−" else "±"}${kotlin.math.abs(pct)}% vs ${c.previousMonthShort}"
        }
        c.soFar != null -> "so far"
        else -> "estimate"
    }
}

@Composable
private fun MeterRow(s: MeterSummary, onClick: () -> Unit, showDivider: Boolean) {
    val unit = s.utility.defaultUnit
    HkListRow(
        title = s.utility.displayName,
        supportingText = "Last ${formatMeter(s.lastReading.meterReading)} $unit · ${s.lastLogged}",
        leading = { HkIconBadge(s.utility.icon(), s.utility.iconTone()) },
        trailing = {
            if (s.perDay != null) HkListValue(formatPerDay(s.perDay), caption = "$unit/day")
            else HkChevron()
        },
        onClick = onClick,
        showDivider = showDivider,
    )
}

internal fun formatPerDay(v: Double): String =
    if (v >= 100) v.roundToInt().toString() else String.format(Locale.US, if (v < 1) "%.2f" else "%.1f", v)

/** hk.css `.mini`: 4 dp track with the fill in the row's colour. */
@Composable
private fun MiniBar(fraction: Float, color: Color) {
    val shape = RoundedCornerShape(2.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .height(4.dp)
            .clip(shape)
            .background(HkTheme.colors.surface2),
    ) {
        if (fraction > 0f) {
            Row(
                Modifier
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .height(4.dp)
                    .background(color),
            ) {}
        }
    }
}

@Composable
private fun ActivityRow(item: ActivityItem, showDivider: Boolean) {
    val (title, supporting) = activityText(item)
    HkListRow(
        title = title,
        supportingText = supporting,
        leading = { HkAvatar("You", tone = HkAvatarTone.Amber, size = HkAvatarSize.Small) },
        trailing = { Text(item.whenText, style = HkTheme.type.caption, color = HkTheme.colors.text2) },
        showDivider = showDivider,
        modifier = Modifier.semantics(mergeDescendants = true) {
            contentDescription = "$title, $supporting, ${item.whenText}"
        },
    )
}

/** Prototype activity copy: "You logged 3 732.8 kWh" / "You topped up 120.0 kWh for R350". */
internal fun activityText(item: ActivityItem): Pair<String, String> {
    val unit = item.utility.defaultUnit
    return if (item.isTopUp) {
        val paid = item.amountRand?.let { " for R${formatRand(it)}" }.orEmpty()
        "You topped up ${formatMeter(item.value)} $unit$paid" to "Prepaid electricity"
    } else {
        "You logged ${formatMeter(item.value)} $unit" to "${item.utility.displayName} reading"
    }
}

/** Rand without cents when whole ("350"), otherwise two decimals ("349.50"). */
internal fun formatRand(v: Double): String =
    if (v % 1.0 == 0.0) formatMeter(v).removeSuffix(".0") else String.format(Locale.US, "%,.2f", v).replace(',', ' ')

@Composable
private fun HomeLoading() {
    Column(Modifier.semantics { contentDescription = "Loading home" }) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(3) { HkSkeletonTile(Modifier.weight(1f)) }
        }
        RunOutCardSkeleton(Modifier.padding(top = 10.dp))
        HkCard(Modifier.padding(top = 10.dp), contentPadding = PaddingValues(0.dp)) {
            HkSkeletonListRow(showDivider = true)
            HkSkeletonListRow(titleWidth = 100.dp, supportingWidth = 140.dp, showDivider = true)
            HkSkeletonListRow(titleWidth = 90.dp, supportingWidth = 110.dp)
        }
    }
}

