package de.yanneckreiss.mlkittutorial.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.yanneckreiss.mlkittutorial.ui.theme.HkColors
import de.yanneckreiss.mlkittutorial.ui.theme.HkElevation
import de.yanneckreiss.mlkittutorial.ui.theme.HkMotion
import de.yanneckreiss.mlkittutorial.ui.theme.HkRadius
import de.yanneckreiss.mlkittutorial.ui.theme.HkTheme
import de.yanneckreiss.mlkittutorial.ui.theme.HouseKeeperTheme

// ---------------------------------------------------------------------------------------------
// Colours (pure functions mirroring design/hk.css, covered by HkSelectionColorsTest)
// ---------------------------------------------------------------------------------------------

@Immutable
internal data class HkChipColors(val container: Color, val border: Color, val content: Color)

/** hk.css `.chip`, `.chip.is-selected`, `.chip[disabled]`. */
internal fun hkChipColors(colors: HkColors, selected: Boolean, enabled: Boolean): HkChipColors = when {
    !enabled -> HkChipColors(colors.surface2, Color.Transparent, colors.text3)
    selected -> HkChipColors(colors.primarySoft, colors.primary, colors.primaryText)
    else -> HkChipColors(colors.surface, colors.line, colors.text)
}

@Immutable
internal data class HkSegmentColors(val container: Color, val content: Color, val elevation: Dp)

/** hk.css `.seg > button`, `.is-selected`, `[disabled]`. */
internal fun hkSegmentColors(colors: HkColors, selected: Boolean, enabled: Boolean): HkSegmentColors = when {
    !enabled -> HkSegmentColors(Color.Transparent, colors.text3, 0.dp)
    selected -> HkSegmentColors(colors.surface, colors.text, HkElevation.low)
    else -> HkSegmentColors(Color.Transparent, colors.text2, 0.dp)
}

@Immutable
internal data class HkSwitchColors(val track: Color, val thumb: Color, val alpha: Float)

/** hk.css `.switch`, `.switch.is-on`, `.switch[disabled]` (40% opacity). */
internal fun hkSwitchColors(colors: HkColors, checked: Boolean, enabled: Boolean): HkSwitchColors =
    HkSwitchColors(
        track = if (checked) colors.primary else colors.lineStrong,
        thumb = Color.White,
        alpha = if (enabled) 1f else 0.4f,
    )

@Immutable
internal data class HkRadioColors(val ring: Color, val dot: Color?, val alpha: Float)

/** hk.css `.radio`, `.radio.is-on`. */
internal fun hkRadioColors(colors: HkColors, selected: Boolean, enabled: Boolean): HkRadioColors =
    HkRadioColors(
        ring = if (selected) colors.primaryText else colors.lineStrong,
        dot = if (selected) colors.primaryText else null,
        alpha = if (enabled) 1f else 0.4f,
    )

// ---------------------------------------------------------------------------------------------
// Chip
// ---------------------------------------------------------------------------------------------

/**
 * Filter / pick chip, 32 dp (hk.css `.chip`). Use it to filter or pick from a short list
 * (month, cylinder size). Selected uses Amber Soft with Amber Text and, by default, a check.
 * [trailing] is for small extras such as a "NOW" tag.
 */
@Composable
fun HkChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    showCheckWhenSelected: Boolean = true,
    enabled: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = hkChipColors(HkTheme.colors, selected, enabled)
    val shape = RoundedCornerShape(HkRadius.sm)
    val icon = when {
        leadingIcon != null -> leadingIcon
        selected && showCheckWhenSelected -> Icons.Default.Check
        else -> null
    }
    Row(
        modifier = modifier
            .height(32.dp)
            .clip(shape)
            .background(colors.container, shape)
            .border(1.dp, colors.border, shape)
            .selectable(selected = selected, enabled = enabled, role = Role.Checkbox, onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (icon != null) Icon(icon, contentDescription = null, tint = colors.content, modifier = Modifier.size(15.dp))
        Text(
            text = text,
            color = colors.content,
            style = HkTheme.type.body.copy(fontSize = 13.sp, fontWeight = FontWeight.Medium),
            maxLines = 1,
        )
        trailing?.invoke()
    }
}

// ---------------------------------------------------------------------------------------------
// Segmented control
// ---------------------------------------------------------------------------------------------

/** One option of an [HkSegmentedControl]. */
@Immutable
data class HkSegment<T>(
    val value: T,
    val label: String,
    val icon: ImageVector? = null,
    val enabled: Boolean = true,
)

/**
 * Segmented control (hk.css `.seg`): switches the view of one screen, or picks one of 2–4 options
 * (status Active / Used up, export PDF / CSV). Equal-width segments; the selected one is white
 * with a small shadow.
 */
