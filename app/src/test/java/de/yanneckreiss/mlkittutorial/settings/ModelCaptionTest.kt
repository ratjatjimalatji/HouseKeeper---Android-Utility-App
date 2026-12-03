package de.yanneckreiss.mlkittutorial.settings

import de.yanneckreiss.mlkittutorial.ocr.ModelDownloadStatus
import de.yanneckreiss.mlkittutorial.ocr.OcrModelRegistry
import de.yanneckreiss.mlkittutorial.settings.ui.modelCaption
import org.junit.Assert.assertEquals
import org.junit.Test

/** Progress 7.4: Scanner model captions follow the prototype's radio rows. */
class ModelCaptionTest {

    private val slashed = OcrModelRegistry.SLASHED_ZERO_MODEL

    @Test
    fun captionsFollowTheDownloadState() {
        assertEquals("Default, works offline", modelCaption(OcrModelRegistry.DEFAULT_MODEL, ModelDownloadStatus.Downloaded("built-in", 0)))
        assertEquals("For meters with Ø digits · 4.1 MB", modelCaption(slashed, ModelDownloadStatus.NotDownloaded))
        assertEquals("Downloading… 62%", modelCaption(slashed, ModelDownloadStatus.Downloading(62)))
        assertEquals("For meters with Ø digits · downloaded", modelCaption(slashed, ModelDownloadStatus.Downloaded("/x", 1)))
        assertEquals("Download failed. Tap to try again.", modelCaption(slashed, ModelDownloadStatus.Error("timeout")))
    }

    @Test
    fun modelsAreInPrototypeOrder() {
        assertEquals(listOf("ML Kit", "7-segment model", "Slashed-zero model"), OcrModelRegistry.availableModels.map { it.name })
    }
}
