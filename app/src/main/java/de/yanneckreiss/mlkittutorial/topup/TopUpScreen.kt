package de.yanneckreiss.mlkittutorial.topup

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.yanneckreiss.mlkittutorial.home.formatMeter
import de.yanneckreiss.mlkittutorial.topup.data.TopUp
import de.yanneckreiss.mlkittutorial.ui.components.HkAppBar
import de.yanneckreiss.mlkittutorial.ui.components.HkBadge
import de.yanneckreiss.mlkittutorial.ui.components.HkBadgeTone
import de.yanneckreiss.mlkittutorial.ui.components.HkBanner
import de.yanneckreiss.mlkittutorial.ui.components.HkBannerTone
import de.yanneckreiss.mlkittutorial.ui.components.HkButton
import de.yanneckreiss.mlkittutorial.ui.components.HkButtonSize
import de.yanneckreiss.mlkittutorial.ui.components.HkCard
import de.yanneckreiss.mlkittutorial.ui.components.HkFieldStatus
import de.yanneckreiss.mlkittutorial.ui.components.HkFieldTextStyle
import de.yanneckreiss.mlkittutorial.ui.components.HkReadingField
import de.yanneckreiss.mlkittutorial.ui.components.HkSkeleton
import de.yanneckreiss.mlkittutorial.ui.components.HkTextField
import de.yanneckreiss.mlkittutorial.ui.theme.HkTheme

/**
 * Log a top-up (prototype `#topup`, progress 2.9): amount paid (optional), units received,
 * a live "after this top-up" preview, and Save. [onSaved] closes the screen and offers UNDO.
 */
@Composable
fun TopUpScreen(
    onNavigateBack: () -> Unit,
    onSaved: (TopUp) -> Unit,
    viewModel: TopUpViewModel = hiltViewModel(),
) {
    val ctx by viewModel.context.collectAsStateWithLifecycle()
    val saving by viewModel.saving.collectAsStateWithLifecycle()
    TopUpContent(ctx, saving, onNavigateBack) { units, amount -> viewModel.save(units, amount, onSaved) }
}

@Composable
internal fun TopUpContent(
    ctx: TopUpContext,
    saving: Boolean,
    onNavigateBack: () -> Unit,
    onSave: (units: Double, amount: Double?) -> Unit,
) {
    var amount by rememberSaveable { mutableStateOf("") }
    var units by rememberSaveable { mutableStateOf("") }
    val unitsMsg = unitsError(units)
    val amountMsg = amountError(amount)
    val savable = savableUnits(units, amount)

    Column(
        Modifier
            .fillMaxSize()
            .background(HkTheme.colors.bg)
            .imePadding(),
    ) {
        HkAppBar("Log a top-up", onBack = onNavigateBack)
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
        ) {
            HkBanner(
                "Logging a top-up stops it looking like negative usage, and updates your run-out date.",
                HkBannerTone.Info,
            )
            HkTextField(
                value = amount,
                onValueChange = { amount = it },
                label = "Amount paid (optional)",
                modifier = Modifier.padding(top = 16.dp),
                placeholder = "350",
                message = amountMsg,
                status = if (amountMsg != null) HkFieldStatus.Error else HkFieldStatus.None,
                textStyle = HkFieldTextStyle.Reading,
                enabled = !saving,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                visualTransformation = RandPrefix,
            )
            HkReadingField(
                value = units,
                onValueChange = { units = it },
                label = "Units received",
                unit = "kWh",
                modifier = Modifier.padding(top = 14.dp),
                placeholder = "120.0",
                message = unitsMsg ?: ctx.lastTopUp,
                messageIcon = if (unitsMsg == null && ctx.lastTopUp != null) Icons.Default.History else null,
                status = if (unitsMsg != null) HkFieldStatus.Error else HkFieldStatus.None,
                enabled = !saving,
            )
            HkCard(Modifier.padding(top = 16.dp)) {
                if (ctx.loading) {
                    HkSkeleton(110.dp, 11.dp)
                    HkSkeleton(160.dp, 22.dp, Modifier.padding(top = 8.dp))
                } else {
                    PreviewBody(topUpPreview(ctx.outlook, savable, parseAmount(amount)))
                }
            }
            HkButton(
                text = "Save top-up",
                onClick = { savable?.let { onSave(it, parseAmount(amount)?.takeIf { a -> !a.isNaN() }) } },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 20.dp),
                size = HkButtonSize.Large,
                leadingIcon = Icons.Default.Check,
                enabled = savable != null,
                loading = saving,
                loadingText = "Saving…",
            )
        }
    }
}

@Composable
private fun PreviewBody(p: TopUpPreview) {
    val tokens = HkTheme.colors
    Column(Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
        when (p) {
            is TopUpPreview.Now -> {
                Text("NOW", style = HkTheme.type.label, color = tokens.text2)
                Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(kwh(p.left), style = HkTheme.type.numberLarge, color = tokens.text)
                    Text("· about ${formatMeter(p.days)} days", style = HkTheme.type.caption, color = tokens.text2, modifier = Modifier.padding(bottom = 3.dp))
                }
            }
            is TopUpPreview.After -> {
                Text("AFTER THIS TOP-UP", style = HkTheme.type.label, color = tokens.text2)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(kwh(p.left), style = HkTheme.type.numberLarge, color = tokens.text)
                    HkBadge("~${formatMeter(p.days)} days", HkBadgeTone.Success, icon = Icons.Default.Schedule)
                }
                Text(
                    listOfNotNull(p.perKwh?.let(::perKwhText), "Your run-out date updates.").joinToString(" · "),
                    style = HkTheme.type.caption,
                    color = tokens.text2,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            is TopUpPreview.NoEstimate -> {
                Text("AFTER THIS TOP-UP", style = HkTheme.type.label, color = tokens.text2)
                Text(
                    noEstimateText(p),
                    style = HkTheme.type.caption,
                    color = tokens.text2,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun kwh(v: Double): AnnotatedString = buildAnnotatedString {
    append(formatMeter(v))
    withStyle(SpanStyle(fontSize = 12.sp, color = HkTheme.colors.text2)) { append(" kWh") }
}

/** Shows "R " before the amount (prototype prefix) without putting it in the value. */
internal object RandPrefix : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        if (text.isEmpty()) return TransformedText(text, OffsetMapping.Identity)
        return TransformedText(
            AnnotatedString("R ") + text,
            object : OffsetMapping {
                override fun originalToTransformed(offset: Int) = offset + 2
                override fun transformedToOriginal(offset: Int) = (offset - 2).coerceIn(0, text.length)
            },
        )
    }
}
