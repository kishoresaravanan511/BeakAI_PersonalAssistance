package com.example.taskschedulerapp.data

import android.content.Context
import android.util.Log
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [Task::class, Question::class, DsaPattern::class], version = 29, exportSchema = false)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao

    companion object {
        @Volatile
        private var Instance: AppDatabase? = null

        private val MIGRATION_27_28 = object : Migration(27, 28) {
            override fun migrate(db: SupportSQLiteDatabase) {
                addColumnIfMissing(db, "tasks", "aiAssistance", "TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_28_29 = object : Migration(28, 29) {
            override fun migrate(db: SupportSQLiteDatabase) {
                addColumnIfMissing(db, "tasks", "endHour", "INTEGER NOT NULL DEFAULT 0")
                addColumnIfMissing(db, "tasks", "endMinute", "INTEGER NOT NULL DEFAULT 0")
                addColumnIfMissing(db, "tasks", "hasEndTime", "INTEGER NOT NULL DEFAULT 1")
            }
        }

        private fun addColumnIfMissing(
            db: SupportSQLiteDatabase,
            table: String,
            column: String,
            definition: String
        ) {
            try {
                db.execSQL("ALTER TABLE $table ADD COLUMN $column $definition")
            } catch (e: Exception) {
                Log.w("AppDatabase", "Skip column $column: ${e.message}")
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            Instance?.let { return it }
            synchronized(this) {
                Instance?.let { return it }
                return try {
                    build(context)
                } catch (e: Exception) {
                    Log.e("AppDatabase", "DB open failed, rebuilding: ${e.message}", e)
                    try {
                        context.deleteDatabase("task_database")
                    } catch (_: Exception) {
                    }
                    Instance = null
                    build(context)
                }
            }
        }

        private fun build(context: Context): AppDatabase {
            val db = Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "task_database")
                .addMigrations(MIGRATION_27_28, MIGRATION_28_29)
                .fallbackToDestructiveMigration()
                .build()
            Instance = db
            return db
        }
    }
}
