package de.yanneckreiss.mlkittutorial.notifications.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.PropaneTank
import androidx.compose.material.icons.filled.Summarize
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.yanneckreiss.mlkittutorial.notifications.domain.AlertTarget
import de.yanneckreiss.mlkittutorial.notifications.domain.AlertType
import de.yanneckreiss.mlkittutorial.notifications.domain.formatClock
import de.yanneckreiss.mlkittutorial.ui.components.HkAppBar
import de.yanneckreiss.mlkittutorial.ui.components.HkBanner
import de.yanneckreiss.mlkittutorial.ui.components.HkBannerTone
import de.yanneckreiss.mlkittutorial.ui.components.HkButton
import de.yanneckreiss.mlkittutorial.ui.components.HkButtonVariant
import de.yanneckreiss.mlkittutorial.ui.components.HkCard
import de.yanneckreiss.mlkittutorial.ui.components.HkEmpty
import de.yanneckreiss.mlkittutorial.ui.components.HkIconBadge
import de.yanneckreiss.mlkittutorial.ui.components.HkIconButton
import de.yanneckreiss.mlkittutorial.ui.components.HkIconTone
import de.yanneckreiss.mlkittutorial.ui.components.HkListRow
import de.yanneckreiss.mlkittutorial.ui.components.HkSwitchRow
import de.yanneckreiss.mlkittutorial.ui.theme.HkSpacing
import de.yanneckreiss.mlkittutorial.ui.theme.HkTheme
import kotlinx.datetime.TimeZone

/**
 * Notification centre (prototype `#notifications`, empty `#eNotif`): past reminders and alerts
 * grouped by day; each opens the screen where you can act on it. Opening it marks them read.
 */
