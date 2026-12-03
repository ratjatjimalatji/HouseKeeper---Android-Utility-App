package de.yanneckreiss.mlkittutorial.gas.model

import androidx.compose.ui.graphics.Color
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus
import kotlin.math.floor

/** Where the active cylinder is expected to be today (prototype `hkGasProjection`). */
data class GasLevelProjection(
    val kgPerDay: Double,
    /** True when [kgPerDay] comes from past cylinders, false when it's the size's default. */
    val fromHistory: Boolean,
    val leftKg: Double,
    /** 0..1 */
    val level: Double,
    val daysLeft: Int,
    val emptyOn: LocalDate,
    /** Two days before [emptyOn], never before today. */
    val orderBy: LocalDate,
)

/**
 * Gas maths from the prototype (progress 6.6, memory.md › Gas cylinder model):
 * - kg/day = average of `size ÷ days lasted` over finished cylinders; a finished cylinder
 *   lasted from its usage start until its finished date, or else the next cylinder's start.
 * - Fallback with no usable history: size ÷ the size's default duration.
 * - Level = (size − rate × days in use) ÷ size; days left = kg left ÷ rate.
 */
object GasProjection {

    fun kgPerDay(cylinders: List<GasCylinder>): Double? {
        val all = cylinders.distinctBy { it.id }
        val rates = all.filter { !it.isActive }.mapNotNull { c ->
            val end = endOf(c, all) ?: return@mapNotNull null
            val days = c.usageStartDate.daysUntil(end)
            if (days > 0) c.sizeKg.toDouble() / days else null
        }
        return rates.takeIf { it.isNotEmpty() }?.average()
    }

    /**
     * When a used-up cylinder ended: its own finished date, otherwise the next cylinder's usage
     * start (a swap ends it). Null when neither is known; never a made-up date.
     */
    fun endOf(cylinder: GasCylinder, all: List<GasCylinder>): LocalDate? =
        cylinder.finishedDate ?: all.asSequence()
            .filter { it.id != cylinder.id && it.usageStartDate > cylinder.usageStartDate }
            .minOfOrNull { it.usageStartDate }

    fun defaultKgPerDay(sizeKg: Int): Double {
        val days = CylinderSizeInfoList.find { it.sizeKg == sizeKg }?.estimatedDaysDuration ?: 50
        return sizeKg.toDouble() / days
    }

    fun project(active: GasCylinder, allCylinders: List<GasCylinder>, today: LocalDate): GasLevelProjection {
        val learned = kgPerDay(allCylinders)
        val rate = learned ?: defaultKgPerDay(active.sizeKg)
        val daysInUse = active.usageStartDate.daysUntil(today).coerceAtLeast(0)
        val leftKg = (active.sizeKg - rate * daysInUse).coerceAtLeast(0.0)
        val daysLeft = floor(leftKg / rate).toInt()
        val emptyOn = today.plus(DatePeriod(days = daysLeft))
        return GasLevelProjection(
            kgPerDay = rate,
            fromHistory = learned != null,
            leftKg = leftKg,
            level = leftKg / active.sizeKg,
            daysLeft = daysLeft,
            emptyOn = emptyOn,
            orderBy = today.plus(DatePeriod(days = (daysLeft - 2).coerceAtLeast(0))),
        )
    }
}

/**
 * What the tracker hero's side panel shows for one carousel page (prototype `#gas`).
 */
sealed interface GasHeroPanel {
    /** Page 1: an unsaved cylinder, full, at the household's (or the size's default) rate. */
    data class New(
        val sizeKg: Int,
        val kgPerDay: Double,
        val fromHistory: Boolean,
        val daysLeft: Int,
        val runsOutOn: LocalDate,
        val next14Days: List<Double>,
    ) : GasHeroPanel

    /** The cylinder in use now. */
    data class Active(
        val projection: GasLevelProjection,
        val sizeKg: Int,
        val pastCylinders: Int,
        val next14Days: List<Double>,
    ) : GasHeroPanel

