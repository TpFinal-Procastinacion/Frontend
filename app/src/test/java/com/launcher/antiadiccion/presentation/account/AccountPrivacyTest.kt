package com.launcher.antiadiccion.presentation.account

import com.launcher.antiadiccion.domain.account.CampoRegistro
import org.junit.Assert.assertFalse
import org.junit.Test

class AccountPrivacyTest {
    @Test
    fun uiStatesNeverPrintPasswordsOrPersonalData() {
        val registro = RegistroUiState(
            nombre = "Martina",
            apellido = "Gómez",
            username = "martina.g",
            correo = "martina@correo.com",
            contrasena = "clave1234",
            confirmacion = "clave1234",
            fechaNacimiento = "2010-05-20",
        ).toString()
        val login = InicioSesionUiState(correo = "martina@correo.com", contrasena = "clave1234").toString()

        for (secret in listOf("clave1234", "Martina", "Gómez", "martina@correo.com", "2010-05-20")) {
            assertFalse("RegistroUiState filtra $secret", registro.contains(secret))
            assertFalse("InicioSesionUiState filtra $secret", login.contains(secret))
        }
        assertFalse(CampoRegistro.entries.isEmpty())
    }
}
