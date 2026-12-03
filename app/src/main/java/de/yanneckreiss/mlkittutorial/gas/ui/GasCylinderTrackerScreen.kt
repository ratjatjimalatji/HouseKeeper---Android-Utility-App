package de.yanneckreiss.mlkittutorial.gas.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.yanneckreiss.mlkittutorial.gas.model.GasCylinder
import de.yanneckreiss.mlkittutorial.gas.model.GasHeroPanels
import de.yanneckreiss.mlkittutorial.gas.model.GasProjection
import de.yanneckreiss.mlkittutorial.gas.viewmodel.GasCylinderViewModel
import de.yanneckreiss.mlkittutorial.ui.components.HkAppBar
import de.yanneckreiss.mlkittutorial.ui.components.HkBanner
import de.yanneckreiss.mlkittutorial.ui.components.HkBannerTone
import de.yanneckreiss.mlkittutorial.ui.components.HkButton
import de.yanneckreiss.mlkittutorial.ui.components.HkButtonVariant
import de.yanneckreiss.mlkittutorial.ui.components.HkIconButton
import de.yanneckreiss.mlkittutorial.ui.components.HkSnackbarHost
import de.yanneckreiss.mlkittutorial.ui.components.HkSnackbarTone
import de.yanneckreiss.mlkittutorial.ui.components.showHkSnackbar
import de.yanneckreiss.mlkittutorial.ui.theme.HkSpacing
import de.yanneckreiss.mlkittutorial.ui.theme.HkTheme
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn

/**
 * Gas cylinder tracker (prototype `#gas`, empty state `#eGas`): the hero carousel, Swap cylinder
 * for the active one, the details card (status, size, colour, service dates, save) and the
 * cylinder history. Saves and deletes confirm with an UNDO snackbar.
 */
@Composable
fun GasCylinderTrackerScreen(
    onNavigateBack: () -> Unit,
    gasViewModel: GasCylinderViewModel = hiltViewModel(),
) {
    val editingCylinder by gasViewModel.editingCylinder.collectAsStateWithLifecycle()
    val cylinderHistory by gasViewModel.cylinderHistory.collectAsStateWithLifecycle()
    val newCylinderDraft by gasViewModel.newCylinderDraft.collectAsStateWithLifecycle()

    val today = remember { Clock.System.todayIn(TimeZone.currentSystemDefault()) }
    // Only cylinders the user saved (history); the repository's default active cylinder isn't one.
    val saved = remember(cylinderHistory) { GasHeroPanels.carouselOrder(cylinderHistory) }
    val isNew = saved.none { it.id == editingCylinder.id }
    val end = if (editingCylinder.isActive) null else GasProjection.endOf(editingCylinder, saved)

    var pickingDate by remember { mutableStateOf<CylinderDateField?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    fun showUndo(message: String, icon: ImageVector, tone: HkSnackbarTone) {
        scope.launch {
            val result = snackbarHostState.showHkSnackbar(message = message, actionLabel = "UNDO", icon = icon, tone = tone)
            if (result == SnackbarResult.ActionPerformed) gasViewModel.undoLastOperation()
        }
    }

    Scaffold(
        containerColor = HkTheme.colors.bg,
        snackbarHost = { HkSnackbarHost(snackbarHostState) },
        topBar = {
            HkAppBar(title = "Gas cylinder", onBack = onNavigateBack) {
                HkIconButton(Icons.Outlined.AddCircleOutline, "New cylinder", { gasViewModel.resetToNewCylinder() })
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
            // #eGas: nothing saved yet.
            if (saved.isEmpty()) {
                item {
                    HkBanner(
                        text = "Add the cylinder you're using now. We'll estimate when it runs out.",
                        tone = HkBannerTone.Info,
                    )
                }
            }

            item {
                CylinderHeroVisualCard(
                    savedCylinders = saved,
                    focusedCylinder = editingCylinder,
                    isSavedCylinder = !isNew,
                    today = today,
                    newCylinderDraft = newCylinderDraft,
                    onSelectCylinder = { gasViewModel.loadCylinderForEditing(it) },
                    onAddNewCylinder = { gasViewModel.resetToNewCylinder() },
                    onTapCycleColor = { gasViewModel.onCycleColor() },
                )
            }

            // Swap for the active cylinder. "Order gas" waits for supplier data (progress 6.14).
            if (!isNew && editingCylinder.isActive) {
                item {
                    HkButton(
                        text = "Swap cylinder",
                        onClick = { gasViewModel.resetToNewCylinder() },
                        variant = HkButtonVariant.Secondary,
                        leadingIcon = Icons.Default.SwapHoriz,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            item {
                CylinderDetailsCard(
                    cylinder = editingCylinder,
                    isNew = isNew,
                    end = end,
                    today = today,
                    colors = gasViewModel.availableColors,
                    onStatusSelected = gasViewModel::onIsActiveChanged,
                    onSizeSelected = gasViewModel::onSizeSelected,
                    onColorSelected = gasViewModel::onColorSelected,
                    onPickDate = { pickingDate = it },
                    onSupplierChanged = gasViewModel::onSupplierChanged,
                    onNotesChanged = gasViewModel::onNotesChanged,
                    onSave = {
                        val message = if (isNew) "Logged new ${editingCylinder.sizeKg} kg cylinder" else "Updated ${editingCylinder.sizeKg} kg cylinder"
                        gasViewModel.saveActiveCylinder()
                        showUndo(message, Icons.Default.CheckCircle, HkSnackbarTone.Success)
                    },
                )
            }

            item { CylinderHistoryHeader(count = saved.size) }
            item {
                CylinderHistoryCard(
                    cylinders = saved,
                    focusedId = editingCylinder.id.takeUnless { isNew },
                    today = today,
                    onFocus = { gasViewModel.loadCylinderForEditing(it) },
                    onDelete = { c: GasCylinder ->
                        gasViewModel.deleteCylinder(c.id)
                        showUndo("Deleted ${c.sizeKg} kg cylinder log", Icons.Default.Delete, HkSnackbarTone.Default)
                    },
                )
            }
        }
    }

    pickingDate?.let { field ->
        val close = { pickingDate = null }
        when (field) {
            CylinderDateField.Bought -> CylinderDatePickerDialog(
                initialDate = editingCylinder.boughtDate,
                onDateSelected = { gasViewModel.onBoughtDateSelected(it); close() },
                onDismiss = close,
                latest = today,
            )
            CylinderDateField.Started -> CylinderDatePickerDialog(
                initialDate = editingCylinder.usageStartDate,
                onDateSelected = { gasViewModel.onUsageStartDateSelected(it); close() },
                onDismiss = close,
                earliest = editingCylinder.boughtDate,
                latest = today,
            )
            CylinderDateField.Finished -> CylinderDatePickerDialog(
                initialDate = editingCylinder.finishedDate ?: end ?: today,
                onDateSelected = { gasViewModel.onFinishedDateSelected(it); close() },
                onDismiss = close,
                earliest = editingCylinder.usageStartDate,
                latest = today,
            )
        }
    }
}
