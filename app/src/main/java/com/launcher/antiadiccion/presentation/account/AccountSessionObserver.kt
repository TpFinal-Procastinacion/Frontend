package com.launcher.antiadiccion.presentation.account

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.launcher.antiadiccion.domain.account.AccountCoordinator
import com.launcher.antiadiccion.domain.account.Sesion

/** Expone la sesión como LiveData inmutable; las respuestas llegan por postValue, nunca bloquean. */
class AccountSessionObserver(coordinator: AccountCoordinator) {
    private val _sesion = MutableLiveData(coordinator.currentSesion())
    val sesion: LiveData<Sesion> = _sesion

    private val subscription = coordinator.observeAccount { _sesion.postValue(it) }

    fun close() = subscription.cancel()
}
