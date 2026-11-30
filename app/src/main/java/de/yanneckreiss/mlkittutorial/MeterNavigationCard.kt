package de.yanneckreiss.mlkittutorial

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import de.yanneckreiss.mlkittutorial.ui.components.HkCard
import de.yanneckreiss.mlkittutorial.ui.components.HkChevron
import de.yanneckreiss.mlkittutorial.ui.components.HkIconBadge
import de.yanneckreiss.mlkittutorial.ui.components.HkIconTone
import de.yanneckreiss.mlkittutorial.ui.components.HkListRow

/**
 * Home navigation card: an [HkCard] holding one pressable [HkListRow] with a tinted icon and a
 * chevron. Interim Home layout until the utility tiles replace it (progress.md 1.1).
 */
@Composable
fun MeterNavigationCard(
    icon: ImageVector,
    tone: HkIconTone,
    header: String,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    HkCard(modifier = modifier, contentPadding = PaddingValues(0.dp)) {
        HkListRow(
            title = header,
            supportingText = description,
            onClick = onClick,
            leading = { HkIconBadge(icon, tone, size = 40.dp) },
            trailing = { HkChevron() }
        )
    }
}
