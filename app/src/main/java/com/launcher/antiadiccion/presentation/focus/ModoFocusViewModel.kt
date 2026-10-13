package com.launcher.antiadiccion.presentation.focus

import com.launcher.antiadiccion.R
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.launcher.antiadiccion.data.focus.ModoFocusRepository
import com.launcher.antiadiccion.data.focus.ModoFocusSnapshot
import com.launcher.antiadiccion.data.focus.ResultadoActivacionModoFocus
import com.launcher.antiadiccion.data.focus.ResultadoCargaModoFocus
import com.launcher.antiadiccion.data.focus.ResultadoOperacionModoFocus
import com.launcher.antiadiccion.domain.focus.DuracionFocus
import com.launcher.antiadiccion.domain.focus.HorarioFocus
import com.launcher.antiadiccion.domain.focus.ModoFocusConfig
import com.launcher.antiadiccion.domain.focus.PrioridadFocus
import java.io.IOException
import java.time.DayOfWeek
import java.time.LocalTime
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class ModoFocusViewModel(
    private val repository: ModoFocusRepository?,
) : ViewModel() {
    private val _uiState = MutableLiveData<ModoFocusConfigUiState>(ModoFocusConfigUiState.Loading)
    val uiState: LiveData<ModoFocusConfigUiState> = _uiState

    private var loadJob: Job? = null
    private var saveJob: Job? = null
    private var activationJob: Job? = null

    init {
        refrescar()
    }

    fun refrescar() {
        loadJob?.cancel()
        val dataRepository = repository
        if (dataRepository == null) {
            _uiState.value = ModoFocusConfigUiState.Error(
                messageResource = R.string.focus_error_not_connected,
                retryable = false,
            )
            return
        }
        _uiState.value = ModoFocusConfigUiState.Loading
        loadJob = viewModelScope.launch {
            _uiState.value = try {
                when (val result = dataRepository.cargar()) {
                    is ResultadoCargaModoFocus.Success -> result.snapshot.toUiState()
                    is ResultadoCargaModoFocus.Failure -> ModoFocusConfigUiState.Error(
                        message = result.message,
                        retryable = result.retryable,
                    )
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (failure: IOException) {
                ModoFocusConfigUiState.Error(
                    retryable = true,
                    messageResource = R.string.focus_error_load,
                )
            } catch (failure: IllegalArgumentException) {
                ModoFocusConfigUiState.Error(
                    retryable = false,
                    messageResource = R.string.focus_error_invalid_config,
                )
            }
        }
    }

    fun alternarSeleccionApp(packageName: String) {
        if (packageName.isBlank()) {
            showError(R.string.focus_error_app_id, retryable = false)
            return
        }
        val current = editableData() ?: return
        if (current.apps.none { it.packageName == packageName }) {
            showError(R.string.focus_error_app_not_eligible, retryable = false)
            return
        }
        val selected = current.config.selectedPackageNames.toMutableSet()
        if (!selected.add(packageName)) selected.remove(packageName)
        save(current, current.config.copy(selectedPackageNames = selected))
    }

    fun seleccionarDuracionManual(minutes: Int) {
        val current = editableData() ?: return
        if (minutes <= 0) {
            showError(R.string.focus_error_duration, retryable = false)
            return
        }
        val duration = DuracionFocus(minutes)
        if (duration !in current.config.availableManualDurations) {
            showError(R.string.focus_error_duration, retryable = false)
            return
        }
        save(current, current.config.copy(manualDuration = duration))
    }

    fun agregarHorario(
        daysOfWeek: Set<DayOfWeek>,
        startTime: LocalTime,
        durationMinutes: Int,
    ) {
        val current = editableData() ?: return
        if (daysOfWeek.isEmpty() || durationMinutes <= 0) {
            showError(R.string.focus_error_schedule, retryable = false)
            return
        }
        val schedule = HorarioFocus(
            id = UUID.randomUUID().toString(),
            daysOfWeek = daysOfWeek,
            startTime = startTime,
            duration = DuracionFocus(durationMinutes),
        )
        save(current, current.config.copy(schedules = current.config.schedules + schedule))
    }

    fun editarHorario(
        scheduleId: String,
        daysOfWeek: Set<DayOfWeek>,
        startTime: LocalTime,
        durationMinutes: Int,
    ) {
        val current = editableData() ?: return
        if (scheduleId.isBlank()) {
            showError(R.string.focus_error_schedule_id, retryable = false)
            return
        }
        val existing = current.config.schedules.firstOrNull { it.id == scheduleId }
        if (existing == null) {
            showError(R.string.focus_error_schedule_missing, retryable = false)
            return
        }
        if (daysOfWeek.isEmpty() || durationMinutes <= 0) {
            showError(R.string.focus_error_schedule, retryable = false)
            return
        }
        val updated = existing.copy(
            daysOfWeek = daysOfWeek,
            startTime = startTime,
            duration = DuracionFocus(durationMinutes),
        )
        save(
            current,
            current.config.copy(
                schedules = current.config.schedules.map {
                    if (it.id == scheduleId) updated else it
                },
            ),
        )
    }

    fun eliminarHorario(scheduleId: String) {
        val current = editableData() ?: return
        if (current.config.schedules.none { it.id == scheduleId }) {
            showError(R.string.focus_error_schedule_missing, retryable = false)
            return
        }
        save(
            current,
            current.config.copy(
                schedules = current.config.schedules.filterNot { it.id == scheduleId },
            ),
        )
    }

    fun seleccionarPrioridad(priority: PrioridadFocus) {
        val current = editableData() ?: return
        save(current, current.config.copy(priority = priority))
    }

    fun activarManualmente(durationMinutes: Int) {
        val current = editableData() ?: return
        if (current.config.selectedPackageNames.isEmpty()) {
            showError(R.string.focus_error_no_apps, retryable = false)
            return
        }
        if (durationMinutes <= 0) {
            showError(R.string.focus_error_duration, retryable = false)
            return
        }
        val duration = DuracionFocus(durationMinutes)
        if (duration !in current.config.availableManualDurations) {
            showError(R.string.focus_error_duration, retryable = false)
            return
        }
        val dataRepository = repository
        if (dataRepository == null) {
            showError(R.string.focus_error_activation_unavailable, retryable = false)
            return
        }
        if (activationJob?.isActive == true) return
        _uiState.value = current.copy(isActivating = true)
        activationJob = viewModelScope.launch {
            try {
                when (val result = dataRepository.activarManualmente(durationMinutes)) {
                    is ResultadoActivacionModoFocus.Success ->
                        _uiState.value = current.copy(
                            activeSession = result.session,
                            isActivating = false,
                        )
                    is ResultadoActivacionModoFocus.Failure ->
                        _uiState.value = ModoFocusConfigUiState.Error(
                            message = result.message,
                            retryable = true,
                        )
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (failure: IOException) {
                showError(R.string.focus_error_activation, retryable = true)
            } catch (failure: IllegalArgumentException) {
                showError(R.string.focus_error_invalid_session, retryable = false)
            }
        }
    }

    private fun save(current: ModoFocusConfigUiState.Data, updated: ModoFocusConfig) {
        val dataRepository = repository
        if (dataRepository == null) {
            showError(R.string.focus_error_save_unavailable, retryable = false)
            return
        }
        if (saveJob?.isActive == true) return
        _uiState.value = current.copy(isSaving = true)
        saveJob = viewModelScope.launch {
            try {
                when (val result = dataRepository.guardar(updated)) {
                    is ResultadoOperacionModoFocus.Success ->
                        _uiState.value = current.copy(config = result.config)
                    is ResultadoOperacionModoFocus.Failure ->
                        _uiState.value = ModoFocusConfigUiState.Error(
                            message = result.message,
                            retryable = true,
                        )
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (failure: IOException) {
                showError(R.string.focus_error_save, retryable = true)
            } catch (failure: IllegalArgumentException) {
                showError(R.string.focus_error_invalid_config, retryable = false)
            }
        }
    }

    private fun editableData(): ModoFocusConfigUiState.Data? {
        val current = _uiState.value as? ModoFocusConfigUiState.Data ?: return null
        if (current.isSaving || current.isActivating) return null
        return current
    }

    private fun ModoFocusSnapshot.toUiState(): ModoFocusConfigUiState.Data {
        val eligiblePackages = eligibleApps.mapTo(mutableSetOf()) { it.packageName }
        require(config.selectedPackageNames.all { it in eligiblePackages }) {
            "Selected applications must be in the eligible app catalog"
        }
        return ModoFocusConfigUiState.Data(
            config = config,
            apps = eligibleApps,
            activeSession = activeSession,
        )
    }

    private fun showError(messageResource: Int, retryable: Boolean) {
        _uiState.value = ModoFocusConfigUiState.Error(
            retryable = retryable,
            messageResource = messageResource,
        )
    }
}
