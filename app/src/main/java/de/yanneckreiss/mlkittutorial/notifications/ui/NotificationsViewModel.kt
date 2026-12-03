package de.yanneckreiss.mlkittutorial.notifications.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.yanneckreiss.mlkittutorial.notifications.data.AlertStore
import de.yanneckreiss.mlkittutorial.notifications.data.AlertsService
import de.yanneckreiss.mlkittutorial.notifications.domain.AlertType
import de.yanneckreiss.mlkittutorial.notifications.domain.HkAlert
import de.yanneckreiss.mlkittutorial.notifications.domain.NotificationSettings
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.toLocalDateTime
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class NotificationsViewModel @Inject constructor(
    private val store: AlertStore,
    private val service: AlertsService,
) : ViewModel() {

    val alerts: StateFlow<List<HkAlert>> = store.alerts
    val settings: StateFlow<NotificationSettings> = store.settings

    init {
        // Catch up on anything due since the last background check (logged, not posted).
        viewModelScope.launch { runCatching { service.refresh() } }
    }

    /** Opening the centre reads everything (clears the bell's dot). */
    fun markAllRead() = store.markAllRead()

    fun setEnabled(type: AlertType, on: Boolean) = store.setEnabled(type, on)

    fun setQuietHours(start: Int, end: Int) = store.setQuietHours(start, end)

    fun canPost(): Boolean = service.canPost()

    /** After a switch turns on or permission is granted, check straight away. */
    fun recheck() {
        viewModelScope.launch { runCatching { service.refreshAndPost() } }
    }
}

/** A day group in the centre ("Today", "This week", "Earlier") and its rows with time labels. */
data class AlertGroup(val label: String, val rows: List<Pair<HkAlert, String>>)

/** Pure grouping, so the copy is unit-tested. */
internal fun groupAlerts(alerts: List<HkAlert>, nowMillis: Long, zone: TimeZone): List<AlertGroup> {
    val today = Instant.fromEpochMilliseconds(nowMillis).toLocalDateTime(zone).date
    fun local(a: HkAlert): LocalDateTime = Instant.fromEpochMilliseconds(a.createdAtMillis).toLocalDateTime(zone)
    val byGroup = alerts.sortedByDescending { it.createdAtMillis }.groupBy { a ->
        when (local(a).date.daysUntil(today)) {
            0 -> "Today"
            in 1..6 -> "This week"
            else -> "Earlier"
        }
    }
    return listOf("Today", "This week", "Earlier").mapNotNull { label ->
        byGroup[label]?.let { list ->
            AlertGroup(label, list.map { a ->
                val t = local(a)
                a to when (label) {
                    "Today" -> "%02d:%02d".format(t.hour, t.minute)
                    "This week" -> t.dayOfWeek.name.take(3).lowercase().replaceFirstChar { it.uppercase() }
                    else -> "${t.dayOfMonth} ${Month.of(t.monthNumber).getDisplayName(TextStyle.SHORT, Locale.ENGLISH)}"
                }
            })
        }
    }
}
