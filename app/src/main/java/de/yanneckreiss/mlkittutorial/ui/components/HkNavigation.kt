package de.yanneckreiss.mlkittutorial.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SpaceDashboard
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SpaceDashboard
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.yanneckreiss.mlkittutorial.ui.theme.HkColors
import de.yanneckreiss.mlkittutorial.ui.theme.HkTheme
import de.yanneckreiss.mlkittutorial.ui.theme.HouseKeeperTheme

/*
 * App bar & navigation bar (design-system.html › App bar & nav bar; hk.css `.appbar`, `.navbar`).
 */

// ---------------------------------------------------------------------------------------------
// App bar
// ---------------------------------------------------------------------------------------------

/**
 * Plain app bar (hk.css `.appbar`): 20 sp title, optional bare back arrow, actions on the right
 * (usually bordered [HkIconButton]s). No background of its own; it sits on `--bg`.
 */
@Composable
fun HkAppBar(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .padding(start = if (onBack != null) 4.dp else 16.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (onBack != null) HkIconButton(Icons.Default.ArrowBack, "Back", onBack, bare = true)
        Text(
            title,
            style = HkTheme.type.title.copy(fontSize = 20.sp, fontWeight = FontWeight.Medium),
            color = HkTheme.colors.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
        )
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically, content = actions)
    }
}

// ---------------------------------------------------------------------------------------------
// Navigation bar
// ---------------------------------------------------------------------------------------------

/** The four destinations, in bar order. Scan sits between [Reports] and [Household]. */
enum class HkTab(val label: String, val icon: ImageVector, val selectedIcon: ImageVector) {
    Home("Home", Icons.Outlined.SpaceDashboard, Icons.Filled.SpaceDashboard),
    Reports("Reports", Icons.Outlined.Insights, Icons.Filled.Insights),
    Household("Household", Icons.Outlined.Group, Icons.Filled.Group),
    Settings("Settings", Icons.Outlined.Settings, Icons.Filled.Settings),
}

/** Active tab: Amber Text; others: `--text-2` (hk.css `.navbar > div.is-active`). */
internal fun hkNavItemColor(colors: HkColors, selected: Boolean): Color =
    if (selected) colors.primaryText else colors.text2

/**
 * Bottom navigation (hk.css `.navbar`): 76 dp white bar with a top hairline, four tabs and the
 * raised [HkScanFab] in an 84 dp centre slot, rising just above the bar's top edge.
 *
 * @param selected the current tab, or null on screens that aren't a tab.
 * @param scanEnabled false for household viewers, who can't log readings.
 */
@Composable
fun HkNavBar(
    selected: HkTab?,
    onSelect: (HkTab) -> Unit,
    onScan: () -> Unit,
    modifier: Modifier = Modifier,
    scanEnabled: Boolean = true,
) {
    val tokens = HkTheme.colors
    Column(modifier.fillMaxWidth()) {
        // hk.css centres the 60 dp FAB in the 76 dp bar with margin-top:-24px, so it rises 4 dp
        // above the bar and its 6 dp ring 10 dp. This transparent strip leaves room for that.
        Box(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(top = 10.dp)) {
                Divider(color = tokens.line, thickness = 1.dp)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(75.dp)
                        .background(tokens.surface)
                        .selectableGroup(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HkNavItem(HkTab.Home, selected == HkTab.Home, onSelect)
                    HkNavItem(HkTab.Reports, selected == HkTab.Reports, onSelect)
                    Box(Modifier.width(84.dp))
                    HkNavItem(HkTab.Household, selected == HkTab.Household, onSelect)
                    HkNavItem(HkTab.Settings, selected == HkTab.Settings, onSelect)
                }
            }
            HkScanFab(
                onClick = onScan,
                enabled = scanEnabled,
                modifier = Modifier.align(Alignment.TopCenter),
            )
        }
    }
}

@Composable
private fun RowScope.HkNavItem(tab: HkTab, selected: Boolean, onSelect: (HkTab) -> Unit) {
    val color = hkNavItemColor(HkTheme.colors, selected)
    Column(
        Modifier
            .weight(1f)
            .fillMaxHeight()
            .selectable(
                selected = selected,
                onClick = { onSelect(tab) },
                role = Role.Tab,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
    ) {
        Icon(if (selected) tab.selectedIcon else tab.icon, contentDescription = null, tint = color, modifier = Modifier.size(24.dp))
        Text(tab.label, style = HkTheme.type.body.copy(fontSize = 11.sp, fontWeight = FontWeight.Medium, lineHeight = 14.sp), color = color, maxLines = 1)
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF5F6F7, widthDp = 360)
@Composable
private fun HkNavigationPreview() {
    HouseKeeperTheme {
        Column {
            HkAppBar("Reading history", onBack = {}) {
                HkIconButton(Icons.Default.Settings, "Settings", {})
            }
            HkNavBar(selected = HkTab.Home, onSelect = {}, onScan = {})
        }
    }
}
