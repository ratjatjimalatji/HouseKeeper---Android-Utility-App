package de.yanneckreiss.mlkittutorial.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.yanneckreiss.mlkittutorial.ui.theme.HkColors
import de.yanneckreiss.mlkittutorial.ui.theme.HkRadius
import de.yanneckreiss.mlkittutorial.ui.theme.HkTheme
import de.yanneckreiss.mlkittutorial.ui.theme.HouseKeeperTheme
import de.yanneckreiss.mlkittutorial.ui.theme.RobotoMono

/** Validation state of a field (design-system.html › Inputs). */
enum class HkFieldStatus {
    /** Plain field. The message (if any) is neutral help text. */
    None,
    /** Positive sense check ("+11.2 kWh since yesterday. Looks normal."). Border unchanged. */
    Success,
    /** Something looks wrong but can still be saved (sense check). Amber border. */
    Warning,
    /** Invalid input that blocks saving. Red border. */
    Error,
}

/** Resolved colours for one field state, mirroring hk.css `.input` rules. */
@Immutable
internal data class HkFieldColors(
    val container: Color,
    val border: Color,
    val borderWidth: Dp,
    val text: Color,
    val message: Color,
)

internal fun hkFieldColors(
    colors: HkColors,
    status: HkFieldStatus,
    focused: Boolean,
    enabled: Boolean,
): HkFieldColors {
    if (!enabled) {
        return HkFieldColors(colors.surface2, colors.line, 1.dp, colors.text3, colors.text2)
    }
    val (border, width) = when {
        status == HkFieldStatus.Error -> colors.danger to 2.dp
        // Electricity amber marks the field; the message itself uses the darker warning text.
        status == HkFieldStatus.Warning -> colors.elec to 2.dp
        focused -> colors.focus to 2.dp
        else -> colors.lineStrong to 1.dp
    }
    val message = when (status) {
        HkFieldStatus.None -> colors.text2
        HkFieldStatus.Success -> colors.success
        HkFieldStatus.Warning -> colors.warning
        HkFieldStatus.Error -> colors.danger
    }
    return HkFieldColors(colors.surface, border, width, colors.text, message)
}

/** Text style of the editable value. */
enum class HkFieldTextStyle {
    /** Roboto 16. */
    Text,
    /** Roboto Mono 24 Medium, for meter readings and other numbers people read off a display. */
    Reading,
}

/**
 * HouseKeeper text field: a visible label above (never placeholder-only), a 52 dp field, and one
 * message line below.
 *
 * - [message] is neutral help for [HkFieldStatus.None], or the explanation for Success, Warning
 *   and Error. Warning can still be saved; Error should block saving.
 * - [unit] is fixed on the right in mono (kWh, m³, kg).
 * - [loading] shows a spinner inside the field (for example while checking a join code).
 */
