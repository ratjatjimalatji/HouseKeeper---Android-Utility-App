package de.yanneckreiss.mlkittutorial.worker

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dagger.hilt.android.EntryPointAccessors
import de.yanneckreiss.mlkittutorial.notifications.data.AlertsEntryPoint
import java.util.concurrent.TimeUnit

/**
 * Background check for reminders and alerts (spec §6): every 12 hours, and right after a reading
 * is saved. [AlertsService] decides what's due (respecting each switch), logs it for the
 * notification centre and posts it unless quiet hours hold it back. The name stays for the
 * already-scheduled unique work; it covers all five alert types now, not only anomalies.
 */
class UtilityAnomalyWorker(
    private val context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = try {
        EntryPointAccessors.fromApplication(context.applicationContext, AlertsEntryPoint::class.java)
            .alertsService()
            .refreshAndPost()
        Result.success()
    } catch (e: Exception) {
        e.printStackTrace()
        Result.retry()
    }

    companion object {
        private const val PERIODIC_WORK_TAG = "UtilityAnomalyPeriodicWorker"

        fun schedulePeriodicCheck(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.NOT_REQUIRED)
                .build()

            val periodicRequest = PeriodicWorkRequestBuilder<UtilityAnomalyWorker>(
                12, TimeUnit.HOURS,
                1, TimeUnit.HOURS
            )
            .setConstraints(constraints)
            .addTag(PERIODIC_WORK_TAG)
            .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                PERIODIC_WORK_TAG,
                ExistingPeriodicWorkPolicy.KEEP,
                periodicRequest
            )
        }

        fun triggerImmediateCheck(context: Context) {
            val oneTimeRequest = OneTimeWorkRequestBuilder<UtilityAnomalyWorker>()
                .build()
            WorkManager.getInstance(context).enqueue(oneTimeRequest)
        }
    }
}
