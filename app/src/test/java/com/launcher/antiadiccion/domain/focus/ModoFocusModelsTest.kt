package com.launcher.antiadiccion.domain.focus

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class ModoFocusModelsTest {
    @Test
    fun durationsMustBePositive() {
        assertThrows(IllegalArgumentException::class.java) {
            DuracionFocus(0)
        }
        assertEquals(25, DuracionFocus(25).minutes)
    }

    @Test
    fun scheduleRequiresAnIdAndAtLeastOneWeekday() {
        assertThrows(IllegalArgumentException::class.java) {
            HorarioFocus(
                id = "weekday",
                daysOfWeek = emptySet(),
                startTime = LocalTime.of(9, 0),
                duration = DuracionFocus(30),
            )
        }
        assertThrows(IllegalArgumentException::class.java) {
            HorarioFocus(
                id = " ",
                daysOfWeek = setOf(DayOfWeek.MONDAY),
                startTime = LocalTime.of(9, 0),
                duration = DuracionFocus(30),
            )
        }
    }

    @Test
    fun configRequiresUniqueSchedulesAndAnAvailableSelectedDuration() {
        val schedule = sampleSchedule()
        assertThrows(IllegalArgumentException::class.java) {
            sampleConfig(schedules = listOf(schedule, schedule))
        }
        assertThrows(IllegalArgumentException::class.java) {
            sampleConfig(availableDurations = listOf(DuracionFocus(15)))
        }
        assertThrows(IllegalArgumentException::class.java) {
            sampleConfig(selectedPackages = setOf(" "))
        }
    }

    @Test
    fun emptyDurationOptionsRemainValidUntilManualActivationIsAvailable() {
        assertTrue(sampleConfig(availableDurations = emptyList()).availableManualDurations.isEmpty())
        assertEquals(PrioridadFocus.Focus, sampleConfig().priority)
    }

    @Test
    fun sessionRequiresEndAfterStartAndNonNegativeRemainingTime() {
        val start = Instant.parse("2026-10-06T15:00:00Z")
        assertThrows(IllegalArgumentException::class.java) {
            SesionModoFocus(
                startedAt = start,
                endsAt = start,
                source = OrigenSesionModoFocus.Manual,
                remainingSeconds = 0,
            )
        }
        assertThrows(IllegalArgumentException::class.java) {
            SesionModoFocus(
                startedAt = start,
                endsAt = start.plusSeconds(60),
                source = OrigenSesionModoFocus.Manual,
                remainingSeconds = -1,
            )
        }
        assertFalse(
            runCatching {
                SesionModoFocus(
                    startedAt = start,
                    endsAt = start.plusSeconds(60),
                    source = OrigenSesionModoFocus.Programada("school"),
                    remainingSeconds = 30,
                )
            }.isFailure,
        )
    }

    private fun sampleConfig(
        selectedPackages: Set<String> = setOf("com.example.video"),
        availableDurations: List<DuracionFocus> = listOf(DuracionFocus(15), DuracionFocus(30)),
        schedules: List<HorarioFocus> = listOf(sampleSchedule()),
    ) = ModoFocusConfig(
        selectedPackageNames = selectedPackages,
        manualDuration = DuracionFocus(30),
        availableManualDurations = availableDurations,
        schedules = schedules,
    )

    private fun sampleSchedule() = HorarioFocus(
        id = "weekday",
        daysOfWeek = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY),
        startTime = LocalTime.of(9, 0),
        duration = DuracionFocus(45),
    )
}
