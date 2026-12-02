package de.yanneckreiss.mlkittutorial.topup

import de.yanneckreiss.mlkittutorial.home.formatMeter
import de.yanneckreiss.mlkittutorial.home.formatRand
import de.yanneckreiss.mlkittutorial.home.relativeWhen
import de.yanneckreiss.mlkittutorial.reports.domain.util.RunOutOutlook
import de.yanneckreiss.mlkittutorial.topup.data.TopUp
import kotlinx.datetime.LocalDate
import java.util.Locale

/** Parsed form input: null = empty, NaN = not a number. Accepts "120,5" as well as "120.5". */
internal fun parseAmount(text: String): Double? {
    val t = text.trim().replace(',', '.').replace(" ", "")
    if (t.isEmpty()) return null
    return t.toDoubleOrNull()?.takeIf { it.isFinite() } ?: Double.NaN
}

/** Field messages; null when the input is fine. */
internal fun unitsError(text: String): String? = when (val v = parseAmount(text)) {
    null -> null
    else -> when {
        v.isNaN() -> "Enter the units as a number, like 120.5"
        v <= 0.0 -> "Units must be more than 0"
        v > 5_000 -> "That's more than a home meter takes. Check the number on your voucher."
        else -> null
    }
}

internal fun amountError(text: String): String? = when (val v = parseAmount(text)) {
    null -> null
    else -> if (v.isNaN() || v <= 0.0) "Enter the amount in rand, like 350" else null
}

/** Units that can be saved, or null while the form isn't valid. */
internal fun savableUnits(units: String, amount: String): Double? =
    parseAmount(units)?.takeIf { !it.isNaN() && unitsError(units) == null && amountError(amount) == null }

/** The card under the fields (prototype `topPreview`). */
sealed interface TopUpPreview {
    /** No units typed yet: what's left now. */
    data class Now(val left: Double, val days: Double) : TopUpPreview

    /** Units typed: what's left after the top-up. [perKwh] when an amount was entered too. */
    data class After(val left: Double, val days: Double, val perKwh: Double?) : TopUpPreview

    /** No run-out estimate: [readingsNeeded] more readings, or 0 when the meter isn't counting down. */
    data class NoEstimate(val perKwh: Double?, val readingsNeeded: Int) : TopUpPreview
}

internal fun topUpPreview(outlook: RunOutOutlook?, units: Double?, amount: Double?): TopUpPreview {
    val perKwh = if (units != null && units > 0 && amount != null && !amount.isNaN() && amount > 0) amount / units else null
    val est = when (outlook) {
        is RunOutOutlook.Estimate -> outlook
        is RunOutOutlook.NeedsReadings -> return TopUpPreview.NoEstimate(perKwh, outlook.need - outlook.have)
        null -> return TopUpPreview.NoEstimate(perKwh, 0)
    }
    return if (units == null || units <= 0) {
        TopUpPreview.Now(est.unitsLeft, est.daysLeft)
    } else {
        val left = est.unitsLeft + units
        TopUpPreview.After(left, left / est.perDay, perKwh)
    }
}

/** "R2.92 per kWh" */
internal fun perKwhText(perKwh: Double): String = "R" + String.format(Locale.US, "%.2f", perKwh) + " per kWh"

/** Help under Units: "Last top-up: R350 for 120.0 kWh, yesterday". */
internal fun lastTopUpText(last: TopUp?, today: LocalDate, nowMillis: Long): String? {
    last ?: return null
    val day = runCatching { LocalDate.parse(last.date) }.getOrNull() ?: return null
    val paid = last.amountRand?.let { "R${formatRand(it)} for " }.orEmpty()
    val whenText = relativeWhen(day, last.timestamp, today, nowMillis).let {
        if (it.first().isDigit()) "on $it" else it.replaceFirstChar { c -> c.lowercase() }
    }
    return "Last top-up: $paid${formatMeter(last.unitsKwh)} kWh, $whenText"
}

/** Why there's no "after this top-up" balance yet. */
internal fun noEstimateText(p: TopUpPreview.NoEstimate): String {
    val why = if (p.readingsNeeded > 0) {
        "Log ${p.readingsNeeded} more meter reading${if (p.readingsNeeded == 1) "" else "s"}, a day apart, to see how long your units last."
    } else {
        "Your meter readings go up, not down, so there's no prepaid balance to add this to."
    }
    return listOfNotNull(p.perKwh?.let(::perKwhText), why).joinToString(" · ")
}
