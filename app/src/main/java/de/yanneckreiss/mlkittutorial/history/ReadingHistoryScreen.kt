package de.yanneckreiss.mlkittutorial.history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.yanneckreiss.mlkittutorial.entry.data.local.UtilityType
import de.yanneckreiss.mlkittutorial.home.formatMeter
import de.yanneckreiss.mlkittutorial.ui.components.HkAppBar
import de.yanneckreiss.mlkittutorial.ui.components.HkCard
import de.yanneckreiss.mlkittutorial.ui.components.HkConfirmDialog
import de.yanneckreiss.mlkittutorial.ui.components.HkEmpty
import de.yanneckreiss.mlkittutorial.ui.components.HkIconBadge
import de.yanneckreiss.mlkittutorial.ui.components.HkIconButton
import de.yanneckreiss.mlkittutorial.ui.components.HkListRow
import de.yanneckreiss.mlkittutorial.ui.components.HkSegment
import de.yanneckreiss.mlkittutorial.ui.components.HkSegmentedControl
import de.yanneckreiss.mlkittutorial.ui.components.HkSkeletonListRow
import de.yanneckreiss.mlkittutorial.ui.components.icon
import de.yanneckreiss.mlkittutorial.ui.components.iconTone
import de.yanneckreiss.mlkittutorial.ui.theme.HkTheme

/**
 * Reading history (prototype `#history`, `#eHist`; progress 2.10): Electricity / Water switch,
 * every reading newest first, delete behind a confirmation dialog, CSV export from the app bar.
 */
@Composable
fun ReadingHistoryScreen(
    onNavigateBack: () -> Unit,
    onScan: (UtilityType) -> Unit,
    viewModel: ReadingHistoryViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val deleting by viewModel.deleting.collectAsStateWithLifecycle()
    val context = LocalContext.current
    ReadingHistoryContent(
        state = state,
        deletingId = deleting,
        onNavigateBack = onNavigateBack,
        onSelectUtility = viewModel::selectUtility,
        onExport = { viewModel.export(context) },
        onDelete = viewModel::delete,
        onScan = { onScan(state.utility) },
    )
}

@Composable
internal fun ReadingHistoryContent(
    state: ReadingHistoryUiState,
    deletingId: Int?,
    onNavigateBack: () -> Unit,
    onSelectUtility: (UtilityType) -> Unit,
    onExport: () -> Unit,
    onDelete: (Int, () -> Unit) -> Unit,
    onScan: () -> Unit,
) {
    var confirmId by rememberSaveable { mutableStateOf<Int?>(null) }
    val unit = state.utility.defaultUnit

    Column(
        Modifier
            .fillMaxSize()
            .background(HkTheme.colors.bg),
    ) {
        HkAppBar(
            "Reading history",
            onBack = onNavigateBack,
            actions = {
                if (state.rows.isNotEmpty()) {
                    HkIconButton(Icons.Default.IosShare, "Export ${state.utility.displayName.lowercase()} readings as CSV", onExport)
                }
            },
        )
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
        ) {
            HkSegmentedControl(
                segments = HistoryUtilities.map { HkSegment(it, it.displayName, it.icon()) },
                selected = state.utility,
                onSelect = onSelectUtility,
            )
            // No early returns here (Compose 1.5 group-stack crash, memory.md).
            when {
                state.loading -> HkCard(
                    Modifier
                        .padding(top = 12.dp)
                        .semantics { contentDescription = "Loading readings" },
                    contentPadding = PaddingValues(0.dp),
                ) {
                    repeat(4) { HkSkeletonListRow(showDivider = it < 3) }
                }
                state.rows.isEmpty() -> HkCard(Modifier.padding(top = 12.dp), contentPadding = PaddingValues(0.dp)) {
                    HkEmpty(
                        icon = Icons.Default.History,
                        title = "No readings yet",
                        message = "${state.utility.displayName} readings you log will appear here, newest first.",
                        actionLabel = "Scan ${state.utility.displayName.lowercase()} meter",
                        actionIcon = Icons.Default.DocumentScanner,
                        onAction = onScan,
                    )
                }
                else -> HkCard(Modifier.padding(top = 12.dp), contentPadding = PaddingValues(0.dp)) {
                    state.rows.forEachIndexed { i, row ->
                        HistoryRowItem(row, unit, state.utility, showDivider = i < state.rows.lastIndex) { confirmId = row.id }
                    }
                }
            }
        }
    }

    val target = state.rows.firstOrNull { it.id == confirmId }
    if (target != null) {
        HkConfirmDialog(
            title = "Delete this reading?",
            message = deleteMessage(target, unit),
            confirmLabel = "Delete reading",
            onConfirm = { onDelete(target.id) { confirmId = null } },
            onDismiss = { confirmId = null },
            loading = deletingId == target.id,
            loadingLabel = "Deleting…",
        )
    }
}

@Composable
private fun HistoryRowItem(row: HistoryRow, unit: String, utility: UtilityType, showDivider: Boolean, onDelete: () -> Unit) {
    val value = "${formatMeter(row.value)} $unit"
    HkListRow(
        title = value,
        supportingText = "${row.whenText} · You",
        leading = { HkIconBadge(utility.icon(), utility.iconTone()) },
        trailing = { HkIconButton(Icons.Default.Delete, "Delete $value reading from ${row.whenText}", onDelete, bare = true) },
        showDivider = showDivider,
        monoTitle = true,
    )
}

/** "3 733.4 kWh from today 16:40 will be removed. This can't be undone." (dates keep their capitals). */
internal fun deleteMessage(row: HistoryRow, unit: String): String {
    val whenText = if (row.whenText.startsWith("Today") || row.whenText.startsWith("Yesterday")) {
        row.whenText.replaceFirstChar { it.lowercase() }
    } else row.whenText
    return "${formatMeter(row.value)} $unit from $whenText will be removed. This can't be undone."
}
