package com.college.faceattendance.utils

import android.content.Context
import android.os.Environment
import com.college.faceattendance.repositories.ReportsRepository
import org.apache.poi.ss.usermodel.*
import org.apache.poi.ss.util.CellRangeAddress
import org.apache.poi.xssf.usermodel.XSSFCellStyle
import org.apache.poi.xssf.usermodel.XSSFWorkbook
import timber.log.Timber
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

/**
 * Helper class for exporting data to Excel format using Apache POI
 */
object ExcelExportHelper {
    
    /**
     * Export attendance report to Excel
     */
    @Suppress("UNUSED_PARAMETER")
    fun exportAttendanceReport(
        context: Context,
        reports: List<ReportsRepository.StudentAttendanceReport>,
        course: String,
        subject: String
    ): String? {
        return try {
            // Create workbook
            val workbook = XSSFWorkbook()
            val sheet = workbook.createSheet("Attendance Report")
            
            // Create styles
            val headerStyle = createHeaderStyle(workbook)
            val dataStyle = createDataStyle(workbook)
            val percentageStyle = createPercentageStyle(workbook)
            
            var rowNum = 0
            
            // Title Row
            val titleRow = sheet.createRow(rowNum++)
            val titleCell = titleRow.createCell(0)
            titleCell.setCellValue("Attendance Report")
            titleCell.cellStyle = createTitleStyle(workbook)
            sheet.addMergedRegion(CellRangeAddress(0, 0, 0, 7))
            
            // Info Rows
            rowNum = createInfoRows(sheet, rowNum, course, subject, workbook)
            
            // Empty row
            rowNum++
            
            // Header Row
            val headerRow = sheet.createRow(rowNum++)
            val headers = arrayOf(
                "S.No",
                "Student Name",
                "Enrollment Number",
                "Course",
                "Semester",
                "Total Classes",
                "Present",
                "Absent",
                "Attendance %"
            )
            
            headers.forEachIndexed { index, header ->
                val cell = headerRow.createCell(index)
                cell.setCellValue(header)
                cell.cellStyle = headerStyle
            }
            
            // Data Rows
            reports.forEachIndexed { index, report ->
                val row = sheet.createRow(rowNum++)
                
                // S.No
                var cellNum = 0
                row.createCell(cellNum++).apply {
                    setCellValue((index + 1).toDouble())
                    cellStyle = dataStyle
                }
                
                // Student Name
                row.createCell(cellNum++).apply {
                    setCellValue(report.studentName)
                    cellStyle = dataStyle
                }
                
                // Enrollment Number
                row.createCell(cellNum++).apply {
                    setCellValue(report.enrollmentNumber)
                    cellStyle = dataStyle
                }
                
                // Course
                row.createCell(cellNum++).apply {
                    setCellValue(report.course)
                    cellStyle = dataStyle
                }
                
                // Semester
                row.createCell(cellNum++).apply {
                    setCellValue(report.semester)
                    cellStyle = dataStyle
                }
                
                // Total Classes
                row.createCell(cellNum++).apply {
                    setCellValue(report.totalClasses.toDouble())
                    cellStyle = dataStyle
                }
                
                // Present
                row.createCell(cellNum++).apply {
                    setCellValue(report.presentCount.toDouble())
                    cellStyle = dataStyle
                }
                
                // Absent
                row.createCell(cellNum++).apply {
                    setCellValue(report.absentCount.toDouble())
                    cellStyle = dataStyle
                }
                
                // Attendance %
                row.createCell(cellNum).apply {
                    setCellValue(report.attendancePercentage / 100)
                    cellStyle = percentageStyle
                }
            }
            
            // Summary Row
            if (reports.isNotEmpty()) {
                rowNum++
                val summaryRow = sheet.createRow(rowNum++)
                summaryRow.createCell(0).apply {
                    setCellValue("Total Students: ${reports.size}")
                    cellStyle = createSummaryStyle(workbook)
                }
                sheet.addMergedRegion(CellRangeAddress(rowNum - 1, rowNum - 1, 0, 4))
                
                // Average attendance
                val avgAttendance = reports.map { it.attendancePercentage }.average()
                summaryRow.createCell(5).apply {
                    setCellValue("Average:")
                    cellStyle = createSummaryStyle(workbook)
                }
                summaryRow.createCell(8).apply {
                    setCellValue(avgAttendance / 100)
                    cellStyle = percentageStyle
                }
            }
            
            // Auto-size columns
            for (i in 0 until headers.size) {
                sheet.autoSizeColumn(i)
                sheet.setColumnWidth(i, sheet.getColumnWidth(i) + 1000)
            }
            
            // Save file
            val fileName = generateFileName("attendance_report")
            val file = saveWorkbook(workbook, fileName)
            
            workbook.close()
            
            Timber.d("Excel report exported: $file")
            file?.absolutePath
        } catch (e: Exception) {
            Timber.e(e, "Failed to export Excel report")
            null
        }
    }
    
