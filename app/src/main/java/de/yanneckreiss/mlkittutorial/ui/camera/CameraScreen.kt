package de.yanneckreiss.mlkittutorial.ui.camera

import android.app.Activity
import android.content.Context
import android.graphics.Color as AndroidColor
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.camera.core.AspectRatio
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.yanneckreiss.mlkittutorial.entry.data.local.UtilityType
import de.yanneckreiss.mlkittutorial.manual.ManualUtilities
import de.yanneckreiss.mlkittutorial.manual.previousReading
import de.yanneckreiss.mlkittutorial.ocr.OcrModelManager
import de.yanneckreiss.mlkittutorial.ui.components.DigitLook
import de.yanneckreiss.mlkittutorial.ui.components.HkButton
import de.yanneckreiss.mlkittutorial.ui.components.HkButtonVariant
import de.yanneckreiss.mlkittutorial.ui.components.HkDigitPad
import de.yanneckreiss.mlkittutorial.ui.components.HkReadingDigits
import de.yanneckreiss.mlkittutorial.ui.components.HkSnackbarHost
import de.yanneckreiss.mlkittutorial.ui.components.HkSnackbarTone
import de.yanneckreiss.mlkittutorial.ui.components.showHkSnackbar
import de.yanneckreiss.mlkittutorial.ui.theme.HkRadius
import de.yanneckreiss.mlkittutorial.ui.theme.HkTheme
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/**
 * Scanner (prototype `#scanE`, `#scanW`, `#eScan`; progress 2.1–2.6): the camera fills the
 * screen with close, model and torch pills on top and an Electricity / Water switch; the panel
 * below shows the digits the frames agree on, lets you fix one digit, sense-checks the reading
 * against the last one, and saves.
 */
@Composable
fun CameraScreen(
    utilityType: UtilityType,
    onNavigateBack: () -> Unit,
    onTypeReading: (utility: UtilityType, prefill: String) -> Unit,
    onSaved: (id: Int, utility: UtilityType, value: Double) -> Unit,
    viewModel: ScannerViewModel = hiltViewModel(),
) {
    val context: Context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val cameraController = remember { LifecycleCameraController(context) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val model by viewModel.selectedModel.collectAsStateWithLifecycle()
    val readings by viewModel.readings.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val zone = remember { TimeZone.currentSystemDefault() }
    var hasTorch by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { viewModel.start(utilityType) }
    LaunchedEffect(state.torch) { if (hasTorch) cameraController.enableTorch(state.torch) }
    LaunchedEffect(state.saveFailed) {
        if (state.saveFailed) snackbar.showHkSnackbar("Couldn't save the reading. Try again.", icon = Icons.Default.ErrorOutline, tone = HkSnackbarTone.Error)
    }
    LightStatusBarIcons()

    Box(
        Modifier
            .fillMaxSize()
            .background(HkTheme.colors.camera),
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                PreviewView(ctx).apply {
                    layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                    setBackgroundColor(AndroidColor.BLACK)
                    implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                }.also { previewView ->
                    startTextRecognition(ctx, cameraController, lifecycleOwner, previewView, viewModel.ocrModelManager, viewModel::onText)
                    cameraController.initializationFuture.addListener(
                        { hasTorch = cameraController.cameraInfo?.hasFlashUnit() == true },
                        ContextCompat.getMainExecutor(ctx),
                    )
                }
            },
        )

        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CamPill(onClick = onNavigateBack, description = "Close") { PillIcon(Icons.Default.Close) }
                CamPill(
                    onClick = {
                        if (!viewModel.cycleModel()) scope.launch {
                            snackbar.showHkSnackbar("Only ML Kit is on this phone. Download other models in Settings.", icon = Icons.Default.Info)
                        }
                    },
                    description = "Scanner model: ${modelPillLabel(model.id).lowercase()}. Tap to switch.",
                ) {
                    Icon(Icons.Default.Memory, null, tint = HkTheme.colors.onInverse, modifier = Modifier.size(14.dp))
                    Text(modelPillLabel(model.id), style = HkTheme.type.monoSmall, color = HkTheme.colors.onInverse)
                }
                if (hasTorch) {
                    CamPill(onClick = viewModel::toggleTorch, description = if (state.torch) "Turn torch off" else "Turn torch on") {
                        PillIcon(if (state.torch) Icons.Default.FlashlightOff else Icons.Default.FlashlightOn)
                    }
                } else {
                    Spacer(Modifier.width(44.dp))
                }
            }
            UtilitySwitch(state.utility, viewModel::selectUtility)

            // The frame sits in the camera area above the panel.
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                ScanCorners(found = state.phase == ScanPhase.Found)
            }

            Panel {
                when (state.phase) {
                    ScanPhase.Scanning -> ScanningPanel(
                        shape = readings.maxByOrNull { it.timestamp.toLongOrNull() ?: 0L }?.meterReading,
                        onType = { onTypeReading(state.utility, "") },
                    )
                    ScanPhase.Nothing -> NothingPanel(
                        torch = state.torch,
                        hasTorch = hasTorch,
                        onTorch = viewModel::toggleTorch,
                        onType = { onTypeReading(state.utility, "") },
                    )
                    ScanPhase.Found -> state.reading?.let { reading ->
                        val today = Clock.System.now().toLocalDateTime(zone).date
                        val check = reading.value?.let { v ->
                            val (direction, perDay) = viewModel.meterInfo()
                            scanCheck(v, state.utility, previousReading(readings, System.currentTimeMillis(), zone), direction, perDay, today, zone)
                        }
                        FoundPanel(
                            utility = state.utility,
                            reading = reading,
                            check = check,
                            saving = state.saving,
                            onDigit = viewModel::editDigit,
                            onSet = viewModel::setDigit,
                            onType = { onTypeReading(state.utility, reading.text) },
                            onSave = { viewModel.save(zone, onSaved) },
                        )
                    }
                }
            }
        }
        HkSnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
    }
}

