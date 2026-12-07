package com.turni.app.data

import androidx.room.withTransaction
import com.turni.app.domain.Rotations
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.LocalDate

@Serializable
data class Backup(
    val version: Int = 2,
    val shiftTypes: List<ShiftType>,
    val days: List<DayEntry>,
    val rotations: List<Rotation>,
)

/**
 * Accesso ai dati. [onChange] viene chiamato dopo ogni modifica che tocca il calendario
 * (serve ad aggiornare il widget e i promemoria).
 */
class TurniRepository(
    private val db: AppDatabase,
    private val onChange: suspend () -> Unit = {},
) {
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true }

    val shiftTypes: Flow<List<ShiftType>> = db.shiftTypes().observeAll()
    val rotations: Flow<List<Rotation>> = db.rotations().observeAll()

    fun days(from: LocalDate, to: LocalDate): Flow<List<DayEntry>> =
        db.days().observeRange(from.toEpochDay(), to.toEpochDay())

    suspend fun allShiftTypes(): List<ShiftType> = db.shiftTypes().all()

    /** I giorni da [from] a [to] compresi, anche quelli vuoti, con il loro turno. */
    suspend fun schedule(from: LocalDate, to: LocalDate): List<Pair<LocalDate, DayEntry?>> {
        val entries = db.days().range(from.toEpochDay(), to.toEpochDay()).associateBy { it.epochDay }
        return generateSequence(from) { it.plusDays(1) }
            .takeWhile { !it.isAfter(to) }
            .map { it to entries[it.toEpochDay()] }
            .toList()
    }

    suspend fun saveShiftType(type: ShiftType) {
        db.shiftTypes().upsert(type)
        onChange()
    }

    /** Cancella il tipo e lo toglie dai giorni in cui era assegnato (le note restano). */
    suspend fun deleteShiftType(type: ShiftType) {
        db.withTransaction {
            db.days().clearType(type.id)
            db.days().pruneEmpty()
            db.shiftTypes().delete(type)
        }
        onChange()
    }

    suspend fun setShift(date: LocalDate, typeId: Long?) = updateDay(date) { it.copy(shiftTypeId = typeId) }

    /** Salva tutto il giorno insieme (dal riquadro del giorno). */
    suspend fun setDay(date: LocalDate, typeId: Long?, note: String, extraMinutes: Int) =
        updateDay(date) { it.copy(shiftTypeId = typeId, note = note.trim(), extraMinutes = extraMinutes) }

    private suspend fun updateDay(date: LocalDate, change: (DayEntry) -> DayEntry) {
        db.withTransaction {
            val current = db.days().get(date.toEpochDay()) ?: DayEntry(date.toEpochDay())
            save(change(current))
        }
        onChange()
    }

    private suspend fun save(entry: DayEntry) {
        if (entry.isEmpty) db.days().delete(entry.epochDay)
        else db.days().upsert(entry)
    }

    suspend fun saveRotation(rotation: Rotation) = db.rotations().upsert(rotation)

    suspend fun deleteRotation(rotation: Rotation) = db.rotations().delete(rotation)

    /** Applica la rotazione per [days] giorni da [from], sovrascrivendo i turni (non note e straordinari). */
    suspend fun applyRotation(rotation: Rotation, from: LocalDate, days: Int) {
        db.withTransaction {
            for ((date, typeId) in Rotations.plan(Rotations.decode(rotation.steps), from, days)) {
                val current = db.days().get(date.toEpochDay()) ?: DayEntry(date.toEpochDay())
                save(current.copy(shiftTypeId = typeId))
            }
        }
        onChange()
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
        onChange()
    }
}
