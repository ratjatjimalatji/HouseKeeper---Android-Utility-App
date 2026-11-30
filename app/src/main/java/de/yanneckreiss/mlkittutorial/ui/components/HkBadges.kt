package de.yanneckreiss.mlkittutorial.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import java.util.Locale
import kotlin.math.abs

// ---------------------------------------------------------------------------------------------
// Badge: status (hk.css `.badge` + `.b-*`)
// ---------------------------------------------------------------------------------------------

/** Colour family of an [HkBadge]. */
enum class HkBadgeTone { Success, Warning, Danger, Info, Neutral }

@Immutable
internal data class HkToneColors(val container: Color, val content: Color)

internal fun hkBadgeColors(colors: HkColors, tone: HkBadgeTone): HkToneColors = when (tone) {
    HkBadgeTone.Success -> HkToneColors(colors.successSoft, colors.success)
    HkBadgeTone.Warning -> HkToneColors(colors.warningSoft, colors.warning)
    HkBadgeTone.Danger -> HkToneColors(colors.dangerSoft, colors.danger)
    HkBadgeTone.Info -> HkToneColors(colors.infoSoft, colors.info)
    HkBadgeTone.Neutral -> HkToneColors(colors.surface2, colors.text2)
}

/**
 * Status badge, 22 dp: confidence, sync, severity, change. Soft background with strong text.
 * [text] may be null for an icon-only badge (e.g. "synced" in a dense list); then pass
 * [contentDescription].
 */
