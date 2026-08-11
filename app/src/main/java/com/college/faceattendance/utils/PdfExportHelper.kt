package com.college.faceattendance.utils

import android.content.Context
import android.os.Environment
import com.college.faceattendance.repositories.ReportsRepository
import com.itextpdf.kernel.colors.ColorConstants
import com.itextpdf.kernel.colors.DeviceRgb
import com.itextpdf.kernel.pdf.PdfDocument
import com.itextpdf.kernel.pdf.PdfWriter
import com.itextpdf.layout.Document
import com.itextpdf.layout.borders.Border
import com.itextpdf.layout.borders.SolidBorder
import com.itextpdf.layout.element.Cell
import com.itextpdf.layout.element.Paragraph
import com.itextpdf.layout.element.Table
import com.itextpdf.layout.properties.HorizontalAlignment
import com.itextpdf.layout.properties.TextAlignment
import com.itextpdf.layout.properties.UnitValue
import timber.log.Timber
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

/**
 * Helper class for exporting data to PDF format using iText7
 */
object PdfExportHelper {
    
    // Colors
    private val PRIMARY_COLOR = DeviceRgb(103, 58, 183) // Purple
    private val SUCCESS_COLOR = DeviceRgb(76, 175, 80) // Green
    private val ERROR_COLOR = DeviceRgb(244, 67, 54) // Red
    private val HEADER_BG_COLOR = DeviceRgb(63, 81, 181) // Dark Blue
    private val LIGHT_GRAY = DeviceRgb(240, 240, 240)
    
    /**
     * Export attendance report to PDF
     */
    @Suppress("UNUSED_PARAMETER")
    fun exportAttendanceReport(
        context: Context,
        reports: List<ReportsRepository.StudentAttendanceReport>,
        summary: ReportsRepository.AttendanceSummary,
        course: String,
        subject: String
    ): String? {
        return try {
            val fileName = generateFileName("attendance_report")
            val file = createFile(fileName)
            
            if (file == null) {
                Timber.e("Failed to create PDF file")
                return null
            }
            
            val pdfWriter = PdfWriter(FileOutputStream(file))
            val pdfDocument = PdfDocument(pdfWriter)
            val document = Document(pdfDocument)
            
            // Title
            addTitle(document, "Attendance Report")
            
            // Report Info
            addReportInfo(document, course, subject)
            
            // Summary Section
            addSummarySection(document, summary)
            
            // Student Table
            addStudentTable(document, reports)
            
            // Footer
            addFooter(document)
            
            document.close()
            
            Timber.d("PDF report exported: ${file.absolutePath}")
            file.absolutePath
        } catch (e: Exception) {
            Timber.e(e, "Failed to export PDF report")
            null
        }
    }
    
    /**
     * Add title to document
     */
    private fun addTitle(document: Document, title: String) {
        val titleParagraph = Paragraph(title)
            .setFontSize(24f)
            .setBold()
            .setFontColor(PRIMARY_COLOR)
            .setTextAlignment(TextAlignment.CENTER)
            .setMarginBottom(20f)
        
        document.add(titleParagraph)
    }
    
    /**
     * Add report information
     */
    private fun addReportInfo(document: Document, course: String, subject: String) {
        val infoTable = Table(UnitValue.createPercentArray(floatArrayOf(30f, 70f)))
            .useAllAvailableWidth()
            .setMarginBottom(15f)
        
        // Course
        infoTable.addCell(
            Cell().add(Paragraph("Course:").setBold())
                .setBorder(Border.NO_BORDER)
        )
        infoTable.addCell(
            Cell().add(Paragraph(course))
                .setBorder(Border.NO_BORDER)
        )
        
        // Subject
        infoTable.addCell(
            Cell().add(Paragraph("Subject:").setBold())
                .setBorder(Border.NO_BORDER)
        )
        infoTable.addCell(
            Cell().add(Paragraph(subject))
                .setBorder(Border.NO_BORDER)
        )
        
        // Generated On
        infoTable.addCell(
            Cell().add(Paragraph("Generated On:").setBold())
                .setBorder(Border.NO_BORDER)
        )
        infoTable.addCell(
            Cell().add(Paragraph(getCurrentDateTime()))
                .setBorder(Border.NO_BORDER)
        )
        
        document.add(infoTable)
    }
    
    /**
     * Add summary section
     */
    private fun addSummarySection(document: Document, summary: ReportsRepository.AttendanceSummary) {
        // Summary Title
        val summaryTitle = Paragraph("Summary")
            .setFontSize(16f)
            .setBold()
            .setMarginTop(10f)
            .setMarginBottom(10f)
        
        document.add(summaryTitle)
        
        // Summary Cards
        val summaryTable = Table(UnitValue.createPercentArray(floatArrayOf(25f, 25f, 25f, 25f)))
            .useAllAvailableWidth()
            .setMarginBottom(20f)
        
        // Total Students Card
        summaryTable.addCell(
            createSummaryCard("Total Students", summary.totalStudents.toString(), PRIMARY_COLOR)
        )
        
        // Present Card
        summaryTable.addCell(
            createSummaryCard("Present", summary.presentCount.toString(), SUCCESS_COLOR)
        )
        
        // Absent Card
        summaryTable.addCell(
            createSummaryCard("Absent", summary.absentCount.toString(), ERROR_COLOR)
        )
        
        // Attendance % Card
        summaryTable.addCell(
            createSummaryCard("Attendance %", String.format("%.2f%%", summary.attendancePercentage), PRIMARY_COLOR)
        )
        
        document.add(summaryTable)
    }
    
