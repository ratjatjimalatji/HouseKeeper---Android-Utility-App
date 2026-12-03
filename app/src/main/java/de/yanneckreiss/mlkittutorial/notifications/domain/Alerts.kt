package de.yanneckreiss.mlkittutorial.notifications.domain

import de.yanneckreiss.mlkittutorial.entry.data.local.Entry
import de.yanneckreiss.mlkittutorial.entry.data.local.UtilityType
import de.yanneckreiss.mlkittutorial.entry.domain.model.AnomalySeverity
import de.yanneckreiss.mlkittutorial.entry.domain.util.AnomalyDetector
import de.yanneckreiss.mlkittutorial.gas.model.GasCylinder
import de.yanneckreiss.mlkittutorial.gas.model.GasProjection
import de.yanneckreiss.mlkittutorial.reports.domain.util.ReportStatsCalculator
import de.yanneckreiss.mlkittutorial.reports.domain.util.RunOutCalculator
import de.yanneckreiss.mlkittutorial.reports.domain.util.RunOutOutlook
import de.yanneckreiss.mlkittutorial.topup.data.TopUp
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

/** The five alerts in `#notifsettings`, each with its own switch. */
enum class AlertType(val title: String, val caption: String, val defaultOn: Boolean) {
    BuyElectricity("Buy-electricity reminder", "3 days before run-out, daily until a top-up", true),
    GasLow("Gas running low", "5 days before the cylinder runs out", true),
    LogNudge("Log-a-reading nudge", "After 4 days without a reading", false),
    Unusual("Unusual usage", "Warning and critical only", true),
    MonthlySummary("Monthly summary", "1st of every month", true),
}

/** Where tapping an alert goes (prototype: "Each one opens the screen where you can act on it"). */
enum class AlertTarget { UsageElectricity, UsageWater, Gas, Reports }

data class HkAlert(
    /** Also the de-duplication key: the same situation never logs twice. */
    val id: String,
    val type: AlertType,
    val title: String,
    val body: String,
    val target: AlertTarget,
    val createdAtMillis: Long,
    val read: Boolean = false,
    /** Shown as a system notification (false while quiet hours hold it back, or when it's off). */
    val posted: Boolean = false,
)

data class NotificationSettings(
    val enabled: Map<AlertType, Boolean> = AlertType.entries.associateWith { it.defaultOn },
    /** Minutes after midnight. Default 22:00–06:30, as in the prototype. */
    val quietStart: Int = 22 * 60,
    val quietEnd: Int = 6 * 60 + 30,
) {
    fun isOn(type: AlertType) = enabled[type] ?: type.defaultOn
    val onCount: Int get() = AlertType.entries.count(::isOn)

    /** True when [minuteOfDay] falls in quiet hours (which may cross midnight). */
    fun isQuiet(minuteOfDay: Int): Boolean = when {
        quietStart == quietEnd -> false
        quietStart < quietEnd -> minuteOfDay in quietStart until quietEnd
        else -> minuteOfDay >= quietStart || minuteOfDay < quietEnd
    }
}

fun formatClock(minutes: Int): String = "%02d:%02d".format(minutes / 60, minutes % 60)

/**
 * Decides which alerts the household's data calls for right now (spec §6 "Reminders and
 * alerts"). Pure: the worker and the notification centre both call it, and [AlertStore.add]
 * drops ids it has already logged. Runs on one phone until the backend sends push (spec:
 * "Server-side scheduling").
 */
object AlertsEngine {

    const val BUY_DAYS = 3.0
    const val GAS_DAYS = 5
    const val NUDGE_DAYS = 4

