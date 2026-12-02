package de.yanneckreiss.mlkittutorial.manual

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.yanneckreiss.mlkittutorial.entry.data.local.UtilityType
import de.yanneckreiss.mlkittutorial.home.formatMeter
import de.yanneckreiss.mlkittutorial.ui.components.HkAppBar
import de.yanneckreiss.mlkittutorial.ui.components.HkBanner
import de.yanneckreiss.mlkittutorial.ui.components.HkBannerTone
import de.yanneckreiss.mlkittutorial.ui.components.HkButton
import de.yanneckreiss.mlkittutorial.ui.components.HkButtonSize
import de.yanneckreiss.mlkittutorial.ui.components.HkButtonVariant
import de.yanneckreiss.mlkittutorial.ui.components.HkCard
import de.yanneckreiss.mlkittutorial.ui.components.HkFieldStatus
import de.yanneckreiss.mlkittutorial.ui.components.HkIconBadge
import de.yanneckreiss.mlkittutorial.ui.components.HkIconTone
import de.yanneckreiss.mlkittutorial.ui.components.HkListRow
import de.yanneckreiss.mlkittutorial.ui.components.HkReadingField
import de.yanneckreiss.mlkittutorial.ui.components.HkSegment
import de.yanneckreiss.mlkittutorial.ui.components.HkSegmentedControl
import de.yanneckreiss.mlkittutorial.ui.components.HkSkeleton
import de.yanneckreiss.mlkittutorial.ui.components.icon
import de.yanneckreiss.mlkittutorial.ui.theme.HkTheme
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.todayIn

/**
 * Type a reading (prototype `#manual`, progress 2.7): utility switch, reading field with live
 * sense checks, When (now, or a time you pick), and Save. [onSaved] closes the screen and
 * offers UNDO. "Keep a photo" waits for photo storage (2.11).
 */
