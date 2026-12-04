package de.yanneckreiss.mlkittutorial

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.LaunchedEffect
import de.yanneckreiss.mlkittutorial.notifications.domain.AlertTarget
import de.yanneckreiss.mlkittutorial.notifications.ui.NotificationSettingsScreen
import de.yanneckreiss.mlkittutorial.notifications.ui.NotificationsScreen
import de.yanneckreiss.mlkittutorial.notifications.ui.NotificationsViewModel
import de.yanneckreiss.mlkittutorial.notifications.ui.notificationSummary
import de.yanneckreiss.mlkittutorial.ui.theme.HkTheme
import de.yanneckreiss.mlkittutorial.ui.components.HkTab
import de.yanneckreiss.mlkittutorial.ui.components.HkNavBar
import de.yanneckreiss.mlkittutorial.home.HomeScreen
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
import de.yanneckreiss.mlkittutorial.usage.UsageScreen
import de.yanneckreiss.mlkittutorial.topup.TopUpScreen
import de.yanneckreiss.mlkittutorial.topup.TopUpUndoViewModel
import de.yanneckreiss.mlkittutorial.home.formatMeter
import de.yanneckreiss.mlkittutorial.ui.components.HkSnackbarHost
import de.yanneckreiss.mlkittutorial.ui.components.HkSnackbarTone
import de.yanneckreiss.mlkittutorial.ui.components.showHkSnackbar
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import de.yanneckreiss.mlkittutorial.history.ReadingHistoryScreen
import de.yanneckreiss.mlkittutorial.history.ReadingHistoryViewModel
import de.yanneckreiss.mlkittutorial.usage.UsageViewModel
import androidx.navigation.NavType
import androidx.navigation.navArgument

