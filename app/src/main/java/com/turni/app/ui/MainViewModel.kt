package com.turni.app.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.turni.app.TurniApp
import com.turni.app.data.DayEntry
import com.turni.app.data.Rotation
import com.turni.app.data.ShiftType
import com.turni.app.domain.CalendarMath
import com.turni.app.domain.MonthStats
import com.turni.app.domain.ShiftInfo
import com.turni.app.domain.Stats
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = (app as TurniApp).repository

    val shiftTypes: StateFlow<List<ShiftType>> =
        repo.shiftTypes.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val rotations: StateFlow<List<Rotation>> =
        repo.rotations.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _month = MutableStateFlow(YearMonth.now())
    val month: StateFlow<YearMonth> = _month.asStateFlow()

    /** Giorni visibili nella griglia del mese, indicizzati per data. */
    val gridDays: StateFlow<Map<LocalDate, DayEntry>> = _month
        .flatMapLatest { ym ->
            val grid = CalendarMath.grid(ym)
            repo.days(grid.first(), grid.last())
        }
        .map { list -> list.associateBy { LocalDate.ofEpochDay(it.epochDay) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    val monthStats: StateFlow<MonthStats> = combine(_month, gridDays, shiftTypes) { ym, days, types ->
        val infos = types.associate { it.id to ShiftInfo(it.workedMinutes, it.isOff) }
        val assigned = days.filterKeys { YearMonth.from(it) == ym }.values.mapNotNull { it.shiftTypeId }
        Stats.compute(assigned, infos)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MonthStats(0, 0, emptyMap()))

    fun previousMonth() { _month.update { it.minusMonths(1) } }
    fun nextMonth() { _month.update { it.plusMonths(1) } }
    fun goToToday() { _month.value = YearMonth.now() }

    fun setShift(date: LocalDate, typeId: Long?) = viewModelScope.launch { repo.setShift(date, typeId) }
    fun setNote(date: LocalDate, note: String) = viewModelScope.launch { repo.setNote(date, note) }

    fun saveShiftType(type: ShiftType) = viewModelScope.launch { repo.saveShiftType(type) }
    fun deleteShiftType(type: ShiftType) = viewModelScope.launch { repo.deleteShiftType(type) }

    fun saveRotation(rotation: Rotation) = viewModelScope.launch { repo.saveRotation(rotation) }
    fun deleteRotation(rotation: Rotation) = viewModelScope.launch { repo.deleteRotation(rotation) }
    fun applyRotation(rotation: Rotation, from: LocalDate, days: Int) = viewModelScope.launch {
        repo.applyRotation(rotation, from, days)
        _month.value = YearMonth.from(from)
    }

    fun exportTo(uri: Uri, onDone: (Boolean) -> Unit) = viewModelScope.launch {
        val ok = runCatching {
            val text = repo.exportJson()
            withContext(Dispatchers.IO) {
                getApplication<Application>().contentResolver.openOutputStream(uri, "wt")!!.use {
                    it.write(text.toByteArray())
                }
            }
        }.isSuccess
        onDone(ok)
    }

    fun importFrom(uri: Uri, onDone: (Boolean) -> Unit) = viewModelScope.launch {
        val ok = runCatching {
            val text = withContext(Dispatchers.IO) {
                getApplication<Application>().contentResolver.openInputStream(uri)!!.use {
                    it.readBytes().decodeToString()
                }
            }
            repo.importJson(text)
        }.isSuccess
        onDone(ok)
    }
}
