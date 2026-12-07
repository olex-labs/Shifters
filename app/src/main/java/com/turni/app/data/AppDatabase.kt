package com.turni.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [ShiftType::class, DayEntry::class, Rotation::class], version = 2)
abstract class AppDatabase : RoomDatabase() {
    abstract fun shiftTypes(): ShiftTypeDao
    abstract fun days(): DayDao
    abstract fun rotations(): RotationDao

    companion object {
        /** v2: straordinario per giorno. */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE days ADD COLUMN extraMinutes INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "turni.db")
                .addCallback(SeedCallback)
                .addMigrations(MIGRATION_1_2)
                .build()
    }

    /** Alla prima apertura crea quattro turni di esempio, modificabili. */
    private object SeedCallback : Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            val defaults = listOf(
                ShiftType(name = "Mattina", code = "M", color = 0xFFF2B33D.toInt(), startMinute = 6 * 60, endMinute = 14 * 60),
                ShiftType(name = "Pomeriggio", code = "P", color = 0xFF3D8BF2.toInt(), startMinute = 14 * 60, endMinute = 22 * 60),
                ShiftType(name = "Notte", code = "N", color = 0xFF5B4FB8.toInt(), startMinute = 22 * 60, endMinute = 6 * 60),
                ShiftType(name = "Riposo", code = "R", color = 0xFF7BC47F.toInt(), startMinute = 0, endMinute = 0, isOff = true),
            )
            for (t in defaults) {
                db.execSQL(
                    "INSERT INTO shift_types (name, code, color, startMinute, endMinute, breakMinutes, isOff) VALUES (?, ?, ?, ?, ?, ?, ?)",
                    arrayOf<Any>(t.name, t.code, t.color, t.startMinute, t.endMinute, t.breakMinutes, if (t.isOff) 1 else 0),
                )
            }
        }
    }
}
