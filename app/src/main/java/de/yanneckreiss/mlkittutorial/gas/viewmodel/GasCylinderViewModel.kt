package de.yanneckreiss.mlkittutorial.gas.viewmodel

import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.yanneckreiss.mlkittutorial.gas.data.GasCylinderRepository
import de.yanneckreiss.mlkittutorial.gas.model.DefaultGasCylinderColors
import de.yanneckreiss.mlkittutorial.gas.model.GasCylinder
import de.yanneckreiss.mlkittutorial.gas.model.GasCylinderSizeOptions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import javax.inject.Inject

data class YearlyUsageStats(
    val totalGasKg: Int = 0,
    val cylinderCount: Int = 0,
    val activeDays: Int = 0,
    val currentYear: Int = Clock.System.todayIn(TimeZone.currentSystemDefault()).year
)

@HiltViewModel
class GasCylinderViewModel @Inject constructor(
    private val repository: GasCylinderRepository
) : ViewModel() {

    val activeCylinder: StateFlow<GasCylinder> = repository.activeCylinder
    val cylinderHistory: StateFlow<List<GasCylinder>> = repository.cylinderHistory

    // Cylinder currently being edited or configured in the UI form
    private val _editingCylinder = MutableStateFlow(repository.activeCylinder.value)
    val editingCylinder: StateFlow<GasCylinder> = _editingCylinder.asStateFlow()

    /**
     * The unsaved new cylinder (carousel page 1). Kept while the user looks at saved cylinders,
     * so the size and colour they picked are still there when they come back.
     */
    private val _newCylinderDraft = MutableStateFlow<GasCylinder?>(null)
    val newCylinderDraft: StateFlow<GasCylinder?> = _newCylinderDraft.asStateFlow()

    private fun isSaved(cylinder: GasCylinder): Boolean =
        repository.cylinderHistory.value.any { it.id == cylinder.id }

    /** Remember the form's cylinder as the new-cylinder draft if it isn't saved yet. */
    private fun keepNewDraft() {
        val current = _editingCylinder.value
        if (!isSaved(current)) _newCylinderDraft.value = current
    }

    val availableColors: List<Color> = DefaultGasCylinderColors
    val sizeOptions: List<Int> = GasCylinderSizeOptions

    // Combined list of all saved cylinders (active cylinder first, followed by history)
    val allSavedCylinders: StateFlow<List<GasCylinder>> = combine(
        activeCylinder,
        cylinderHistory
    ) { active, history ->
        (listOf(active) + history).distinctBy { it.id }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Yearly statistics computed across all logged cylinders
    val yearlyStats: StateFlow<YearlyUsageStats> = combine(
        activeCylinder,
        cylinderHistory
    ) { active, history ->
        val currentYear = Clock.System.todayIn(TimeZone.currentSystemDefault()).year
        val thisYearEntries = (listOf(active) + history).distinctBy { it.id }.filter {
            it.usageStartDate.year == currentYear || it.boughtDate.year == currentYear
        }
        val totalKg = thisYearEntries.sumOf { it.sizeKg }
        YearlyUsageStats(
            totalGasKg = totalKg,
            cylinderCount = thisYearEntries.size,
            activeDays = active.daysInUse,
            currentYear = currentYear
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = YearlyUsageStats()
    )

    init {
        viewModelScope.launch {
            _editingCylinder.value = repository.activeCylinder.value
        }
    }

    /**
     * Updates cylinder size (4, 9, 14, 48 kg).
     */
    fun onSizeSelected(sizeKg: Int) {
        _editingCylinder.value = _editingCylinder.value.copy(sizeKg = sizeKg)
    }

    /**
     * Updates cylinder active status (true = Currently in use, false = Used up / finished).
     */
    fun onIsActiveChanged(isActive: Boolean) {
        _editingCylinder.value = _editingCylinder.value.withStatus(isActive, today())
    }

    /** The day a used-up cylinder ran out ("Finished"). */
    fun onFinishedDateSelected(date: LocalDate) {
        _editingCylinder.value = _editingCylinder.value.withFinishedDate(date, today())
    }

    private fun today(): LocalDate = Clock.System.todayIn(TimeZone.currentSystemDefault())

    /**
     * Dynamically changes color using a selected Color from the list.
     */
    fun onColorSelected(newColor: Color) {
        _editingCylinder.value = _editingCylinder.value.changeColor(newColor)
    }

    /**
     * Dynamically changes color by index from the available colors list.
     */
    fun onColorIndexSelected(index: Int) {
        _editingCylinder.value = _editingCylinder.value.changeColorFromList(availableColors, index)
    }

    /**
     * Dynamically cycles to next color.
     */
    fun onCycleColor() {
        _editingCylinder.value = _editingCylinder.value.cycleNextColor(availableColors)
    }

    /**
     * Updates bought date from DatePicker.
     */
    fun onBoughtDateSelected(date: LocalDate) {
        val current = _editingCylinder.value
        val newUsageDate = if (current.usageStartDate < date) date else current.usageStartDate
        _editingCylinder.value = current.withUsageStart(newUsageDate).copy(boughtDate = date)
    }

    /**
     * Updates usage start date from DatePicker.
     */
    fun onUsageStartDateSelected(date: LocalDate) {
        _editingCylinder.value = _editingCylinder.value.withUsageStart(date)
    }

    fun onNotesChanged(notes: String) {
        _editingCylinder.value = _editingCylinder.value.copy(notes = notes)
    }

    fun onSupplierChanged(supplier: String) {
        _editingCylinder.value = _editingCylinder.value.copy(supplier = supplier)
    }

    /**
     * Cycles to the next saved cylinder in the list.
     */
    fun onCycleNextCylinder() {
        val list = allSavedCylinders.value
        if (list.isEmpty()) return
        val currentId = _editingCylinder.value.id
        val idx = list.indexOfFirst { it.id == currentId }
        val nextIdx = if (idx >= 0) (idx + 1) % list.size else 0
        _editingCylinder.value = list[nextIdx]
    }

    /**
     * Cycles to the previous saved cylinder in the list.
     */
    fun onCyclePreviousCylinder() {
        val list = allSavedCylinders.value
        if (list.isEmpty()) return
        val currentId = _editingCylinder.value.id
        val idx = list.indexOfFirst { it.id == currentId }
        val prevIdx = if (idx > 0) idx - 1 else if (idx == 0) list.lastIndex else 0
        _editingCylinder.value = list[prevIdx]
    }

    private var lastStateSnapshot: Triple<GasCylinder, List<GasCylinder>, GasCylinder>? = null

    private fun captureSnapshot() {
        lastStateSnapshot = Triple(
            repository.activeCylinder.value,
            repository.cylinderHistory.value,
            _editingCylinder.value
        )
    }

    /**
     * Reverts the cylinder state (active cylinder, history list, and editing form)
     * back to what it was before performing the save/update or deletion.
     */
    fun undoLastOperation() {
        val snapshot = lastStateSnapshot ?: return
        repository.restoreStateSnapshot(snapshot.first, snapshot.second)
        _editingCylinder.value = snapshot.third
        lastStateSnapshot = null
    }

    /**
     * Saves the current editing cylinder (active or finished/used-up).
     */
    fun saveActiveCylinder() {
        captureSnapshot()
        val current = _editingCylinder.value
        if (_newCylinderDraft.value?.id == current.id) _newCylinderDraft.value = null
        val all = allSavedCylinders.value
        val exists = all.any { it.id == current.id }

        if (exists) {
            if (current.isActive) {
                repository.saveActiveCylinder(current)
            } else {
                repository.logFinishedCylinder(current)
            }
        } else {
            // With nothing saved yet, the repository's active cylinder is only a default. Swapping
            // would archive it as a finished cylinder that never existed and skew kg/day.
            val hasSavedActive = repository.cylinderHistory.value.any { it.id == repository.activeCylinder.value.id }
            if (current.isActive && !hasSavedActive) {
                repository.saveActiveCylinder(current)
            } else if (current.isActive) {
                repository.logNewExchange(current)
            } else {
                repository.logFinishedCylinder(current)
            }
        }
    }

    /**
     * Select an existing cylinder from history to edit or view.
     */
    fun loadCylinderForEditing(cylinder: GasCylinder) {
        if (cylinder.id != _editingCylinder.value.id) keepNewDraft()
        _editingCylinder.value = cylinder
    }

    /**
     * Reset editing state to a fresh new cylinder.
     */
    fun resetToNewCylinder() {
        if (!isSaved(_editingCylinder.value)) return // already on the new cylinder
        _newCylinderDraft.value?.let {
            _editingCylinder.value = it
            return
        }
        val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
        _editingCylinder.value = GasCylinder(
            sizeKg = 9,
            color = availableColors[0],
            boughtDate = today,
            usageStartDate = today,
            notes = "",
            supplier = "Gas Depot",
            isActive = true
        )
    }

    fun deleteCylinder(id: String) {
        captureSnapshot()
        repository.deleteCylinder(id)
    }
}
