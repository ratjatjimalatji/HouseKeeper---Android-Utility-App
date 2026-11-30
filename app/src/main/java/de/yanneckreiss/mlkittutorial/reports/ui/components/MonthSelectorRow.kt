package de.yanneckreiss.mlkittutorial.reports.ui.components

import androidx.compose.ui.unit.sp
import androidx.compose.foundation.border
import de.yanneckreiss.mlkittutorial.ui.theme.HkTheme
import de.yanneckreiss.mlkittutorial.ui.components.HkChip
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import de.yanneckreiss.mlkittutorial.reports.domain.model.MonthOption

/**
 * Horizontal scrollable row allowing users to navigate through past months to view historical trends.
 */
@Composable
fun MonthSelectorRow(
    selectedMonth: MonthOption,
    availableMonths: List<MonthOption>,
    onSelectMonth: (MonthOption) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.CalendarMonth,
                    contentDescription = "Historical Months",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Historical Month Selection",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                items(availableMonths) { month ->
                    val isSelected = month.monthKey == selectedMonth.monthKey
                    HkChip(
                        text = month.displayName,
                        selected = isSelected,
                        onClick = { onSelectMonth(month) },
                        trailing = if (month.isCurrentMonth) {
                            {
                                Text(
                                    text = "NOW",
                                    style = HkTheme.type.label.copy(fontSize = 9.5.sp, lineHeight = 12.sp),
                                    color = HkTheme.colors.primaryText,
                                    modifier = Modifier
                                        .padding(start = 2.dp)
                                        .border(1.dp, HkTheme.colors.primary, RoundedCornerShape(4.dp))
                                        .padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                        } else null
                    )
                }
            }
        }
    }
}
