package de.yanneckreiss.mlkittutorial.settings.ui

import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.outlined.Notifications
import de.yanneckreiss.mlkittutorial.ui.components.HkIconTone
import de.yanneckreiss.mlkittutorial.ui.components.HkIconBadge
import de.yanneckreiss.mlkittutorial.ui.components.HkListRow
import de.yanneckreiss.mlkittutorial.ui.components.HkCard
import de.yanneckreiss.mlkittutorial.ui.components.HkIconButton
import de.yanneckreiss.mlkittutorial.ui.components.HkBadgeTone
import de.yanneckreiss.mlkittutorial.ui.components.HkBadge
import de.yanneckreiss.mlkittutorial.ui.components.HkProgressBar
import de.yanneckreiss.mlkittutorial.ui.theme.HkTheme
import de.yanneckreiss.mlkittutorial.ui.components.HkTagStyle
import de.yanneckreiss.mlkittutorial.ui.components.HkTag
import de.yanneckreiss.mlkittutorial.ui.components.HkButtonSize
import de.yanneckreiss.mlkittutorial.ui.components.HkButtonVariant
import de.yanneckreiss.mlkittutorial.ui.components.HkButton
import android.annotation.SuppressLint
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.yanneckreiss.mlkittutorial.ocr.ModelDownloadStatus
import de.yanneckreiss.mlkittutorial.ocr.OcrModel
import de.yanneckreiss.mlkittutorial.settings.viewmodel.SettingsViewModel

@SuppressLint("ComposeModifierMissing")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onNavigateBack: (() -> Unit)?,
    notificationsSummary: String = "",
    onOpenNotificationSettings: () -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val selectedModel by viewModel.selectedModel.collectAsStateWithLifecycle()
    val downloadStatusMap by viewModel.downloadStatusMap.collectAsStateWithLifecycle()
    val availableModels = viewModel.availableModels

    var dropdownExpanded by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Settings & OCR Models",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Manage local OCR scanning models",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    // Null when shown as a bottom-nav tab, which has no back arrow.
                    onNavigateBack?.let { HkIconButton(Icons.Default.ArrowBack, "Back", it, bare = true) }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            // Notifications (prototype #settings › App): opens #notifsettings.
            item {
                HkCard(contentPadding = PaddingValues(0.dp)) {
                    HkListRow(
                        title = "Notifications",
                        supportingText = notificationsSummary,
                        leading = { HkIconBadge(Icons.Outlined.Notifications, HkIconTone.Neutral) },
                        trailing = { Icon(Icons.Default.ChevronRight, null, tint = HkTheme.colors.text2) },
                        onClick = onOpenNotificationSettings,
                    )
                }
            }

            // ========================================================
            // 1. INFORMATIONAL BANNER: SLASHED ZERO RECOGNITION
            // ========================================================
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Slashed-Zero (Ø) Meter Support",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "If your electric or gas meter displays a diagonal line through zeros (Ø), download the Slashed-Zero model below for enhanced accuracy.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // ========================================================
            // 2. ACTIVE OCR MODEL DROPDOWN SELECTOR
            // ========================================================
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Memory,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Active OCR Engine Model",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        ExposedDropdownMenuBox(
                            expanded = dropdownExpanded,
                            onExpandedChange = { dropdownExpanded = !dropdownExpanded },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = selectedModel.name,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Selected Model") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded) },
                                modifier = Modifier
                                    .menuAnchor()
                                    .fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            )

                            ExposedDropdownMenu(
                                expanded = dropdownExpanded,
                                onDismissRequest = { dropdownExpanded = false }
                            ) {
                                availableModels.forEach { model ->
                                    DropdownMenuItem(
                                        text = {
                                            Column {
                                                Text(text = model.name, fontWeight = FontWeight.Bold)
                                                Text(
                                                    text = model.description,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        },
                                        onClick = {
                                            viewModel.selectModel(model)
                                            dropdownExpanded = false
                                        },
                                        leadingIcon = {
                                            if (model.id == selectedModel.id) {
                                                Icon(
                                                    imageVector = Icons.Default.CheckCircle,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // ========================================================
            // 3. AVAILABLE OCR MODELS LIST & DOWNLOADER
            // ========================================================
            item {
                Text(
                    text = "Available OCR Models & Local Storage",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                )
            }

            items(availableModels) { model ->
                val status = downloadStatusMap[model.id] ?: ModelDownloadStatus.NotDownloaded
                val isSelected = model.id == selectedModel.id

                OcrModelItemCard(
                    model = model,
                    isSelected = isSelected,
                    status = status,
                    onSelect = { viewModel.selectModel(model) },
                    onDownload = { viewModel.downloadModel(model) },
                    onDelete = { viewModel.deleteModel(model) }
                )
            }
        }
    }
}

@Composable
private fun OcrModelItemCard(
    model: OcrModel,
    isSelected: Boolean,
    status: ModelDownloadStatus,
    onSelect: () -> Unit,
    onDownload: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        onClick = onSelect,
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surface,
        border = if (isSelected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = model.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        if (isSelected) {
                            HkTag("Active", style = HkTagStyle.Accent)
                        }
                    }

                    Text(
                        text = model.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Size Badge
                HkBadge(model.sizeLabel, HkBadgeTone.Neutral)
            }

            // Download Status & Actions Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                when (status) {
                    is ModelDownloadStatus.Downloaded -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = Color(0xFF2E7D32),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (model.isDefault) "Built-in System Model" else "Downloaded & Ready Locally",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF2E7D32)
                            )
                        }

                        if (!model.isDefault) {
                            TextButton(
                                onClick = onDelete,
                                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                            ) {
                                Icon(imageVector = Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Delete")
                            }
                        }
                    }

                    is ModelDownloadStatus.Downloading -> {
                        // design-system.html › Radios: caption "Downloading… 62%" over a 4 dp bar.
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "Downloading… ${status.progressPercentage}%",
                                style = HkTheme.type.caption,
                                color = HkTheme.colors.text2
                            )
                            HkProgressBar(progress = status.progressPercentage / 100f)
                        }
                    }

                    is ModelDownloadStatus.NotDownloaded -> {
                        Text(
                            text = "Not downloaded",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        HkButton(
                            text = "Download",
                            onClick = onDownload,
                            variant = HkButtonVariant.Tonal,
                            size = HkButtonSize.Small,
                            leadingIcon = Icons.Default.Download
                        )
                    }

                    is ModelDownloadStatus.Error -> {
                        Text(
                            text = "Error: ${status.message}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )

                        TextButton(onClick = onDownload) {
                            Text("Retry Download")
                        }
                    }
                }
            }
        }
    }
}