@Composable
fun ManualEntryScreen(
    onNavigateBack: () -> Unit,
    onSaved: (id: Int, utility: UtilityType, value: Double) -> Unit,
    viewModel: ManualEntryViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val saving by viewModel.saving.collectAsStateWithLifecycle()
    val saveFailed by viewModel.saveFailed.collectAsStateWithLifecycle()
    ManualEntryContent(
        state = state,
        prefill = viewModel.prefill,
        saving = saving,
        saveFailed = saveFailed,
        onNavigateBack = onNavigateBack,
        onSelectUtility = viewModel::selectUtility,
        onSave = { value, at, zone -> viewModel.save(value, at, zone, onSaved) },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ManualEntryContent(
    state: ManualEntryUiState,
    prefill: String,
    saving: Boolean,
    saveFailed: Boolean,
    onNavigateBack: () -> Unit,
    onSelectUtility: (UtilityType) -> Unit,
    onSave: (value: Double, atMillis: Long, zone: TimeZone) -> Unit,
) {
    val zone = remember { TimeZone.currentSystemDefault() }
    val nowMillis = remember(state) { Clock.System.now().toEpochMilliseconds() }
    val today = remember(state) { Clock.System.todayIn(zone) }

    var text by rememberSaveable { mutableStateOf(prefill) }
    var atMillis by rememberSaveable { mutableStateOf<Long?>(null) }
    var pickDate by rememberSaveable { mutableStateOf(false) }
    var pickTimeOn by rememberSaveable { mutableStateOf<String?>(null) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }

    val at = atMillis ?: nowMillis
    val atDay = Instant.fromEpochMilliseconds(at).toLocalDateTime(zone).date
    val previous = previousReading(state.readings, at, zone)
    val check = if (state.loading) null else senseCheck(text, state.utility, previous, state.direction, state.perDay, atDay, today, zone)
    val unit = state.utility.defaultUnit

    Column(
        Modifier
            .fillMaxSize()
            .background(HkTheme.colors.bg)
            .imePadding(),
    ) {
        HkAppBar("Type a reading", onBack = onNavigateBack)
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
        ) {
            HkSegmentedControl(
                segments = ManualUtilities.map { HkSegment(it, it.displayName, it.icon(), enabled = !saving) },
                selected = state.utility,
                onSelect = { if (it != state.utility) { text = ""; onSelectUtility(it) } },
            )
            HkReadingField(
                value = text,
                onValueChange = { text = it },
                label = "${state.utility.displayName} reading",
                unit = unit,
                modifier = Modifier
                    .padding(top = 16.dp)
                    .focusRequester(focus),
                placeholder = previous?.let { formatMeter(it.value) } ?: "0.0",
                message = check?.message,
                messageIcon = check?.let { messageIcon(it, previous != null) },
                status = check?.status ?: HkFieldStatus.None,
                enabled = !saving,
                keyboardActions = KeyboardActions(onDone = {
                    val v = parseReading(text)
                    if (check?.canSave == true && v != null && !saving) onSave(v, atMillis ?: Clock.System.now().toEpochMilliseconds(), zone)
                }),
            )
            if (state.loading) HkSkeleton(220.dp, 12.dp, Modifier.padding(top = 8.dp))

            HkCard(Modifier.padding(top = 16.dp), contentPadding = PaddingValues(0.dp)) {
                HkListRow(
                    title = "When",
                    supportingText = whenCaption(atMillis, nowMillis, today, zone),
                    leading = { HkIconBadge(Icons.Default.Schedule, HkIconTone.Neutral) },
                    trailing = {
                        HkButton(
                            text = "Change",
                            onClick = { pickDate = true },
                            variant = HkButtonVariant.Ghost,
                            enabled = !saving,
                        )
                    },
                )
            }

            if (saveFailed) {
                HkBanner(
                    "Couldn't save the reading. Your phone may be low on storage. Try again.",
                    HkBannerTone.Danger,
                    modifier = Modifier.padding(top = 16.dp),
                )
            }

            HkButton(
                text = if (check?.saveAnyway == true) "Save anyway" else "Save reading",
                onClick = {
                    parseReading(text)?.let { onSave(it, atMillis ?: Clock.System.now().toEpochMilliseconds(), zone) }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 20.dp),
                size = HkButtonSize.Large,
                leadingIcon = Icons.Default.Check,
                enabled = check?.canSave == true,
                loading = saving,
                loadingText = "Saving…",
            )
        }
    }

    if (pickDate) {
        val initial = Instant.fromEpochMilliseconds(at).toLocalDateTime(zone).date
        // The M3 date picker works in UTC midnights.
        val dateState = rememberDatePickerState(
            initialSelectedDateMillis = LocalDateTime(initial.year, initial.monthNumber, initial.dayOfMonth, 0, 0)
                .toInstant(TimeZone.UTC).toEpochMilliseconds(),
        )
        DatePickerDialog(
            onDismissRequest = { pickDate = false },
            confirmButton = {
                HkButton("Next", onClick = {
                    dateState.selectedDateMillis?.let {
                        pickTimeOn = Instant.fromEpochMilliseconds(it).toLocalDateTime(TimeZone.UTC).date.toString()
                    }
                    pickDate = false
                }, variant = HkButtonVariant.Ghost)
            },
            dismissButton = { HkButton("Cancel", onClick = { pickDate = false }, variant = HkButtonVariant.Ghost) },
        ) {
            DatePicker(
                state = dateState,
                title = { Text("When was the reading?", Modifier.padding(start = 24.dp, top = 16.dp), style = HkTheme.type.body, color = HkTheme.colors.text2) },
                dateValidator = { utcMillis -> Instant.fromEpochMilliseconds(utcMillis).toLocalDateTime(TimeZone.UTC).date <= today },
                showModeToggle = false,
            )
        }
    }

    pickTimeOn?.let { dayText ->
        val day = LocalDate.parse(dayText)
        val current = Instant.fromEpochMilliseconds(at).toLocalDateTime(zone)
        val timeState = rememberTimePickerState(initialHour = current.hour, initialMinute = current.minute, is24Hour = true)
        AlertDialog(
            onDismissRequest = { pickTimeOn = null },
            confirmButton = {
                HkButton("Done", onClick = {
                    atMillis = pickedMillis(day, timeState.hour, timeState.minute, zone, Clock.System.now().toEpochMilliseconds())
                    pickTimeOn = null
                }, variant = HkButtonVariant.Ghost)
            },
            dismissButton = { HkButton("Cancel", onClick = { pickTimeOn = null }, variant = HkButtonVariant.Ghost) },
            title = { Text("What time?", style = HkTheme.type.title) },
            text = { TimePicker(state = timeState) },
            containerColor = HkTheme.colors.surface,
        )
    }
}

/** The chosen moment, or null ("Now") when it is in the future or within a minute of now. */
internal fun pickedMillis(day: LocalDate, hour: Int, minute: Int, zone: TimeZone, nowMillis: Long): Long? {
    val millis = LocalDateTime(day.year, day.monthNumber, day.dayOfMonth, hour, minute).toInstant(zone).toEpochMilliseconds()
    return millis.takeIf { nowMillis - it >= 60_000 }
}

private fun messageIcon(check: ManualCheck, hasPrevious: Boolean) = when (check.status) {
    HkFieldStatus.Error -> Icons.Default.Error
    HkFieldStatus.Warning -> Icons.Default.Warning
    HkFieldStatus.Success -> Icons.Default.CheckCircle
    HkFieldStatus.None -> if (hasPrevious) Icons.Default.History else null
}