    /**
     * A used-up cylinder. [end] is its finished date, or else the next cylinder's start;
     * [lastedDays] is null when neither is known (there's no end date to invent).
     */
    data class Finished(
        val start: LocalDate,
        val end: LocalDate?,
        val lastedDays: Int?,
        val kgPerDay: Double?,
        val supplier: String,
    ) : GasHeroPanel
}

object GasHeroPanels {

    /** Days in the "Gas left · next 14 days" chart: today plus 13. */
    const val CHART_DAYS = 14

    /**
     * Gas left on each of the next [CHART_DAYS] days, as a share of what's left today (prototype:
     * `max(0, left − rate × i) ÷ left`). Day 0 is always 1; a day at 0 means empty by then.
     */
    fun next14Days(leftKg: Double, kgPerDay: Double): List<Double> {
        if (leftKg <= 0.0) return List(CHART_DAYS) { 0.0 }
        return List(CHART_DAYS) { i -> ((leftKg - kgPerDay * i).coerceAtLeast(0.0) / leftKg) }
    }

    /**
     * Panel for a carousel page. [isNew] is page 1 (the unsaved draft); [saved] is every saved
     * cylinder, used for the learned kg/day and for finished cylinders' end dates.
     */
    fun panelFor(cylinder: GasCylinder, isNew: Boolean, saved: List<GasCylinder>, today: LocalDate): GasHeroPanel {
        val learned = GasProjection.kgPerDay(saved)
        return when {
            isNew -> {
                val rate = learned ?: GasProjection.defaultKgPerDay(cylinder.sizeKg)
                val days = floor(cylinder.sizeKg / rate).toInt()
                GasHeroPanel.New(
                    sizeKg = cylinder.sizeKg,
                    kgPerDay = rate,
                    fromHistory = learned != null,
                    daysLeft = days,
                    runsOutOn = maxOf(cylinder.usageStartDate, today).plus(DatePeriod(days = days)),
                    next14Days = next14Days(cylinder.sizeKg.toDouble(), rate),
                )
            }
            cylinder.isActive -> {
                val p = GasProjection.project(cylinder, saved, today)
                GasHeroPanel.Active(
                    projection = p,
                    sizeKg = cylinder.sizeKg,
                    pastCylinders = saved.distinctBy { it.id }.count { !it.isActive },
                    next14Days = next14Days(p.leftKg, p.kgPerDay),
                )
            }
            else -> {
                val end = GasProjection.endOf(cylinder, saved)
                val lasted = end?.let { cylinder.usageStartDate.daysUntil(it) }?.takeIf { it > 0 }
                GasHeroPanel.Finished(
                    start = cylinder.usageStartDate,
                    end = end,
                    lastedDays = lasted,
                    kgPerDay = lasted?.let { cylinder.sizeKg.toDouble() / it },
                    supplier = cylinder.supplier,
                )
            }
        }
    }

    /**
     * Carousel order (prototype `sortedCyls`): the active cylinder first, then newest start first.
     * Page 1 (the new cylinder) is added by the screen.
     */
    fun carouselOrder(saved: List<GasCylinder>): List<GasCylinder> =
        saved.distinctBy { it.id }.sortedWith(
            compareByDescending<GasCylinder> { it.isActive }.thenByDescending { it.usageStartDate },
        )
}

/** Names for [DefaultGasCylinderColors], in the same order (design/hk-cylinder.js `HK_CYL_COLORS`). */
private val GasCylinderColorNames = listOf(
    "Propane Red", "Industrial Blue", "Charcoal Slate", "Camping Green", "Safety Orange",
    "Steel Silver", "Caution Yellow", "Deep Teal", "Plum Purple",
)

fun gasColorName(color: Color): String =
    DefaultGasCylinderColors.indexOf(color).takeIf { it >= 0 }?.let { GasCylinderColorNames.getOrNull(it) } ?: "Custom"
