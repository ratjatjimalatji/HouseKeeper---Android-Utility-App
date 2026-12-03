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

@SuppressLint("ComposeModifierMissing")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GasCylinderTrackerScreen(
    onNavigateBack: () -> Unit,
    gasViewModel: GasCylinderViewModel = hiltViewModel(),
    entryViewModel: EntryViewModel = hiltViewModel()
) {
    val editingCylinder by gasViewModel.editingCylinder.collectAsStateWithLifecycle()
    val activeCylinder by gasViewModel.activeCylinder.collectAsStateWithLifecycle()
    val cylinderHistory by gasViewModel.cylinderHistory.collectAsStateWithLifecycle()
    val allSavedCylinders by gasViewModel.allSavedCylinders.collectAsStateWithLifecycle()
    val newCylinderDraft by gasViewModel.newCylinderDraft.collectAsStateWithLifecycle()

    // Date picker dialog states
    var showBoughtDatePicker by remember { mutableStateOf(false) }
    var showUsageDatePicker by remember { mutableStateOf(false) }
    var showFinishedDatePicker by remember { mutableStateOf(false) }

    // State for collapsable Service Dates & Details card
    var showServiceDetails by remember { mutableStateOf(false) }

    // Snackbar host state for feedback
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val isEditingSaved = allSavedCylinders.any { it.id == editingCylinder.id }
    val today = remember { Clock.System.todayIn(TimeZone.currentSystemDefault()) }
    // Only cylinders the user saved (history); the repository's default active cylinder isn't one.
    val carousel = remember(cylinderHistory) { GasHeroPanels.carouselOrder(cylinderHistory) }

    Scaffold(
        snackbarHost = { HkSnackbarHost(snackbarHostState) },
        containerColor = HkTheme.colors.bg,
        topBar = {
            HkAppBar(title = "Gas cylinder", onBack = onNavigateBack) {
                HkIconButton(Icons.Default.AddCircleOutline, "New cylinder", { gasViewModel.resetToNewCylinder() })
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            // ========================================================
            // 1. HERO DYNAMICALLY SIZED PROPANE GAS CYLINDER CAROUSEL
            // ========================================================
            item {
                CylinderHeroVisualCard(
                    savedCylinders = carousel,
                    focusedCylinder = editingCylinder,
                    isSavedCylinder = carousel.any { it.id == editingCylinder.id },
                    today = today,
                    newCylinderDraft = newCylinderDraft,
                    onSelectCylinder = { gasViewModel.loadCylinderForEditing(it) },
                    onAddNewCylinder = { gasViewModel.resetToNewCylinder() },
                    onTapCycleColor = { gasViewModel.onCycleColor() }
                )
            }

            // ========================================================
            // 2. CYLINDER CONFIGURATION (STATUS, CAPACITY, COLOR & SAVE BUTTON)
            // ========================================================
            item {
                DynamicColorPaletteSection(
                    cylinder = editingCylinder,
                    isSavedCylinder = isEditingSaved,
                    colors = gasViewModel.availableColors,
                    onSizeSelected = { size -> gasViewModel.onSizeSelected(size) },
                    onStatusSelected = { isActive -> gasViewModel.onIsActiveChanged(isActive) },
                    onColorSelected = { color -> gasViewModel.onColorSelected(color) },
                    onTapCycleColor = { gasViewModel.onCycleColor() },
                    onSaveCylinder = {
                        gasViewModel.saveActiveCylinder()
                        coroutineScope.launch {
                            val actionMsg = if (isEditingSaved) "Updated ${editingCylinder.sizeKg} kg cylinder" else "Logged new ${editingCylinder.sizeKg} kg cylinder"
                            val result = snackbarHostState.showHkSnackbar(
                                message = actionMsg,
                                actionLabel = "UNDO",
                                icon = Icons.Default.CheckCircle,
                                tone = HkSnackbarTone.Success,
                            )
                            if (result == SnackbarResult.ActionPerformed) {
                                gasViewModel.undoLastOperation()
                            }
                        }
                    }
                )
            }

            // ========================================================
            // 3. COLLAPSABLE SERVICE DATES & DETAILS FORM (ANIMATED)
            // ========================================================
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Collapsable Header Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showServiceDetails = !showServiceDetails },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Service Dates & Details (Optional)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (showServiceDetails) "Tap to hide dates, supplier & notes" else "Tap to edit bought date, usage start & notes",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            HkIconButton(
                                icon = if (showServiceDetails) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                contentDescription = if (showServiceDetails) "Hide service details" else "Show service details",
                                onClick = { showServiceDetails = !showServiceDetails },
                                bare = true
                            )
                        }

                        // Animated Visibility for opening/closing Service Dates & Details
                        AnimatedVisibility(
                            visible = showServiceDetails,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                                // Date Pickers: Bought Date & Usage Start Date
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    DatePickerDisplayCard(
                                        modifier = Modifier.weight(1f),
                                        label = "Bought Date",
                                        emoji = "🛒",
                                        date = editingCylinder.boughtDate,
                                        onClick = { showBoughtDatePicker = true }
                                    )

                                    DatePickerDisplayCard(
                                        modifier = Modifier.weight(1f),
                                        label = "Usage Start",
                                        emoji = "🔥",
                                        date = editingCylinder.usageStartDate,
                                        onClick = { showUsageDatePicker = true }
                                    )
                                }

                                // Finished date: only for a used-up cylinder (prototype › Service dates)
                                if (!editingCylinder.isActive) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        DatePickerDisplayCard(
                                            modifier = Modifier.fillMaxWidth(),
                                            label = "Finished",
                                            emoji = "🏁",
                                            // Without a stored date, show the one the maths uses (next start).
                                            date = GasProjection.endOf(editingCylinder, cylinderHistory) ?: today,
                                            onClick = { showFinishedDatePicker = true }
                                        )
                                        Text(
                                            text = "The day it ran out. Used to learn your kg/day.",
                                            style = HkTheme.type.caption,
                                            color = HkTheme.colors.text2
                                        )
                                    }
                                }

                                // Usage Insights Pill
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column {
                                            Text(
                                                text = "Duration in Service",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = "${editingCylinder.daysInUse} days in service",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = "Stored Prior",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = "${editingCylinder.daysInStorageBeforeUse} days storage",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }

                                // Supplier / Depot text field
                                HkTextField(
                                    value = editingCylinder.supplier,
                                    onValueChange = { gasViewModel.onSupplierChanged(it) },
                                    label = "Supplier (optional)",
                                    placeholder = "e.g. Afrigas",
                                    leadingIcon = Icons.Outlined.Storefront,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                // Notes text field
                                HkTextField(
                                    value = editingCylinder.notes,
                                    onValueChange = { gasViewModel.onNotesChanged(it) },
                                    label = "Notes (optional)",
                                    placeholder = "e.g. Kitchen stove",
                                    leadingIcon = Icons.Outlined.EditNote,
                                    singleLine = false,
                                    maxLines = 2,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }

            // ========================================================
            // 4. YEARLY CYLINDER LOG HISTORY
            // ========================================================
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Yearly Gas Cylinder History",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${cylinderHistory.size} logged",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (cylinderHistory.isEmpty()) {
                item {
                    // The save button just above is the action, so no button here.
                    HkCard(contentPadding = PaddingValues(0.dp)) {
                        HkEmpty(
                            icon = Icons.Default.PropaneTank,
                            title = "No cylinders saved yet",
                            message = "Save the cylinder you're using now and we'll estimate when it will run out."
                        )
                    }
                }
            } else {
                itemsIndexed(
                    items = cylinderHistory,
                    key = { index, cylinder -> "${cylinder.id}_$index" }
                ) { _, cylinder ->
                    CylinderHistoryItemCard(
                        cylinder = cylinder,
                        end = if (cylinder.isActive) null else GasProjection.endOf(cylinder, cylinderHistory),
                        isCurrentActive = cylinder.id == activeCylinder.id,
                        isFocusedForEditing = cylinder.id == editingCylinder.id,
                        onSelectForEditing = { gasViewModel.loadCylinderForEditing(it) },
                        onDelete = {
                            val deletedKg = cylinder.sizeKg
                            gasViewModel.deleteCylinder(cylinder.id)
                            coroutineScope.launch {
                                val result = snackbarHostState.showHkSnackbar(
                                    message = "Deleted $deletedKg kg cylinder log",
                                    actionLabel = "UNDO",
                                    icon = Icons.Default.Delete,
                                )
                                if (result == SnackbarResult.ActionPerformed) {
                                    gasViewModel.undoLastOperation()
                                }
                            }
                        }
                    )
                }
            }
        }
    }

    // Modal Date Pickers
    if (showBoughtDatePicker) {
        SimpleDatePickerDialog(
            initialDate = editingCylinder.boughtDate,
            onDateSelected = { date ->
                gasViewModel.onBoughtDateSelected(date)
                showBoughtDatePicker = false
            },
            onDismiss = { showBoughtDatePicker = false }
        )
    }

    if (showUsageDatePicker) {
        SimpleDatePickerDialog(
            initialDate = editingCylinder.usageStartDate,
            onDateSelected = { date ->
                gasViewModel.onUsageStartDateSelected(date)
                showUsageDatePicker = false
            },
            onDismiss = { showUsageDatePicker = false }
        )
    }

    if (showFinishedDatePicker) {
        SimpleDatePickerDialog(
            initialDate = GasProjection.endOf(editingCylinder, cylinderHistory) ?: today,
            onDateSelected = { date ->
                gasViewModel.onFinishedDateSelected(date)
                showFinishedDatePicker = false
            },
            onDismiss = { showFinishedDatePicker = false },
            // Between its usage start and today.
            earliest = editingCylinder.usageStartDate,
            latest = today
        )
    }
}

