package de.yanneckreiss.mlkittutorial.tariff

import de.yanneckreiss.mlkittutorial.entry.data.local.UtilityType
import de.yanneckreiss.mlkittutorial.topup.data.TopUp
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

/**
 * What the household pays (prototype Tariffs sheet, progress 4.5). Flat rates only; block
 * tariffs come later. Electricity is null until the person types a rate, and then the latest
 * top-up with an amount is used instead.
 */
data class Tariffs(
    /** Typed rate in R per kWh; overrides the top-up rate. */
    val electricityPerKwh: Double? = null,
    /** R per kL (1 000 L), as on a municipal bill. */
    val waterPerKl: Double? = null,
    /** Price of one refill or swap, by cylinder size in kg. */
    val gasRefills: Map<Int, Double> = emptyMap(),
)

enum class RateSource { Typed, TopUp }

/** The last top-up with an amount: R ÷ kWh. */
data class TopUpRate(val amountRand: Double, val unitsKwh: Double) {
    val perKwh: Double get() = amountRand / unitsKwh
}

/** Rand per [UtilityType.defaultUnit] (kWh, L, kg), with how to say it. */
data class UnitRate(
    val perUnit: Double,
    /** "R2.89 / kWh", "R32.10 / kL", "R36.56 / kg". */
    val label: String,
    /** Under a month's cost: "At R2.89 / kWh", or "Per 9 kg: R329" for gas. */
    val note: String,
    val source: RateSource,
)

object TariffMath {
    /** Sizes on the sheet, as in the gas order screen. */
    val GAS_SIZES = listOf(4, 9, 14, 48)

    fun lastTopUpRate(topUps: List<TopUp>): TopUpRate? = topUps
        .filter { (it.amountRand ?: 0.0) > 0 && it.unitsKwh > 0 }
        .maxByOrNull { it.timestamp }
        ?.let { TopUpRate(it.amountRand!!, it.unitsKwh) }

    /**
     * The rate costs use for [utility], or null when nothing is set. Gas prices the active
     * cylinder's size when there is one, otherwise the smallest size with a price.
     */
    fun rateFor(utility: UtilityType, tariffs: Tariffs, topUps: List<TopUp>, activeGasSizeKg: Int?): UnitRate? = when (utility) {
        UtilityType.ELECTRICITY -> {
            val typed = tariffs.electricityPerKwh
            val rate = typed ?: lastTopUpRate(topUps)?.perKwh
            rate?.let {
                val label = "${formatRate(it)} / kWh"
                UnitRate(it, label, "At $label", if (typed != null) RateSource.Typed else RateSource.TopUp)
            }
        }
        UtilityType.WATER -> tariffs.waterPerKl?.let {
            val label = "${formatRate(it)} / kL"
            UnitRate(it / 1000.0, label, "At $label", RateSource.Typed)
        }
        UtilityType.PROPANE -> {
            val size = activeGasSizeKg?.takeIf { tariffs.gasRefills[it] != null }
                ?: tariffs.gasRefills.keys.minOrNull()
            size?.let { kg ->
                val price = tariffs.gasRefills.getValue(kg)
                val perKg = price / kg
                UnitRate(perKg, "${formatRate(perKg)} / kg", "Per $kg kg: ${formatRand(price)}", RateSource.Typed)
            }
        }
    }

    /** A typed price: a number above 0 and below R100 000. */
    fun parsePrice(text: String): Double? =
        text.trim().replace(',', '.').replace(" ", "").toDoubleOrNull()?.takeIf { it.isFinite() && it > 0 && it < 100_000 }

    /** "3 of 3 set" for the Settings row. */
    fun setCount(tariffs: Tariffs, topUps: List<TopUp>): Int = listOf(
        tariffs.electricityPerKwh != null || lastTopUpRate(topUps) != null,
        tariffs.waterPerKl != null,
        tariffs.gasRefills.isNotEmpty(),
    ).count { it }
}

/** Money as the prototype writes it: "R1 080", "R642", and "R42.50" under R100. */
fun formatRand(v: Double): String {
    val sign = if (v < 0) "−" else ""
    val a = abs(v)
    if (a < 100) return sign + "R" + String.format(Locale.US, "%.2f", a)
    return sign + "R" + String.format(Locale.US, "%,d", a.roundToLong()).replace(',', ' ')
}

/** A rate: "R2.89". */
fun formatRate(v: Double): String = "R" + String.format(Locale.US, "%.2f", v)
