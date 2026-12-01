package de.yanneckreiss.mlkittutorial.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import de.yanneckreiss.mlkittutorial.ui.theme.HkColors
import de.yanneckreiss.mlkittutorial.ui.theme.HkElevation
import de.yanneckreiss.mlkittutorial.ui.theme.HkMotion
import de.yanneckreiss.mlkittutorial.ui.theme.HkRadius
import de.yanneckreiss.mlkittutorial.ui.theme.HkTheme
import de.yanneckreiss.mlkittutorial.ui.theme.HouseKeeperTheme
import kotlinx.coroutines.delay

/*
 * Feedback (design-system.html › Snackbars, banners, alerts; hk.css `.snack`, `.banner`, `.alert`).
 *
 * - Snackbars confirm an action the user just took and usually offer UNDO.
 * - Banners describe the app's state (offline, sync) and stay until it changes.
 * - Alert cards ask the household to do something and carry the action.
 */

// ---------------------------------------------------------------------------------------------
// Snackbar
// ---------------------------------------------------------------------------------------------

/** Colour of the snackbar's leading icon. The text is always `--on-inverse`. */
enum class HkSnackbarTone { Default, Success, Error }

internal fun hkSnackbarIconColor(colors: HkColors, tone: HkSnackbarTone): Color = when (tone) {
    HkSnackbarTone.Default -> colors.onInverse
    HkSnackbarTone.Success -> colors.successOnInverse
    HkSnackbarTone.Error -> colors.dangerOnInverse
}

/** 6 s when the snackbar offers an action (UNDO, RETRY), 4 s otherwise (design › Motion). */
internal fun hkSnackbarDurationMs(hasAction: Boolean): Long =
    if (hasAction) HkMotion.snackbarWithUndoMs else HkMotion.snackbarMs

/**
 * What [HkSnackbarHost] shows. Duration is [SnackbarDuration.Indefinite] on purpose: the host
 * times it (4 s / 6 s, longer when TalkBack asks for it) instead of M3's 4 s / 10 s.
 */
@Immutable
data class HkSnackbarVisuals(
    override val message: String,
    override val actionLabel: String? = null,
    val icon: ImageVector? = null,
    val tone: HkSnackbarTone = HkSnackbarTone.Default,
) : SnackbarVisuals {
    override val withDismissAction: Boolean get() = false
    override val duration: SnackbarDuration get() = SnackbarDuration.Indefinite
}

/**
 * Show a HouseKeeper snackbar on a state hosted by [HkSnackbarHost].
 * Returns [SnackbarResult.ActionPerformed] when the user tapped [actionLabel] (e.g. "UNDO").
 */
suspend fun SnackbarHostState.showHkSnackbar(
    message: String,
    actionLabel: String? = null,
    icon: ImageVector? = null,
    tone: HkSnackbarTone = HkSnackbarTone.Default,
): SnackbarResult = showSnackbar(HkSnackbarVisuals(message, actionLabel, icon, tone))

/** Drop-in replacement for M3 `SnackbarHost` that draws [HkSnackbar] and times it. */
@Composable
fun HkSnackbarHost(hostState: SnackbarHostState, modifier: Modifier = Modifier) {
    val a11y = LocalAccessibilityManager.current
    val current = hostState.currentSnackbarData
    LaunchedEffect(current) {
        if (current == null) return@LaunchedEffect
        val hasAction = current.visuals.actionLabel != null
        val base = hkSnackbarDurationMs(hasAction)
        val ms = a11y?.calculateRecommendedTimeoutMillis(base, containsIcons = true, containsText = true, containsControls = hasAction) ?: base
        delay(ms)
        current.dismiss()
    }
    SnackbarHost(hostState, modifier.padding(horizontal = 16.dp, vertical = 14.dp)) { data -> HkSnackbar(data) }
}

@Composable
private fun HkSnackbar(data: SnackbarData) {
    val visuals = data.visuals as? HkSnackbarVisuals
    HkSnackbar(
        message = data.visuals.message,
        actionLabel = data.visuals.actionLabel,
        onAction = { data.performAction() },
        icon = visuals?.icon,
        tone = visuals?.tone ?: HkSnackbarTone.Default,
    )
}