    /**
     * Create info rows with report details
     */
    private fun createInfoRows(
        sheet: Sheet,
        startRow: Int,
        course: String,
        subject: String,
        workbook: Workbook
    ): Int {
        var rowNum = startRow
        val infoStyle = createInfoStyle(workbook)
        
        // Course info
        val courseRow = sheet.createRow(rowNum++)
        courseRow.createCell(0).apply {
            setCellValue("Course:")
            cellStyle = infoStyle
        }
        courseRow.createCell(1).apply {
            setCellValue(course)
            cellStyle = infoStyle
        }
        
        // Subject info
        val subjectRow = sheet.createRow(rowNum++)
        subjectRow.createCell(0).apply {
            setCellValue("Subject:")
            cellStyle = infoStyle
        }
        subjectRow.createCell(1).apply {
            setCellValue(subject)
            cellStyle = infoStyle
        }
        
        // Date info
        val dateRow = sheet.createRow(rowNum++)
        dateRow.createCell(0).apply {
            setCellValue("Generated On:")
            cellStyle = infoStyle
        }
        dateRow.createCell(1).apply {
            setCellValue(getCurrentDateTime())
            cellStyle = infoStyle
        }
        
        return rowNum
    }
    
    /**
     * Create title style
     */
    private fun createTitleStyle(workbook: Workbook): XSSFCellStyle {
        val style = workbook.createCellStyle() as XSSFCellStyle
        val font = workbook.createFont()
        font.bold = true
        font.fontHeightInPoints = 18
        font.color = IndexedColors.WHITE.index
        style.setFont(font)
        style.fillForegroundColor = IndexedColors.DARK_BLUE.index
        style.fillPattern = FillPatternType.SOLID_FOREGROUND
        style.alignment = HorizontalAlignment.CENTER
        style.verticalAlignment = VerticalAlignment.CENTER
        return style
    }
    
    /**
     * Create info style
     */
    private fun createInfoStyle(workbook: Workbook): XSSFCellStyle {
        val style = workbook.createCellStyle() as XSSFCellStyle
        val font = workbook.createFont()
        font.fontHeightInPoints = 11
        style.setFont(font)
        return style
    }
    
    /**
     * Create header style
     */
    private fun createHeaderStyle(workbook: Workbook): XSSFCellStyle {
        val style = workbook.createCellStyle() as XSSFCellStyle
        val font = workbook.createFont()
        font.bold = true
        font.fontHeightInPoints = 12
        font.color = IndexedColors.WHITE.index
        style.setFont(font)
        style.fillForegroundColor = IndexedColors.DARK_GREEN.index
        style.fillPattern = FillPatternType.SOLID_FOREGROUND
        style.alignment = HorizontalAlignment.CENTER
        style.verticalAlignment = VerticalAlignment.CENTER
        style.borderBottom = BorderStyle.THIN
        style.borderTop = BorderStyle.THIN
        style.borderLeft = BorderStyle.THIN
        style.borderRight = BorderStyle.THIN
        return style
    }
    
    /**
     * Create data style
     */
    private fun createDataStyle(workbook: Workbook): XSSFCellStyle {
        val style = workbook.createCellStyle() as XSSFCellStyle
        style.alignment = HorizontalAlignment.LEFT
        style.verticalAlignment = VerticalAlignment.CENTER
        style.borderBottom = BorderStyle.THIN
        style.borderTop = BorderStyle.THIN
        style.borderLeft = BorderStyle.THIN
        style.borderRight = BorderStyle.THIN
        return style
    }
    
    /**
     * Create percentage style
     */
    private fun createPercentageStyle(workbook: Workbook): XSSFCellStyle {
        val style = workbook.createCellStyle() as XSSFCellStyle
        style.dataFormat = workbook.createDataFormat().getFormat("0.00%")
        style.alignment = HorizontalAlignment.CENTER
        style.verticalAlignment = VerticalAlignment.CENTER
        style.borderBottom = BorderStyle.THIN
        style.borderTop = BorderStyle.THIN
        style.borderLeft = BorderStyle.THIN
        style.borderRight = BorderStyle.THIN
        return style
    }
    
    /**
     * Create summary style
     */
    private fun createSummaryStyle(workbook: Workbook): XSSFCellStyle {
        val style = workbook.createCellStyle() as XSSFCellStyle
        val font = workbook.createFont()
        font.bold = true
        font.fontHeightInPoints = 11
        style.setFont(font)
        style.fillForegroundColor = IndexedColors.GREY_25_PERCENT.index
        style.fillPattern = FillPatternType.SOLID_FOREGROUND
        return style
    }
    
    /**
     * Save workbook to file
     */
    private fun saveWorkbook(workbook: Workbook, fileName: String): File? {
        return try {
            // Get Documents directory
            val documentsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS)
            val appDir = File(documentsDir, "FaceAttendance/Reports")
            
            if (!appDir.exists()) {
                appDir.mkdirs()
            }
            
            val file = File(appDir, fileName)
            val outputStream = FileOutputStream(file)
            workbook.write(outputStream)
            outputStream.close()
            
            Timber.d("Excel file saved: ${file.absolutePath}")
            file
        } catch (e: Exception) {
            Timber.e(e, "Failed to save Excel file")
            null
        }
    }
    
    /**
     * Generate file name with timestamp
     */
    private fun generateFileName(prefix: String): String {
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        return "${prefix}_$timestamp.xlsx"
    }
    
    /**
     * Get current date and time
     */
    private fun getCurrentDateTime(): String {
        return SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date())
    }
}
