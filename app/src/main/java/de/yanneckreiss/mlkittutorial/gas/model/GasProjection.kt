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
 *   lasted from its usage start until the next cylinder's usage start (a swap ends it).
 * - Fallback with no usable history: size ÷ the size's default duration.
 * - Level = (size − rate × days in use) ÷ size; days left = kg left ÷ rate.
 */
object GasProjection {

    fun kgPerDay(cylinders: List<GasCylinder>): Double? {
        val ordered = cylinders.distinctBy { it.id }.sortedBy { it.usageStartDate }
        val rates = ordered.zipWithNext().mapNotNull { (c, next) ->
            if (c.isActive) return@mapNotNull null
            val days = c.usageStartDate.daysUntil(next.usageStartDate)
            if (days > 0) c.sizeKg.toDouble() / days else null
        }
        return rates.takeIf { it.isNotEmpty() }?.average()
    }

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

/** Names for [DefaultGasCylinderColors], in the same order (design/hk-cylinder.js `HK_CYL_COLORS`). */
private val GasCylinderColorNames = listOf(
    "Propane Red", "Industrial Blue", "Charcoal Slate", "Camping Green", "Safety Orange",
    "Steel Silver", "Caution Yellow", "Deep Teal", "Plum Purple",
)

fun gasColorName(color: Color): String =
    DefaultGasCylinderColors.indexOf(color).takeIf { it >= 0 }?.let { GasCylinderColorNames.getOrNull(it) } ?: "Custom"
