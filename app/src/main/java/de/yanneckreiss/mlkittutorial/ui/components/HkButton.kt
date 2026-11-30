package de.yanneckreiss.mlkittutorial.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.yanneckreiss.mlkittutorial.ui.theme.HkColors
import de.yanneckreiss.mlkittutorial.ui.theme.HkRadius
import de.yanneckreiss.mlkittutorial.ui.theme.HkTheme
import de.yanneckreiss.mlkittutorial.ui.theme.HouseKeeperTheme

/** Visual style of an [HkButton] (design-system.html › Buttons). */
enum class HkButtonVariant {
    /** The one main action in an area. Amber fill, dark ink. */
    Primary,
    /** White with a border, for a secondary action next to a primary one. */
    Secondary,
    /** Soft amber, for a supporting action that should stand out a little. */
    Tonal,
    /** Text only, for low-emphasis actions (Cancel, Custom period). */
    Ghost,
    /** Red, only for actions that can't be undone; always behind a confirmation dialog. */
    Danger,
}

/** Size of an [HkButton]. Medium is the default; Large is for the main action in a sheet. */
enum class HkButtonSize(
    internal val height: Dp,
    internal val horizontalPadding: Dp,
    internal val radius: Dp,
    internal val fontSize: TextUnit,
    internal val iconSize: Dp,
) {
    Small(height = 36.dp, horizontalPadding = 12.dp, radius = HkRadius.sm, fontSize = 13.sp, iconSize = 16.dp),
    Medium(height = 44.dp, horizontalPadding = 16.dp, radius = HkRadius.md, fontSize = 14.sp, iconSize = 18.dp),
    Large(height = 52.dp, horizontalPadding = 16.dp, radius = HkRadius.lg, fontSize = 15.sp, iconSize = 18.dp),
}

/** Resolved colours for one button state. [border] is null when there is no border. */
@Immutable
internal data class HkButtonColors(
    val container: Color,
    val content: Color,
    val border: Color?,
)

/**
 * Colours for a variant in a given state, straight from hk.css (`.btn-*`, `:active`, `[disabled]`).
 * A loading button keeps its enabled colours; only a disabled button greys out.
 */
internal fun hkButtonColors(
    variant: HkButtonVariant,
    colors: HkColors,
    enabled: Boolean,
    pressed: Boolean,
): HkButtonColors {
    if (!enabled) {
        return when (variant) {
            HkButtonVariant.Secondary -> HkButtonColors(colors.surface, colors.text3, colors.line)
            HkButtonVariant.Ghost -> HkButtonColors(Color.Transparent, colors.text3, null)
            else -> HkButtonColors(colors.surface2, colors.text3, null)
        }
    }
    return when (variant) {
        HkButtonVariant.Primary ->
            HkButtonColors(if (pressed) colors.primaryPressed else colors.primary, colors.onPrimary, null)
        HkButtonVariant.Secondary ->
            HkButtonColors(if (pressed) colors.surface2 else colors.surface, colors.text, colors.line)
        HkButtonVariant.Tonal ->
            HkButtonColors(if (pressed) colors.primarySoftPressed else colors.primarySoft, colors.primaryText, null)
        HkButtonVariant.Ghost ->
            HkButtonColors(if (pressed) colors.primarySoft else Color.Transparent, colors.primaryText, null)
        HkButtonVariant.Danger ->
            HkButtonColors(if (pressed) colors.dangerPressed else colors.danger, Color.White, null)
    }
}

/**
 * HouseKeeper button. Labels say what happens ("Save reading"), never "OK" or "Submit".
 *
 * - **Loading** keeps the button's colours, swaps the icon for a spinner, shows [loadingText]
 *   (e.g. "Saving…") and ignores taps.
 * - **Disabled** is only for actions that will become possible on this screen.
 * - **Danger** must sit behind a confirmation dialog.
 *
 * Width wraps the content; pass `Modifier.fillMaxWidth()` or `weight(1f)` for a block button.
 */
@Composable
fun HkButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: HkButtonVariant = HkButtonVariant.Primary,
    size: HkButtonSize = HkButtonSize.Medium,
    leadingIcon: ImageVector? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
    loadingText: String? = null,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    val tokens = HkTheme.colors
    val pressed by interactionSource.collectIsPressedAsState()
    val focused by interactionSource.collectIsFocusedAsState()
    val colors = hkButtonColors(variant, tokens, enabled, pressed && !loading)
    val shape = RoundedCornerShape(size.radius)
    val horizontalPadding = if (variant == HkButtonVariant.Ghost) 10.dp else size.horizontalPadding
    val label = if (loading) loadingText ?: text else text
    val focusColor = tokens.focus

    Row(
        modifier = modifier
            // Focus ring: 3 dp, 2 dp outside the button (hk.css `.btn:focus-visible`).
            .drawWithContent {
                drawContent()
                if (focused && enabled) {
                    val gap = 2.dp.toPx()
                    val stroke = 3.dp.toPx()
                    val inset = gap + stroke / 2
                    drawRoundRect(
                        color = focusColor,
                        topLeft = Offset(-inset, -inset),
                        size = Size(this.size.width + inset * 2, this.size.height + inset * 2),
                        cornerRadius = CornerRadius(size.radius.toPx() + inset),
                        style = Stroke(width = stroke),
                    )
                }
            }
            .height(size.height)
            .clip(shape)
            .background(colors.container, shape)
            .then(if (colors.border != null) Modifier.border(BorderStroke(1.dp, colors.border), shape) else Modifier)
            .clickable(
                interactionSource = interactionSource,
                indication = null, // the pressed colour is the feedback
                enabled = enabled && !loading,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { if (loading) stateDescription = "Loading" }
            .padding(horizontal = horizontalPadding),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when {
            loading -> {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    color = colors.content,
                    strokeWidth = 2.dp,
                )
                Spacer(Modifier.width(6.dp))
            }
            leadingIcon != null -> {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = colors.content,
                    modifier = Modifier.size(size.iconSize),
                )
                Spacer(Modifier.width(6.dp))
            }
        }
        Text(
            text = label,
            color = colors.content,
            style = HkTheme.type.body.copy(fontWeight = FontWeight.Medium, fontSize = size.fontSize),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Preview(name = "HkButton · variants × states", widthDp = 720, showBackground = true, backgroundColor = 0xFFF5F6F7)
@Composable
private fun HkButtonMatrixPreview() {
    HouseKeeperTheme {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            HkButtonVariant.entries.forEach { variant ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    HkButton("Save reading", {}, variant = variant, leadingIcon = Icons.Default.Check)
                    HkButton("Save reading", {}, variant = variant, leadingIcon = Icons.Default.Check, enabled = false)
                    HkButton("Save reading", {}, variant = variant, loading = true, loadingText = "Saving…")
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                HkButton("Small 36", {}, size = HkButtonSize.Small, leadingIcon = Icons.Default.Check)
                HkButton("Default 44", {}, leadingIcon = Icons.Default.Check)
                HkButton("Large 52", {}, size = HkButtonSize.Large, leadingIcon = Icons.Default.Check)
                HkButton("Delete reading", {}, variant = HkButtonVariant.Danger, leadingIcon = Icons.Default.Delete)
            }
        }
    }
}
