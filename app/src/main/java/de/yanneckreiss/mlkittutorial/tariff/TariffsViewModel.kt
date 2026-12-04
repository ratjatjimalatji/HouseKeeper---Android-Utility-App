package de.yanneckreiss.mlkittutorial.tariff

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.yanneckreiss.mlkittutorial.gas.data.GasCylinderRepository
import de.yanneckreiss.mlkittutorial.topup.data.TopUpRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class TariffsUiState(
    val tariffs: Tariffs = Tariffs(),
    /** Latest top-up with an amount, for the electricity default. */
    val topUpRate: TopUpRate? = null,
    /** Size of the cylinder in use, the gas default. */
    val activeGasSizeKg: Int? = null,
    /** "3 of 3 set", for the Settings row. */
    val setCount: Int = 0,
)

/** Tariffs sheet (progress 4.5): edits the [TariffStore]. */
@HiltViewModel
class TariffsViewModel @Inject constructor(
    private val store: TariffStore,
    topUps: TopUpRepository,
    gas: GasCylinderRepository,
) : ViewModel() {

    val state: StateFlow<TariffsUiState> = combine(store.tariffs, topUps.topUps, gas.cylinderHistory) { t, tu, cyl ->
        TariffsUiState(
            tariffs = t,
            topUpRate = TariffMath.lastTopUpRate(tu),
            activeGasSizeKg = cyl.firstOrNull { it.isActive }?.sizeKg,
            setCount = TariffMath.setCount(t, tu),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TariffsUiState(tariffs = store.tariffs.value))

    /** null clears the typed rate, so the top-up rate is used again. */
    fun saveElectricity(perKwh: Double?) = store.setElectricity(perKwh)
    fun saveWater(perKl: Double?) = store.setWater(perKl)
    fun saveGas(sizeKg: Int, price: Double?) = store.setGasRefill(sizeKg, price)
}
