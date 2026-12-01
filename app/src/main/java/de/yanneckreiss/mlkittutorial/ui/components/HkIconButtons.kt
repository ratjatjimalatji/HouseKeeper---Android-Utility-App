package de.yanneckreiss.mlkittutorial.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import de.yanneckreiss.mlkittutorial.ui.theme.HkColors
import de.yanneckreiss.mlkittutorial.ui.theme.HkElevation
import de.yanneckreiss.mlkittutorial.ui.theme.HkRadius
import de.yanneckreiss.mlkittutorial.ui.theme.HkTheme
import de.yanneckreiss.mlkittutorial.ui.theme.HouseKeeperTheme

/*
 * Icon buttons & Scan button (design-system.html › Icon buttons & Scan; hk.css `.icon-btn`,
 * `.dot`, `.fab-scan`).
 */

/**
 * Keyboard/D-pad focus ring shared by HouseKeeper buttons: 3 dp in `--focus`, 2 dp outside the
 * control (hk.css `:focus-visible`). [cornerRadius] is the control's own corner radius.
 */
internal fun Modifier.hkFocusRing(focused: Boolean, color: Color, cornerRadius: Dp): Modifier = drawWithContent {
    drawContent()
    if (focused) {
        val gap = 2.dp.toPx()
        val stroke = 3.dp.toPx()
        val inset = gap + stroke / 2
        drawRoundRect(
            color = color,
            topLeft = Offset(-inset, -inset),
            size = Size(size.width + inset * 2, size.height + inset * 2),
            cornerRadius = CornerRadius(cornerRadius.toPx() + inset),
            style = Stroke(width = stroke),
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Icon button
// ---------------------------------------------------------------------------------------------

/** Colours of an [HkIconButton]; [border] is null for the bare style. */
@Immutable
internal data class HkIconButtonColors(val container: Color, val border: Color?, val content: Color)

internal fun hkIconButtonColors(colors: HkColors, bare: Boolean, enabled: Boolean, pressed: Boolean): HkIconButtonColors {
    val container = when {
        enabled && pressed -> colors.surface2
        bare -> Color.Transparent
        else -> colors.surface
    }
    return HkIconButtonColors(
        container = container,
        border = if (bare) null else colors.line,
        content = if (enabled) colors.text2 else colors.text3,
    )
}

/**
 * 40 dp icon button (hk.css `.icon-btn`) inside a 48 dp touch target.
 *
 * - Default: white with a 1 dp border, for app-bar actions (export, history, new cylinder).
 * - [bare]: no fill or border, for back arrows, pager arrows and row actions.
 * - [showBadge]: the red dot for unread notifications. Say so in [contentDescription].
 * - Pressed turns `--surface-2`; disabled greys the icon.
 */
@Composable
fun HkIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    bare: Boolean = false,
    showBadge: Boolean = false,
    tint: Color? = null,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    val tokens = HkTheme.colors
    val pressed by interactionSource.collectIsPressedAsState()
    val focused by interactionSource.collectIsFocusedAsState()
    val colors = hkIconButtonColors(tokens, bare, enabled, pressed)
    val shape = RoundedCornerShape(HkRadius.md)
    val danger = tokens.danger

    Box(
        modifier
            .size(48.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(40.dp)
                .hkFocusRing(focused && enabled, tokens.focus, HkRadius.md)
                .background(colors.container, shape)
                .then(if (colors.border != null) Modifier.border(BorderStroke(1.dp, colors.border), shape) else Modifier)
                .drawWithContent {
                    drawContent()
                    // hk.css `.dot`: 7 dp, 9 dp from the top and 10 dp from the right.
                    if (showBadge) {
                        val r = 3.5.dp.toPx()
                        drawCircle(danger, radius = r, center = Offset(size.width - 10.dp.toPx() - r, 9.dp.toPx() + r))
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = if (enabled) tint ?: colors.content else colors.content, modifier = Modifier.size(22.dp))
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Scan FAB
// ---------------------------------------------------------------------------------------------

@Immutable
internal data class HkScanFabColors(val container: Color, val content: Color, val elevation: Dp)

internal fun hkScanFabColors(colors: HkColors, enabled: Boolean, pressed: Boolean) = when {
    !enabled -> HkScanFabColors(colors.surface2, colors.text3, 0.dp)
    pressed -> HkScanFabColors(colors.primaryPressed, colors.onPrimary, HkElevation.raised)
    else -> HkScanFabColors(colors.primary, colors.onPrimary, HkElevation.raised)
}

/**
 * The app's main action (hk.css `.fab-scan`): 60 dp amber square with 18 dp corners, raised in
 * the centre of the nav bar on every tab, with a 6 dp `--bg` ring that cuts it out of the bar.
 * Disabled for household viewers, who can't log readings.
 */
@Composable
fun HkScanFab(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentDescription: String = "Scan a meter",
    icon: ImageVector = Icons.Default.DocumentScanner,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    val tokens = HkTheme.colors
    val pressed by interactionSource.collectIsPressedAsState()
    val focused by interactionSource.collectIsFocusedAsState()
    val colors = hkScanFabColors(tokens, enabled, pressed)
    val radius = 18.dp
    val ring = 6.dp
    val outerShape = RoundedCornerShape(radius + ring)
    val shape = RoundedCornerShape(radius)

    Box(
        modifier
            // The `--bg` ring around the button.
            .background(tokens.bg, outerShape)
            .padding(ring),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(60.dp)
                .hkFocusRing(focused && enabled, tokens.focus, radius)
                .shadow(colors.elevation, shape)
                .background(colors.container, shape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    enabled = enabled,
                    role = Role.Button,
                    onClick = onClick,
                )
                .semantics { this.contentDescription = contentDescription },
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = colors.content, modifier = Modifier.size(30.dp))
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Previews
// ---------------------------------------------------------------------------------------------

@Preview(showBackground = true, backgroundColor = 0xFFF5F6F7, widthDp = 360)
@Composable
private fun HkIconButtonsPreview() {
    HouseKeeperTheme {
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            HkIconButton(Icons.Default.Notifications, "Notifications", {})
            HkIconButton(Icons.Default.Notifications, "Notifications, unread", {}, showBadge = true)
            HkIconButton(Icons.Default.IosShare, "Export", {}, enabled = false)
            HkIconButton(Icons.Default.ArrowBack, "Back", {}, bare = true)
            HkIconButton(Icons.Default.MoreVert, "More", {}, bare = true)
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF5F6F7, widthDp = 360)
@Composable
private fun HkScanFabPreview() {
    HouseKeeperTheme {
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            HkScanFab({})
            HkScanFab({}, enabled = false)
        }
    }
}