    /**
     * Create summary card
     */
    private fun createSummaryCard(label: String, value: String, color: DeviceRgb): Cell {
        val cell = Cell()
            .setBackgroundColor(LIGHT_GRAY)
            .setPadding(10f)
            .setTextAlignment(TextAlignment.CENTER)
        
        val labelParagraph = Paragraph(label)
            .setFontSize(10f)
            .setFontColor(ColorConstants.DARK_GRAY)
            .setMarginBottom(5f)
        
        val valueParagraph = Paragraph(value)
            .setFontSize(18f)
            .setBold()
            .setFontColor(color)
        
        cell.add(labelParagraph)
        cell.add(valueParagraph)
        
        return cell
    }
    
    /**
     * Add student table
     */
    private fun addStudentTable(document: Document, reports: List<ReportsRepository.StudentAttendanceReport>) {
        // Table Title
        val tableTitle = Paragraph("Student-wise Attendance")
            .setFontSize(16f)
            .setBold()
            .setMarginBottom(10f)
        
        document.add(tableTitle)
        
        // Create table
        val table = Table(UnitValue.createPercentArray(
            floatArrayOf(8f, 20f, 15f, 15f, 10f, 10f, 10f, 12f)
        ))
            .useAllAvailableWidth()
            .setMarginBottom(20f)
        
        // Headers
        val headers = arrayOf("S.No", "Name", "Enrollment", "Course", "Semester", "Total", "Present", "Attendance %")
        
        headers.forEach { header ->
            table.addHeaderCell(
                Cell()
                    .add(Paragraph(header).setBold().setFontColor(ColorConstants.WHITE))
                    .setBackgroundColor(HEADER_BG_COLOR)
                    .setTextAlignment(TextAlignment.CENTER)
                    .setPadding(8f)
            )
        }
        
        // Data rows
        reports.forEachIndexed { index, report ->
            // S.No
            table.addCell(
                createDataCell((index + 1).toString(), TextAlignment.CENTER)
            )
            
            // Name
            table.addCell(
                createDataCell(report.studentName, TextAlignment.LEFT)
            )
            
            // Enrollment
            table.addCell(
                createDataCell(report.enrollmentNumber, TextAlignment.CENTER)
            )
            
            // Course
            table.addCell(
                createDataCell(report.course, TextAlignment.CENTER)
            )
            
            // Semester
            table.addCell(
                createDataCell(report.semester, TextAlignment.CENTER)
            )
            
            // Total Classes
            table.addCell(
                createDataCell(report.totalClasses.toString(), TextAlignment.CENTER)
            )
            
            // Present
            table.addCell(
                createDataCell(report.presentCount.toString(), TextAlignment.CENTER)
            )
            
            // Attendance %
            val percentage = String.format("%.2f%%", report.attendancePercentage)
            val color = when {
                report.attendancePercentage >= 75.0 -> SUCCESS_COLOR
                report.attendancePercentage >= 50.0 -> DeviceRgb(255, 152, 0) // Orange
                else -> ERROR_COLOR
            }
            
            table.addCell(
                createDataCell(percentage, TextAlignment.CENTER, color)
            )
        }
        
        // Summary row
        if (reports.isNotEmpty()) {
            val avgAttendance = reports.map { it.attendancePercentage }.average()
            
            // Total students
            table.addCell(
                Cell(1, 7)
                    .add(Paragraph("Total Students: ${reports.size}").setBold())
                    .setBackgroundColor(LIGHT_GRAY)
                    .setPadding(8f)
            )
            
            // Average attendance
            table.addCell(
                Cell()
                    .add(Paragraph(String.format("%.2f%%", avgAttendance)).setBold())
                    .setBackgroundColor(LIGHT_GRAY)
                    .setTextAlignment(TextAlignment.CENTER)
                    .setPadding(8f)
            )
        }
        
        document.add(table)
    }
    
    /**
     * Create data cell
     */
    private fun createDataCell(
        text: String,
        alignment: TextAlignment,
        fontColor: DeviceRgb? = null
    ): Cell {
        val paragraph = Paragraph(text).setFontSize(9f)
        
        if (fontColor != null) {
            paragraph.setFontColor(fontColor).setBold()
        }
        
        return Cell()
            .add(paragraph)
            .setTextAlignment(alignment)
            .setPadding(5f)
            .setBorder(SolidBorder(ColorConstants.LIGHT_GRAY, 0.5f))
    }
    
    /**
     * Add footer
     */
    private fun addFooter(document: Document) {
        val footer = Paragraph("Generated by Face Attendance App")
            .setFontSize(8f)
            .setFontColor(ColorConstants.GRAY)
            .setTextAlignment(TextAlignment.CENTER)
            .setMarginTop(20f)
        
        document.add(footer)
    }
    
    /**
     * Create file
     */
    private fun createFile(fileName: String): File? {
        return try {
            val documentsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS)
            val appDir = File(documentsDir, "FaceAttendance/Reports")
            
            if (!appDir.exists()) {
                appDir.mkdirs()
            }
            
            File(appDir, fileName)
        } catch (e: Exception) {
            Timber.e(e, "Failed to create file")
            null
        }
    }
    
    /**
     * Generate file name with timestamp
     */
    private fun generateFileName(prefix: String): String {
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        return "${prefix}_$timestamp.pdf"
    }
    
    /**
     * Get current date and time
     */
    private fun getCurrentDateTime(): String {
        return SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date())
    }
}