object AppRoutes {
    const val METER_SELECTION = "meter_selection"
    const val ELECTRICITY_CAMERA = "electricity_camera"
    const val WATER_METER = "water_meter"
    const val GAS_METER = "gas_meter"
    /** Reading history for one utility: `history/ELECTRICITY` or `history/WATER` (progress 2.10). */
    const val HISTORY = "history/{${ReadingHistoryViewModel.ARG_UTILITY}}"
    fun history(utility: UtilityType) = "history/${utility.name}"
    /** Log an electricity top-up (progress 2.9). */
    const val TOP_UP = "top_up"
    const val REPORTS = "reports"
    const val SETTINGS = "settings"
    const val HOUSEHOLD = "household"
    /** Usage detail for one utility: `usage/ELECTRICITY` or `usage/WATER` (progress 3.1/3.2). */
    const val USAGE = "usage/{${UsageViewModel.ARG_UTILITY}}"
    fun usage(utility: UtilityType) = "usage/${utility.name}"
    /** Notification centre and its settings (progress 7.1 / 7.2). */
    const val NOTIFICATIONS = "notifications"
    const val NOTIFICATION_SETTINGS = "notification_settings"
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
fun AppNavHost(
    viewModel: EntryViewModel = hiltViewModel(),
    openTarget: String? = null,
    onTargetOpened: () -> Unit = {},
) {
    val navController = rememberNavController()
    val alertsViewModel: NotificationsViewModel = hiltViewModel()
    val alerts by alertsViewModel.alerts.collectAsStateWithLifecycle()
    val alertSettings by alertsViewModel.settings.collectAsStateWithLifecycle()

    // A tapped system notification opens the screen where you can act on it.
    LaunchedEffect(openTarget) {
        val target = AlertTarget.entries.firstOrNull { it.name == openTarget } ?: return@LaunchedEffect
        navController.openAlertTarget(target)
        onTargetOpened()
    }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentTab = TabRoutes[backStackEntry?.destination?.route]
    // App-level snackbars for actions whose screen closes on success (e.g. a saved top-up).
    val appSnackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val topUpUndo: TopUpUndoViewModel = hiltViewModel()

    Scaffold(
        containerColor = HkTheme.colors.bg,
        snackbarHost = { HkSnackbarHost(appSnackbar) },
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
            HomeScreen(
                onScanElectricity = { navController.navigate(AppRoutes.ELECTRICITY_CAMERA) },
                onScanWater = { navController.navigate(AppRoutes.WATER_METER) },
                onOpenGas = { navController.navigate(AppRoutes.GAS_METER) },
                onOpenUsage = { navController.navigate(AppRoutes.usage(it)) },
                onTopUp = { navController.navigate(AppRoutes.TOP_UP) },
                onOpenNotifications = { navController.navigate(AppRoutes.NOTIFICATIONS) },
                hasUnreadAlerts = alerts.any { !it.read },
                onOpenReports = { navController.navigateToTab(HkTab.Reports) },
            )
        }

        composable(
            AppRoutes.USAGE,
            arguments = listOf(navArgument(UsageViewModel.ARG_UTILITY) { type = NavType.StringType })
        ) {
            UsageScreen(
                onNavigateBack = { navController.popBackStack() },
                onScan = { navController.navigate(it.logRoute()) },
                onOpenHistory = { navController.navigate(AppRoutes.history(it)) },
                onTopUp = { navController.navigate(AppRoutes.TOP_UP) }
            )
        }

        composable(AppRoutes.TOP_UP) {
            TopUpScreen(
                onNavigateBack = { navController.popBackStack() },
                onSaved = { topUp ->
                    navController.popBackStack()
                    scope.launch {
                        val result = appSnackbar.showHkSnackbar(
                            message = "Top-up logged · +${formatMeter(topUp.unitsKwh)} kWh. Run-out date updated.",
                            actionLabel = "UNDO",
                            icon = Icons.Default.CheckCircle,
                            tone = HkSnackbarTone.Success,
                        )
                        if (result == SnackbarResult.ActionPerformed) {
                            topUpUndo.undo(topUp.id)
                            appSnackbar.showHkSnackbar("Top-up removed")
                        }
                    }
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

        composable(
            AppRoutes.HISTORY,
            arguments = listOf(navArgument(ReadingHistoryViewModel.ARG_UTILITY) { type = NavType.StringType })
        ) {
            ReadingHistoryScreen(
                onNavigateBack = { navController.popBackStack() },
                onScan = { navController.navigate(it.logRoute()) }
            )
        }

        // Settings & OCR Model Downloader Screen
        composable(AppRoutes.SETTINGS) {
            SettingsScreen(
                onNavigateBack = null,
                notificationsSummary = notificationSummary(alertSettings.onCount, alertSettings.quietStart, alertSettings.quietEnd),
                onOpenNotificationSettings = { navController.navigate(AppRoutes.NOTIFICATION_SETTINGS) },
            )
        }

        composable(AppRoutes.NOTIFICATIONS) {
            NotificationsScreen(
                onNavigateBack = { navController.popBackStack() },
                onOpenSettings = { navController.navigate(AppRoutes.NOTIFICATION_SETTINGS) },
                onOpen = { navController.openAlertTarget(it) },
            )
        }

        composable(AppRoutes.NOTIFICATION_SETTINGS) {
            NotificationSettingsScreen(onNavigateBack = { navController.popBackStack() })
        }

        // Household tab: placeholder until accounts and households exist (progress 5.x)
        composable(AppRoutes.HOUSEHOLD) {
            HouseholdScreen()
        }
    }
    }
}

/** Where an alert's screen is: usage for a meter, the gas tracker, or the Reports tab. */
private fun NavHostController.openAlertTarget(target: AlertTarget) = when (target) {
    AlertTarget.UsageElectricity -> navigate(AppRoutes.usage(UtilityType.ELECTRICITY))
    AlertTarget.UsageWater -> navigate(AppRoutes.usage(UtilityType.WATER))
    AlertTarget.Gas -> navigate(AppRoutes.GAS_METER)
    AlertTarget.Reports -> navigateToTab(HkTab.Reports)
}

/** Where to log a reading for this utility: the scanner, or the gas tracker for cylinders. */
private fun UtilityType.logRoute(): String = when (this) {
    UtilityType.ELECTRICITY -> AppRoutes.ELECTRICITY_CAMERA
    UtilityType.WATER -> AppRoutes.WATER_METER
    UtilityType.PROPANE -> AppRoutes.GAS_METER
}