/**
 * The theme paints the status bar in `bg` with dark icons; over the camera it takes the camera
 * colour with light icons, and the navigation bar matches the panel. Restored on leaving.
 */
@Composable
private fun LightStatusBarIcons() {
    val view = LocalView.current
    if (view.isInEditMode) return
    val camera = HkTheme.colors.camera.toArgb()
    val panel = HkTheme.colors.bg.toArgb()
    DisposableEffect(Unit) {
        val window = (view.context as? Activity)?.window ?: return@DisposableEffect onDispose {}
        val controller = WindowCompat.getInsetsController(window, view)
        val before = Triple(window.statusBarColor, window.navigationBarColor, controller.isAppearanceLightStatusBars)
        @Suppress("DEPRECATION")
        window.statusBarColor = camera
        @Suppress("DEPRECATION")
        window.navigationBarColor = panel
        controller.isAppearanceLightStatusBars = false
        onDispose {
            @Suppress("DEPRECATION")
            window.statusBarColor = before.first
            @Suppress("DEPRECATION")
            window.navigationBarColor = before.second
            controller.isAppearanceLightStatusBars = before.third
        }
    }
}

/** Prototype `.pill`: dark translucent chip over the camera. */
@Composable
private fun CamPill(onClick: () -> Unit, description: String, content: @Composable () -> Unit) {
    Row(
        Modifier
            .clip(RoundedCornerShape(HkRadius.md))
            .background(HkTheme.colors.scrim)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = description }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) { content() }
}

@Composable
private fun PillIcon(icon: ImageVector) {
    Icon(icon, null, tint = HkTheme.colors.onInverse, modifier = Modifier.size(20.dp))
}

/** Prototype `.utilsw`: Electricity / Water, switched in place. */
@Composable
private fun UtilitySwitch(selected: UtilityType, onSelect: (UtilityType) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)) {
        ManualUtilities.forEach { u ->
            val on = u == selected
            Row(
                Modifier
                    .clip(RoundedCornerShape(HkRadius.sm))
                    .background(if (on) HkTheme.colors.primary else HkTheme.colors.scrim)
                    .clickable { onSelect(u) }
                    .semantics {
                        role = Role.Tab
                        this.selected = on
                    }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val tint = if (on) HkTheme.colors.onPrimary else HkTheme.colors.onInverse
                Icon(if (u == UtilityType.WATER) Icons.Default.WaterDrop else Icons.Default.Bolt, null, tint = tint, modifier = Modifier.size(14.dp))
                Text(u.displayName, style = HkTheme.type.bodySmall, color = tint)
            }
        }
    }
}

/** Prototype `.corners`: amber once a reading is found, faint white while looking. */
@Composable
private fun ScanCorners(found: Boolean) {
    val color = if (found) HkTheme.colors.primary else HkTheme.colors.onInverse.copy(alpha = 0.7f)
    BoxWithConstraints(Modifier.fillMaxWidth(0.8f).aspectRatio(290f / 164f)) {
        Canvas(Modifier.fillMaxSize()) {
            val arm = 26.dp.toPx()
            val w = 3.dp.toPx()
            val h = w / 2
            fun l(a: Offset, b: Offset) = drawLine(color, a, b, w, StrokeCap.Square)
            val (r, b) = size.width - h to size.height - h
            l(Offset(h, h), Offset(arm, h)); l(Offset(h, h), Offset(h, arm))
            l(Offset(r, h), Offset(r - arm, h)); l(Offset(r, h), Offset(r, arm))
            l(Offset(h, b), Offset(arm, b)); l(Offset(h, b), Offset(h, b - arm))
            l(Offset(r, b), Offset(r - arm, b)); l(Offset(r, b), Offset(r, b - arm))
        }
    }
}

