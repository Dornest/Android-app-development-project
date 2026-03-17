package com.sunsafe.app.util

import android.content.Context
import android.content.Intent
import android.os.Environment
import androidx.core.content.FileProvider
import com.itextpdf.text.*
import com.itextpdf.text.pdf.*
import com.sunsafe.app.domain.model.DailyExposureSummary
import com.sunsafe.app.domain.model.ExposureSession
import com.sunsafe.app.domain.model.UserPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Generates PDF reports of UV exposure history using iText 5.
 *
 * PDF CONTENTS:
 * 1. Cover page with app branding and user skin profile
 * 2. Summary statistics table (total sessions, total exposure, avg UV)
 * 3. Daily summary table (last 30 days)
 * 4. Detailed session log
 *
 * OUTPUT:
 * - Saved to app's external files directory (no READ_EXTERNAL_STORAGE needed on API 29+)
 * - Shared via FileProvider using ACTION_SEND intent
 */
@Singleton
class PdfReportGenerator @Inject constructor(
    @ApplicationContext private val context: Context
) {
    // ---- Fonts & Colors ----
    private val titleFont = Font(Font.FontFamily.HELVETICA, 22f, Font.BOLD, BaseColor(255, 152, 0))
    private val headerFont = Font(Font.FontFamily.HELVETICA, 14f, Font.BOLD, BaseColor.WHITE)
    private val subHeaderFont = Font(Font.FontFamily.HELVETICA, 12f, Font.BOLD, BaseColor(50, 50, 50))
    private val bodyFont = Font(Font.FontFamily.HELVETICA, 10f, Font.NORMAL, BaseColor.DARK_GRAY)
    private val smallFont = Font(Font.FontFamily.HELVETICA, 8f, Font.ITALIC, BaseColor.GRAY)

    private val primaryColor = BaseColor(255, 152, 0)    // Orange
    private val headerBg = BaseColor(255, 152, 0)
    private val altRowBg = BaseColor(255, 243, 224)      // Light orange tint
    private val tableHeaderBg = BaseColor(230, 81, 0)    // Dark orange

    /**
     * Generate a PDF report and return the output File.
     *
     * @param sessions     All exposure sessions to include
     * @param dailySummaries Aggregated daily summaries for the summary table
     * @param preferences  User profile (skin type, SPF, etc.)
     * @return The generated PDF File
     */
    fun generateReport(
        sessions: List<ExposureSession>,
        dailySummaries: List<DailyExposureSummary>,
        preferences: UserPreferences
    ): File {
        val reportsDir = File(
            context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS),
            "SunSafe_Reports"
        ).also { it.mkdirs() }

        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val file = File(reportsDir, "SunSafe_Report_$timestamp.pdf")

        val document = Document(PageSize.A4, 40f, 40f, 60f, 60f)
        val writer = PdfWriter.getInstance(document, FileOutputStream(file))

        // Add page numbers via page event
        writer.pageEvent = PageNumberEvent()

        document.open()

        // ---- Cover / Header Section ----
        addHeader(document, preferences)

        // ---- Summary Statistics ----
        addSummarySection(document, sessions, dailySummaries)

        // ---- Daily Summary Table ----
        if (dailySummaries.isNotEmpty()) {
            addDailySummaryTable(document, dailySummaries)
        }

        // ---- Detailed Session Log ----
        if (sessions.isNotEmpty()) {
            addSessionLogTable(document, sessions)
        }

        document.close()
        return file
    }

    private fun addHeader(document: Document, preferences: UserPreferences) {
        // Orange header bar
        val headerTable = PdfPTable(1).apply {
            widthPercentage = 100f
            spacingAfter = 20f
        }
        val headerCell = PdfPCell().apply {
            backgroundColor = headerBg
            border = Rectangle.NO_BORDER
            paddingTop = 16f
            paddingBottom = 16f
            paddingLeft = 10f
        }
        headerCell.addElement(Paragraph("SunSafe", titleFont))
        headerCell.addElement(
            Paragraph(
                "UV Exposure Report  |  Generated: ${SimpleDateFormat("MMMM dd, yyyy", Locale.getDefault()).format(Date())}",
                Font(Font.FontFamily.HELVETICA, 10f, Font.NORMAL, BaseColor.WHITE)
            )
        )
        headerTable.addCell(headerCell)
        document.add(headerTable)

        // User Profile
        val profilePara = Paragraph().apply {
            add(Chunk("User Profile:  ", subHeaderFont))
            add(Chunk("Skin Type: ${preferences.skinType.label} (${preferences.skinType.description})  |  ", bodyFont))
            add(Chunk("SPF Factor: ${if (preferences.spfFactor == 1.0) "No sunscreen" else "SPF ${preferences.spfFactor.toInt()}"}", bodyFont))
        }
        document.add(profilePara)
        document.add(Chunk.NEWLINE)
    }

    private fun addSummarySection(
        document: Document,
        sessions: List<ExposureSession>,
        dailySummaries: List<DailyExposureSummary>
    ) {
        document.add(Paragraph("Summary Statistics", subHeaderFont).apply { spacingBefore = 10f; spacingAfter = 8f })

        val totalMinutes = sessions.sumOf { it.durationMinutes }
        val avgUv = if (sessions.isNotEmpty()) sessions.map { it.uvIndex }.average() else 0.0
        val maxUv = sessions.maxOfOrNull { it.uvIndex } ?: 0.0
        val activeDays = dailySummaries.size

        val table = PdfPTable(4).apply {
            widthPercentage = 100f
            spacingAfter = 20f
            setWidths(floatArrayOf(1f, 1f, 1f, 1f))
        }

        addSummaryCell(table, "Total Sessions", sessions.size.toString())
        addSummaryCell(table, "Total Exposure", "${totalMinutes} min")
        addSummaryCell(table, "Avg UV Index", "%.1f".format(avgUv))
        addSummaryCell(table, "Peak UV", "%.1f".format(maxUv))
        addSummaryCell(table, "Active Days", activeDays.toString())
        addSummaryCell(table, "Auto Tracked", sessions.count { it.isAutoTracked }.toString())
        addSummaryCell(table, "Manual Logged", sessions.count { !it.isAutoTracked }.toString())
        addSummaryCell(table, "Avg Min/Day", if (activeDays > 0) "${totalMinutes / activeDays}" else "0")

        document.add(table)
    }

    private fun addSummaryCell(table: PdfPTable, label: String, value: String) {
        val cell = PdfPCell().apply {
            border = Rectangle.BOX
            borderColor = BaseColor.LIGHT_GRAY
            backgroundColor = altRowBg
            paddingTop = 10f
            paddingBottom = 10f
            paddingLeft = 8f
            horizontalAlignment = Element.ALIGN_CENTER
        }
        cell.addElement(Paragraph(value, Font(Font.FontFamily.HELVETICA, 16f, Font.BOLD, primaryColor)).apply {
            alignment = Element.ALIGN_CENTER
        })
        cell.addElement(Paragraph(label, smallFont).apply { alignment = Element.ALIGN_CENTER })
        table.addCell(cell)
    }

    private fun addDailySummaryTable(document: Document, summaries: List<DailyExposureSummary>) {
        document.add(Paragraph("Daily Exposure Summary (Last ${summaries.size} Days)", subHeaderFont).apply {
            spacingBefore = 10f; spacingAfter = 8f
        })

        val table = PdfPTable(5).apply {
            widthPercentage = 100f
            spacingAfter = 20f
            setWidths(floatArrayOf(2f, 1.5f, 1.5f, 1.5f, 1f))
        }

        // Table headers
        listOf("Date", "Total Exposure", "Avg UV Index", "Peak UV", "Sessions").forEach { header ->
            table.addCell(PdfPCell(Phrase(header, headerFont)).apply {
                backgroundColor = tableHeaderBg
                border = Rectangle.NO_BORDER
                paddingTop = 8f; paddingBottom = 8f; paddingLeft = 6f
                horizontalAlignment = Element.ALIGN_CENTER
            })
        }

        // Table rows
        summaries.forEachIndexed { index, summary ->
            val bg = if (index % 2 == 0) BaseColor.WHITE else altRowBg
            addTableRow(table, bg,
                summary.date,
                "${summary.totalMinutes} min",
                "%.1f".format(summary.avgUvIndex),
                "%.1f".format(summary.maxUvIndex),
                summary.sessionCount.toString()
            )
        }

        document.add(table)
    }

    private fun addSessionLogTable(document: Document, sessions: List<ExposureSession>) {
        // New page for detailed log
        document.newPage()
        document.add(Paragraph("Detailed Session Log", subHeaderFont).apply {
            spacingBefore = 10f; spacingAfter = 8f
        })

        val df = SimpleDateFormat("MM/dd HH:mm", Locale.getDefault())
        val table = PdfPTable(5).apply {
            widthPercentage = 100f
            setWidths(floatArrayOf(2f, 2f, 1.5f, 1.5f, 1.5f))
        }

        // Headers
        listOf("Date", "Start Time", "Duration", "UV Index", "Type").forEach { header ->
            table.addCell(PdfPCell(Phrase(header, headerFont)).apply {
                backgroundColor = tableHeaderBg
                border = Rectangle.NO_BORDER
                paddingTop = 8f; paddingBottom = 8f; paddingLeft = 6f
                horizontalAlignment = Element.ALIGN_CENTER
            })
        }

        // Rows (limit to 200 most recent for PDF size)
        sessions.take(200).forEachIndexed { index, session ->
            val bg = if (index % 2 == 0) BaseColor.WHITE else altRowBg
            addTableRow(table, bg,
                SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(session.startTime)),
                df.format(Date(session.startTime)),
                "${session.durationMinutes} min",
                "%.1f".format(session.uvIndex),
                if (session.isAutoTracked) "Auto" else "Manual"
            )
        }

        document.add(table)

        if (sessions.size > 200) {
            document.add(Paragraph(
                "* Showing 200 of ${sessions.size} sessions. Export raw data for complete history.",
                smallFont
            ).apply { spacingBefore = 6f })
        }
    }

    private fun addTableRow(table: PdfPTable, bg: BaseColor, vararg values: String) {
        values.forEach { value ->
            table.addCell(PdfPCell(Phrase(value, bodyFont)).apply {
                backgroundColor = bg
                border = Rectangle.BOX
                borderColor = BaseColor.LIGHT_GRAY
                paddingTop = 6f; paddingBottom = 6f; paddingLeft = 6f
            })
        }
    }

    /**
     * Share the generated PDF via Android's share sheet.
     * Uses FileProvider to grant temporary read access to the file.
     */
    fun shareReport(file: File): Intent {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        return Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "SunSafe UV Exposure Report")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    /** iText page event to add page numbers at the bottom of each page. */
    private inner class PageNumberEvent : PdfPageEventHelper() {
        override fun onEndPage(writer: PdfWriter, document: Document) {
            val cb = writer.directContent
            val phrase = Phrase(
                "SunSafe  |  Page ${writer.pageNumber}",
                Font(Font.FontFamily.HELVETICA, 8f, Font.ITALIC, BaseColor.GRAY)
            )
            ColumnText.showTextAligned(
                cb, Element.ALIGN_CENTER, phrase,
                (document.left() + document.right()) / 2,
                document.bottom() - 15f,
                0f
            )
        }
    }
}
