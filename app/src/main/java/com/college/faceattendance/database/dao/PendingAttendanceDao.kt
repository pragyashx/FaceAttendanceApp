package com.college.faceattendance.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.college.faceattendance.database.entities.PendingAttendanceEntity

@Dao
interface PendingAttendanceDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(operation: PendingAttendanceEntity)

    @Query("SELECT * FROM pending_attendance ORDER BY queuedAt ASC")
    suspend fun getAll(): List<PendingAttendanceEntity>

    @Delete
    suspend fun delete(operation: PendingAttendanceEntity)

    @Query("UPDATE pending_attendance SET attempts = :attempts, lastError = :lastError WHERE id = :id")
    suspend fun recordFailure(id: String, attempts: Int, lastError: String)

    @Query("SELECT COUNT(*) FROM pending_attendance")
    suspend fun count(): Int
}
