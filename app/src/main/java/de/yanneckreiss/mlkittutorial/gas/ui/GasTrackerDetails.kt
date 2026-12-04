package de.yanneckreiss.mlkittutorial.gas.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.yanneckreiss.mlkittutorial.gas.model.CylinderSizeInfoList
import de.yanneckreiss.mlkittutorial.gas.model.GasCylinder
import de.yanneckreiss.mlkittutorial.gas.model.gasColorName
import de.yanneckreiss.mlkittutorial.home.shortDate
import de.yanneckreiss.mlkittutorial.ui.components.HkButton
import de.yanneckreiss.mlkittutorial.ui.components.HkButtonSize
import de.yanneckreiss.mlkittutorial.ui.components.HkButtonVariant
import de.yanneckreiss.mlkittutorial.ui.components.HkCard
import de.yanneckreiss.mlkittutorial.ui.components.HkIconBadge
import de.yanneckreiss.mlkittutorial.ui.components.HkIconTone
import de.yanneckreiss.mlkittutorial.ui.components.HkSegment
import de.yanneckreiss.mlkittutorial.ui.components.HkSegmentedControl
import de.yanneckreiss.mlkittutorial.ui.components.HkStat
import de.yanneckreiss.mlkittutorial.ui.components.HkStatGrid
import de.yanneckreiss.mlkittutorial.ui.components.HkTextField
import de.yanneckreiss.mlkittutorial.ui.theme.HkRadius
import de.yanneckreiss.mlkittutorial.ui.theme.HkTheme
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime

/** Which date a picker is editing. */
internal enum class CylinderDateField { Bought, Started, Finished }

/**
 * Details card (prototype `#gas` › `details`): status, size options with mini cylinders, colour
 * swatches, the collapsible service dates & details, and the save button.
 *
 * @param end the date a used-up cylinder ended (its finished date, or else the next start), shown
 *   in the Finished field when no date is stored yet.
 */
