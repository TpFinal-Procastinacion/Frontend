package com.launcher.antiadiccion.domain.settings

import com.launcher.antiadiccion.domain.usage.LimiteDiario

data class PreferenciasUsuario(
    val notificationsEnabled: Boolean = false,
    val remindersEnabled: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.Light,
)

enum class ThemeMode {
    Light,
    Dark,
}

enum class Preferencia {
    Notifications,
    Reminders,
    Theme,
}

sealed interface PreferenciaValor {
    data class Enabled(val value: Boolean) : PreferenciaValor
    data class Theme(val value: ThemeMode) : PreferenciaValor
}

fun PreferenciasUsuario.actualizada(
    preference: Preferencia,
    value: PreferenciaValor,
): PreferenciasUsuario = when {
    preference == Preferencia.Notifications && value is PreferenciaValor.Enabled ->
        copy(notificationsEnabled = value.value)
    preference == Preferencia.Reminders && value is PreferenciaValor.Enabled ->
        copy(remindersEnabled = value.value)
    preference == Preferencia.Theme && value is PreferenciaValor.Theme ->
        copy(themeMode = value.value)
    else -> error("The value does not match the preference $preference")
}

data class AppConLimite(
    val packageName: String,
    val displayName: String,
    val dailyLimit: LimiteDiario,
    val sliderPosition: Float,
    val limitLabel: String,
) {
    init {
        require(packageName.isNotBlank())
        require(displayName.isNotBlank())
        require(sliderPosition.isFinite() && sliderPosition in 0f..1f)
        require(limitLabel.isNotBlank())
    }
}
