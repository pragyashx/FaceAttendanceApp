package com.college.faceattendance.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.college.faceattendance.database.entities.StudentEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface StudentDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(students: List<StudentEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(student: StudentEntity)

    @Query("SELECT * FROM students ORDER BY name COLLATE NOCASE ASC")
    suspend fun getAll(): List<StudentEntity>

    @Query("SELECT * FROM students ORDER BY name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<StudentEntity>>

    @Query("SELECT * FROM students WHERE id = :studentId LIMIT 1")
    suspend fun findById(studentId: String): StudentEntity?

    @Query("SELECT * FROM students WHERE enrollmentNumber = :enrollmentNumber LIMIT 1")
    suspend fun findByEnrollment(enrollmentNumber: String): StudentEntity?

    @Query("SELECT * FROM students WHERE course = :course AND semester = :semester AND faceEnrolled = 1 ORDER BY name COLLATE NOCASE ASC")
    suspend fun getEnrolledByCourseAndSemester(course: String, semester: String): List<StudentEntity>

    @Query("DELETE FROM students")
    suspend fun deleteAll()
}
