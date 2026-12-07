package com.turni.app.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.turni.app.domain.ShiftMath
import kotlinx.serialization.Serializable

/** Un tipo di turno (es. Mattina 06:00-14:00). Gli orari sono minuti dalla mezzanotte. */
@Serializable
@Entity(tableName = "shift_types")
data class ShiftType(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val code: String,
    val color: Int,
    val startMinute: Int,
    val endMinute: Int,
    val breakMinutes: Int = 0,
    /** Giorno di riposo / ferie: non conta nelle ore lavorate. */
    val isOff: Boolean = false,
) {
    val workedMinutes: Int
        get() = if (isOff) 0 else ShiftMath.workedMinutes(startMinute, endMinute, breakMinutes)
}

/** Cosa c'è in un giorno: un turno (o nessuno) e una nota. La data è il giorno epoch. */
@Serializable
@Entity(tableName = "days")
data class DayEntry(
    @PrimaryKey val epochDay: Long,
    val shiftTypeId: Long? = null,
    val note: String = "",
    /** Straordinario del giorno in minuti, si somma alle ore del turno. */
    @ColumnInfo(defaultValue = "0") val extraMinutes: Int = 0,
) {
    val isEmpty: Boolean get() = shiftTypeId == null && note.isEmpty() && extraMinutes == 0
}

/** Sequenza di turni da ripetere. [steps] è salvato con Rotations.encode. */
@Serializable
@Entity(tableName = "rotations")
data class Rotation(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val steps: String,
)
