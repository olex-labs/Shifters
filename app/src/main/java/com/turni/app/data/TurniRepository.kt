package com.turni.app.data

import androidx.room.withTransaction
import com.turni.app.domain.Rotations
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.LocalDate

@Serializable
data class Backup(
    val version: Int = 1,
    val shiftTypes: List<ShiftType>,
    val days: List<DayEntry>,
    val rotations: List<Rotation>,
)

class TurniRepository(private val db: AppDatabase) {
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true }

    val shiftTypes: Flow<List<ShiftType>> = db.shiftTypes().observeAll()
    val rotations: Flow<List<Rotation>> = db.rotations().observeAll()

    fun days(from: LocalDate, to: LocalDate): Flow<List<DayEntry>> =
        db.days().observeRange(from.toEpochDay(), to.toEpochDay())

    suspend fun saveShiftType(type: ShiftType) = db.shiftTypes().upsert(type)

    /** Cancella il tipo e lo toglie dai giorni in cui era assegnato (le note restano). */
    suspend fun deleteShiftType(type: ShiftType) = db.withTransaction {
        db.days().clearType(type.id)
        db.days().pruneEmpty()
        db.shiftTypes().delete(type)
    }

    suspend fun setShift(date: LocalDate, typeId: Long?) = db.withTransaction {
        val current = db.days().get(date.toEpochDay()) ?: DayEntry(date.toEpochDay())
        save(current.copy(shiftTypeId = typeId))
    }

    suspend fun setNote(date: LocalDate, note: String) = db.withTransaction {
        val current = db.days().get(date.toEpochDay()) ?: DayEntry(date.toEpochDay())
        save(current.copy(note = note.trim()))
    }

    private suspend fun save(entry: DayEntry) {
        if (entry.shiftTypeId == null && entry.note.isEmpty()) db.days().delete(entry.epochDay)
        else db.days().upsert(entry)
    }

    suspend fun saveRotation(rotation: Rotation) = db.rotations().upsert(rotation)

    suspend fun deleteRotation(rotation: Rotation) = db.rotations().delete(rotation)

    /** Applica la rotazione per [days] giorni da [from], sovrascrivendo i turni (non le note). */
    suspend fun applyRotation(rotation: Rotation, from: LocalDate, days: Int) = db.withTransaction {
        for ((date, typeId) in Rotations.plan(Rotations.decode(rotation.steps), from, days)) {
            val current = db.days().get(date.toEpochDay()) ?: DayEntry(date.toEpochDay())
            save(current.copy(shiftTypeId = typeId))
        }
    }

    suspend fun exportJson(): String = json.encodeToString(
        Backup.serializer(),
        Backup(
            shiftTypes = db.shiftTypes().all(),
            days = db.days().all(),
            rotations = db.rotations().all(),
        ),
    )

    /** Sostituisce tutti i dati con quelli del backup. Lancia un'eccezione se il file non è valido. */
    suspend fun importJson(text: String) {
        val backup = json.decodeFromString(Backup.serializer(), text)
        db.withTransaction {
            db.days().deleteAll()
            db.rotations().deleteAll()
            db.shiftTypes().deleteAll()
            db.shiftTypes().upsertAll(backup.shiftTypes)
            db.days().upsertAll(backup.days)
            db.rotations().upsertAll(backup.rotations)
        }
    }
}
