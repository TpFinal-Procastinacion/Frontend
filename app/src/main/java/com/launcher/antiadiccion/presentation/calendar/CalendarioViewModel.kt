package com.launcher.antiadiccion.presentation.calendar

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.launcher.antiadiccion.data.calendar.CalendarioRepository
import com.launcher.antiadiccion.data.calendar.ResultadoCargaCalendario
import com.launcher.antiadiccion.data.calendar.ResultadoToggleCalendario
import com.launcher.antiadiccion.domain.calendar.IdentidadTareaCalendario
import com.launcher.antiadiccion.domain.calendar.SemanaCalendario
import java.time.LocalDate
import kotlinx.coroutines.launch

class CalendarioViewModel(
    private val repository: CalendarioRepository,
    private val todayProvider: () -> LocalDate = LocalDate::now,
) : ViewModel() {
    private val _uiState = MutableLiveData<CalendarioUiState>(CalendarioUiState.Loading)
    val uiState: LiveData<CalendarioUiState> = _uiState

    private var semana: SemanaCalendario? = null

    init {
        refrescar()
    }

    fun seleccionarDia(fecha: LocalDate) {
        val currentWeek = semana ?: return
        if (fecha !in currentWeek.dias) return
        publishSelectedDay(currentWeek, fecha)
    }

    fun alternarHecha(identidad: IdentidadTareaCalendario) {
        val currentWeek = semana ?: return
        if (currentWeek.tareas.none { it.identidad == identidad }) return

        viewModelScope.launch {
            when (val result = repository.alternarHecha(identidad)) {
                is ResultadoToggleCalendario.Saved -> {
                    val updatedWeek = currentWeek.copy(
                        tareas = currentWeek.tareas.map { task ->
                            if (task.identidad == identidad) {
                                task.copy(isCompleted = result.isCompleted)
                            } else {
                                task
                            }
                        },
                    )
                    semana = updatedWeek
                    val selectedDate = when (val state = _uiState.value) {
                        is CalendarioUiState.ConDatos -> state.diaSeleccionado
                        is CalendarioUiState.Vacio -> state.diaSeleccionado
                        else -> todayProvider()
                    }
                    publishSelectedDay(updatedWeek, selectedDate)
                }
                ResultadoToggleCalendario.Error -> _uiState.value = CalendarioUiState.Error
            }
        }
    }

    fun refrescar() {
        val today = todayProvider()
        _uiState.value = CalendarioUiState.Loading
        viewModelScope.launch {
            when (val result = repository.cargarSemana(today)) {
                is ResultadoCargaCalendario.Success -> {
                    semana = result.semana
                    publishSelectedDay(result.semana, today)
                }
                ResultadoCargaCalendario.MissingPermission -> {
                    semana = null
                    _uiState.value = CalendarioUiState.SinPermiso
                }
                ResultadoCargaCalendario.Error -> _uiState.value = CalendarioUiState.Error
            }
        }
    }

    private fun publishSelectedDay(
        week: SemanaCalendario,
        date: LocalDate,
    ) {
        val dayTasks = week.tareas.filter { it.startTime.atZone(java.time.ZoneId.systemDefault()).toLocalDate() == date }
        _uiState.value = if (dayTasks.isEmpty()) {
            CalendarioUiState.Vacio(week, date)
        } else {
            CalendarioUiState.ConDatos(week, date, dayTasks)
        }
    }
}
