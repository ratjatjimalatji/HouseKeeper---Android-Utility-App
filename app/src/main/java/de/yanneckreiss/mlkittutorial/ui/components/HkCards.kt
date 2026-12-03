package de.yanneckreiss.mlkittutorial.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PropaneTank
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.yanneckreiss.mlkittutorial.entry.data.local.UtilityType
import de.yanneckreiss.mlkittutorial.ui.theme.HkColors
import de.yanneckreiss.mlkittutorial.ui.theme.HkElevation
import de.yanneckreiss.mlkittutorial.ui.theme.HkRadius
import de.yanneckreiss.mlkittutorial.ui.theme.HkTheme
import de.yanneckreiss.mlkittutorial.ui.theme.HouseKeeperTheme

// ---------------------------------------------------------------------------------------------
// Icon badge (hk.css `.ic`, `.ic-*`)
// ---------------------------------------------------------------------------------------------

/** Colour family of an [HkIconBadge]. */
enum class HkIconTone { Electricity, Water, Gas, Success, Info, Amber, Neutral }

internal fun hkIconToneColors(colors: HkColors, tone: HkIconTone): HkToneColors = when (tone) {
    HkIconTone.Electricity -> HkToneColors(colors.elecSoft, colors.elec)
    HkIconTone.Water -> HkToneColors(colors.waterSoft, colors.water)
    HkIconTone.Gas -> HkToneColors(colors.gasSoft, colors.gas)
    HkIconTone.Success -> HkToneColors(colors.successSoft, colors.success)
    HkIconTone.Info -> HkToneColors(colors.infoSoft, colors.info)
    HkIconTone.Amber -> HkToneColors(colors.primarySoft, colors.primaryText)
    HkIconTone.Neutral -> HkToneColors(colors.surface2, colors.text2)
}

/** Tone, icon and short name for each utility, as used on tiles and rows. */
fun UtilityType.iconTone(): HkIconTone = when (this) {
    UtilityType.ELECTRICITY -> HkIconTone.Electricity
    UtilityType.WATER -> HkIconTone.Water
    UtilityType.PROPANE -> HkIconTone.Gas
}

fun UtilityType.icon(): ImageVector = when (this) {
    UtilityType.ELECTRICITY -> Icons.Default.FlashOn
    UtilityType.WATER -> Icons.Default.WaterDrop
    UtilityType.PROPANE -> Icons.Default.PropaneTank
}

/** "Electricity" / "Water" / "Gas" (gas means LPG cylinders, see memory.md). */
fun UtilityType.shortName(): String = when (this) {
    UtilityType.ELECTRICITY -> "Electricity"
    UtilityType.WATER -> "Water"
    UtilityType.PROPANE -> "Gas"
}

/** Rounded square icon on a soft background, 34 dp in rows and 36 dp on tiles. */
@Composable
fun HkIconBadge(
    icon: ImageVector,
    tone: HkIconTone,
    modifier: Modifier = Modifier,
    size: Dp = 34.dp,
) {
    val colors = hkIconToneColors(HkTheme.colors, tone)
    Box(
        modifier = modifier
            .size(size)
            .background(colors.container, RoundedCornerShape(if (size >= 36.dp) 11.dp else 10.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = colors.content, modifier = Modifier.size(if (size >= 40.dp) 24.dp else 20.dp))
    }
}

// ---------------------------------------------------------------------------------------------
// Card (hk.css `.card`)
// ---------------------------------------------------------------------------------------------

/**
 * White card with a 1 dp border on the grey page: no shadow. Pass [onClick] to make it
 * pressable (turns surface2 while pressed). Use `contentPadding = PaddingValues(0.dp)` for a
 * "flush" card that holds [HkListRow]s.
 */
@Composable
fun HkCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val tokens = HkTheme.colors
    val shape = RoundedCornerShape(HkRadius.lg)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Column(
        modifier = modifier
            .fillMaxWidth()
            // Rows (pressed, selected) stay inside the rounded corners, like hk.css `.card.flush`.
            .clip(shape)
            .background(if (pressed) tokens.surface2 else tokens.surface, shape)
            .border(1.dp, tokens.line, shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
                } else Modifier,
            )
            .padding(contentPadding),
        content = content,
    )
}

// ---------------------------------------------------------------------------------------------
// List row (hk.css `.list-row`)
// ---------------------------------------------------------------------------------------------

