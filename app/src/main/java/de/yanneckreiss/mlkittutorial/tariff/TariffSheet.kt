package de.yanneckreiss.mlkittutorial.tariff

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.yanneckreiss.mlkittutorial.entry.data.local.UtilityType
import de.yanneckreiss.mlkittutorial.home.formatMeter
import de.yanneckreiss.mlkittutorial.topup.RandPrefix
import de.yanneckreiss.mlkittutorial.ui.components.HkBottomSheet
import de.yanneckreiss.mlkittutorial.ui.components.HkButton
import de.yanneckreiss.mlkittutorial.ui.components.HkButtonVariant
import de.yanneckreiss.mlkittutorial.ui.components.HkChip
import de.yanneckreiss.mlkittutorial.ui.components.HkFieldStatus
import de.yanneckreiss.mlkittutorial.ui.components.HkFieldTextStyle
import de.yanneckreiss.mlkittutorial.ui.components.HkSegment
import de.yanneckreiss.mlkittutorial.ui.components.HkSegmentedControl
import de.yanneckreiss.mlkittutorial.ui.components.HkTextField
import de.yanneckreiss.mlkittutorial.ui.components.icon
import de.yanneckreiss.mlkittutorial.ui.components.shortName
import de.yanneckreiss.mlkittutorial.ui.theme.HkTheme

private val TariffUtilities = listOf(UtilityType.ELECTRICITY, UtilityType.WATER, UtilityType.PROPANE)

/** "2.89" for a field, without trailing zeros past two decimals. */
internal fun priceText(v: Double?): String = v?.let { String.format(java.util.Locale.US, "%.2f", it).removeSuffix(".00") }.orEmpty()

/**
 * Tariffs sheet (prototype `tariffSheet`, progress 4.5): one rate per utility. Electricity shows
 * the last top-up's R ÷ kWh until the person types their own; water is R per kL; gas is the price
 * of a refill per cylinder size. Saving one utility leaves the others as they were.
 */
@Composable
fun TariffSheet(
    initialUtility: UtilityType,
    onDismiss: () -> Unit,
    onSaved: () -> Unit,
    viewModel: TariffsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var utility by rememberSaveable { mutableStateOf(initialUtility) }
    var gasSize by rememberSaveable { mutableStateOf<Int?>(null) }
    val size = gasSize ?: state.activeGasSizeKg?.takeIf { it in TariffMath.GAS_SIZES } ?: state.tariffs.gasRefills.keys.minOrNull() ?: 9

    // The field shows what's stored for the chosen utility (and size); edits are kept per choice.
    val stored = when (utility) {
        UtilityType.ELECTRICITY -> state.tariffs.electricityPerKwh ?: state.topUpRate?.perKwh
        UtilityType.WATER -> state.tariffs.waterPerKl
        UtilityType.PROPANE -> state.tariffs.gasRefills[size]
    }
    var text by rememberSaveable(utility, size) { mutableStateOf(priceText(stored)) }
    LaunchedEffect(stored) { if (text.isEmpty()) text = priceText(stored) }
    val parsed = TariffMath.parsePrice(text)
    val invalid = text.isNotBlank() && parsed == null

    HkBottomSheet(onDismissRequest = onDismiss, title = "Tariffs", subtitle = "Used to show costs in rand. Saved on this phone.") {
        HkSegmentedControl(
            segments = TariffUtilities.map { HkSegment(it, it.shortName(), it.icon()) },
            selected = utility,
            onSelect = { utility = it },
            modifier = Modifier.padding(bottom = 14.dp),
        )

        if (utility == UtilityType.PROPANE) {
            Text("Cylinder size", style = HkTheme.type.bodySmall, color = HkTheme.colors.text2)
            Row(Modifier.padding(top = 6.dp, bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TariffMath.GAS_SIZES.forEach { kg -> HkChip("$kg kg", kg == size, { gasSize = kg }, showCheckWhenSelected = false) }
            }
        }

        val (label, unit) = when (utility) {
            UtilityType.ELECTRICITY -> "Electricity rate" to "/ kWh"
            UtilityType.WATER -> "Water rate" to "/ kL"
            UtilityType.PROPANE -> "Price of a refill" to "per $size kg"
        }
        val (help, helpIcon) = when {
            invalid -> "Numbers only, e.g. ${if (utility == UtilityType.PROPANE) "329" else "2.89"}" to Info
            utility == UtilityType.ELECTRICITY -> electricityHelp(state, parsed)
            utility == UtilityType.WATER -> (if (parsed != null) "1 kL is 1 000 L, as on your municipal bill." else "Find the rate per kL on your municipal bill.") to Info
            else -> (parsed?.let { "= ${formatRate(it / size)} / kg" } ?: "What you pay to swap or refill one cylinder.") to Calc
        }
        HkTextField(
            value = text,
            onValueChange = { text = it },
            label = label,
            placeholder = if (utility == UtilityType.PROPANE) "329" else "2.89",
            unit = unit,
            message = help,
            messageIcon = helpIcon,
            status = if (invalid) HkFieldStatus.Error else HkFieldStatus.None,
            textStyle = HkFieldTextStyle.Reading,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
            visualTransformation = RandPrefix,
        )

        Row(Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HkButton("Cancel", onDismiss, Modifier.weight(1f), variant = HkButtonVariant.Ghost)
            HkButton(
                text = "Save tariff",
                onClick = {
                    // An empty field removes the tariff (electricity goes back to the top-up rate).
                    when (utility) {
                        UtilityType.ELECTRICITY -> viewModel.saveElectricity(parsed?.takeIf { state.topUpRate == null || priceText(it) != priceText(state.topUpRate?.perKwh) })
                        UtilityType.WATER -> viewModel.saveWater(parsed)
                        UtilityType.PROPANE -> viewModel.saveGas(size, parsed)
                    }
                    onSaved()
                },
                modifier = Modifier.weight(1f),
                leadingIcon = Icons.Default.Check,
                enabled = !invalid,
            )
        }
    }
}

private val Info = Icons.Default.Info
private val Calc = Icons.Default.Calculate

private fun electricityHelp(state: TariffsUiState, parsed: Double?): Pair<String, androidx.compose.ui.graphics.vector.ImageVector> {
    val t = state.topUpRate ?: return "Type the rate from your slip, or log a top-up with the amount paid." to Info
    val lastTopUp = "R${formatMeter(t.amountRand).removeSuffix(".0")} for ${formatMeter(t.unitsKwh)} kWh"
    val own = parsed != null && priceText(parsed) != priceText(t.perKwh)
    return if (own) "Your own rate. Last top-up: $lastTopUp = ${formatRate(t.perKwh)}." to Icons.Default.Edit
    else "From your last top-up: $lastTopUp." to Icons.Default.History
}
