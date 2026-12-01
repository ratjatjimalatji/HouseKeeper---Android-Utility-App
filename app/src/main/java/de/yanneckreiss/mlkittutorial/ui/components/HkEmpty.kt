package de.yanneckreiss.mlkittutorial.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PropaneTank
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.yanneckreiss.mlkittutorial.ui.theme.HkColors
import de.yanneckreiss.mlkittutorial.ui.theme.HkTheme
import de.yanneckreiss.mlkittutorial.ui.theme.HouseKeeperTheme

/*
 * Empty states (design-system.html › Empty states; hk.css `.empty`).
 *
 * Every empty state has three parts: what's missing, why it matters to this household, and one
 * action that fixes it. Never a dead end, never a made-up number. Errors use the same layout
 * ("Couldn't load the report" + Try again).
 */

/** Grey art for "nothing here", amber art for a first-run invitation (log first reading, share). */
enum class HkEmptyArt { Neutral, Amber }

internal fun hkEmptyArtColors(colors: HkColors, art: HkEmptyArt): HkToneColors = when (art) {
    HkEmptyArt.Neutral -> HkToneColors(colors.surface2, colors.text2)
    HkEmptyArt.Amber -> HkToneColors(colors.primarySoft, colors.primaryText)
}

/**
 * Centered empty state: 72 dp icon square, title, message (max 260 dp wide) and an optional
 * [actionLabel] button. Usually placed inside an [HkCard]. Use [HkButtonVariant.Primary] only for
 * the first-run invitation on a screen; otherwise Secondary.
 */
@Composable
fun HkEmpty(
    icon: ImageVector,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    art: HkEmptyArt = HkEmptyArt.Neutral,
    actionLabel: String? = null,
    actionIcon: ImageVector? = null,
    actionVariant: HkButtonVariant = HkButtonVariant.Secondary,
    onAction: () -> Unit = {},
) {
    val tokens = HkTheme.colors
    val artColors = hkEmptyArtColors(tokens, art)
    Column(
        modifier
            .fillMaxWidth()
            .padding(PaddingValues(horizontal = 16.dp, vertical = 24.dp)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            Modifier
                .padding(bottom = 6.dp)
                .size(72.dp)
                .background(artColors.container, RoundedCornerShape(22.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = artColors.content, modifier = Modifier.size(34.dp))
        }
        Text(
            title,
            style = HkTheme.type.body.copy(fontSize = 16.sp, fontWeight = FontWeight.Medium),
            color = tokens.text,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            message,
            style = HkTheme.type.body.copy(fontSize = 13.sp, lineHeight = 19.sp),
            color = tokens.text2,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 260.dp),
        )
        if (actionLabel != null) {
            Spacer(Modifier.height(8.dp))
            HkButton(actionLabel, onAction, variant = actionVariant, leadingIcon = actionIcon)
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF5F6F7, widthDp = 360, heightDp = 1100)
@Composable
private fun HkEmptyPreview() {
    HouseKeeperTheme {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            HkCard(contentPadding = PaddingValues(0.dp)) {
                HkEmpty(
                    Icons.Default.FlashOn, "Log your first reading",
                    "Point the camera at your electricity meter. After 3 readings we can tell you when units will run out.",
                    art = HkEmptyArt.Amber, actionLabel = "Scan electricity meter", actionIcon = Icons.Default.DocumentScanner,
                    actionVariant = HkButtonVariant.Primary,
                )
            }
            HkCard(contentPadding = PaddingValues(0.dp)) {
                HkEmpty(Icons.Default.History, "No readings yet", "Readings anyone in the household logs will appear here, newest first.")
            }
            HkCard(contentPadding = PaddingValues(0.dp)) {
                HkEmpty(
                    Icons.Default.WifiOff, "Couldn't load the report", "Check your connection. Readings saved on this phone are safe.",
                    actionLabel = "Try again", actionIcon = Icons.Default.Refresh,
                )
            }
            HkCard(contentPadding = PaddingValues(0.dp)) {
                HkEmpty(Icons.Default.PropaneTank, "Track your gas cylinder", "Add the cylinder you're using now and we'll estimate when it will run out.", actionLabel = "Add cylinder", actionIcon = Icons.Default.Add)
            }
        }
    }
}