/** Prototype `.cpanel`. */
@Composable
private fun Panel(content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = HkRadius.xl, topEnd = HkRadius.xl))
            .background(HkTheme.colors.bg)
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 18.dp),
    ) { content() }
}

@Composable
private fun PanelLabel(text: String) {
    Text(text.uppercase(), style = HkTheme.type.label, color = HkTheme.colors.text2, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
}

@Composable
private fun PanelCaption(text: String) {
    Text(text, style = HkTheme.type.caption, color = HkTheme.colors.text2, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
}

@Composable
private fun ScanningPanel(shape: Double?, onType: () -> Unit) {
    // Shimmer in the shape of the last reading ("0000.0" before the first one).
    val placeholder = (shape?.let { ScanConsensus.normalise(it.toBigDecimal().toPlainString()) }?.takeIf { it.isNotEmpty() } ?: "0000.0").toList()
    PanelLabel("Looking for digits…")
    HkReadingDigits(placeholder, { DigitLook.Normal }, {}, Modifier.padding(top = 10.dp, bottom = 6.dp), scanning = true)
    PanelCaption("Hold steady over the display.")
    Actions(Modifier.padding(top = 14.dp), onType) {
        HkButton("Save", {}, Modifier.weight(2f), leadingIcon = Icons.Default.Check, enabled = false)
    }
}

@Composable
private fun NothingPanel(torch: Boolean, hasTorch: Boolean, onTorch: () -> Unit, onType: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 4.dp, bottom = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Can't find a reading", style = HkTheme.type.title, color = HkTheme.colors.text, textAlign = TextAlign.Center)
        Text(
            if (hasTorch) "Move closer, avoid glare, or turn on the torch. You can always type the number."
            else "Move closer and avoid glare. You can always type the number.",
            style = HkTheme.type.bodySmall,
            color = HkTheme.colors.text2,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (hasTorch) {
            HkButton(
                if (torch) "Torch off" else "Torch on", onTorch, Modifier.weight(1f),
                variant = HkButtonVariant.Secondary,
                leadingIcon = if (torch) Icons.Default.FlashlightOff else Icons.Default.FlashlightOn,
            )
        }
        HkButton("Type the reading", onType, Modifier.weight(2f), leadingIcon = Icons.Default.Keyboard)
    }
}

@Composable
private fun FoundPanel(
    utility: UtilityType,
    reading: DigitEdits,
    check: ScanCheck?,
    saving: Boolean,
    onDigit: (Int) -> Unit,
    onSet: (Int) -> Unit,
    onType: () -> Unit,
    onSave: () -> Unit,
) {
    PanelLabel("Reading · ${utility.defaultUnit}")
    HkReadingDigits(reading.digits, reading::look, onDigit, Modifier.padding(top = 10.dp, bottom = 6.dp))
    if (reading.editing != null) {
        HkDigitPad(onSet, Modifier.padding(top = 4.dp))
    } else {
        PanelCaption(reading.caption)
    }
    check?.let { SenseLine(it) }
    Actions(if (check == null) Modifier.padding(top = 14.dp) else Modifier, onType) {
        HkButton(
            "Save ${reading.text}", onSave, Modifier.weight(2f),
            leadingIcon = Icons.Default.Check,
            enabled = reading.value != null,
            loading = saving,
            loadingText = "Saving…",
        )
    }
}

/** Prototype `.dchk`: green when it looks normal, amber when something's off. */
@Composable
private fun SenseLine(check: ScanCheck) {
    val c = HkTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
            .clip(RoundedCornerShape(HkRadius.md))
            .background(if (check.ok) c.successSoft else c.warningSoft)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val tint: Color = if (check.ok) c.success else c.warning
        Text(check.since, style = HkTheme.type.monoSmall, color = tint, modifier = Modifier.weight(1f))
        Text(check.text, style = HkTheme.type.monoSmall.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Medium), color = tint, textAlign = TextAlign.End)
    }
}

@Composable
private fun Actions(modifier: Modifier, onType: () -> Unit, primary: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        HkButton("Type", onType, Modifier.weight(1f), variant = HkButtonVariant.Secondary, leadingIcon = Icons.Default.Keyboard)
        primary()
    }
}

private fun startTextRecognition(
    context: Context,
    cameraController: LifecycleCameraController,
    lifecycleOwner: LifecycleOwner,
    previewView: PreviewView,
    ocrModelManager: OcrModelManager,
    onText: (String) -> Unit,
) {
    cameraController.imageAnalysisTargetSize = CameraController.OutputSize(AspectRatio.RATIO_16_9)
    cameraController.setImageAnalysisAnalyzer(
        ContextCompat.getMainExecutor(context),
        // The model in use normalises slashed zeros before parsing (it wasn't passed before).
        TextRecognitionAnalyzer(ocrModelManager = ocrModelManager, onDetectedTextUpdated = onText),
    )
    cameraController.bindToLifecycle(lifecycleOwner)
    previewView.controller = cameraController
}