@Composable
fun HkBadge(
    text: String?,
    tone: HkBadgeTone,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    contentDescription: String? = null,
) {
    val colors = hkBadgeColors(HkTheme.colors, tone)
    Row(
        modifier = modifier
            .height(22.dp)
            .background(colors.container, RoundedCornerShape(HkRadius.xs))
            .padding(horizontal = 7.dp)
            .then(if (contentDescription != null) Modifier.semantics { this.contentDescription = contentDescription } else Modifier),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        if (icon != null) Icon(icon, contentDescription = null, tint = colors.content, modifier = Modifier.size(13.dp))
        if (text != null) {
            Text(
                text,
                color = colors.content,
                style = HkTheme.type.caption.copy(fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Medium),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** How sure a projection is (spec 4.4 "Confidence indicator"). */
enum class HkConfidence { High, Medium, Low }

/** "High confidence" / "Medium · 4 readings" / "Low · 2 readings". */
@Composable
fun HkConfidenceBadge(confidence: HkConfidence, modifier: Modifier = Modifier, readings: Int? = null) {
    val suffix = readings?.let { " · $it reading${if (it == 1) "" else "s"}" }.orEmpty()
    when (confidence) {
        HkConfidence.High -> HkBadge("High confidence", HkBadgeTone.Success, modifier, icon = Icons.Default.Verified)
        HkConfidence.Medium -> HkBadge("Medium$suffix", HkBadgeTone.Warning, modifier)
        HkConfidence.Low -> HkBadge("Low$suffix", HkBadgeTone.Neutral, modifier)
    }
}

/** Sync state of a reading (spec §6, offline capture). */
enum class HkSyncState { Synced, Waiting, Failed }

/** Synced / Waiting to sync / Sync failed. [compact] shows only the icon (list rows). */
@Composable
fun HkSyncBadge(state: HkSyncState, modifier: Modifier = Modifier, compact: Boolean = false) {
    val (tone, icon, label) = when (state) {
        HkSyncState.Synced -> Triple(HkBadgeTone.Success, Icons.Default.CloudDone, "Synced")
        HkSyncState.Waiting -> Triple(HkBadgeTone.Info, Icons.Default.CloudUpload, "Waiting to sync")
        HkSyncState.Failed -> Triple(HkBadgeTone.Danger, Icons.Default.CloudOff, "Sync failed")
    }
    HkBadge(if (compact) null else label, tone, modifier, icon = icon, contentDescription = if (compact) label else null)
}

/** Anomaly severity (AnomalyDetector levels). */
enum class HkSeverity { Critical, Warning, Info }

@Composable
fun HkSeverityBadge(severity: HkSeverity, modifier: Modifier = Modifier) = when (severity) {
    HkSeverity.Critical -> HkBadge("Critical", HkBadgeTone.Danger, modifier, icon = Icons.Default.Warning)
    HkSeverity.Warning -> HkBadge("Warning", HkBadgeTone.Warning, modifier)
    HkSeverity.Info -> HkBadge("Info", HkBadgeTone.Info, modifier)
}

/**
 * Change against a previous period, e.g. "↑ 4.2% vs Oct". For usage and cost, going **up is bad**
 * (Danger) and going down is good (Success). Pass `upIsGood = true` for things like savings.
 * A change under 0.05% shows as Neutral. Keep [label] short ("vs Oct"); put any detail such as
 * the previous value in a caption next to the badge, because badges are one line.
 */
@Composable
fun HkChangeBadge(
    percent: Double,
    label: String,
    modifier: Modifier = Modifier,
    upIsGood: Boolean = false,
) {
    val flat = abs(percent) < 0.05
    val up = percent > 0
    val tone = when {
        flat -> HkBadgeTone.Neutral
        up == upIsGood -> HkBadgeTone.Success
        else -> HkBadgeTone.Danger
    }
    val text = "${String.format(Locale.US, "%.1f", abs(percent))}% $label"
    HkBadge(
        text = text,
        tone = tone,
        modifier = modifier,
        icon = if (flat) null else if (up) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward,
        contentDescription = if (flat) "No change $label" else "${if (up) "Up" else "Down"} $text",
    )
}

// ---------------------------------------------------------------------------------------------
// Tag: roles and labels (hk.css `.tag`)
// ---------------------------------------------------------------------------------------------

/** Style of an [HkTag]. */
enum class HkTagStyle { Neutral, Accent, Sponsored }

@Immutable
internal data class HkTagColors(val container: Color, val border: Color, val content: Color)

internal fun hkTagColors(colors: HkColors, style: HkTagStyle): HkTagColors = when (style) {
    HkTagStyle.Neutral -> HkTagColors(Color.Transparent, colors.line, colors.text2)
    HkTagStyle.Accent -> HkTagColors(colors.primarySoft, colors.primary, colors.primaryText)
    HkTagStyle.Sponsored -> HkTagColors(colors.infoSoft, colors.infoSoft, colors.info)
}

/**
 * Small uppercase mono tag: member roles (OWNER is [HkTagStyle.Accent]), "Finished", "Active",
 * "Sponsored" and "Ad" labels. Pass normal text; it's uppercased here.
 */
@Composable
fun HkTag(text: String, modifier: Modifier = Modifier, style: HkTagStyle = HkTagStyle.Neutral) {
    val colors = hkTagColors(HkTheme.colors, style)
    val shape = RoundedCornerShape(HkRadius.xs)
    Text(
        text = text.uppercase(Locale.ROOT),
        color = colors.content,
        style = HkTheme.type.label.copy(fontSize = 10.5.sp, letterSpacing = 0.63.sp),
        maxLines = 1,
        modifier = modifier
            .background(colors.container, shape)
            .border(1.dp, colors.border, shape)
            .padding(horizontal = 6.dp, vertical = 3.dp)
            .semantics { contentDescription = text },
    )
}

// ---------------------------------------------------------------------------------------------
// Avatar (hk.css `.av` + `.av-*`)
// ---------------------------------------------------------------------------------------------

/** Avatar colour. Text uses the AA "ink" shade on the soft background. */
enum class HkAvatarTone { Amber, Green, Water, Gas, Info }

internal fun hkAvatarColors(colors: HkColors, tone: HkAvatarTone): HkToneColors = when (tone) {
    HkAvatarTone.Amber -> HkToneColors(colors.primarySoft, colors.primaryText)
    HkAvatarTone.Green -> HkToneColors(colors.successSoft, colors.success)
    HkAvatarTone.Water -> HkToneColors(colors.waterSoft, colors.waterInk)
    HkAvatarTone.Gas -> HkToneColors(colors.gasSoft, colors.gasInk)
    HkAvatarTone.Info -> HkToneColors(colors.infoSoft, colors.info)
}

enum class HkAvatarSize(internal val size: Dp, internal val radius: Dp, internal val fontSize: TextUnit) {
    /** Activity rows. */
    Small(28.dp, 8.dp, 11.sp),
    /** Member lists. */
    Medium(36.dp, 10.dp, 13.sp),
    /** Profile header. */
    Large(48.dp, 14.dp, 16.sp),
}

/** Up to two initials from a display name: "Naledi Mokoena" → "NM", "Gogo" → "G". */
fun initialsOf(name: String): String =
    name.replace(Regex("\\(.*?\\)"), "")
        .trim()
        .split(Regex("\\s+"))
        .filter { it.isNotEmpty() }
        .take(2)
        .joinToString("") { it.first().uppercaseChar().toString() }

/** A stable colour per member, so the same person always gets the same avatar colour. */
fun avatarToneFor(memberId: String): HkAvatarTone =
    HkAvatarTone.entries[Math.floorMod(memberId.hashCode(), HkAvatarTone.entries.size)]

/** Initials avatar. Never shows other members' photos without consent (design-system › Avatars). */
@Composable
fun HkAvatar(
    name: String,
    modifier: Modifier = Modifier,
    tone: HkAvatarTone = avatarToneFor(name),
    size: HkAvatarSize = HkAvatarSize.Medium,
) {
    val colors = hkAvatarColors(HkTheme.colors, tone)
    Box(
        modifier = modifier
            .size(size.size)
            .background(colors.container, RoundedCornerShape(size.radius))
            .clearAndSetSemantics { contentDescription = name },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            initialsOf(name),
            color = colors.content,
            style = HkTheme.type.body.copy(fontSize = size.fontSize, lineHeight = size.fontSize, fontWeight = FontWeight.Medium),
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Preview
// ---------------------------------------------------------------------------------------------

@Preview(name = "Badges, tags, avatars", widthDp = 420, showBackground = true, backgroundColor = 0xFFF5F6F7)
@Composable
private fun HkBadgesPreview() {
    HouseKeeperTheme {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                HkConfidenceBadge(HkConfidence.High)
                HkConfidenceBadge(HkConfidence.Medium, readings = 4)
                HkConfidenceBadge(HkConfidence.Low, readings = 2)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                HkSyncBadge(HkSyncState.Synced)
                HkSyncBadge(HkSyncState.Waiting)
                HkSyncBadge(HkSyncState.Failed)
                HkSyncBadge(HkSyncState.Synced, compact = true)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                HkSeverityBadge(HkSeverity.Critical)
                HkSeverityBadge(HkSeverity.Warning)
                HkSeverityBadge(HkSeverity.Info)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                HkChangeBadge(4.0, "vs Oct")
                HkChangeBadge(-6.0, "vs last week")
                HkChangeBadge(0.0, "vs Oct")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                HkTag("Owner", style = HkTagStyle.Accent)
                HkTag("Admin")
                HkTag("Member")
                HkTag("Viewer")
                HkTag("Sponsored", style = HkTagStyle.Sponsored)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                HkAvatar("Lerato M", tone = HkAvatarTone.Amber)
                HkAvatar("Naledi M", tone = HkAvatarTone.Green)
                HkAvatar("Sipho M", tone = HkAvatarTone.Water)
                HkAvatar("Gogo M", tone = HkAvatarTone.Gas)
                HkAvatar("Thabo M", tone = HkAvatarTone.Info, size = HkAvatarSize.Small)
                HkAvatar("Lerato M", tone = HkAvatarTone.Amber, size = HkAvatarSize.Large)
            }
        }
    }
}