    fun check(
        entries: List<Entry>,
        cylinders: List<GasCylinder>,
        topUps: List<TopUp>,
        today: LocalDate,
        nowMillis: Long,
        settings: NotificationSettings,
    ): List<HkAlert> {
        val out = mutableListOf<HkAlert>()
        fun alert(id: String, type: AlertType, title: String, body: String, target: AlertTarget) {
            if (settings.isOn(type)) out += HkAlert(id, type, title, body, target, nowMillis)
        }
        fun readingsOf(u: UtilityType) = entries.filter { it.detectedUtilityType == u }
        fun Entry.day(): LocalDate? = runCatching { LocalDate.parse(date) }.getOrNull()

        // Buy electricity: prepaid meter within 3 days of running out; once a day until a top-up.
        val elec = readingsOf(UtilityType.ELECTRICITY)
        (RunOutCalculator.outlook(elec, today, topUps) as? RunOutOutlook.Estimate)?.let { e ->
            if (e.daysLeft <= BUY_DAYS) {
                val days = e.daysLeft.roundToInt()
                alert(
                    id = "buy-$today",
                    type = AlertType.BuyElectricity,
                    title = if (days <= 0) "Electricity has probably run out" else "Electricity runs out in about $days ${if (days == 1) "day" else "days"}",
                    body = "${e.unitsLeft.roundToInt()} kWh left. Tap to log a top-up when you buy.",
                    target = AlertTarget.UsageElectricity,
                )
            }
        }

        // Gas running low: the active (saved) cylinder within 5 days of empty; once per cylinder.
        val saved = cylinders.distinctBy { it.id }
        saved.firstOrNull { it.isActive }?.let { active ->
            val p = GasProjection.project(active, saved, today)
            if (p.daysLeft <= GAS_DAYS) {
                alert(
                    id = "gas-${active.id}",
                    type = AlertType.GasLow,
                    title = if (p.daysLeft <= 0) "Gas may be about to run out" else "Gas runs low in ${p.daysLeft} ${if (p.daysLeft == 1) "day" else "days"}",
                    body = "Your ${active.sizeKg} kg cylinder should last until about ${short(p.emptyOn)}. Have a full one ready by ${short(p.orderBy)}.",
                    target = AlertTarget.Gas,
                )
            }
        }

        // Log-a-reading nudge: 4 days since the last reading of a meter you log.
        listOf(UtilityType.ELECTRICITY to AlertTarget.UsageElectricity, UtilityType.WATER to AlertTarget.UsageWater).forEach { (u, target) ->
            val last = readingsOf(u).mapNotNull { it.day() }.maxOrNull() ?: return@forEach
            val days = last.daysUntil(today)
            if (days >= NUDGE_DAYS) {
                alert(
                    id = "nudge-${u.name.lowercase()}-$last",
                    type = AlertType.LogNudge,
                    title = if (u == UtilityType.ELECTRICITY) "Time for an electricity reading" else "Time for a ${u.displayName.lowercase()} reading",
                    body = "The last one was $days days ago. Regular readings keep the estimates honest.",
                    target = target,
                )
            }
        }

        // Unusual usage: warning and critical spikes, each reading once, from the last 2 weeks.
        val since = today.minus(DatePeriod(days = 14))
        AnomalyDetector.detectAnomalies(entries)
            .filter { it.severity != AnomalySeverity.INFO }
            .filter { a -> runCatching { LocalDate.parse(a.date) }.getOrNull()?.let { it >= since } == true }
            .filter { it.utilityType != UtilityType.PROPANE } // gas comes from cylinders, not readings
            .forEach { a ->
                alert(
                    id = "unusual-${a.id}",
                    type = AlertType.Unusual,
                    title = "Unusual ${a.utilityType.displayName.lowercase()} use",
                    body = "${short(LocalDate.parse(a.date))}: ${a.spikePercentage.roundToInt()}% above normal. ${a.actionableAdvice}".trim(),
                    target = if (a.utilityType == UtilityType.WATER) AlertTarget.UsageWater else AlertTarget.UsageElectricity,
                )
            }

        // Monthly summary: last month's use, in the first week of the new month, once.
        if (today.dayOfMonth <= 7) {
            val prev = LocalDate(today.year, today.monthNumber, 1).minus(DatePeriod(months = 1))
            val parts = listOf(UtilityType.ELECTRICITY, UtilityType.WATER).mapNotNull { u ->
                val use = ReportStatsCalculator.calculate(readingsOf(u), prev.year, prev.monthNumber, today, false).monthUse
                use?.let { "${u.displayName} ${amount(it)} ${u.defaultUnit}" }
            }
            if (parts.isNotEmpty()) {
                val name = Month.of(prev.monthNumber).getDisplayName(TextStyle.FULL, Locale.ENGLISH)
                alert(
                    id = "summary-${prev.year}-${prev.monthNumber}",
                    type = AlertType.MonthlySummary,
                    title = "$name summary",
                    body = parts.joinToString(" · ") + ". Tap to see the report.",
                    target = AlertTarget.Reports,
                )
            }
        }
        return out
    }

    private fun short(d: LocalDate) =
        "${d.dayOfMonth} ${Month.of(d.monthNumber).getDisplayName(TextStyle.SHORT, Locale.ENGLISH)}"

    private fun amount(v: Double) = if (v >= 100) v.roundToInt().toString() else "%.1f".format(Locale.US, v)
}
