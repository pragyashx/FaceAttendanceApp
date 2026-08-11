package com.college.faceattendance.repositories

import org.junit.Assert.assertEquals
import org.junit.Test

class RepositoryMetricsTest {
    @Test
    fun calculatesStudentAttendanceStatsForPresentAndAbsentMarks() {
        val presentStats = StudentRepository.calculateAttendanceStats(10, 8, increment = true)
        assertEquals(11, presentStats.totalClasses)
        assertEquals(9, presentStats.attendedClasses)
        assertEquals(81.81818181818181, presentStats.percentage, 0.0001)

        val absentStats = StudentRepository.calculateAttendanceStats(10, 8, increment = false)
        assertEquals(11, absentStats.totalClasses)
        assertEquals(8, absentStats.attendedClasses)
        assertEquals(72.72727272727273, absentStats.percentage, 0.0001)
    }

    @Test
    fun calculatesUniquePresentStudentsAndClampsAbsentCount() {
        val stats = AttendanceRepository.calculateTodayStats(2, setOf("one", "two", "three"))

        assertEquals(2, stats.totalStudents)
        assertEquals(2, stats.presentCount)
        assertEquals(0, stats.absentCount)
        assertEquals(100.0, stats.attendancePercentage, 0.0)
    }

    @Test
    fun handlesEmptyReportTotals() {
        assertEquals(0.0, ReportsRepository.calculateAttendancePercentage(0, 0), 0.0)
        assertEquals(75.0, ReportsRepository.calculateAttendancePercentage(3, 4), 0.0)
    }
}