/**
 * Row inside a flush [HkCard]: leading icon, title + supporting line, trailing value.
 * Set [showDivider] on every row except the last. [extra] sits under the supporting text
 * (e.g. a mini level bar or a badge). [monoTitle] shows the title as a reading
 * (prototype `readingRow`: mono 15 sp, `.t-num-m`).
 */
@Composable
fun HkListRow(
    title: String,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    extra: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    showDivider: Boolean = false,
    monoTitle: Boolean = false,
) {
    val tokens = HkTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Column(modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (pressed) tokens.surface2 else Color.Transparent)
                .then(
                    if (onClick != null) {
                        Modifier.clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
                    } else Modifier,
                )
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            leading?.invoke()
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    style = if (monoTitle) HkTheme.type.numberMedium.copy(fontSize = 15.sp) else HkTheme.type.body.copy(fontWeight = FontWeight.Medium),
                    color = tokens.text,
                )
                if (supportingText != null) Text(supportingText, style = HkTheme.type.caption, color = tokens.text2)
                extra?.let { Spacer(Modifier.height(6.dp)); it() }
            }
            trailing?.invoke()
        }
        if (showDivider) Divider(color = tokens.line, thickness = 1.dp)
    }
}

/** Right-aligned mono value with a small caption below (hk.css `.list-row .num`). */
@Composable
fun HkListValue(value: String, modifier: Modifier = Modifier, caption: String? = null, captionColor: Color? = null) {
    Column(modifier, horizontalAlignment = Alignment.End) {
        Text(value, style = HkTheme.type.numberMedium, color = HkTheme.colors.text)
        if (caption != null) Text(caption, style = HkTheme.type.caption.copy(fontSize = 11.sp), color = captionColor ?: HkTheme.colors.text2)
    }
}

/** Trailing chevron for rows that open another screen. */
@Composable
fun HkChevron(modifier: Modifier = Modifier) {
    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = HkTheme.colors.text3, modifier = modifier.size(22.dp))
}

// ---------------------------------------------------------------------------------------------
// Utility tile (hk.css `.tile`): one component, used on Home and Reports
// ---------------------------------------------------------------------------------------------

/** Non-selection state of a [HkUtilityTile]. */
enum class HkTileState {
    Default,
    /** No reading for a while: supporting line turns warning and an amber dot appears. */
    Due,
    /** Utility not set up: dashed border, "+" icon. */
    NotTracked,
    Disabled,
}

@Immutable
internal data class HkTileColors(
    val container: Color,
    val border: Color,
    val borderWidth: Dp,
    val dashed: Boolean,
    val supporting: Color,
    val elevation: Dp,
    val alpha: Float,
)

internal fun hkTileColors(colors: HkColors, state: HkTileState, selected: Boolean, pressed: Boolean): HkTileColors {
    val container = if (pressed && state != HkTileState.Disabled) colors.surface2 else colors.surface
    return when {
        state == HkTileState.Disabled -> HkTileColors(colors.surface, colors.line, 1.dp, false, colors.text2, 0.dp, 0.5f)
        selected -> HkTileColors(container, colors.primary, 2.dp, false, colors.primaryText, HkElevation.low, 1f)
        state == HkTileState.NotTracked -> HkTileColors(container, colors.lineStrong, 1.dp, true, colors.text2, 0.dp, 1f)
        state == HkTileState.Due -> HkTileColors(container, colors.line, 1.dp, false, colors.warning, 0.dp, 1f)
        else -> HkTileColors(container, colors.line, 1.dp, false, colors.text2, 0.dp, 1f)
    }
}

/**
 * Utility tile. On **Home**, [supportingText] says when it was last logged and a tap opens the
 * scanner. On **Reports**, pass [selected] (true/false) to use it as a picker; [supportingText] is
 * then the month-end value and is shown in mono when [supportingIsValue] is true.
 * Lay out three in a row with `Modifier.weight(1f)`.
 */
