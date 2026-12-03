package de.yanneckreiss.mlkittutorial.ui.camera

import de.yanneckreiss.mlkittutorial.entry.data.local.UtilityType
import de.yanneckreiss.mlkittutorial.home.formatMeter
import de.yanneckreiss.mlkittutorial.manual.MeterDirection
import de.yanneckreiss.mlkittutorial.manual.PreviousReading
import de.yanneckreiss.mlkittutorial.manual.senseCheck
import de.yanneckreiss.mlkittutorial.manual.sinceWhen
import de.yanneckreiss.mlkittutorial.ui.components.DigitLook
import de.yanneckreiss.mlkittutorial.ui.components.HkFieldStatus
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.math.abs

/** Scanner panel states (prototype `#scanE`, `#scanW`, `#eScan`). */
enum class ScanPhase { Scanning, Found, Nothing }

/**
 * What the camera agrees on. [digits] holds the characters of the reading ('.' included);
 * [unsureIndex] is the digit the recent frames disagreed about most, if any.
 */
data class ScanResult(val digits: List<Char>, val unsureIndex: Int?) {
    val text: String get() = digits.joinToString("")
}

/**
 * ML Kit's text recognizer gives no per-digit confidence, so the scanner reads the meter a few
 * times (one frame a second) and trusts what the frames agree on. A digit that some frames read
 * differently is the "unsure" one the prototype highlights.
 */
object ScanConsensus {
    /** Frames considered. */
    const val WINDOW = 5
    /** Frames that must read the same number before it's shown. */
    const val AGREE = 2
    /** Seconds without a number before "Can't find a reading". */
    const val NOTHING_AFTER_MS = 8_000L

    /** "03745.6" → "3745.6", "0.5" stays, "" for anything that isn't a reading. */
    fun normalise(raw: String): String {
        val t = raw.trim().replace(',', '.')
        if (t.isEmpty() || t.toDoubleOrNull() == null || t.count { it == '.' } > 1) return ""
        val trimmed = t.trimStart('0')
        return when {
            trimmed.isEmpty() -> "0"
            trimmed.startsWith('.') -> "0$trimmed"
            else -> trimmed
        }
    }

    /** Consensus of the most recent [reads] (oldest first), or null while they don't agree yet. */
    fun result(reads: List<String>): ScanResult? {
        val recent = reads.map(::normalise).filter { it.isNotEmpty() }.takeLast(WINDOW)
        if (recent.isEmpty()) return null
        val best = recent.groupingBy { it }.eachCount().maxWith(compareBy<Map.Entry<String, Int>> { it.value }.thenBy { recent.lastIndexOf(it.key) })
        if (best.value < AGREE) return null
        val winner = best.key
        // Same shape (length, decimal point) but a different number: count disagreements per digit.
        val rivals = recent.filter { it != winner && it.length == winner.length && it.indexOf('.') == winner.indexOf('.') }
        val misses = winner.indices.filter { winner[it] != '.' }.associateWith { i -> rivals.count { it[i] != winner[i] } }
        val unsure = misses.filterValues { it > 0 }.maxByOrNull { it.value }?.key
        return ScanResult(winner.toList(), unsure)
    }
}

/** The found reading plus the person's corrections. */
data class DigitEdits(
    val original: List<Char>,
    val unsureIndex: Int?,
    val edits: Map<Int, Char> = emptyMap(),
    val editing: Int? = null,
) {
    val digits: List<Char> get() = original.mapIndexed { i, c -> edits[i] ?: c }
    val text: String get() = digits.joinToString("")
    val value: Double? get() = text.toDoubleOrNull()
    /** Once a digit has been touched the "?" goes: the person has checked the reading. */
    val touched: Boolean get() = edits.isNotEmpty() || editing != null

    fun look(i: Int): DigitLook = when {
        editing == i -> DigitLook.Editing
        edits[i] != null && edits[i] != original[i] -> DigitLook.Edited
        !touched && unsureIndex == i -> DigitLook.Unsure
        else -> DigitLook.Normal
    }

    fun startEditing(i: Int): DigitEdits = if (original.getOrNull(i)?.isDigit() == true) copy(editing = i) else this
    fun set(n: Int): DigitEdits = editing?.let { copy(edits = edits + (it to ('0' + n)), editing = null) } ?: this

    val caption: String
        get() = when {
            !touched && unsureIndex != null -> "Not sure about one digit. Tap it to change."
            touched -> "Digit checked. Tap any digit to change it."
            else -> "Tap any digit to change it."
        }
}

/** The line under the digits: "since yesterday · +11.2 kWh · normal". */
data class ScanCheck(val ok: Boolean, val since: String, val text: String)

/**
 * The scanner's sense check uses the same rules as typing a reading ([senseCheck]) and says it
 * in the prototype's short form.
 */
internal fun scanCheck(
    value: Double,
    utility: UtilityType,
    previous: PreviousReading?,
    direction: MeterDirection,
    perDay: Double?,
    today: LocalDate,
    zone: TimeZone,
): ScanCheck {
    val unit = utility.defaultUnit
    previous ?: return ScanCheck(true, "first reading", "Nothing to compare yet")
    val full = senseCheck(plain(value), utility, previous, direction, perDay, today, today, zone)
    val delta = value - previous.value
    val since = "since ${sinceWhen(previous.date, today)}"
    val used = formatMeter(abs(delta))
    val text = when {
        full.status != HkFieldStatus.Warning && delta == 0.0 -> "No change"
        direction == MeterDirection.Up && delta < 0 -> "Lower than last · check digits"
        direction == MeterDirection.Down && delta > 0 -> "Higher than last · top-up?"
        full.status == HkFieldStatus.Warning -> "${sign(delta, direction)}$used $unit · far above normal"
        direction == MeterDirection.Down -> "$used $unit used · normal"
        else -> "${sign(delta, direction)}$used $unit · normal"
    }
    return ScanCheck(full.status != HkFieldStatus.Warning, since, text)
}

private fun sign(delta: Double, direction: MeterDirection) =
    if (direction == MeterDirection.Down) "" else if (delta >= 0) "+" else "−"

private fun plain(v: Double): String = v.toBigDecimal().stripTrailingZeros().toPlainString()

/** Top pill label for the model in use (prototype: "7-SEGMENT MODEL"). */
internal fun modelPillLabel(modelId: String): String = when (modelId) {
    "DIGITAL_SEGMENT_OCR" -> "7-SEGMENT"
    "SLASHED_ZERO_OCR" -> "SLASHED-ZERO"
    else -> "ML KIT"
} + " MODEL"