/**
 * Tracker hero (prototype `#gas`): status badge and pager, the cylinder drawn in its own colour
 * and size with its projected level, and a side panel with days left and the next 14 days.
 * Page 1 is the new (dashed) cylinder; then the active one, then newest first.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CylinderHeroVisualCard(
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

private fun formatKg(kg: Double): String = String.format(Locale.US, "%.1f", kg)

private fun formatKgPerDay(rate: Double): String = String.format(Locale.US, "%.2f", rate)

/**
 * Cylinder Configuration Section.
 * Configures focused cylinder status, size capacity (4kg, 9kg, 14kg, 48kg), color palette,
 * and includes the primary Save / Update button.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DynamicColorPaletteSection(
    cylinder: GasCylinder,
    isSavedCylinder: Boolean,
    colors: List<Color>,
    onSizeSelected: (Int) -> Unit,
    onStatusSelected: (Boolean) -> Unit,
    onColorSelected: (Color) -> Unit,
    onTapCycleColor: () -> Unit,
    onSaveCylinder: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (isSavedCylinder) "Edit Cylinder Configuration" else "New Cylinder Configuration",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Size capacity, status & color theme",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

            }

            Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

            // 1. CYLINDER STATUS
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Cylinder Status",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                HkSegmentedControl(
                    segments = listOf(
                        HkSegment(true, "Active (in use)", Icons.Default.LocalFireDepartment),
                        HkSegment(false, "Used up", Icons.Default.History),
                    ),
                    selected = cylinder.isActive,
                    onSelect = onStatusSelected
                )
            }

            Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

            // 2. CYLINDER SIZE CAPACITY SELECTION
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Cylinder Size (Capacity)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CylinderSizeInfoList.forEach { info ->
                        val isSelected = cylinder.sizeKg == info.sizeKg
                        Surface(
                            onClick = { onSizeSelected(info.sizeKg) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            border = if (isSelected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(vertical = 6.dp, horizontal = 2.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = info.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

            // 3. DYNAMIC COLOR SWATCHES PALETTE
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Color Palette",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Tap swatch below to recolor",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    items(colors) { color ->
                        val isSelected = color == cylinder.color
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(color)
                                .clickable { onColorSelected(color) }
                                .then(
                                    if (isSelected) {
                                        Modifier.border(
                                            width = 3.dp,
                                            color = MaterialTheme.colorScheme.primary,
                                            shape = CircleShape
                                        )
                                    } else {
                                        Modifier.border(
                                            width = 1.dp,
                                            color = Color.Black.copy(alpha = 0.15f),
                                            shape = CircleShape
                                        )
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Selected Color",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

            // 4. PRIMARY SAVE / UPDATE BUTTON
            HkButton(
                text = if (isSavedCylinder) "Update ${cylinder.sizeKg} kg cylinder" else "Save new ${cylinder.sizeKg} kg cylinder",
                onClick = onSaveCylinder,
                size = HkButtonSize.Large,
                leadingIcon = if (isSavedCylinder) Icons.Default.Save else Icons.Default.AddCircle,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/**
 * Tappable card displaying a picked date and triggering the date picker modal.
 */
