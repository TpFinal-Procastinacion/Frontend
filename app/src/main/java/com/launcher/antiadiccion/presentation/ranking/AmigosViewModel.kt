package com.launcher.antiadiccion.presentation.ranking

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.FirebaseException
import com.launcher.antiadiccion.domain.ranking.Clasificacion
import com.launcher.antiadiccion.domain.ranking.CodigoGrupo
import com.launcher.antiadiccion.domain.ranking.GrupoAmigos
import com.launcher.antiadiccion.domain.ranking.MetricaRanking
import com.launcher.antiadiccion.domain.ranking.RankingRepository
import com.launcher.antiadiccion.domain.ranking.ResultadoOperacion
import com.launcher.antiadiccion.domain.ranking.ResultadoRanking
import java.io.IOException
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

class AmigosViewModel(
    private val repository: RankingRepository,
    private val todayProvider: () -> LocalDate = LocalDate::now,
    private val classifier: Clasificacion = Clasificacion(),
) : ViewModel() {
    private val _uiState = MutableLiveData<AmigosUiState>(AmigosUiState.Cargando)
    val uiState: LiveData<AmigosUiState> = _uiState

    private var selectedMetric = MetricaRanking.MENOR_TIEMPO_USO
    private var currentGroups = emptyList<GrupoAmigos>()
    private var currentUid: String? = null
    private var invitationCode: String? = null
    private var observationJob: Job? = null

    init {
        refrescar()
    }

    fun refrescar() {
        observationJob?.cancel()
        _uiState.value = AmigosUiState.Cargando
        observationJob = viewModelScope.launch {
            when (val publication = repository.publicarAgregados(todayProvider())) {
                is ResultadoOperacion.Error -> {
                    showFailure(publication.causa)
                    return@launch
                }
                ResultadoOperacion.SinConexion -> Unit
                ResultadoOperacion.SinSesion -> {
                    _uiState.value = AmigosUiState.SinSesion
                    return@launch
                }
                else -> Unit
            }
            repository.observarClasificacion().collect(::publishRanking)
        }
    }

    fun seleccionarMetrica(metrica: MetricaRanking) {
        selectedMetric = metrica
        currentUid?.let { publishData(currentGroups, it, avisoFromState()) }
    }

    fun generarInvitacion() {
        viewModelScope.launch {
            try {
                invitationCode = repository.crearGrupo().value
                refrescar()
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (failure: FirebaseException) {
                publishActionFailure(failure)
            } catch (failure: IllegalArgumentException) {
                publishActionFailure(failure, AmigosAviso.GROUP_LIMIT)
            } catch (failure: IllegalStateException) {
                publishActionFailure(failure)
            } catch (failure: IOException) {
                publishActionFailure(failure)
            }
        }
    }

    fun unirseConCodigo(textoOLink: String) {
        viewModelScope.launch {
            val code = try {
                CodigoGrupo.desdeTextoOLink(textoOLink)
            } catch (_: IllegalArgumentException) {
                setAviso(AmigosAviso.INVALID_GROUP_CODE)
                return@launch
            }
            handleOperation(repository.unirse(code))
        }
    }

    fun salirDelGrupo(textoCodigo: String) {
        val code = try {
            CodigoGrupo.desdeTextoOLink(textoCodigo)
        } catch (_: IllegalArgumentException) {
            setAviso(AmigosAviso.INVALID_GROUP_CODE)
            return
        }
        viewModelScope.launch {
            handleOperation(repository.salir(code))
        }
    }

    private suspend fun handleOperation(result: ResultadoOperacion) {
        when (result) {
            ResultadoOperacion.Exito -> refrescar()
            ResultadoOperacion.SinSesion -> _uiState.value = AmigosUiState.SinSesion
            ResultadoOperacion.CodigoInvalido -> setAviso(AmigosAviso.INVALID_GROUP_CODE)
            ResultadoOperacion.GrupoLleno -> setAviso(AmigosAviso.GROUP_FULL)
            ResultadoOperacion.LimiteGrupos -> setAviso(AmigosAviso.GROUP_LIMIT)
            ResultadoOperacion.SinConexion -> _uiState.value =
                AmigosUiState.SinConexion(invitationCode)
            is ResultadoOperacion.Error -> publishActionFailure(result.causa)
        }
    }

    private fun publishRanking(result: ResultadoRanking) {
        when (result) {
            ResultadoRanking.Cargando -> _uiState.value = AmigosUiState.Cargando
            ResultadoRanking.SinSesion -> {
                currentGroups = emptyList()
                currentUid = null
                invitationCode = null
                _uiState.value = AmigosUiState.SinSesion
            }
            is ResultadoRanking.Datos -> {
                currentGroups = result.grupos
                currentUid = result.uidPropio
                publishData(result.grupos, result.uidPropio, avisoFromState())
            }
            ResultadoRanking.SinConexion -> _uiState.value =
                AmigosUiState.SinConexion(invitationCode)
            ResultadoRanking.Vacio -> {
                currentGroups = emptyList()
                currentUid = null
                _uiState.value = AmigosUiState.Vacio(
                    codigoInvitacion = invitationCode,
                    aviso = avisoFromState(),
                )
            }
            is ResultadoRanking.Error -> showFailure(result.causa)
        }
    }

    private fun publishData(
        groups: List<GrupoAmigos>,
        uid: String,
        aviso: AmigosAviso?,
    ) {
        val profiles = groups.flatMap(GrupoAmigos::miembros).distinctBy { it.uid }
        val ranking = classifier.ordenar(
            miembros = profiles,
            metrica = selectedMetric,
            uidPropio = uid,
            fechaActual = todayProvider().toString(),
        )
        val winner = ranking.firstOrNull()?.perfil
        _uiState.value = AmigosUiState.ConDatos(
            metricaSeleccionada = selectedMetric,
            metricasDisponibles = MetricaRanking.entries,
            podio = classifier.podio(ranking),
            recompensaDelDia = winner?.let {
                com.launcher.antiadiccion.domain.ranking.RecompensaDia(
                    texto = "friends_daily_reward_placeholder",
                    ganador = it,
                )
            },
            clasificacion = ranking,
            codigoInvitacion = invitationCode,
            aviso = aviso,
        )
    }

    private fun publishActionFailure(
        failure: Throwable,
        default: AmigosAviso = AmigosAviso.GENERIC_ERROR,
    ) {
        val message = if (failure.message?.contains("grupo", ignoreCase = true) == true) {
            AmigosAviso.GROUP_LIMIT
        } else {
            default
        }
        _uiState.value = when (val current = _uiState.value) {
            is AmigosUiState.ConDatos -> current.copy(aviso = message)
            is AmigosUiState.Vacio -> current.copy(aviso = message)
            else -> AmigosUiState.Error(message, invitationCode)
        }
    }

    private fun showFailure(failure: Throwable) {
        val message = if (!isConfiguredFailure(failure)) {
            AmigosAviso.GENERIC_ERROR
        } else {
            AmigosAviso.GENERIC_ERROR
        }
        _uiState.value = AmigosUiState.Error(message, invitationCode)
    }

    private fun isConfiguredFailure(failure: Throwable) =
        failure is FirebaseException || failure is IllegalStateException ||
            failure is IOException

    private fun setAviso(aviso: AmigosAviso) {
        _uiState.value = when (val current = _uiState.value) {
            is AmigosUiState.ConDatos -> current.copy(aviso = aviso)
            is AmigosUiState.Vacio -> current.copy(aviso = aviso)
            is AmigosUiState.Error -> current.copy(aviso = aviso)
            else -> AmigosUiState.Error(aviso, invitationCode)
        }
    }

    private fun avisoFromState() = when (val current = _uiState.value) {
        is AmigosUiState.ConDatos -> current.aviso
        is AmigosUiState.Vacio -> current.aviso
        is AmigosUiState.Error -> current.aviso
        else -> null
    }
}