/** The snackbar surface itself (hk.css `.snack`). Normally shown through [HkSnackbarHost]. */
@Composable
fun HkSnackbar(
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: () -> Unit = {},
    icon: ImageVector? = null,
    tone: HkSnackbarTone = HkSnackbarTone.Default,
) {
    val tokens = HkTheme.colors
    val shape = RoundedCornerShape(HkRadius.md)
    Row(
        modifier
            .fillMaxWidth()
            .shadow(HkElevation.raised, shape)
            .background(tokens.inverse, shape)
            .heightIn(min = 48.dp)
            .padding(start = 16.dp, end = 6.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (icon != null) Icon(icon, contentDescription = null, tint = hkSnackbarIconColor(tokens, tone), modifier = Modifier.size(18.dp))
        Text(
            message,
            style = HkTheme.type.body.copy(fontSize = 14.sp),
            color = tokens.onInverse,
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 12.dp),
        )
        if (actionLabel != null) {
            Box(
                Modifier
                    .heightIn(min = 48.dp)
                    .clickable(role = Role.Button, onClick = onAction)
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    actionLabel.uppercase(),
                    style = HkTheme.type.body.copy(fontSize = 14.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.04.em),
                    color = tokens.inversePrimary,
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Banner
// ---------------------------------------------------------------------------------------------

enum class HkBannerTone { Offline, Info, Warning, Danger, Success }

/** Background and text/icon colour per banner tone (hk.css `.banner-*`). */
internal fun hkBannerColors(colors: HkColors, tone: HkBannerTone): HkToneColors = when (tone) {
    HkBannerTone.Offline -> HkToneColors(colors.inverse, colors.onInverse)
    HkBannerTone.Info -> HkToneColors(colors.infoSoft, colors.info)
    HkBannerTone.Warning -> HkToneColors(colors.warningSoft, colors.warning)
    HkBannerTone.Danger -> HkToneColors(colors.dangerSoft, colors.danger)
    HkBannerTone.Success -> HkToneColors(colors.successSoft, colors.success)
}

private fun HkBannerTone.defaultIcon(): ImageVector = when (this) {
    HkBannerTone.Offline -> Icons.Default.CloudOff
    HkBannerTone.Info -> Icons.Default.Info
    HkBannerTone.Warning -> Icons.Default.Info
    HkBannerTone.Danger -> Icons.Default.Error
    HkBannerTone.Success -> Icons.Default.CloudDone
}

/**
 * State banner (hk.css `.banner`): stays on screen until the state it describes changes.
 * [actionLabel] is a text link in the tone colour, e.g. "Retry".
 */
@Composable
fun HkBanner(
    text: String,
    tone: HkBannerTone,
    modifier: Modifier = Modifier,
    icon: ImageVector = tone.defaultIcon(),
    actionLabel: String? = null,
    onAction: () -> Unit = {},
) {
    val colors = hkBannerColors(HkTheme.colors, tone)
    val shape = RoundedCornerShape(HkRadius.md)
    Row(
        modifier
            .fillMaxWidth()
            .background(colors.container, shape)
            .padding(start = 12.dp, end = if (actionLabel != null) 4.dp else 12.dp, top = 10.dp, bottom = 10.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(icon, contentDescription = null, tint = colors.content, modifier = Modifier.size(18.dp))
        Text(
            text,
            style = HkTheme.type.bodySmall.copy(fontSize = 12.5.sp, lineHeight = 17.5.sp),
            color = colors.content,
            modifier = Modifier.weight(1f),
        )
        if (actionLabel != null) {
            Box(
                Modifier
                    .heightIn(min = 36.dp)
                    .clickable(role = Role.Button, onClick = onAction)
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(actionLabel, style = HkTheme.type.label.copy(fontSize = 13.sp, fontWeight = FontWeight.Medium), color = colors.content)
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Alert card
// ---------------------------------------------------------------------------------------------

/**
 * Card that asks the household to act (hk.css `.alert`): dashed electricity-amber border on
 * `--elec-soft`, a small [label] with an optional [meta] (e.g. "20 min"), a [title], and the
 * [actions] (usually Secondary + Primary small [HkButton]s).
 *
 * The label uses the `warning` token, not `--elec` as drawn in the prototype: `--elec` text on
 * `--elec-soft` is under 4.5:1.
 */
@Composable
fun HkAlertCard(
    label: String,
    title: String,
    modifier: Modifier = Modifier,
    meta: String? = null,
    body: String? = null,
    actions: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val tokens = HkTheme.colors
    val radius = HkRadius.lg
    Column(
        modifier
            .fillMaxWidth()
            .background(tokens.elecSoft, RoundedCornerShape(radius))
            .drawBehind {
                val w = 1.5.dp.toPx()
                drawRoundRect(
                    color = tokens.elec,
                    topLeft = androidx.compose.ui.geometry.Offset(w / 2, w / 2),
                    size = androidx.compose.ui.geometry.Size(size.width - w, size.height - w),
                    cornerRadius = CornerRadius(radius.toPx()),
                    style = Stroke(width = w, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))),
                )
            }
            .padding(PaddingValues(horizontal = 14.dp, vertical = 12.dp)),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = HkTheme.type.label, color = tokens.warning)
            if (meta != null) Text(meta, style = HkTheme.type.label, color = tokens.text2)
        }
        Text(
            title,
            style = HkTheme.type.title.copy(fontSize = 15.sp),
            color = tokens.text,
            modifier = Modifier.padding(top = 6.dp),
        )
        if (body != null) {
            Text(body, style = HkTheme.type.bodySmall, color = tokens.text2, modifier = Modifier.padding(top = 4.dp))
        }
        if (actions != null) {
            Column(Modifier.padding(top = 10.dp)) { actions() }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Previews
// ---------------------------------------------------------------------------------------------

@Preview(showBackground = true, backgroundColor = 0xFFF5F6F7, widthDp = 360)
@Composable
private fun HkFeedbackPreview() {
    HouseKeeperTheme {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            HkSnackbar("Reading saved · 3 733.4 kWh", actionLabel = "UNDO", icon = Icons.Default.CheckCircle, tone = HkSnackbarTone.Success)
            HkSnackbar("Saved on phone. Will sync when you're online.", actionLabel = "UNDO", icon = Icons.Default.CloudUpload)
            HkSnackbar("Couldn't send join request", actionLabel = "RETRY", icon = Icons.Default.Error, tone = HkSnackbarTone.Error)
            HkSnackbar("Deleted 9 kg cylinder log", actionLabel = "UNDO", icon = Icons.Default.Delete)
            HkBanner("You're offline · 1 reading waiting to sync", HkBannerTone.Offline)
            HkBanner("Syncing 2 readings…", HkBannerTone.Info, icon = Icons.Default.Sync)
            HkBanner("All readings synced", HkBannerTone.Success)
            HkBanner("2 readings didn't sync", HkBannerTone.Danger, actionLabel = "Retry")
            HkAlertCard(label = "Join request", meta = "20 min", title = "Thabo M. wants to join") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HkButton("Decline", {}, variant = HkButtonVariant.Secondary, size = HkButtonSize.Small)
                    HkButton("Approve as member", {}, size = HkButtonSize.Small)
                }
            }
        }
    }
}
