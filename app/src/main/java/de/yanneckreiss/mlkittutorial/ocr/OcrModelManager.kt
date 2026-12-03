package de.yanneckreiss.mlkittutorial.ocr

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class OcrModelManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val prefs = context.getSharedPreferences("ocr_settings_prefs", Context.MODE_PRIVATE)

    private val _selectedModel = MutableStateFlow(loadSelectedModel())
    val selectedModel: StateFlow<OcrModel> = _selectedModel.asStateFlow()

    private val _downloadStatusMap = MutableStateFlow<Map<String, ModelDownloadStatus>>(emptyMap())
    val downloadStatusMap: StateFlow<Map<String, ModelDownloadStatus>> = _downloadStatusMap.asStateFlow()

    init {
        updateDownloadStatuses()
    }

    private fun loadSelectedModel(): OcrModel {
        val savedId = prefs.getString("active_ocr_model_id", OcrModelRegistry.DEFAULT_MODEL.id)
        return OcrModelRegistry.availableModels.find { it.id == savedId } ?: OcrModelRegistry.DEFAULT_MODEL
    }

    fun selectModel(model: OcrModel) {
        prefs.edit().putString("active_ocr_model_id", model.id).apply()
        _selectedModel.value = model
    }

    fun isModelDownloaded(model: OcrModel): Boolean {
        if (model.isDefault) return true
        val modelFile = getModelFile(model)
        return modelFile.exists() && modelFile.length() > 0
    }

    fun getModelFile(model: OcrModel): File {
        val modelsDir = File(context.filesDir, "ocr_models")
        if (!modelsDir.exists()) modelsDir.mkdirs()
        return File(modelsDir, model.filename)
    }

    fun updateDownloadStatuses() {
        val statusMap = mutableMapOf<String, ModelDownloadStatus>()
        OcrModelRegistry.availableModels.forEach { model ->
            if (model.isDefault) {
                statusMap[model.id] = ModelDownloadStatus.Downloaded("built-in", 0L)
            } else {
                val file = getModelFile(model)
                if (file.exists() && file.length() > 0) {
                    statusMap[model.id] = ModelDownloadStatus.Downloaded(file.absolutePath, file.length())
                } else {
                    statusMap[model.id] = ModelDownloadStatus.NotDownloaded
                }
            }
        }
        _downloadStatusMap.value = statusMap
    }

    /** One model's status; never stores a mutable map, so every change is emitted. */
    private fun setStatus(id: String, status: ModelDownloadStatus) =
        _downloadStatusMap.update { it + (id to status) }

    /**
     * Downloads [model] and reports progress (whole percent, only when it changes). Returns true
     * when the file is on disk.
     *
     * Before #39 the first update stored a MutableMap in the StateFlow and later updates mutated
     * that same map, so StateFlow saw every new copy as equal and the screen stayed at
     * "Downloading… 0%" even after the file had finished (progress 7.4).
     */
    suspend fun downloadModel(model: OcrModel): Boolean {
        if (model.isDefault || model.downloadUrl.isBlank()) return true
        return withContext(Dispatchers.IO) {
            setStatus(model.id, ModelDownloadStatus.Downloading(0))
            val targetFile = getModelFile(model)
            val partFile = File(targetFile.parentFile, targetFile.name + ".part")
            try {
                val connection = (URL(model.downloadUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 15000
                    readTimeout = 15000
                }
                connection.connect()
                if (connection.responseCode !in 200..299) error("Server said ${connection.responseCode}")
                val fileLength = connection.contentLengthLong
                var lastPercent = 0
                connection.inputStream.use { input ->
                    FileOutputStream(partFile).use { output ->
                        val buffer = ByteArray(8192)
                        var total = 0L
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            total += read
                            if (fileLength > 0) {
                                val percent = ((total * 100) / fileLength).toInt()
                                if (percent != lastPercent) {
                                    lastPercent = percent
                                    setStatus(model.id, ModelDownloadStatus.Downloading(percent))
                                }
                            }
                        }
                    }
                }
                connection.disconnect()
                // Only a complete file counts as downloaded.
                if (!partFile.renameTo(targetFile)) error("Couldn't save the model")
                setStatus(model.id, ModelDownloadStatus.Downloaded(targetFile.absolutePath, targetFile.length()))
                true
            } catch (e: Exception) {
                partFile.delete()
                setStatus(model.id, ModelDownloadStatus.Error(e.localizedMessage ?: "Download failed"))
                false
            }
        }
    }

    suspend fun deleteModel(model: OcrModel) {
        if (model.isDefault) return
        withContext(Dispatchers.IO) {
            val file = getModelFile(model)
            if (file.exists()) file.delete()
            updateDownloadStatuses()

            if (_selectedModel.value.id == model.id) {
                selectModel(OcrModelRegistry.DEFAULT_MODEL)
            }
        }
    }

    /**
     * Normalizes detected OCR text, resolving slashed zeroes (Ø, 0/, [0]) to '0'
     * when a slashed-zero supported model is active.
     */
    fun normalizeDetectedText(rawText: String): String {
        val currentModel = _selectedModel.value
        if (!currentModel.supportsSlashedZero) return rawText

        // Normalize slashed zero characters (Ø, ø, 0/, O in numeric tokens) into clean digits '0'
        var normalized = rawText
            .replace("Ø", "0")
            .replace("ø", "0")
            .replace("0/", "0")
            .replace("0\\", "0")

        // In digit meter reading strings, convert 'O' or 'o' to '0'
        val regex = Regex("(?<=\\d)[Oo](?=\\d)|(?<=\\d)[Oo]$|^[Oo](?=\\d)")
        normalized = regex.replace(normalized, "0")

        return normalized
    }
}
