package de.yanneckreiss.mlkittutorial.gas.ui

import de.yanneckreiss.mlkittutorial.ui.theme.HkTheme
import de.yanneckreiss.mlkittutorial.ui.components.HkIconButton
import de.yanneckreiss.mlkittutorial.ui.components.HkEmpty
import de.yanneckreiss.mlkittutorial.ui.components.HkCard
import de.yanneckreiss.mlkittutorial.ui.components.showHkSnackbar
import de.yanneckreiss.mlkittutorial.ui.components.HkSnackbarTone
import de.yanneckreiss.mlkittutorial.ui.components.HkSnackbarHost
import de.yanneckreiss.mlkittutorial.ui.components.HkTag
import de.yanneckreiss.mlkittutorial.ui.components.HkBadgeTone
import de.yanneckreiss.mlkittutorial.ui.components.HkBadge
import de.yanneckreiss.mlkittutorial.ui.components.HkSegment
import de.yanneckreiss.mlkittutorial.ui.components.HkSegmentedControl
import de.yanneckreiss.mlkittutorial.ui.components.HkTextField
import de.yanneckreiss.mlkittutorial.ui.components.HkButtonSize
import de.yanneckreiss.mlkittutorial.ui.components.HkButton
import android.annotation.SuppressLint
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.yanneckreiss.mlkittutorial.entry.data.TaskViewModel.EntryViewModel
import de.yanneckreiss.mlkittutorial.gas.model.CylinderSizeInfoList
import de.yanneckreiss.mlkittutorial.gas.model.GasCylinder
import de.yanneckreiss.mlkittutorial.gas.model.GasHeroPanel
import de.yanneckreiss.mlkittutorial.gas.model.GasProjection
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.daysUntil
import de.yanneckreiss.mlkittutorial.gas.model.GasHeroPanels
import de.yanneckreiss.mlkittutorial.gas.viewmodel.GasCylinderViewModel
import de.yanneckreiss.mlkittutorial.home.shortDate
import de.yanneckreiss.mlkittutorial.home.weekdayDate
import de.yanneckreiss.mlkittutorial.ui.components.HkAppBar
import de.yanneckreiss.mlkittutorial.ui.components.HkBar
import de.yanneckreiss.mlkittutorial.ui.components.HkBarAxis
import de.yanneckreiss.mlkittutorial.ui.components.HkBarChart
import de.yanneckreiss.mlkittutorial.ui.components.HkBarKind
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.sp
import kotlinx.datetime.Clock
import kotlinx.datetime.todayIn
import java.util.Locale
import kotlinx.coroutines.launch
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime


