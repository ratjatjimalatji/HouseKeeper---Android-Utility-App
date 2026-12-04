package de.yanneckreiss.mlkittutorial.ocr

data class OcrModel(
    val id: String,
    val name: String,
    val description: String,
    val downloadUrl: String,
    val sizeLabel: String,
    val filename: String,
    val isDefault: Boolean = false,
    val supportsSlashedZero: Boolean = false
)

object OcrModelRegistry {
    val DEFAULT_MODEL = OcrModel(
        id = "DEFAULT_MLKIT",
        name = "ML Kit",
        description = "Default, works offline",
        downloadUrl = "",
        sizeLabel = "Built-in",
        filename = "",
        isDefault = true,
        supportsSlashedZero = false
    )

    val SLASHED_ZERO_MODEL = OcrModel(
        id = "SLASHED_ZERO_OCR",
        name = "Slashed-zero model",
        description = "For meters with Ø digits",
        downloadUrl = "https://raw.githubusercontent.com/tesseract-ocr/tessdata_fast/main/eng.traineddata",
        sizeLabel = "4.1 MB",
        filename = "slashed_zero_digits.traineddata",
        isDefault = false,
        supportsSlashedZero = true
    )

    val DIGITAL_SEGMENT_MODEL = OcrModel(
        id = "DIGITAL_SEGMENT_OCR",
        name = "7-segment model",
        description = "For LCD meters",
        downloadUrl = "https://raw.githubusercontent.com/tesseract-ocr/tessdata_fast/main/equ.traineddata",
        sizeLabel = "2.3 MB",
        filename = "digital_lcd_meter.traineddata",
        isDefault = false,
        supportsSlashedZero = true
    )

    /** Prototype order (#settings › Scanner model). Sizes are the real downloads. */
    val availableModels = listOf(
        DEFAULT_MODEL,
        DIGITAL_SEGMENT_MODEL,
        SLASHED_ZERO_MODEL
    )
}

sealed class ModelDownloadStatus {
    object NotDownloaded : ModelDownloadStatus()
    data class Downloading(val progressPercentage: Int) : ModelDownloadStatus()
    data class Downloaded(val filePath: String, val fileSizeBytes: Long) : ModelDownloadStatus()
    data class Error(val message: String) : ModelDownloadStatus()
}