@Composable
internal fun CylinderDetailsCard(
    cylinder: GasCylinder,
    isNew: Boolean,
    end: LocalDate?,
    today: LocalDate,
    colors: List<Color>,
    onStatusSelected: (Boolean) -> Unit,
    onSizeSelected: (Int) -> Unit,
    onColorSelected: (Color) -> Unit,
    onPickDate: (CylinderDateField) -> Unit,
    onSupplierChanged: (String) -> Unit,
    onNotesChanged: (String) -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val type = HkTheme.type
    val tokens = HkTheme.colors
    HkCard(modifier) {
        Text(if (isNew) "New cylinder" else "Edit ${cylinder.sizeKg} kg cylinder", style = type.title, color = tokens.text)
        Text("Status, size and colour", style = type.caption, color = tokens.text2)

        FieldLabel("Status", Modifier.padding(top = 14.dp, bottom = 6.dp))
        HkSegmentedControl(
            segments = listOf(
                HkSegment(true, "Active (in use)", Icons.Default.LocalFireDepartment),
                HkSegment(false, "Used up", Icons.Default.History),
            ),
            selected = cylinder.isActive,
            onSelect = onStatusSelected,
        )

        FieldLabel("Size", Modifier.padding(top = 14.dp, bottom = 6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CylinderSizeInfoList.forEach { info ->
                SizeOption(
                    sizeKg = info.sizeKg,
                    use = info.description,
                    selected = cylinder.sizeKg == info.sizeKg,
                    color = cylinder.color,
                    onClick = { onSizeSelected(info.sizeKg) },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        Row(Modifier.padding(top = 14.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            FieldLabel("Colour", Modifier.weight(1f))
            Text(gasColorName(cylinder.color), style = type.caption, color = tokens.text2)
        }
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            colors.forEach { c ->
                ColorSwatch(c, selected = c == cylinder.color, onClick = { onColorSelected(c) })
            }
        }

        // Hairline that runs to the card's edges, then the collapsible service dates.
        Box(
            Modifier
                .padding(top = 12.dp)
                .fillMaxWidth()
                .height(1.dp)
                .background(tokens.line),
        )
        ServiceDatesSection(
            cylinder = cylinder,
            end = end,
            today = today,
            onPickDate = onPickDate,
            onSupplierChanged = onSupplierChanged,
            onNotesChanged = onNotesChanged,
            modifier = Modifier.padding(top = 12.dp),
        )

        HkButton(
            text = if (isNew) "Save new ${cylinder.sizeKg} kg cylinder" else "Update ${cylinder.sizeKg} kg cylinder",
            onClick = onSave,
            leadingIcon = if (isNew) Icons.Default.AddCircle else Icons.Default.Save,
            size = HkButtonSize.Large,
            modifier = Modifier
                .padding(top = 14.dp)
                .fillMaxWidth(),
        )
    }
}

@Composable
private fun FieldLabel(text: String, modifier: Modifier = Modifier) {
    // hk.css `.field-label`: Roboto 500 12.5 sp, text-2.
    Text(text, style = HkTheme.type.bodySmall.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Medium), color = HkTheme.colors.text2, modifier = modifier)
}

/**
 * hk.css `.size-opt`: mini cylinder at its real proportions (grey, or the chosen colour when
 * selected), mono size and what it's for. Selected: 2 dp amber border on primary-soft.
 */
@Composable
private fun SizeOption(
    sizeKg: Int,
    use: String,
    selected: Boolean,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = HkTheme.colors
    val shape = RoundedCornerShape(HkRadius.md)
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier
            .clip(shape)
            .background(if (selected) tokens.primarySoft else tokens.surface)
            .border(if (selected) 2.dp else 1.dp, if (selected) tokens.primary else tokens.line, shape)
            .selectable(selected = selected, interactionSource = interaction, indication = null, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Box(Modifier.height(52.dp), contentAlignment = Alignment.BottomCenter) {
            MiniGasCylinder(color = if (selected) color else tokens.lineStrong, sizeKg = sizeKg, level = 1.0)
        }
        Text("$sizeKg kg", style = HkTheme.type.numberMedium.copy(fontSize = 14.sp), color = tokens.text)
        Text(
            use,
            style = HkTheme.type.caption.copy(fontSize = 10.5.sp, lineHeight = 13.sp),
            color = if (selected) tokens.primaryText else tokens.text2,
            textAlign = TextAlign.Center,
            minLines = 2,
        )
    }
}

/** hk.css `.swatch`: 36 dp colour dot; selected gets a white check and a 2 dp text-coloured ring. */
@Composable
private fun ColorSwatch(color: Color, selected: Boolean, onClick: () -> Unit) {
    val tokens = HkTheme.colors
    val name = gasColorName(color)
    // 44 dp target: the 36 dp dot, a 2 dp surface gap and a 2 dp ring when selected.
    Box(
        Modifier
            .size(44.dp)
            .clip(CircleShape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = name }
            .then(if (selected) Modifier.border(2.dp, tokens.text, CircleShape) else Modifier)
            .padding(4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(color)
                .border(1.dp, Color.Black.copy(alpha = 0.15f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
        }
    }
}

/**
 * Collapsible "Service dates & details" (hk.css `.collapse-h`): bought / started using (and
 * finished, for a used-up cylinder), in-service and stored-first days, supplier and notes.
 */
@Composable
private fun ServiceDatesSection(
    cylinder: GasCylinder,
    end: LocalDate?,
    today: LocalDate,
    onPickDate: (CylinderDateField) -> Unit,
    onSupplierChanged: (String) -> Unit,
    onNotesChanged: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val type = HkTheme.type
    val tokens = HkTheme.colors
    var open by rememberSaveable { mutableStateOf(false) }
    Column(modifier) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable(onClickLabel = if (open) "Hide service dates" else "Show service dates") { open = !open },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            HkIconBadge(Icons.Outlined.EventNote, HkIconTone.Neutral)
            Column(Modifier.weight(1f)) {
                Text("Service dates & details", style = type.body.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Medium), color = tokens.text)
                Text(
                    if (open) "Bought, start date, supplier, notes"
                    else listOfNotNull("Optional", cylinder.supplier.ifBlank { "no supplier" }, cylinder.notes.takeIf { it.isNotBlank() })
                        .joinToString(" · "),
                    style = type.caption,
                    color = tokens.text2,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
            }
            Icon(if (open) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = null, tint = tokens.text3)
        }
        AnimatedVisibility(visible = open, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            Column(Modifier.padding(top = 12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DateField("Bought", cylinder.boughtDate, { onPickDate(CylinderDateField.Bought) }, Modifier.weight(1f))
                    DateField("Started using", cylinder.usageStartDate, { onPickDate(CylinderDateField.Started) }, Modifier.weight(1f))
                }
                if (!cylinder.isActive) {
                    DateField(
                        "Finished",
                        // Without a stored date, show the one the maths uses (next start).
                        cylinder.finishedDate ?: end ?: today,
                        { onPickDate(CylinderDateField.Finished) },
                        Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        message = "The day it ran out. Used to learn your kg/day.",
                    )
                }
                HkStatGrid(
                    listOf(
                        HkStat("In service", cylinder.daysInUse.toString(), "days"),
                        HkStat("Stored first", cylinder.daysInStorageBeforeUse.toString(), "days"),
                    ),
                    Modifier.padding(top = 8.dp),
                )
                HkTextField(
                    value = cylinder.supplier,
                    onValueChange = onSupplierChanged,
                    label = "Supplier",
                    placeholder = "e.g. Afrigas",
                    leadingIcon = Icons.Outlined.Storefront,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                )
                HkTextField(
                    value = cylinder.notes,
                    onValueChange = onNotesChanged,
                    label = "Notes",
                    placeholder = "e.g. Kitchen stove",
                    leadingIcon = Icons.Outlined.EditNote,
                    singleLine = false,
                    maxLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                )
            }
        }
    }
}

/** A read-only [HkTextField] showing a date; tapping anywhere on it opens the picker. */
@Composable
private fun DateField(
    label: String,
    date: LocalDate,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    message: String? = null,
) {
    Box(modifier) {
        HkTextField(
            value = "${shortDate(date)} ${date.year}",
            onValueChange = {},
            label = label,
            readOnly = true,
            leadingIcon = Icons.Outlined.CalendarMonth,
            message = message,
            modifier = Modifier.fillMaxWidth(),
        )
        // Covers the field so a tap opens the date picker instead of the keyboard.
        Box(
            Modifier
                .matchParentSize()
                .clickable(onClickLabel = "Change $label date", onClick = onClick),
        )
    }
}

/**
 * Material date picker for a cylinder date. Opens on [initialDate]; [earliest] / [latest] limit
 * which days can be picked.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CylinderDatePickerDialog(
    initialDate: LocalDate,
    onDateSelected: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
    earliest: LocalDate? = null,
    latest: LocalDate? = null,
    /** Replaces the picker's default "Select date" heading, e.g. "Period starts". */
    title: String? = null,
) {
    // The picker works in UTC midnight millis.
    fun LocalDate.utcMillis(): Long = atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()
    val state = rememberDatePickerState(initialSelectedDateMillis = initialDate.utcMillis())
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            HkButton(
                text = "Set date",
                variant = HkButtonVariant.Ghost,
                onClick = {
                    val millis = state.selectedDateMillis
                    if (millis != null) {
                        onDateSelected(Instant.fromEpochMilliseconds(millis).toLocalDateTime(TimeZone.UTC).date)
                    } else {
                        onDismiss()
                    }
                },
            )
        },
        dismissButton = { HkButton(text = "Cancel", variant = HkButtonVariant.Ghost, onClick = onDismiss) },
    ) {
        DatePicker(
            state = state,
            title = if (title == null) {
                { DatePickerDefaults.DatePickerTitle(state, Modifier.padding(start = 24.dp, end = 12.dp, top = 16.dp)) }
            } else {
                { Text(title, Modifier.padding(start = 24.dp, end = 12.dp, top = 16.dp)) }
            },
            dateValidator = { millis ->
                (earliest == null || millis >= earliest.utcMillis()) && (latest == null || millis <= latest.utcMillis())
            },
        )
    }
}