/**
 * Tracker hero (prototype `#gas`): status badge and pager, the cylinder drawn in its own colour
 * and size with its projected level, and a side panel with days left and the next 14 days.
 * Page 1 is the new (dashed) cylinder; then the active one, then newest first.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun CylinderHeroVisualCard(
    savedCylinders: List<GasCylinder>,
    focusedCylinder: GasCylinder,
    isSavedCylinder: Boolean,
    today: LocalDate,
    newCylinderDraft: GasCylinder?,
    onSelectCylinder: (GasCylinder) -> Unit,
    onAddNewCylinder: () -> Unit,
    onTapCycleColor: () -> Unit,
    modifier: Modifier = Modifier
) {
    val type = HkTheme.type
    val colors = HkTheme.colors
    val coroutineScope = rememberCoroutineScope()
    val totalPages = savedCylinders.size + 1
    fun pageOf(c: GasCylinder): Int = savedCylinders.indexOfFirst { it.id == c.id } + 1
    // Opens on the focused cylinder (the active one when the screen opens), not on page 1.
    val pagerState = rememberPagerState(initialPage = pageOf(focusedCylinder)) { totalPages }

    // Follow the focused cylinder when it changes elsewhere (history row, new-cylinder button).
    LaunchedEffect(focusedCylinder.id, savedCylinders) {
        val target = pageOf(focusedCylinder)
        if (target in 0 until totalPages && pagerState.currentPage != target) {
            pagerState.animateScrollToPage(target)
        }
    }

    // Focus the cylinder the user swiped to.
    LaunchedEffect(pagerState.settledPage) {
        val page = pagerState.settledPage
        if (page == 0) {
            if (isSavedCylinder) onAddNewCylinder()
        } else {
            savedCylinders.getOrNull(page - 1)?.let { if (it.id != focusedCylinder.id) onSelectCylinder(it) }
        }
    }

    val current = pagerState.currentPage
    val currentIsNew = current == 0
    val currentCylinder = if (currentIsNew) null else savedCylinders.getOrNull(current - 1)

    HkCard(modifier = modifier, contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 14.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            when {
                currentIsNew -> HkBadge("New cylinder", HkBadgeTone.Info, icon = Icons.Default.AddCircle)
                currentCylinder?.isActive == true -> HkBadge("Active in service", HkBadgeTone.Success, icon = Icons.Default.LocalFireDepartment)
                else -> HkBadge("Used up", HkBadgeTone.Neutral, icon = Icons.Default.History)
            }
            Spacer(Modifier.weight(1f))
            HkIconButton(
                icon = Icons.Default.ChevronLeft,
                contentDescription = "Previous cylinder",
                onClick = { coroutineScope.launch { pagerState.animateScrollToPage(current - 1) } },
                enabled = current > 0,
                bare = true
            )
            Text(
                "${current + 1}/$totalPages",
                style = type.label,
                color = colors.text2,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(min = 34.dp)
            )
            HkIconButton(
                icon = Icons.Default.ChevronRight,
                contentDescription = "Next cylinder",
                onClick = { coroutineScope.launch { pagerState.animateScrollToPage(current + 1) } },
                enabled = current < totalPages - 1,
                bare = true
            )
        }

        HorizontalPager(
            state = pagerState,
            pageSpacing = 16.dp,
            verticalAlignment = Alignment.Bottom,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp)
        ) { page ->
            val isNew = page == 0
            // The focused page shows the form's draft, so size/colour/status edits preview live.
            val shown = when {
                isNew -> when {
                    !isSavedCylinder -> focusedCylinder
                    // Keep the size and colour picked before swiping away.
                    else -> newCylinderDraft ?: GasCylinder(usageStartDate = today, boughtDate = today)
                }
                savedCylinders[page - 1].id == focusedCylinder.id -> focusedCylinder
                else -> savedCylinders[page - 1]
            }
            val panel = remember(shown, isNew, savedCylinders, today) {
                GasHeroPanels.panelFor(shown, isNew, savedCylinders, today)
            }
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(width = 138.dp, height = 272.dp), contentAlignment = Alignment.BottomCenter) {
                    PropaneGasCylinderComposable(
                        cylinder = shown,
                        isPlaceholderNew = isNew,
                        level = (panel as? GasHeroPanel.Active)?.projection?.level,
                        onClick = onTapCycleColor,
                        // Drawn at the prototype's 0.82 scale, anchored to the bottom of the stage.
                        modifier = Modifier
                            .wrapContentSize(Alignment.BottomCenter, unbounded = true)
                            .graphicsLayer {
                                scaleX = 0.82f
                                scaleY = 0.82f
                                transformOrigin = TransformOrigin(0.5f, 1f)
                            }
                    )
                }
                Column(
                    Modifier
                        .weight(1f)
                        .padding(bottom = 16.dp)
                ) {
                    CylinderHeroSidePanel(panel, shown.sizeKg, shown.color)
                }
            }
        }

        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (i in 0 until totalPages) {
                val dotWidth by animateDpAsState(if (i == current) 22.dp else 8.dp, label = "dot")
                Box(
                    Modifier
                        .height(8.dp)
                        .width(dotWidth)
                        .clip(CircleShape)
                        .background(
                            when {
                                i == current -> colors.primary
                                i < current -> colors.primaryText.copy(alpha = 0.45f)
                                else -> colors.lineStrong
                            }
                        )
                        .clickable(onClickLabel = "Show cylinder ${i + 1}") {
                            coroutineScope.launch { pagerState.animateScrollToPage(i) }
                        }
                )
            }
        }
        Text(
            text = if (currentIsNew) "Set size and colour below, then save" else "Swipe through your cylinders · tap the cylinder to recolour",
            style = type.caption,
            color = colors.text2,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp)
        )
    }
}

/** Right of the cylinder: days left / starts full / lasted, plus the 14-day chart (prototype `side`). */
@Composable
private fun CylinderHeroSidePanel(panel: GasHeroPanel, sizeKg: Int, cylinderColor: Color) {
    val type = HkTheme.type
    val colors = HkTheme.colors
    val strong = SpanStyle(color = colors.text, fontWeight = FontWeight.Medium)
    val strongMono = strong.copy(fontFamily = type.label.fontFamily)
    when (panel) {
        is GasHeroPanel.New -> {
            Text("Starts full".uppercase(), style = type.label, color = colors.text2)
            HeroDays(panel.daysLeft.toString(), colors.success)
            Text(
                "$sizeKg kg at ${if (panel.fromHistory) "your" else "a typical"} ${formatKgPerDay(panel.kgPerDay)} kg/day",
                style = type.caption, color = colors.text2
            )
            Text(
                buildAnnotatedString {
                    append("Runs out around ")
                    withStyle(strong) { append(weekdayDate(panel.runsOutOn)) }
                },
                style = type.caption, color = colors.text2
            )
            GasLeftChart(panel.next14Days, cylinderColor)
        }
        is GasHeroPanel.Active -> {
            val p = panel.projection
            Text("Gas left".uppercase(), style = type.label, color = colors.text2)
            HeroDays(p.daysLeft.toString(), gasDaysLeftColor(p.daysLeft))
            Text(
                buildAnnotatedString {
                    withStyle(strongMono) { append("${Math.round(p.level * 100)}%") }
                    append(" · ${formatKg(p.leftKg)} of $sizeKg kg")
                },
                style = type.caption, color = colors.text2
            )
            Text(
                buildAnnotatedString {
                    append("Empty around ")
                    withStyle(strong) { append(weekdayDate(p.emptyOn)) }
                },
                style = type.caption, color = colors.text2
            )
            HkBadge(
                text = if (panel.pastCylinders == 1) "1 past cylinder" else "${panel.pastCylinders} past cylinders",
                tone = if (panel.pastCylinders >= 2) HkBadgeTone.Warning else HkBadgeTone.Neutral,
                icon = Icons.Default.Insights,
                modifier = Modifier.padding(top = 6.dp)
            )
            GasLeftChart(panel.next14Days, cylinderColor)
        }
        is GasHeroPanel.Finished -> {
            Text("Lasted".uppercase(), style = type.label, color = colors.text2)
            HeroDays(panel.lastedDays?.toString() ?: "—", if (panel.lastedDays != null) colors.text else colors.text3)
            Text(
                if (panel.end != null) "${shortDate(panel.start)} – ${shortDate(panel.end)}"
                else "From ${shortDate(panel.start)} · ends when the next cylinder starts",
                style = type.caption, color = colors.text2
            )
            panel.kgPerDay?.let { rate ->
                Text(
                    buildAnnotatedString {
                        withStyle(strongMono) { append("${formatKgPerDay(rate)} kg/day") }
                        append(" average")
                    },
                    style = type.caption, color = colors.text2
                )
            }
            if (panel.supplier.isNotBlank()) {
                Text(panel.supplier, style = type.caption, color = colors.text2)
            }
        }
    }
}

