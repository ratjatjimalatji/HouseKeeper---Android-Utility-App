package de.yanneckreiss.mlkittutorial.tariff

import android.content.Context
import com.google.gson.Gson
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Tariffs kept on this phone as JSON in SharedPreferences (like notification settings and gas
 * cylinders). Interim: household settings on the server will own them (spec §5).
 */
@Singleton
class TariffStore @Inject constructor(@ApplicationContext context: Context) {

    private val prefs = context.getSharedPreferences("tariff_prefs", Context.MODE_PRIVATE)
    private val gson = Gson()

    private val _tariffs = MutableStateFlow(load())
    val tariffs: StateFlow<Tariffs> = _tariffs.asStateFlow()

    /** null goes back to the rate from top-ups. */
    fun setElectricity(perKwh: Double?) = save(_tariffs.value.copy(electricityPerKwh = perKwh))

    fun setWater(perKl: Double?) = save(_tariffs.value.copy(waterPerKl = perKl))

    fun setGasRefill(sizeKg: Int, price: Double?) = save(
        _tariffs.value.copy(gasRefills = if (price == null) _tariffs.value.gasRefills - sizeKg else _tariffs.value.gasRefills + (sizeKg to price)),
    )

    @Synchronized
    private fun save(t: Tariffs) {
        _tariffs.value = t
        val dto = Dto(t.electricityPerKwh, t.waterPerKl, t.gasRefills.mapKeys { it.key.toString() })
        prefs.edit().putString(KEY, gson.toJson(dto)).apply()
    }

    private fun load(): Tariffs = runCatching {
        val dto = gson.fromJson(prefs.getString(KEY, null) ?: return Tariffs(), Dto::class.java)
        Tariffs(
            electricityPerKwh = dto.electricity?.takeIf { it > 0 },
            waterPerKl = dto.water?.takeIf { it > 0 },
            gasRefills = dto.gas.orEmpty().mapNotNull { (k, v) -> k.toIntOrNull()?.let { it to v } }.filter { it.second > 0 }.toMap(),
        )
    }.getOrDefault(Tariffs())

    private data class Dto(val electricity: Double?, val water: Double?, val gas: Map<String, Double>?)

    private companion object {
        const val KEY = "tariffs_v1"
    }
}