@Composable
fun HkUtilityTile(
    utility: UtilityType,
    supportingText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    state: HkTileState = HkTileState.Default,
    selected: Boolean? = null,
    supportingIsValue: Boolean = false,
) {
    val tokens = HkTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val isSelected = selected == true
    val colors = hkTileColors(tokens, state, isSelected, pressed)
    val shape = RoundedCornerShape(14.dp)
    val enabled = state != HkTileState.Disabled
    val clickModifier = if (selected != null) {
        Modifier.selectable(selected = isSelected, enabled = enabled, role = Role.Tab, interactionSource = interaction, indication = null, onClick = onClick)
    } else {
        Modifier.clickable(enabled = enabled, role = Role.Button, interactionSource = interaction, indication = null, onClick = onClick)
    }
    val dueColor = tokens.primary

    Column(
        modifier = modifier
            .alpha(colors.alpha)
            .shadow(colors.elevation, shape)
            .background(colors.container, shape)
            .then(
                if (colors.dashed) {
                    Modifier.drawBehind {
                        val w = colors.borderWidth.toPx()
                        drawRoundRect(
                            color = colors.border,
                            cornerRadius = CornerRadius(14.dp.toPx()),
                            style = Stroke(width = w, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))),
                        )
                    }
                } else Modifier.border(colors.borderWidth, colors.border, shape),
            )
            .then(
                if (state == HkTileState.Due && !isSelected) {
                    Modifier.drawBehind { drawCircle(dueColor, radius = 4.dp.toPx(), center = Offset(size.width - 12.dp.toPx(), 12.dp.toPx())) }
                } else Modifier,
            )
            .then(clickModifier)
            .padding(start = 6.dp, end = 6.dp, top = 10.dp, bottom = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        if (state == HkTileState.NotTracked) {
            HkIconBadge(Icons.Default.Add, HkIconTone.Neutral, size = 36.dp)
        } else {
            HkIconBadge(utility.icon(), utility.iconTone(), size = 36.dp)
        }
        Text(
            utility.shortName(),
            style = HkTheme.type.body.copy(fontSize = 13.sp, fontWeight = FontWeight.Medium),
            color = tokens.text,
            modifier = Modifier.padding(top = 2.dp),
        )
        Text(
            supportingText,
            style = if (supportingIsValue) HkTheme.type.monoSmall.copy(fontSize = 12.5.sp, fontWeight = FontWeight.Medium) else HkTheme.type.caption.copy(fontSize = 11.sp),
            color = if (supportingIsValue && !isSelected) tokens.text else colors.supporting,
            fontWeight = if (state == HkTileState.Due) FontWeight.Medium else null,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Preview
// ---------------------------------------------------------------------------------------------

@Preview(name = "Cards, rows, utility tiles", widthDp = 380, heightDp = 720, showBackground = true, backgroundColor = 0xFFF5F6F7)
@Composable
private fun HkCardsPreview() {
    HouseKeeperTheme {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HkUtilityTile(UtilityType.ELECTRICITY, "2 h ago", {}, Modifier.weight(1f))
                HkUtilityTile(UtilityType.WATER, "5 days ago", {}, Modifier.weight(1f), state = HkTileState.Due)
                HkUtilityTile(UtilityType.PROPANE, "Add meter", {}, Modifier.weight(1f), state = HkTileState.NotTracked)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HkUtilityTile(UtilityType.ELECTRICITY, "386 kWh", {}, Modifier.weight(1f), selected = true, supportingIsValue = true)
                HkUtilityTile(UtilityType.WATER, "12.8 m³", {}, Modifier.weight(1f), selected = false, supportingIsValue = true)
                HkUtilityTile(UtilityType.PROPANE, "6.1 kg", {}, Modifier.weight(1f), selected = false, supportingIsValue = true)
            }
            HkCard(contentPadding = PaddingValues(0.dp)) {
                HkListRow(
                    "Water", supportingText = "Last 1 284.6 m³ · Sipho", showDivider = true, onClick = {},
                    leading = { HkIconBadge(Icons.Default.WaterDrop, HkIconTone.Water) },
                    trailing = { HkListValue("0.42", caption = "m³/day") },
                )
                HkListRow(
                    "November", supportingText = "Month-end est. R 1 080", onClick = {},
                    leading = { HkIconBadge(Icons.Default.Payments, HkIconTone.Success) },
                    trailing = { HkListValue("R642", caption = "+4% vs Oct", captionColor = HkTheme.colors.danger) },
                )
            }
            HkCard(onClick = {}) {
                Text("Pressable card", style = HkTheme.type.title)
                Text("Turns grey while pressed.", style = HkTheme.type.bodySmall, color = HkTheme.colors.text2)
            }
        }
    }
}
