package de.yanneckreiss.mlkittutorial.settings.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.yanneckreiss.mlkittutorial.ocr.ModelDownloadStatus
import de.yanneckreiss.mlkittutorial.ocr.OcrModel
import de.yanneckreiss.mlkittutorial.settings.viewmodel.SettingsViewModel
import de.yanneckreiss.mlkittutorial.ui.components.HkAppBar
import de.yanneckreiss.mlkittutorial.ui.components.HkCard
import de.yanneckreiss.mlkittutorial.ui.components.HkIconBadge
import de.yanneckreiss.mlkittutorial.ui.components.HkIconButton
import de.yanneckreiss.mlkittutorial.ui.components.HkIconTone
import de.yanneckreiss.mlkittutorial.ui.components.HkListRow
import de.yanneckreiss.mlkittutorial.ui.components.HkProgressBar
import de.yanneckreiss.mlkittutorial.ui.components.HkRadioRow
import de.yanneckreiss.mlkittutorial.ui.components.HkSnackbarHost
import de.yanneckreiss.mlkittutorial.ui.components.HkSnackbarTone
import de.yanneckreiss.mlkittutorial.ui.components.showHkSnackbar
import de.yanneckreiss.mlkittutorial.ui.theme.HkSpacing
import de.yanneckreiss.mlkittutorial.ui.theme.HkTheme
import kotlinx.coroutines.launch

/**
 * Settings (prototype `#settings`): App (notifications), Scanner model radios with download
 * progress, and Privacy (download my data). The profile card, units, theme, ad preferences and
 * delete account wait for accounts, a dark theme and ads, so they aren't shown as dead rows.
 */
@Composable
fun SettingsScreen(
    onNavigateBack: (() -> Unit)?,
    notificationsSummary: String = "",
    onOpenNotificationSettings: () -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val selectedModel by viewModel.selectedModel.collectAsStateWithLifecycle()
    val statuses by viewModel.downloadStatusMap.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Scaffold(
        containerColor = HkTheme.colors.bg,
        snackbarHost = { HkSnackbarHost(snackbar) },
        topBar = {
            HkAppBar(
                title = "Settings",
                onBack = onNavigateBack,
            )
        },
    ) { padding ->
        LazyColumn(
            Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = HkSpacing.gutter, end = HkSpacing.gutter, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item { GroupLabel("App") }
            item {
                HkCard(contentPadding = PaddingValues(0.dp)) {
                    HkListRow(
                        title = "Notifications",
                        supportingText = notificationsSummary,
                        leading = { HkIconBadge(Icons.Outlined.Notifications, HkIconTone.Neutral) },
                        trailing = { Chevron() },
                        onClick = onOpenNotificationSettings,
                    )
                }
            }

            item { GroupLabel("Scanner model") }
            item {
                HkCard(contentPadding = PaddingValues(0.dp)) {
                    viewModel.availableModels.forEach { model ->
                        ModelRow(
                            model = model,
                            selected = model.id == selectedModel.id,
                            status = statuses[model.id] ?: ModelDownloadStatus.NotDownloaded,
                            onChoose = { viewModel.chooseModel(model) },
                            onDelete = { viewModel.deleteModel(model) },
                        )
                    }
                }
            }

            item { GroupLabel("Privacy") }
            item {
                HkCard(contentPadding = PaddingValues(0.dp)) {
                    HkListRow(
                        title = "Download my data",
                        supportingText = "Every reading as a CSV file",
                        leading = { HkIconBadge(Icons.Outlined.Download, HkIconTone.Neutral) },
                        trailing = { Chevron() },
                        onClick = {
                            viewModel.exportMyData(context) {
                                scope.launch {
                                    snackbar.showHkSnackbar("No readings to download yet", icon = Icons.Default.Info, tone = HkSnackbarTone.Default)
                                }
                            }
                        },
                    )
                }
            }
        }
    }
}

/** Caption under a model: what it's for, then its download state (design › Radios). */
internal fun modelCaption(model: OcrModel, status: ModelDownloadStatus): String = when {
    model.isDefault -> model.description
    status is ModelDownloadStatus.Downloading -> "Downloading… ${status.progressPercentage}%"
    status is ModelDownloadStatus.Downloaded -> "${model.description} · downloaded"
    status is ModelDownloadStatus.Error -> "Download failed. Tap to try again."
    else -> "${model.description} · ${model.sizeLabel}"
}

@Composable
private fun ModelRow(
    model: OcrModel,
    selected: Boolean,
    status: ModelDownloadStatus,
    onChoose: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        HkRadioRow(
            title = model.name,
            selected = selected,
            onClick = onChoose,
            caption = modelCaption(model, status),
            modifier = Modifier.weight(1f),
            extra = (status as? ModelDownloadStatus.Downloading)?.let { d ->
                { HkProgressBar(progress = d.progressPercentage / 100f, modifier = Modifier.padding(top = 6.dp)) }
            },
        )
        if (!model.isDefault && status is ModelDownloadStatus.Downloaded) {
            HkIconButton(
                icon = Icons.Outlined.DeleteOutline,
                contentDescription = "Remove the ${model.name} download",
                onClick = onDelete,
                bare = true,
                modifier = Modifier.padding(end = 6.dp),
            )
        }
    }
}

@Composable
private fun GroupLabel(text: String) {
    Text(
        text.uppercase(),
        style = HkTheme.type.label,
        color = HkTheme.colors.text2,
        modifier = Modifier.padding(top = 8.dp, start = 4.dp),
    )
}

@Composable
private fun Chevron() {
    Icon(Icons.Default.ChevronRight, null, tint = HkTheme.colors.text2, modifier = Modifier.size(20.dp))
}
