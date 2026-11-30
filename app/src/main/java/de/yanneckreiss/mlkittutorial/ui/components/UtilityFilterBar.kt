package de.yanneckreiss.mlkittutorial.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import de.yanneckreiss.mlkittutorial.entry.data.local.UtilityType
import de.yanneckreiss.mlkittutorial.entry.domain.model.SortDirection
import de.yanneckreiss.mlkittutorial.entry.domain.model.SortOption
import de.yanneckreiss.mlkittutorial.entry.domain.model.TimeHorizon

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UtilityFilterBar(
    selectedUtility: UtilityType?,
    onSelectUtility: (UtilityType?) -> Unit,
    selectedHorizon: TimeHorizon,
    onSelectHorizon: (TimeHorizon) -> Unit,
    selectedSortOption: SortOption,
    onSelectSortOption: (SortOption) -> Unit,
    sortDirection: SortDirection,
    onToggleSortDirection: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Horizon Selection Tabs
        SingleChoiceSegmentedControl(
            selectedHorizon = selectedHorizon,
            onSelectHorizon = onSelectHorizon
        )

        // Utility Filter Chips + Sort Direction Toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // "All" filter chip
            HkChip(
                text = "All utilities",
                selected = selectedUtility == null,
                onClick = { onSelectUtility(null) }
            )

            // Utility Type specific chips with clean M3 Icons (no emojis!)
            UtilityType.values().forEach { type ->
                val icon = when (type) {
                    UtilityType.ELECTRICITY -> Icons.Default.FlashOn
                    UtilityType.WATER -> Icons.Default.WaterDrop
                    UtilityType.PROPANE -> Icons.Default.LocalFireDepartment
                }
                HkChip(
                    text = type.displayName,
                    selected = selectedUtility == type,
                    onClick = { onSelectUtility(type) },
                    leadingIcon = icon
                )
            }

            Spacer(modifier = Modifier.width(4.dp))

            // Sort direction button
            FilledTonalIconButton(
                onClick = onToggleSortDirection,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = if (sortDirection == SortDirection.DESCENDING) Icons.Default.ArrowDownward else Icons.Default.ArrowUpward,
                    contentDescription = "Toggle sort direction",
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun SingleChoiceSegmentedControl(
    selectedHorizon: TimeHorizon,
    onSelectHorizon: (TimeHorizon) -> Unit
) {
    HkSegmentedControl(
        segments = TimeHorizon.values().map { HkSegment(it, it.label) },
        selected = selectedHorizon,
        onSelect = onSelectHorizon
    )
}