/** The 40 sp mono number with a "days" unit (prototype `.t-display` at 40 px). */
@Composable
private fun HeroDays(value: String, color: Color) {
    val type = HkTheme.type
    Text(
        buildAnnotatedString {
            withStyle(SpanStyle(color = color)) { append(value) }
            withStyle(SpanStyle(fontSize = 15.sp, letterSpacing = 0.sp, color = HkTheme.colors.text)) { append(" days") }
        },
        style = type.display.copy(fontSize = 40.sp, lineHeight = 44.sp),
        modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
    )
}

/**
 * "Gas left · next 14 days": today solid in the cylinder's colour, later days hatched, days
 * after it runs out as short gas-red bars (prototype `projChart`).
 */
@Composable
private fun GasLeftChart(days: List<Double>, cylinderColor: Color) {
    val bars = days.mapIndexed { i, left ->
        when {
            left <= 0.0 -> HkBar(0.04, HkBarKind.Anomaly)
            i == 0 -> HkBar(left.coerceAtLeast(0.06), color = cylinderColor)
            else -> HkBar(left.coerceAtLeast(0.06), HkBarKind.Projected)
        }
    }
    val emptyDay = days.indexOfFirst { it <= 0.0 }
    val description = if (emptyDay >= 0) {
        "Gas left over the next 14 days: empty in about $emptyDay days."
    } else {
        "Gas left over the next 14 days: about ${Math.round(days.last() * 100)}% of today's gas still left in ${days.size - 1} days."
    }
    Text(
        "Gas left · next 14 days".uppercase(),
        style = HkTheme.type.label,
        color = HkTheme.colors.text2,
        modifier = Modifier.padding(top = 10.dp)
    )
    HkBarChart(
        bars = bars,
        description = description,
        modifier = Modifier.padding(top = 6.dp),
        scaleMax = 1.0,
        height = 54.dp,
        gap = 2.dp
    )
    HkBarAxis(listOf("Today", "+7", "+14"))
}

internal fun formatKg(kg: Double): String = String.format(Locale.US, "%.1f", kg)

internal fun formatKgPerDay(rate: Double): String = String.format(Locale.US, "%.2f", rate)
