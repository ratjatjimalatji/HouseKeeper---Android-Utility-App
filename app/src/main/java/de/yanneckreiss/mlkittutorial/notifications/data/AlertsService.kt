package de.yanneckreiss.mlkittutorial.notifications.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import de.yanneckreiss.mlkittutorial.MainActivity
import de.yanneckreiss.mlkittutorial.entry.domain.repository.IEntryRepository
import de.yanneckreiss.mlkittutorial.gas.data.GasCylinderRepository
import de.yanneckreiss.mlkittutorial.notifications.domain.AlertsEngine
import de.yanneckreiss.mlkittutorial.notifications.domain.HkAlert
import de.yanneckreiss.mlkittutorial.topup.data.TopUpRepository
import kotlinx.coroutines.flow.first
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Runs [AlertsEngine] over the household's data, logs new alerts, and posts the unposted ones as
 * system notifications unless quiet hours hold them back ("Alerts wait until morning": the next
 * check after quiet hours posts them).
 */
@Singleton
class AlertsService @Inject constructor(
    @ApplicationContext private val context: Context,
    private val entries: IEntryRepository,
    private val gas: GasCylinderRepository,
    private val topUps: TopUpRepository,
    private val store: AlertStore,
) {

    /** Checks the data and logs any new alerts. Returns the new ones. */
    suspend fun refresh(): List<HkAlert> {
        val now = Clock.System.now()
        val today = now.toLocalDateTime(TimeZone.currentSystemDefault()).date
        val found = AlertsEngine.check(
            entries = entries.getAllEntries().first(),
            cylinders = gas.cylinderHistory.value,
            topUps = topUps.topUps.first(),
            today = today,
            nowMillis = now.toEpochMilliseconds(),
            settings = store.settings.value,
        )
        return store.add(found)
    }

    /** Refreshes, then posts what's waiting, outside quiet hours and with permission. */
    suspend fun refreshAndPost() {
        refresh()
        val time = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())
        val settings = store.settings.value
        if (settings.isQuiet(time.hour * 60 + time.minute) || !canPost()) return
        // Only recent ones: an alert from last week isn't worth a buzz now.
        val cutoff = System.currentTimeMillis() - 2 * DAY_MS
        val waiting = store.alerts.value.filter { !it.posted && !it.read && it.createdAtMillis >= cutoff && settings.isOn(it.type) }
        waiting.forEach(::post)
        store.markPosted(waiting.map { it.id })
    }

    fun canPost(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun post(alert: HkAlert) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Reminders and alerts", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "Run-out reminders, unusual usage and monthly summaries"
                },
            )
        }
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_TARGET, alert.target.name)
        }
        val pending = PendingIntent.getActivity(
            context, alert.id.hashCode(), intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_notify_more)
            .setContentTitle(alert.title)
            .setContentText(alert.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(alert.body))
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()
        manager.notify(alert.id.hashCode(), notification)
    }

    companion object {
        const val CHANNEL_ID = "reminders_and_alerts"
        /** [de.yanneckreiss.mlkittutorial.notifications.domain.AlertTarget] name, read by MainActivity. */
        const val EXTRA_TARGET = "alert_target"
        private const val DAY_MS = 24 * 60 * 60 * 1000L
    }
}

/** The worker isn't built by Hilt, so it reaches the service through this. */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface AlertsEntryPoint {
    fun alertsService(): AlertsService
}
