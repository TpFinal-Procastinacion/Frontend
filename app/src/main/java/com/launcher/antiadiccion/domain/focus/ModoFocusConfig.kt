package com.launcher.antiadiccion.domain.focus

data class ModoFocusConfig(
    val selectedPackageNames: Set<String>,
    val manualDuration: DuracionFocus,
    val availableManualDurations: List<DuracionFocus>,
    val schedules: List<HorarioFocus>,
    val priority: PrioridadFocus = PrioridadFocus.Focus,
) {
    init {
        require(selectedPackageNames.none(String::isBlank)) {
            "selected package names must not be blank"
        }
        require(schedules.map(HorarioFocus::id).distinct().size == schedules.size) {
            "schedule ids must be unique"
        }
        require(availableManualDurations.distinct().size == availableManualDurations.size) {
            "available manual durations must be unique"
        }
        require(
            availableManualDurations.isEmpty() ||
                manualDuration in availableManualDurations,
        ) {
            "manual duration must be available"
        }
    }
}
