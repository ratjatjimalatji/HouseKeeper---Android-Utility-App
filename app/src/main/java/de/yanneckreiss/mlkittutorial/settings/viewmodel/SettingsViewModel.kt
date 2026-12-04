package de.yanneckreiss.mlkittutorial.settings.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.yanneckreiss.mlkittutorial.entry.domain.repository.IEntryRepository
import de.yanneckreiss.mlkittutorial.export.UtilityExportManager
import de.yanneckreiss.mlkittutorial.ocr.ModelDownloadStatus
import de.yanneckreiss.mlkittutorial.ocr.OcrModel
import de.yanneckreiss.mlkittutorial.ocr.OcrModelManager
import de.yanneckreiss.mlkittutorial.ocr.OcrModelRegistry
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val ocrModelManager: OcrModelManager,
    private val entryRepository: IEntryRepository,
) : ViewModel() {

    val selectedModel: StateFlow<OcrModel> = ocrModelManager.selectedModel
    val downloadStatusMap: StateFlow<Map<String, ModelDownloadStatus>> = ocrModelManager.downloadStatusMap
    val availableModels: List<OcrModel> = OcrModelRegistry.availableModels

    /**
     * Prototype `#settings` › Scanner model: tapping a model uses it straight away when it's on the
     * phone; otherwise it downloads first and is selected once the download finishes.
     */
    fun chooseModel(model: OcrModel) {
        if (ocrModelManager.isModelDownloaded(model)) {
            ocrModelManager.selectModel(model)
            return
        }
        if (downloadStatusMap.value[model.id] is ModelDownloadStatus.Downloading) return
        viewModelScope.launch {
            if (ocrModelManager.downloadModel(model)) ocrModelManager.selectModel(model)
        }
    }

    fun deleteModel(model: OcrModel) {
        viewModelScope.launch { ocrModelManager.deleteModel(model) }
    }

    /** "Download my data": every reading as CSV through the share sheet. */
    fun exportMyData(context: Context, onEmpty: () -> Unit) {
        viewModelScope.launch {
            val entries = entryRepository.getAllEntries().first()
            if (entries.isEmpty()) onEmpty() else UtilityExportManager.exportToCsvAndShare(context, entries)
        }
    }
}
