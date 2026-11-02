package com.launcher.antiadiccion.data.account

import com.launcher.antiadiccion.data.ranking.FirebaseRankingRepository
import com.launcher.antiadiccion.domain.account.AccountCoordinator
import com.launcher.antiadiccion.domain.account.AccountError
import com.launcher.antiadiccion.domain.account.OperationResult
import com.launcher.antiadiccion.domain.account.RankingAccountCleanup
import com.launcher.antiadiccion.domain.ranking.IdentidadRanking
import com.launcher.antiadiccion.domain.ranking.IdentidadRankingSource
import com.launcher.antiadiccion.domain.ranking.ResultadoOperacion
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CompletionStage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/** Identidad de ranking derivada de la cuenta activa: solo uid y username. */
class CoordinatorIdentidadSource(
    private val coordinatorProvider: () -> AccountCoordinator,
) : IdentidadRankingSource {
    override val identidad: Flow<IdentidadRanking?> = callbackFlow {
        val subscription = coordinatorProvider().observeAccount { sesion -> trySend(sesion.toIdentidad()) }
        awaitClose { subscription.cancel() }
    }.distinctUntilChanged()

    override fun actual(): IdentidadRanking? = coordinatorProvider().currentSesion().toIdentidad()

    private fun com.launcher.antiadiccion.domain.account.Sesion.toIdentidad(): IdentidadRanking? =
        if (isActiva && uid() != null && username() != null) IdentidadRanking(uid(), username()) else null
}

/** Adaptador de la limpieza remota de membresías del ranking al puerto Java del dominio. */
class FirebaseRankingAccountCleanup(
    private val ranking: FirebaseRankingRepository,
) : RankingAccountCleanup {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun deleteAllMemberships(uid: String): CompletionStage<OperationResult> {
        val future = CompletableFuture<OperationResult>()
        scope.launch {
            try {
                future.complete(
                    when (val result = ranking.eliminarMembresiasDe(uid)) {
                        ResultadoOperacion.Exito -> OperationResult.SUCCESS
                        ResultadoOperacion.SinConexion -> OperationResult.failure(AccountError.OFFLINE)
                        else -> OperationResult.failure(AccountError.UNEXPECTED)
                    },
                )
            } catch (failure: Throwable) {
                future.complete(OperationResult.failure(AccountError.UNEXPECTED))
            }
        }
        return future
    }
}
