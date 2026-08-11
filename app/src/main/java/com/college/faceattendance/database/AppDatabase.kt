package com.college.faceattendance.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.college.faceattendance.database.dao.AttendanceDao
import com.college.faceattendance.database.dao.PendingAttendanceDao
import com.college.faceattendance.database.dao.StudentDao
import com.college.faceattendance.database.entities.AttendanceEntity
import com.college.faceattendance.database.entities.PendingAttendanceEntity
import com.college.faceattendance.database.entities.StudentEntity

@Database(
    entities = [StudentEntity::class, AttendanceEntity::class, PendingAttendanceEntity::class],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun studentDao(): StudentDao
    abstract fun attendanceDao(): AttendanceDao
    abstract fun pendingAttendanceDao(): PendingAttendanceDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "face_attendance.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { instance = it }
            }
        }

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "ALTER TABLE pending_attendance ADD COLUMN attempts INTEGER NOT NULL DEFAULT 0"
                )
                database.execSQL(
                    "ALTER TABLE pending_attendance ADD COLUMN lastError TEXT NOT NULL DEFAULT ''"
                )
            }
        }
    }
}