@Composable
fun NotificationsScreen(
    onNavigateBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpen: (AlertTarget) -> Unit,
    viewModel: NotificationsViewModel = hiltViewModel(),
) {
    val alerts by viewModel.alerts.collectAsStateWithLifecycle()
    // Read on leaving, so this visit can still tell what was new.
    DisposableEffect(Unit) { onDispose { viewModel.markAllRead() } }
    val groups = remember(alerts) { groupAlerts(alerts, System.currentTimeMillis(), TimeZone.currentSystemDefault()) }

    Scaffold(
        containerColor = HkTheme.colors.bg,
        topBar = {
            HkAppBar("Notifications", onBack = onNavigateBack) {
                HkIconButton(Icons.Default.Tune, "Notification settings", onOpenSettings)
            }
        },
    ) { padding ->
        LazyColumn(
            Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = HkSpacing.gutter, end = HkSpacing.gutter, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (groups.isEmpty()) {
                item {
                    HkCard(contentPadding = PaddingValues(0.dp)) {
                        HkEmpty(
                            icon = Icons.Outlined.NotificationsOff,
                            title = "You're all caught up",
                            message = "Run-out reminders and unusual-usage alerts will show up here.",
                        )
                    }
                }
            }
            groups.forEach { group ->
                item(key = group.label) { GroupLabel(group.label) }
                item(key = group.label + "-card") {
                    HkCard(contentPadding = PaddingValues(0.dp)) {
                        group.rows.forEachIndexed { i, (alert, time) ->
                            val (icon, tone) = alert.type.visual()
                            HkListRow(
                                title = alert.title,
                                supportingText = alert.body,
                                leading = { HkIconBadge(icon, tone) },
                                trailing = { Text(time, style = HkTheme.type.caption, color = HkTheme.colors.text2) },
                                onClick = { onOpen(alert.target) },
                                showDivider = i < group.rows.lastIndex,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupLabel(text: String) {
    Text(
        text.uppercase(),
        style = HkTheme.type.label,
        color = HkTheme.colors.text2,
        modifier = Modifier.padding(top = 8.dp, start = 4.dp),
    )
}

internal fun AlertType.visual(): Pair<ImageVector, HkIconTone> = when (this) {
    AlertType.BuyElectricity -> Icons.Default.Bolt to HkIconTone.Electricity
    AlertType.GasLow -> Icons.Default.PropaneTank to HkIconTone.Gas
    AlertType.LogNudge -> Icons.Default.DocumentScanner to HkIconTone.Neutral
    AlertType.Unusual -> Icons.Default.Warning to HkIconTone.Gas
    AlertType.MonthlySummary -> Icons.Default.Summarize to HkIconTone.Success
}

/** "4 of 5 on · quiet 22:00–06:30", for the Settings row. */
fun notificationSummary(on: Int, quietStart: Int, quietEnd: Int): String =
    "$on of ${AlertType.entries.size} on · quiet ${formatClock(quietStart)}–${formatClock(quietEnd)}"

/**
 * Notification settings (prototype `#notifsettings`): a switch per alert that applies at once,
 * and quiet hours. Asks for Android's notification permission when it's missing (spec:
 * "Permissions on demand").
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationSettingsScreen(
    onNavigateBack: () -> Unit,
    viewModel: NotificationsViewModel = hiltViewModel(),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    var allowed by remember { mutableStateOf(viewModel.canPost()) }
    val askPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        allowed = granted
        if (granted) viewModel.recheck()
    }
    var editing by rememberSaveable { mutableStateOf<QuietEdge?>(null) }
    var pendingStart by rememberSaveable { mutableStateOf<Int?>(null) }

    Scaffold(
        containerColor = HkTheme.colors.bg,
        topBar = { HkAppBar("Notification settings", onBack = onNavigateBack) },
    ) { padding ->
        LazyColumn(
            Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = HkSpacing.gutter, end = HkSpacing.gutter, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (!allowed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                item {
                    HkBanner(
                        text = "Android notifications are off for HouseKeeper, so alerts only show in the app.",
                        tone = HkBannerTone.Warning,
                        actionLabel = "Allow",
                        onAction = { askPermission.launch(Manifest.permission.POST_NOTIFICATIONS) },
                    )
                }
            }
            item { GroupLabel("Alerts") }
            item {
                HkCard(contentPadding = PaddingValues(0.dp)) {
                    AlertType.entries.forEach { type ->
                        HkSwitchRow(
                            title = type.title,
                            caption = type.caption,
                            checked = settings.isOn(type),
                            onCheckedChange = { on ->
                                viewModel.setEnabled(type, on)
                                if (on) viewModel.recheck()
                            },
                        )
                    }
                }
            }
            item { GroupLabel("Quiet hours") }
            item {
                HkCard(contentPadding = PaddingValues(0.dp)) {
                    HkListRow(
                        title = "${formatClock(settings.quietStart)} – ${formatClock(settings.quietEnd)}",
                        supportingText = "Alerts wait until morning",
                        leading = { HkIconBadge(Icons.Default.Bedtime, HkIconTone.Neutral) },
                        trailing = {
                            HkButton("Edit", { editing = QuietEdge.Start }, variant = HkButtonVariant.Ghost)
                        },
                        onClick = { editing = QuietEdge.Start },
                    )
                }
            }
        }
    }

    editing?.let { edge ->
        val initial = if (edge == QuietEdge.Start) settings.quietStart else settings.quietEnd
        key(edge) {
            QuietTimeDialog(
                title = if (edge == QuietEdge.Start) "Quiet from" else "Quiet until",
            initialMinutes = initial,
            onDismiss = { editing = null; pendingStart = null },
            onConfirm = { minutes ->
                if (edge == QuietEdge.Start) {
                    pendingStart = minutes
                    editing = QuietEdge.End
                } else {
                    viewModel.setQuietHours(pendingStart ?: settings.quietStart, minutes)
                    pendingStart = null
                    editing = null
                }
            },
            )
        }
    }
}

private enum class QuietEdge { Start, End }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuietTimeDialog(title: String, initialMinutes: Int, onDismiss: () -> Unit, onConfirm: (Int) -> Unit) {
    val state = rememberTimePickerState(initialMinutes / 60, initialMinutes % 60, is24Hour = true)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = HkTheme.colors.surface,
        title = { Text(title, style = HkTheme.type.title, color = HkTheme.colors.text) },
        text = { Box(Modifier.fillMaxWidth()) { TimePicker(state) } },
        confirmButton = {
            HkButton(if (title == "Quiet from") "Next" else "Set", { onConfirm(state.hour * 60 + state.minute) }, variant = HkButtonVariant.Ghost)
        },
        dismissButton = { HkButton("Cancel", onDismiss, variant = HkButtonVariant.Ghost) },
    )
}