@Composable
fun <T> HkSegmentedControl(
    segments: List<HkSegment<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = HkTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(tokens.surface2, RoundedCornerShape(HkRadius.md))
            .padding(4.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        segments.forEach { segment ->
            val isSelected = segment.value == selected
            val colors = hkSegmentColors(tokens, isSelected, segment.enabled)
            val shape = RoundedCornerShape(HkRadius.sm)
            val background by animateColorAsState(colors.container, tween(HkMotion.durationMs, easing = HkMotion.easing), label = "segment")
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(36.dp)
                    .shadow(colors.elevation, shape)
                    .clip(shape)
                    .background(background, shape)
                    .selectable(
                        selected = isSelected,
                        enabled = segment.enabled,
                        role = Role.RadioButton,
                        onClick = { onSelect(segment.value) },
                    )
                    .padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (segment.icon != null) {
                    Icon(segment.icon, contentDescription = null, tint = colors.content, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                }
                Text(
                    text = segment.label,
                    color = colors.content,
                    style = HkTheme.type.body.copy(fontSize = 12.5.sp, fontWeight = FontWeight.Medium),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Switch and radio
// ---------------------------------------------------------------------------------------------

/**
 * 44 × 26 switch (hk.css `.switch`). Applies immediately: no Save button.
 * Pass `onCheckedChange = null` when a parent row handles the tap (see [HkSwitchRow]).
 */
@Composable
fun HkSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = hkSwitchColors(HkTheme.colors, checked, enabled)
    val spec = tween<Dp>(HkMotion.durationMs, easing = HkMotion.easing)
    val thumbOffset by animateDpAsState(if (checked) 21.dp else 3.dp, spec, label = "thumb")
    val track by animateColorAsState(colors.track, tween(HkMotion.durationMs, easing = HkMotion.easing), label = "track")
    val toggle = if (onCheckedChange != null) {
        Modifier.toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange)
    } else Modifier
    Box(
        modifier = modifier
            .then(toggle)
            .alpha(colors.alpha)
            .size(width = 44.dp, height = 26.dp)
            .background(track, CircleShape),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            Modifier
                .offset(x = thumbOffset)
                .size(20.dp)
                .shadow(HkElevation.low, CircleShape)
                .background(colors.thumb, CircleShape),
        )
    }
}

/** 20 dp radio (hk.css `.radio`). Pass `onClick = null` when a parent row handles the tap. */
@Composable
fun HkRadio(
    selected: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = hkRadioColors(HkTheme.colors, selected, enabled)
    val select = if (onClick != null) {
        Modifier.selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
    } else Modifier
    Box(
        modifier = modifier
            .then(select)
            .alpha(colors.alpha)
            .size(20.dp)
            .border(2.dp, colors.ring, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (colors.dot != null) Box(Modifier.size(10.dp).background(colors.dot, CircleShape))
    }
}

// ---------------------------------------------------------------------------------------------
// Setting rows (hk.css `.setting-row`): the whole row is the touch target
// ---------------------------------------------------------------------------------------------

@Composable
private fun RowText(title: String, caption: String?, enabled: Boolean, modifier: Modifier = Modifier) {
    val tokens = HkTheme.colors
    Column(modifier) {
        Text(title, style = HkTheme.type.body.copy(fontWeight = FontWeight.Medium), color = if (enabled) tokens.text else tokens.text3)
        if (caption != null) Text(caption, style = HkTheme.type.caption, color = tokens.text2)
    }
}

/** Title + caption with a trailing [HkSwitch]. Tapping anywhere on the row toggles it. */
@Composable
fun HkSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    caption: String? = null,
    enabled: Boolean = true,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RowText(title, caption, enabled, Modifier.weight(1f))
        HkSwitch(checked = checked, onCheckedChange = null, enabled = enabled)
    }
}

/** Leading [HkRadio] + title + caption. [extra] sits under the caption (e.g. download progress). */
@Composable
fun HkRadioRow(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    caption: String? = null,
    enabled: Boolean = true,
    extra: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        HkRadio(selected = selected, onClick = null, enabled = enabled)
        Column(Modifier.weight(1f)) {
            RowText(title, caption, enabled)
            extra?.invoke()
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Preview
// ---------------------------------------------------------------------------------------------

@Preview(name = "Chips, segmented, switches, radios", widthDp = 400, heightDp = 760, showBackground = true, backgroundColor = 0xFFF5F6F7)
@Composable
private fun HkSelectionControlsPreview() {
    HouseKeeperTheme {
        val c = HkTheme.colors
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                HkChip("Oct 2026", selected = false, onClick = {})
                HkChip("Nov 2026", selected = true, onClick = {})
                HkChip("Dec 2026", selected = false, onClick = {}, enabled = false)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                HkChip("Custom", selected = false, onClick = {}, leadingIcon = Icons.Default.Event)
                HkChip("Electricity", selected = true, onClick = {}, leadingIcon = Icons.Default.FlashOn)
            }
            HkSegmentedControl(
                segments = listOf(
                    HkSegment(true, "Active (in use)", Icons.Default.LocalFireDepartment),
                    HkSegment(false, "Used up", Icons.Default.History),
                ),
                selected = true,
                onSelect = {},
            )
            HkSegmentedControl(
                segments = listOf(HkSegment("PDF", "PDF"), HkSegment("CSV", "CSV"), HkSegment("LINK", "Link", enabled = false)),
                selected = "CSV",
                onSelect = {},
            )
            Column(Modifier.background(c.surface, RoundedCornerShape(HkRadius.lg)).border(1.dp, c.line, RoundedCornerShape(HkRadius.lg))) {
                HkSwitchRow("Buy-electricity reminder", checked = true, onCheckedChange = {}, caption = "3 days before run-out")
                Divider(color = c.line)
                HkSwitchRow("Log-a-reading nudge", checked = false, onCheckedChange = {}, caption = "After 4 days without a reading")
                Divider(color = c.line)
                HkSwitchRow("Unusual usage alerts", checked = true, onCheckedChange = {}, enabled = false, caption = "Turn on notifications in Android settings first")
            }
            Column(Modifier.background(c.surface, RoundedCornerShape(HkRadius.lg)).border(1.dp, c.line, RoundedCornerShape(HkRadius.lg))) {
                HkRadioRow("ML Kit", selected = true, onClick = {}, caption = "Default, works offline")
                Divider(color = c.line)
                HkRadioRow("7-segment model", selected = false, onClick = {}, caption = "For LCD meters · 4.2 MB")
            }
        }
    }
}