@Composable
private fun DatePickerDisplayCard(
    label: String,
    emoji: String,
    date: LocalDate,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
        ),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "$emoji $label",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = date.toString(),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

/**
 * Card representing an individual logged cylinder in the history log list.
 */
@Composable
private fun CylinderHistoryItemCard(
    cylinder: GasCylinder,
    /** When a used-up cylinder ended (finished date, or the next start); null if unknown. */
    end: LocalDate?,
    isCurrentActive: Boolean,
    isFocusedForEditing: Boolean,
    onSelectForEditing: (GasCylinder) -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        onClick = { onSelectForEditing(cylinder) },
        shape = RoundedCornerShape(16.dp),
        color = if (isFocusedForEditing) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f) else MaterialTheme.colorScheme.surface,
        border = if (isFocusedForEditing) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Color Circle Preview
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(cylinder.color)
                    .border(1.dp, Color.Black.copy(alpha = 0.15f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${cylinder.sizeKg}k",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            // Cylinder Details
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "${cylinder.sizeKg} kg Cylinder",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )

                    if (isCurrentActive) {
                        HkBadge("Active", HkBadgeTone.Success)
                    } else {
                        HkTag("Finished")
                    }
                }

                Text(
                    text = when {
                        cylinder.isActive -> "${shortDate(cylinder.usageStartDate)} – now · ${cylinder.daysInUse} days"
                        end != null -> "${shortDate(cylinder.usageStartDate)} – ${shortDate(end)} · ${cylinder.usageStartDate.daysUntil(end)} days"
                        else -> "From ${shortDate(cylinder.usageStartDate)} · no finished date"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (cylinder.notes.isNotBlank()) {
                    Text(
                        text = cylinder.notes,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Action Buttons
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                HkIconButton(
                    icon = if (isFocusedForEditing) Icons.Default.Edit else Icons.Outlined.Edit,
                    contentDescription = "Edit ${cylinder.sizeKg} kg cylinder",
                    onClick = { onSelectForEditing(cylinder) },
                    bare = true,
                    tint = if (isFocusedForEditing) HkTheme.colors.primaryText else null
                )
                HkIconButton(
                    icon = Icons.Outlined.Delete,
                    contentDescription = "Delete ${cylinder.sizeKg} kg cylinder log",
                    onClick = onDelete,
                    bare = true
                )
            }
        }
    }
}

/**
 * Simple Material 3 DatePickerDialog wrapper.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SimpleDatePickerDialog(
    initialDate: LocalDate,
    onDateSelected: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
    earliest: LocalDate? = null,
    latest: LocalDate? = null
) {
    // The picker works in UTC midnight millis.
    fun LocalDate.utcMillis(): Long = atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialDate.utcMillis())

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val selectedMillis = datePickerState.selectedDateMillis
                    if (selectedMillis != null) {
                        val instant = Instant.fromEpochMilliseconds(selectedMillis)
                        val localDate = instant.toLocalDateTime(TimeZone.UTC).date
                        onDateSelected(localDate)
                    } else {
                        onDismiss()
                    }
                }
            ) {
                Text("Select Date", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    ) {
        DatePicker(
            state = datePickerState,
            dateValidator = { millis ->
                (earliest == null || millis >= earliest.utcMillis()) &&
                    (latest == null || millis <= latest.utcMillis())
            }
        )
    }
}
