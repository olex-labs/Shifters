package com.turni.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface ShiftTypeDao {
    @Query("SELECT * FROM shift_types ORDER BY isOff, startMinute, name")
    fun observeAll(): Flow<List<ShiftType>>

    @Query("SELECT * FROM shift_types")
    suspend fun all(): List<ShiftType>

    @Upsert
    suspend fun upsert(type: ShiftType)

    @Upsert
    suspend fun upsertAll(types: List<ShiftType>)

    @Delete
    suspend fun delete(type: ShiftType)

    @Query("DELETE FROM shift_types")
    suspend fun deleteAll()
}

@Dao
interface DayDao {
    @Query("SELECT * FROM days WHERE epochDay BETWEEN :from AND :to")
    fun observeRange(from: Long, to: Long): Flow<List<DayEntry>>

    @Query("SELECT * FROM days WHERE epochDay BETWEEN :from AND :to ORDER BY epochDay")
    suspend fun range(from: Long, to: Long): List<DayEntry>

    @Query("SELECT * FROM days WHERE epochDay = :epochDay")
    suspend fun get(epochDay: Long): DayEntry?

    @Query("SELECT * FROM days")
    suspend fun all(): List<DayEntry>

    @Upsert
    suspend fun upsert(entry: DayEntry)

    @Upsert
    suspend fun upsertAll(entries: List<DayEntry>)

    @Query("DELETE FROM days WHERE epochDay = :epochDay")
    suspend fun delete(epochDay: Long)

    @Query("UPDATE days SET shiftTypeId = NULL WHERE shiftTypeId = :typeId")
    suspend fun clearType(typeId: Long)

    @Query("DELETE FROM days WHERE shiftTypeId IS NULL AND note = '' AND extraMinutes = 0")
    suspend fun pruneEmpty()

    @Query("DELETE FROM days")
    suspend fun deleteAll()
}

@Dao
interface RotationDao {
    @Query("SELECT * FROM rotations ORDER BY name")
    fun observeAll(): Flow<List<Rotation>>

    @Query("SELECT * FROM rotations")
    suspend fun all(): List<Rotation>

    @Upsert
    suspend fun upsert(rotation: Rotation)

    @Upsert
    suspend fun upsertAll(rotations: List<Rotation>)

    @Delete
    suspend fun delete(rotation: Rotation)

    @Query("DELETE FROM rotations")
    suspend fun deleteAll()
}
