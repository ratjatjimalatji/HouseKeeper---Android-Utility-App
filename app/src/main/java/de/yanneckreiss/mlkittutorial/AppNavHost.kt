package de.yanneckreiss.mlkittutorial

import de.yanneckreiss.mlkittutorial.ui.theme.HkTheme
import de.yanneckreiss.mlkittutorial.ui.components.HkTab
import de.yanneckreiss.mlkittutorial.ui.components.HkNavBar
import de.yanneckreiss.mlkittutorial.household.ui.HouseholdScreen
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.compose.ui.Modifier
import androidx.compose.runtime.getValue
import androidx.compose.material3.Scaffold
import androidx.compose.foundation.layout.padding
import android.annotation.SuppressLint
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import de.yanneckreiss.mlkittutorial.entry.data.TaskViewModel.EntryViewModel
import de.yanneckreiss.mlkittutorial.entry.data.local.UtilityType
import de.yanneckreiss.mlkittutorial.gas.ui.GasCylinderTrackerScreen
import de.yanneckreiss.mlkittutorial.reports.ui.ReportsScreen
import de.yanneckreiss.mlkittutorial.settings.ui.SettingsScreen
import de.yanneckreiss.mlkittutorial.ui.MainScreen

object AppRoutes {
    const val METER_SELECTION = "meter_selection"
    const val ELECTRICITY_CAMERA = "electricity_camera"
    const val WATER_METER = "water_meter"
    const val GAS_METER = "gas_meter"
    const val ENTRIES_HISTORY = "entries_history"
    const val REPORTS = "reports"
    const val SETTINGS = "settings"
    const val HOUSEHOLD = "household"
}

/** Routes that are bottom-nav tabs; only these show the nav bar. */
private val TabRoutes = mapOf(
    AppRoutes.METER_SELECTION to HkTab.Home,
    AppRoutes.REPORTS to HkTab.Reports,
    AppRoutes.HOUSEHOLD to HkTab.Household,
    AppRoutes.SETTINGS to HkTab.Settings,
)

private fun HkTab.route(): String = when (this) {
    HkTab.Home -> AppRoutes.METER_SELECTION
    HkTab.Reports -> AppRoutes.REPORTS
    HkTab.Household -> AppRoutes.HOUSEHOLD
    HkTab.Settings -> AppRoutes.SETTINGS
}

/** Switch tabs the standard way: one copy of each tab, each tab keeps its own state. */
private fun NavHostController.navigateToTab(tab: HkTab) {
    navigate(tab.route()) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@SuppressLint("ComposeViewModelInjection")
@RequiresApi(Build.VERSION_CODES.Q)
@Composable
fun AppNavHost(viewModel: EntryViewModel = hiltViewModel()) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentTab = TabRoutes[backStackEntry?.destination?.route]

    Scaffold(
        containerColor = HkTheme.colors.bg,
        bottomBar = {
            if (currentTab != null) {
                HkNavBar(
                    selected = currentTab,
                    onSelect = { navController.navigateToTab(it) },
                    // Scan opens the electricity scanner; it has a utility switch (prototype #scanE).
                    onScan = { navController.navigate(AppRoutes.ELECTRICITY_CAMERA) }
                )
            }
        }
    ) { innerPadding ->
    NavHost(
        navController = navController,
        startDestination = AppRoutes.METER_SELECTION,
        modifier = Modifier.padding(innerPadding)
    ) {
        // Selection Screen (Home Dashboard)
        composable(AppRoutes.METER_SELECTION) {
            MeterSelectionScreen(
                onNavigateToElectricity = {
                    navController.navigate(AppRoutes.ELECTRICITY_CAMERA)
                },
                onNavigateToWater = {
                    navController.navigate(AppRoutes.WATER_METER)
                },
                onNavigateToGas = {
                    navController.navigate(AppRoutes.GAS_METER)
                },
                onNavigateToHistory = {
                    navController.navigateToTab(HkTab.Reports)
                },
                onQuickLog = {
                    navController.navigateToTab(HkTab.Reports)
                }
            )
        }

        // Electricity Camera Scanner Screen (CameraX + OCR)
        composable(AppRoutes.ELECTRICITY_CAMERA) {
            MainScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // Water Meter Scanner Screen (same CameraX + OCR flow as electricity)
        composable(AppRoutes.WATER_METER) {
            MainScreen(
                viewModel = viewModel,
                utilityType = UtilityType.WATER,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // Gas Cylinder & Meter Logging Screen
        composable(AppRoutes.GAS_METER) {
            GasCylinderTrackerScreen(
                entryViewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // Utility Reports & Trends Screen
        composable(AppRoutes.REPORTS) {
            ReportsScreen(
                onNavigateBack = null,
                onLogReading = { navController.navigate(it.logRoute()) }
            )
        }

        composable(AppRoutes.ENTRIES_HISTORY) {
            ReportsScreen(
                onNavigateBack = { navController.popBackStack() },
                onLogReading = { navController.navigate(it.logRoute()) }
            )
        }

        // Settings & OCR Model Downloader Screen
        composable(AppRoutes.SETTINGS) {
            SettingsScreen(
                onNavigateBack = null
            )
        }

        // Household tab: placeholder until accounts and households exist (progress 5.x)
        composable(AppRoutes.HOUSEHOLD) {
            HouseholdScreen()
        }
    }
    }
}

/** Where to log a reading for this utility: the scanner, or the gas tracker for cylinders. */
private fun UtilityType.logRoute(): String = when (this) {
    UtilityType.ELECTRICITY -> AppRoutes.ELECTRICITY_CAMERA
    UtilityType.WATER -> AppRoutes.WATER_METER
    UtilityType.PROPANE -> AppRoutes.GAS_METER
}
