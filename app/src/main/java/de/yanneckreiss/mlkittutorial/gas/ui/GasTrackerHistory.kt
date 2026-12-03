package de.yanneckreiss.mlkittutorial.gas.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PropaneTank
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import de.yanneckreiss.mlkittutorial.gas.model.GasCylinder
import de.yanneckreiss.mlkittutorial.gas.model.GasProjection
import de.yanneckreiss.mlkittutorial.gas.model.gasColorName
import de.yanneckreiss.mlkittutorial.home.shortDate
import de.yanneckreiss.mlkittutorial.ui.components.HkBadge
import de.yanneckreiss.mlkittutorial.ui.components.HkBadgeTone
import de.yanneckreiss.mlkittutorial.ui.components.HkCard
import de.yanneckreiss.mlkittutorial.ui.components.HkEmpty
import de.yanneckreiss.mlkittutorial.ui.components.HkIconButton
import de.yanneckreiss.mlkittutorial.ui.components.HkListRow
import de.yanneckreiss.mlkittutorial.ui.components.HkListValue
import de.yanneckreiss.mlkittutorial.ui.components.HkTag
import de.yanneckreiss.mlkittutorial.ui.theme.HkTheme
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil

/** "Cylinder history" header: uppercase mono label and the count (hk.css `.section-h`). */
@Composable
internal fun CylinderHistoryHeader(count: Int, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("Cylinder history".uppercase(), style = HkTheme.type.label, color = HkTheme.colors.text2, modifier = Modifier.weight(1f))
        Text("$count logged", style = HkTheme.type.caption, color = HkTheme.colors.text2)
    }
}

/**
 * Every saved cylinder, active first then newest (prototype `#gas` › history): mini cylinder in
 * its real colour and size (the active one filled to its projected level), colour and supplier,
 * dates and days, status, kg/day, and delete. The focused cylinder's row is tinted.
 */
@Composable
internal fun CylinderHistoryCard(
    cylinders: List<GasCylinder>,
    focusedId: String?,
    today: LocalDate,
    onFocus: (GasCylinder) -> Unit,
    onDelete: (GasCylinder) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (cylinders.isEmpty()) {
        HkCard(modifier, contentPadding = PaddingValues(0.dp)) {
            // The save button above is the action, so no button here.
            HkEmpty(
                icon = Icons.Default.PropaneTank,
                title = "No cylinders logged yet",
                message = "Save your first cylinder above. After it runs out, we'll use its kg/day to predict the next one.",
            )
        }
    } else {
        CylinderHistoryRows(cylinders, focusedId, today, onFocus, onDelete, modifier)
    }
}

@Composable
private fun CylinderHistoryRows(
    cylinders: List<GasCylinder>,
    focusedId: String?,
    today: LocalDate,
    onFocus: (GasCylinder) -> Unit,
    onDelete: (GasCylinder) -> Unit,
    modifier: Modifier,
) {
    HkCard(modifier, contentPadding = PaddingValues(0.dp)) {
        cylinders.forEachIndexed { i, c ->
            val projection = if (c.isActive) GasProjection.project(c, cylinders, today) else null
            val end = if (c.isActive) null else GasProjection.endOf(c, cylinders)
            val days = when {
                c.isActive -> c.usageStartDate.daysUntil(today).coerceAtLeast(0)
                end != null -> c.usageStartDate.daysUntil(end).coerceAtLeast(0)
                else -> null
            }
            val dates = when {
                c.isActive -> "${shortDate(c.usageStartDate)} – now · $days days"
                end != null -> "${shortDate(c.usageStartDate)} – ${shortDate(end)} · $days days"
                else -> "From ${shortDate(c.usageStartDate)} · no finished date"
            }
            val colourAndSupplier = listOfNotNull(
                gasColorName(c.color),
                c.supplier.trim().substringBefore(' ').takeIf { it.isNotBlank() },
            ).joinToString(" · ")
            val rate = when {
                projection != null -> projection.kgPerDay
                days != null && days > 0 -> c.sizeKg.toDouble() / days
                else -> null
            }
            HkListRow(
                title = "${c.sizeKg} kg cylinder",
                supportingText = "$colourAndSupplier\n$dates",
                leading = { MiniGasCylinder(c.color, c.sizeKg, projection?.level ?: 1.0) },
                extra = {
                    if (projection != null) {
                        HkBadge("Active · ${Math.round(projection.level * 100)}% left", HkBadgeTone.Success)
                    } else {
                        HkTag("Finished")
                    }
                },
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        HkListValue(
                            value = rate?.let { formatKgPerDay(it) } ?: "—",
                            // The active cylinder's rate is the household's average (or a default).
                            caption = if (projection != null) "kg/day est." else "kg/day",
                        )
                        HkIconButton(
                            icon = Icons.Outlined.Delete,
                            contentDescription = "Delete ${c.sizeKg} kg cylinder log",
                            onClick = { onDelete(c) },
                            bare = true,
                        )
                    }
                },
                onClick = { onFocus(c) },
                showDivider = i < cylinders.lastIndex,
                modifier = if (c.id == focusedId) Modifier.background(HkTheme.colors.primarySoft) else Modifier,
            )
        }
    }
}
