package com.launcher.antiadiccion.presentation.ranking

import android.os.Looper
import com.launcher.antiadiccion.data.ranking.FakeRankingRepository
import com.launcher.antiadiccion.domain.ranking.AgregadosMiembro
import com.launcher.antiadiccion.domain.ranking.GrupoAmigos
import com.launcher.antiadiccion.domain.ranking.MetricaRanking
import com.launcher.antiadiccion.domain.ranking.PerfilAmigo
import com.launcher.antiadiccion.domain.ranking.ResultadoRanking
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AmigosViewModelTest {
    private lateinit var repository: FakeRankingRepository
    private lateinit var viewModel: AmigosViewModel

    @Before
    fun setUp() {
        repository = FakeRankingRepository()
        viewModel = AmigosViewModel(repository, todayProvider = { LocalDate.of(2026, 10, 14) })
        idleMainLooper()
    }

    @Test
    fun publishesEmptyRankingAndAllThreeMetricOptions() {
        assertTrue(viewModel.uiState.value is AmigosUiState.Vacio)

        repository.ranking.value = ResultadoRanking.Datos(
            grupos = listOf(
                group(
                    profile("own", "Yo", AgregadosMiembro(600_000, 2, 1)),
                    profile("friend", "Amiga", AgregadosMiembro(900_000, 3, 4)),
                ),
            ),
            uidPropio = "own",
        )
        viewModel.refrescar()
        idleMainLooper()

        val data = viewModel.uiState.value as AmigosUiState.ConDatos
        assertEquals(3, data.metricasDisponibles.size)
        assertEquals(listOf("own", "friend"), data.clasificacion.map { it.perfil.uid })
        assertEquals("own", data.clasificacion.first { it.esPropia }.perfil.uid)
    }

    @Test
    fun metricSelectionReordersCurrentDataWithoutARepositoryCall() {
        repository.ranking.value = ResultadoRanking.Datos(
            grupos = listOf(
                group(
                    profile("own", "Yo", AgregadosMiembro(600_000, 1, 1)),
                    profile("friend", "Amiga", AgregadosMiembro(900_000, 3, 4)),
                ),
            ),
            uidPropio = "own",
        )
        viewModel.refrescar()
        idleMainLooper()

        viewModel.seleccionarMetrica(MetricaRanking.MAS_TAREAS_COMPLETADAS)

        val data = viewModel.uiState.value as AmigosUiState.ConDatos
        assertEquals("friend", data.clasificacion.first().perfil.uid)
    }

    @Test
    fun exposesOfflineAndErrorStates() {
        repository.ranking.value = ResultadoRanking.SinConexion
        viewModel.refrescar()
        idleMainLooper()
        assertTrue(viewModel.uiState.value is AmigosUiState.SinConexion)

        repository.ranking.value = ResultadoRanking.Error(IllegalStateException("Firebase error"))
        viewModel.refrescar()
        idleMainLooper()
        assertTrue(viewModel.uiState.value is AmigosUiState.Error)
    }

    @Test
    fun rejectsInvalidInvitationAndGeneratesShareableCode() {
        viewModel.unirseConCodigo("not-a-code")
        idleMainLooper()
        assertEquals(
            AmigosAviso.INVALID_GROUP_CODE,
            (viewModel.uiState.value as AmigosUiState.Vacio).aviso,
        )

        viewModel.generarInvitacion()
        idleMainLooper()
        assertEquals("ABCDEFGHJK", (viewModel.uiState.value as AmigosUiState.Vacio).codigoInvitacion)
    }

    @Test
    fun joinActionUsesValidatedDomainValues() {
        viewModel.unirseConCodigo("antiadiccion://unirse/abcdefghjk")
        idleMainLooper()

        assertEquals("ABCDEFGHJK", repository.joinedCodes.single().value)
    }

    @Test
    fun publishesSignedOutStateWithoutPublishingOrCrashing() {
        repository.ranking.value = ResultadoRanking.SinSesion
        repository.operationResult = com.launcher.antiadiccion.domain.ranking.ResultadoOperacion.SinSesion
        viewModel.refrescar()
        idleMainLooper()

        assertTrue(viewModel.uiState.value is AmigosUiState.SinSesion)
    }

    private fun group(vararg profiles: PerfilAmigo) = GrupoAmigos(
        codigo = com.launcher.antiadiccion.domain.ranking.CodigoGrupo.desdeTextoOLink("ABCDEFGHJK"),
        miembros = profiles.toList(),
        cantidadMiembros = profiles.size,
    )

    private fun profile(
        uid: String,
        alias: String,
        aggregates: AgregadosMiembro,
    ) = PerfilAmigo(uid, alias, aggregates, "2026-10-14")

    private fun idleMainLooper() = shadowOf(Looper.getMainLooper()).idle()
}