@Composable
fun HkTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    message: String? = null,
    messageIcon: ImageVector? = null,
    status: HkFieldStatus = HkFieldStatus.None,
    leadingIcon: ImageVector? = null,
    unit: String? = null,
    textStyle: HkFieldTextStyle = HkFieldTextStyle.Text,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    loading: Boolean = false,
    singleLine: Boolean = true,
    maxLines: Int = if (singleLine) 1 else 4,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    val tokens = HkTheme.colors
    val type = HkTheme.type
    val focused by interactionSource.collectIsFocusedAsState()
    val colors = hkFieldColors(tokens, status, focused, enabled)
    val shape = RoundedCornerShape(HkRadius.md)

    val valueStyle: TextStyle = when (textStyle) {
        HkFieldTextStyle.Text -> type.body.copy(fontSize = 16.sp, lineHeight = 22.sp)
        HkFieldTextStyle.Reading -> TextStyle(fontFamily = RobotoMono, fontWeight = FontWeight.Medium, fontSize = 24.sp, lineHeight = 30.sp, letterSpacing = 1.sp)
    }.copy(color = colors.text)

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            style = type.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = tokens.text2,
            // The field announces the label itself; don't read it twice.
            modifier = Modifier.clearAndSetSemantics { },
        )

        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .fillMaxWidth()
                .semantics {
                    contentDescription = label
                    if (status == HkFieldStatus.Error && message != null) error(message)
                    if (loading) stateDescription = "Checking"
                },
            enabled = enabled,
            readOnly = readOnly,
            textStyle = valueStyle,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            singleLine = singleLine,
            maxLines = maxLines,
            visualTransformation = visualTransformation,
            interactionSource = interactionSource,
            cursorBrush = SolidColor(tokens.text),
            decorationBox = { innerTextField ->
                Row(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 52.dp)
                        .background(colors.container, shape)
                        .border(colors.borderWidth, colors.border, shape)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (leadingIcon != null) {
                        Icon(leadingIcon, contentDescription = null, tint = tokens.text2, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                    }
                    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (value.isEmpty() && placeholder != null) {
                            Text(placeholder, style = valueStyle.copy(color = tokens.text3), maxLines = 1)
                        }
                        innerTextField()
                    }
                    if (unit != null) {
                        Spacer(Modifier.width(8.dp))
                        Text(unit, style = type.numberMedium.copy(fontSize = 14.sp), color = tokens.text2)
                    }
                    if (loading) {
                        Spacer(Modifier.width(8.dp))
                        CircularProgressIndicator(Modifier.size(16.dp), color = tokens.primaryText, strokeWidth = 2.dp)
                    }
                }
            },
        )

        if (message != null) {
            val icon = messageIcon ?: when (status) {
                HkFieldStatus.None -> null
                HkFieldStatus.Success -> Icons.Default.CheckCircle
                HkFieldStatus.Warning -> Icons.Default.Warning
                HkFieldStatus.Error -> Icons.Default.Error
            }
            Row(verticalAlignment = Alignment.Top) {
                if (icon != null) {
                    Icon(icon, contentDescription = null, tint = colors.message, modifier = Modifier.padding(top = 1.dp).size(15.dp))
                    Spacer(Modifier.width(4.dp))
                }
                Text(message, style = type.bodySmall.copy(fontSize = 12.sp, lineHeight = 17.sp), color = colors.message)
            }
        }
    }
}

/**
 * Meter-reading field: [HkTextField] with mono 24 digits, the [unit] on the right and a decimal
 * keypad. Use [status]/[message] for the sense checks (progress 2.7).
 */
@Composable
fun HkReadingField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    unit: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    message: String? = null,
    messageIcon: ImageVector? = null,
    status: HkFieldStatus = HkFieldStatus.None,
    enabled: Boolean = true,
    imeAction: ImeAction = ImeAction.Done,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
    HkTextField(
        value = value,
        onValueChange = onValueChange,
        label = label,
        modifier = modifier,
        placeholder = placeholder,
        message = message,
        messageIcon = messageIcon,
        status = status,
        unit = unit,
        textStyle = HkFieldTextStyle.Reading,
        enabled = enabled,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = imeAction),
        keyboardActions = keyboardActions,
    )
}

@Preview(name = "HkTextField · states", widthDp = 720, showBackground = true, backgroundColor = 0xFFF5F6F7)
@Composable
private fun HkTextFieldStatesPreview() {
    HouseKeeperTheme {
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                HkTextField("", {}, label = "Household name", placeholder = "e.g. Pretoria Home")
                HkTextField("Pretoria Home", {}, label = "Household name")
                HkTextField("Pretoria Home", {}, label = "Household name", enabled = false, message = "Only owners can rename.", messageIcon = Icons.Default.Lock)
                HkTextField("Afrigas", {}, label = "Supplier", leadingIcon = Icons.Default.Storefront)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                HkReadingField("3733.4", {}, label = "Electricity reading", unit = "kWh", message = "Last: 3 722.2 kWh yesterday, Naledi", messageIcon = Icons.Default.History)
                HkReadingField("3745.6", {}, label = "Electricity reading", unit = "kWh", status = HkFieldStatus.Success, message = "+12.2 kWh since Naledi's reading. Looks normal.")
                HkReadingField("3373.4", {}, label = "Electricity reading", unit = "kWh", status = HkFieldStatus.Warning, message = "Lower than yesterday's 3 722.2. Prepaid top-up? You can still save.")
                HkTextField("HK-4F7Q", {}, label = "Join code", status = HkFieldStatus.Error, message = "Codes have 5 characters after HK-.")
                HkTextField("HK-4F7Q2", {}, label = "Join code", loading = true, message = "Checking code…")
            }
        }
    }
}
