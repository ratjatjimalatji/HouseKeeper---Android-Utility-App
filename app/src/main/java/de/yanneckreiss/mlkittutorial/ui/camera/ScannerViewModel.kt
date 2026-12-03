package de.yanneckreiss.mlkittutorial.ui.camera

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.yanneckreiss.mlkittutorial.entry.data.local.Entry
import de.yanneckreiss.mlkittutorial.entry.data.local.UtilityType
import de.yanneckreiss.mlkittutorial.entry.domain.repository.IEntryRepository
import de.yanneckreiss.mlkittutorial.manual.MeterDirection
import de.yanneckreiss.mlkittutorial.manual.manualEntry
import de.yanneckreiss.mlkittutorial.manual.meterDirection
import de.yanneckreiss.mlkittutorial.manual.previousReading
import de.yanneckreiss.mlkittutorial.ocr.OcrModel
import de.yanneckreiss.mlkittutorial.ocr.OcrModelManager
import de.yanneckreiss.mlkittutorial.ocr.OcrModelRegistry
import de.yanneckreiss.mlkittutorial.reports.domain.util.RunOutCalculator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import javax.inject.Inject

data class ScannerUiState(
    val utility: UtilityType = UtilityType.ELECTRICITY,
    val phase: ScanPhase = ScanPhase.Scanning,
    val reading: DigitEdits? = null,
    val torch: Boolean = false,
    val saving: Boolean = false,
    val saveFailed: Boolean = false,
)

/** Scanner (progress 2.1–2.6): live OCR → agreed digits → fix a digit → sense check → save. */
@HiltViewModel
class ScannerViewModel @Inject constructor(
    private val repository: IEntryRepository,
    val ocrModelManager: OcrModelManager,
) : ViewModel() {

    private val _state = MutableStateFlow(ScannerUiState())
    val state: StateFlow<ScannerUiState> = _state.asStateFlow()

    val selectedModel: StateFlow<OcrModel> = ocrModelManager.selectedModel

    private val entries: StateFlow<List<Entry>> = repository.getAllEntries()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Readings of the selected utility, for the sense check. */
    val readings: StateFlow<List<Entry>> = combine(entries, _state.map { it.utility }.distinctUntilChanged()) { all, u ->
        all.filter { it.detectedUtilityType == u }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val reads = mutableListOf<String>()
    private var nothingTimer: Job? = null
    private var started = false

    /** Called once with the utility the scanner was opened for. */
    fun start(utility: UtilityType) {
        if (started) return
        started = true
        _state.update { it.copy(utility = utility) }
        restartScan()
    }

    fun selectUtility(u: UtilityType) {
        if (u == _state.value.utility) return
        _state.update { it.copy(utility = u) }
        restartScan()
    }

    fun toggleTorch() {
        val on = !_state.value.torch
        _state.update { it.copy(torch = on) }
        // Prototype: turning the torch on from "Can't find a reading" looks again.
        if (on && _state.value.phase == ScanPhase.Nothing) restartScan()
    }

    /** One frame's OCR text, already normalised for the model in use. */
    fun onText(text: String) {
        val s = _state.value
        if (s.reading?.touched == true || s.saving) return // don't change digits under the person
        val parsed = MeterReadingParser.extract(text, s.utility)
        if (parsed.isEmpty()) return
        reads.add(parsed)
        while (reads.size > ScanConsensus.WINDOW) reads.removeAt(0)
        val result = ScanConsensus.result(reads.toList()) ?: return
        nothingTimer?.cancel()
        _state.update { it.copy(phase = ScanPhase.Found, reading = DigitEdits(result.digits, result.unsureIndex)) }
    }

    fun editDigit(i: Int) = _state.update { s -> s.copy(reading = s.reading?.startEditing(i)) }
    fun setDigit(n: Int) = _state.update { s -> s.copy(reading = s.reading?.set(n)) }

    /** Next model that's on the phone; false when ML Kit is the only one. */
    fun cycleModel(): Boolean {
        val available = OcrModelRegistry.availableModels.filter { ocrModelManager.isModelDownloaded(it) }
        if (available.size < 2) return false
        val i = available.indexOfFirst { it.id == selectedModel.value.id }
        ocrModelManager.selectModel(available[(i + 1) % available.size])
        restartScan()
        return true
    }

    /** Direction and rate for the sense check. */
    fun meterInfo(): Pair<MeterDirection, Double?> {
        val r = readings.value
        return meterDirection(_state.value.utility, r) to RunOutCalculator.rateWindow(r)?.perDay
    }

    fun save(zone: TimeZone, onSaved: (id: Int, utility: UtilityType, value: Double) -> Unit) {
        val s = _state.value
        val value = s.reading?.value ?: return
        if (s.saving) return
        _state.update { it.copy(saving = true, saveFailed = false) }
        val now = System.currentTimeMillis()
        val entry = manualEntry(s.utility, value, now, zone, previousReading(readings.value, now, zone))
            .copy(description = "[${s.utility.displayName}] [Actual] ${s.utility.displayName} Meter Scan")
        viewModelScope.launch {
            try {
                val id = repository.insertSingle(entry).toInt()
                onSaved(id, s.utility, value)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(saveFailed = true) }
            } finally {
                _state.update { it.copy(saving = false) }
            }
        }
    }

    private fun restartScan() {
        reads.clear()
        _state.update { it.copy(phase = ScanPhase.Scanning, reading = null) }
        nothingTimer?.cancel()
        nothingTimer = viewModelScope.launch {
            delay(ScanConsensus.NOTHING_AFTER_MS)
            if (_state.value.phase == ScanPhase.Scanning) _state.update { it.copy(phase = ScanPhase.Nothing) }
        }
    }
}
