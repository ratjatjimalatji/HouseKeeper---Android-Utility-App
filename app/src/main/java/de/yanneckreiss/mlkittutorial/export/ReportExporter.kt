package de.yanneckreiss.mlkittutorial.export

import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import de.yanneckreiss.mlkittutorial.entry.data.local.Entry
import de.yanneckreiss.mlkittutorial.entry.data.local.UtilityType
import de.yanneckreiss.mlkittutorial.reports.domain.util.DailyUsage
import de.yanneckreiss.mlkittutorial.reports.domain.util.DayKind
import kotlinx.datetime.LocalDate
import java.io.File
import java.util.Locale

enum class ExportFormat { Pdf, Csv }

/** One reading in an export, with the change since the reading before it. */
data class ExportRow(val date: LocalDate, val reading: Double, val change: Double?)

/** Everything an export of one utility and one month shows (prototype `#export`). */
data class ReportExport(
    val utility: UtilityType,
    /** "November 2026". */
    val period: String,
    val rows: List<ExportRow>,
    /** Month (or month-end estimate) use; null without enough data. */
    val monthUse: Double?,
    val monthUseIsEstimate: Boolean,
    val averagePerDay: Double?,
    val daily: DailyUsage,
) {
    val fileStem: String
        get() = "housekeeper-${utility.name.lowercase()}-${period.lowercase().replace(' ', '-')}"
}

/**
 * Builds and shares Reports exports: a PDF report (period, totals, daily chart, reading list) or
 * the readings as CSV. Household name, "logged by" and share links need households and the backend
 * (spec §5, S3 links), so they aren't in the file yet rather than being made up.
 */
object ReportExporter {

    /** Readings of [utility] dated in [year]-[month], oldest first, each with its change since the previous reading. */
    fun rowsFor(entries: List<Entry>, utility: UtilityType, year: Int, month: Int): List<ExportRow> {
        val dated = entries
            .filter { it.detectedUtilityType == utility }
            .mapNotNull { e -> runCatching { LocalDate.parse(e.date) }.getOrNull()?.let { it to e.meterReading } }
            .sortedBy { it.first }
        return dated.mapIndexedNotNull { i, (date, reading) ->
            if (date.year != year || date.monthNumber != month) return@mapIndexedNotNull null
            ExportRow(date, reading, dated.getOrNull(i - 1)?.let { reading - it.second })
        }
    }

    /** CSV: one row per reading (prototype: "One row per reading: date, value, unit"). */
    fun csv(export: ReportExport): String = buildString {
        append("date,reading,change_since_previous,unit\n")
        export.rows.forEach { r ->
            append(r.date).append(',')
            append(num(r.reading)).append(',')
            append(r.change?.let(::num) ?: "").append(',')
            append(export.utility.defaultUnit).append('\n')
        }
    }

    fun share(context: Context, export: ReportExport, format: ExportFormat) {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val (file, mime) = when (format) {
            ExportFormat.Csv -> File(dir, "${export.fileStem}.csv").apply { writeText(csv(export)) } to "text/csv"
            ExportFormat.Pdf -> File(dir, "${export.fileStem}.pdf").also { writePdf(export, it) } to "application/pdf"
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "${export.utility.displayName} · ${export.period}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, "Share ${export.utility.displayName} report").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    // A4 at 72 dpi.
    private const val PAGE_W = 595
    private const val PAGE_H = 842
    private const val MARGIN = 48f

    private fun writePdf(export: ReportExport, file: File) {
        val unit = export.utility.defaultUnit
        val doc = PdfDocument()
        val title = Paint().apply { textSize = 20f; typeface = Typeface.DEFAULT_BOLD; isAntiAlias = true }
        val body = Paint().apply { textSize = 11f; isAntiAlias = true }
        val muted = Paint(body).apply { color = 0xFF5B6470.toInt() }
        val bold = Paint(body).apply { typeface = Typeface.DEFAULT_BOLD }
        val line = Paint().apply { color = 0xFFDDE1E6.toInt(); strokeWidth = 1f }
        val bar = Paint().apply { color = 0xFF9AA3AD.toInt() }
        val anomaly = Paint().apply { color = 0xFFD9534F.toInt() }
        val projected = Paint().apply { color = 0xFFDDE1E6.toInt() }

        var pageNo = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNo).create())
        var c = page.canvas
        var y = MARGIN + 10f

        c.drawText("${export.utility.displayName} report", MARGIN, y, title); y += 20f
        c.drawText("${export.period} · ${export.rows.size} reading${if (export.rows.size == 1) "" else "s"}", MARGIN, y, muted); y += 30f

        val use = export.monthUse?.let { "${num(it)} $unit${if (export.monthUseIsEstimate) " (estimate)" else ""}" } ?: "Not enough data"
        val avg = export.averagePerDay?.let { "${num(it)} $unit a day" } ?: "—"
        c.drawText("Month use", MARGIN, y, muted); c.drawText("Average", MARGIN + 250f, y, muted); y += 16f
        c.drawText(use, MARGIN, y, bold); c.drawText(avg, MARGIN + 250f, y, bold); y += 30f

        // Daily chart: one bar per day; grey measured, red unusual, light ahead.
        val days = export.daily.days
        val max = days.mapNotNull { it.value }.maxOrNull()
        if (max != null && max > 0) {
            c.drawText("Daily $unit", MARGIN, y, muted); y += 8f
            val h = 110f
            val w = (PAGE_W - 2 * MARGIN) / days.size
            days.forEachIndexed { i, d ->
                val v = d.value ?: return@forEachIndexed
                val top = y + h - (v / max * h).toFloat()
                val p = when (d.kind) { DayKind.Anomaly -> anomaly; DayKind.Projected -> projected; else -> bar }
                c.drawRect(MARGIN + i * w + 1f, top, MARGIN + (i + 1) * w - 1f, y + h, p)
            }
            y += h
            c.drawLine(MARGIN, y, PAGE_W - MARGIN, y, line); y += 14f
            c.drawText("01", MARGIN, y, muted)
            c.drawText(days.size.toString(), PAGE_W - MARGIN - 12f, y, muted)
            y += 30f
        }

        fun header() {
            c.drawText("Date", MARGIN, y, bold)
            c.drawText("Reading", MARGIN + 160f, y, bold)
            c.drawText("Change", MARGIN + 320f, y, bold)
            y += 8f; c.drawLine(MARGIN, y, PAGE_W - MARGIN, y, line); y += 16f
        }
        c.drawText("Readings", MARGIN, y, title.apply { textSize = 14f }); y += 22f
        header()
        if (export.rows.isEmpty()) c.drawText("No readings in ${export.period}.", MARGIN, y, muted)
        export.rows.forEach { r ->
            if (y > PAGE_H - MARGIN) {
                doc.finishPage(page)
                page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, ++pageNo).create())
                c = page.canvas
                y = MARGIN + 10f
                header()
            }
            c.drawText(r.date.toString(), MARGIN, y, body)
            c.drawText("${num(r.reading)} $unit", MARGIN + 160f, y, body)
            c.drawText(r.change?.let { "${if (it >= 0) "+" else ""}${num(it)}" } ?: "—", MARGIN + 320f, y, body)
            y += 18f
        }
        doc.finishPage(page)
        file.outputStream().use { doc.writeTo(it) }
        doc.close()
    }

    private fun num(v: Double): String = String.format(Locale.US, "%.1f", v)
}
