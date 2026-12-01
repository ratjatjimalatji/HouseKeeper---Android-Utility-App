package de.yanneckreiss.mlkittutorial.household.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Group
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import de.yanneckreiss.mlkittutorial.ui.components.HkAppBar
import de.yanneckreiss.mlkittutorial.ui.components.HkCard
import de.yanneckreiss.mlkittutorial.ui.components.HkEmpty
import de.yanneckreiss.mlkittutorial.ui.theme.HkTheme
import de.yanneckreiss.mlkittutorial.ui.theme.HouseKeeperTheme

/**
 * Household tab placeholder. The real screen (members, join code, activity; prototype
 * `#household`) needs accounts and a backend (progress 5.x, spec §9 Q1–Q5). Until then this
 * says what's coming, with no fake members or data.
 */
@Composable
fun HouseholdScreen(modifier: Modifier = Modifier) {
    Column(
        modifier
            .fillMaxSize()
            .background(HkTheme.colors.bg),
    ) {
        HkAppBar("Household")
        HkCard(Modifier.padding(horizontal = 16.dp), contentPadding = PaddingValues(0.dp)) {
            HkEmpty(
                icon = Icons.Default.Group,
                title = "Households are coming",
                message = "Soon you'll share readings and run-out reminders with the people you live with. " +
                    "It needs an account, which isn't available yet. Everything you log stays on this phone.",
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun HouseholdScreenPreview() {
    HouseKeeperTheme { HouseholdScreen() }
}
