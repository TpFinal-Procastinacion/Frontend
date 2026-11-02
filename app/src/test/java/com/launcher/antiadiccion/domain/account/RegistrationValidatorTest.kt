package com.launcher.antiadiccion.domain.account

import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class RegistrationValidatorTest {
    private val today = LocalDate.of(2026, 11, 2)
    private val clock = Clock.fixed(Instant.parse("2026-11-02T12:00:00Z"), ZoneOffset.UTC)

    private fun valid() = RegistrationForm(
        "Martina", "Gómez", "martina.g", Genero.FEMENINO, "AR", LocalDate.of(2010, 5, 20),
        "martina@correo.com", "clave1234", "clave1234",
    )

    @Test
    fun acceptsAValidFormFromAnyEmailProvider() {
        assertTrue(RegistrationValidator.validar(valid(), clock).isEmpty())
        assertTrue(
            RegistrationValidator.validar(valid().copy(correo = "x@escuela.edu.ar"), clock).isEmpty(),
        )
    }

    @Test
    fun reportsEveryEmptyRequiredField() {
        val empty = RegistrationForm("", " ", "", null, "", null, "", "", "")
        val errors = RegistrationValidator.validar(empty, clock)

        assertEquals(CampoRegistro.entries.toSet(), errors.keys)
        assertTrue(errors.values.all { it == ErrorCampo.VACIO })
    }

    @Test
    fun validatesEmailFormat() {
        assertEquals(ErrorCampo.CORREO_INVALIDO, RegistrationValidator.validarCorreo("sin-arroba"))
        assertEquals(ErrorCampo.CORREO_INVALIDO, RegistrationValidator.validarCorreo("a@b"))
        assertNull(RegistrationValidator.validarCorreo(" a@b.co "))
    }

    @Test
    fun validatesUsernameRules() {
        assertNull(RegistrationValidator.validarUsername("Ana_01"))
        assertEquals(ErrorCampo.USERNAME_FORMATO, RegistrationValidator.validarUsername("ab"))
        assertEquals(ErrorCampo.USERNAME_FORMATO, RegistrationValidator.validarUsername("con espacio"))
        assertEquals(ErrorCampo.USERNAME_FORMATO, RegistrationValidator.validarUsername("a".repeat(21)))
        assertEquals("ana_01", Username.normalizar(" Ana_01 "))
    }

    @Test
    fun passwordNeedsEightCharactersWithLettersAndNumbers() {
        assertEquals(ErrorCampo.CONTRASENA_DEBIL, RegistrationValidator.validarContrasena("abc123"))
        assertEquals(ErrorCampo.CONTRASENA_DEBIL, RegistrationValidator.validarContrasena("sololetras"))
        assertEquals(ErrorCampo.CONTRASENA_DEBIL, RegistrationValidator.validarContrasena("12345678"))
        assertNull(RegistrationValidator.validarContrasena("clave1234"))
    }

    @Test
    fun mismatchedConfirmationIsLocalOnlyError() {
        val errors = RegistrationValidator.validar(valid().copy(confirmacion = "otra1234"), clock)

        assertEquals(mapOf(CampoRegistro.CONFIRMACION to ErrorCampo.CONFIRMACION_DISTINTA), errors)
    }

    @Test
    fun ageMustBeBetweenThirteenAndSeventeenCompletedYears() {
        assertNull(RegistrationValidator.validarFecha(LocalDate.of(2013, 11, 2), today))
        assertEquals(
            ErrorCampo.EDAD_FUERA_DE_RANGO,
            RegistrationValidator.validarFecha(LocalDate.of(2013, 11, 3), today),
        )
        assertNull(RegistrationValidator.validarFecha(LocalDate.of(2008, 11, 3), today))
        assertEquals(
            ErrorCampo.EDAD_FUERA_DE_RANGO,
            RegistrationValidator.validarFecha(LocalDate.of(2008, 11, 2), today),
        )
        assertEquals(
            ErrorCampo.FECHA_INVALIDA,
            RegistrationValidator.validarFecha(LocalDate.of(2027, 1, 1), today),
        )
        assertEquals(ErrorCampo.VACIO, RegistrationValidator.validarFecha(null, today))
    }

    @Test
    fun leapDayBirthdayCountsOnFebruary28InCommonYears() {
        val born = LocalDate.of(2008, 2, 29)

        assertEquals(16, RegistrationValidator.edadEn(born, LocalDate.of(2025, 2, 27)))
        assertEquals(17, RegistrationValidator.edadEn(born, LocalDate.of(2025, 2, 28)))
    }

    @Test
    fun countryMustBeAnIsoCode() {
        val errors = RegistrationValidator.validar(valid().copy(pais = "ZZ"), clock)

        assertEquals(setOf(CampoRegistro.PAIS), errors.keys)
        assertFalse(RegistrationValidator.validar(valid().copy(pais = "br"), clock).containsKey(CampoRegistro.PAIS))
    }

    @Test
    fun secretIsRedactedClearableAndNotEqualByContent() {
        val secret = Secret("clave1234")

        assertEquals("Secret[REDACTED]", secret.toString())
        assertFalse(secret.toString().contains("clave"))
        secret.clear()
        assertEquals(0, secret.length())
        assertThrows(IllegalStateException::class.java) { secret.copy() }
        assertFalse(Secret("a") == Secret("a"))
    }

    private fun RegistrationForm.copy(
        correo: String = correo(),
        confirmacion: String = confirmacion(),
        pais: String = pais(),
    ) = RegistrationForm(
        nombre(), apellido(), username(), genero(), pais, fechaNacimiento(), correo, contrasena(), confirmacion,
    )
}
