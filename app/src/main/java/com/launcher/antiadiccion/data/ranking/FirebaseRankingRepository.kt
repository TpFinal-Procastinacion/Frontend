package com.launcher.antiadiccion.data.ranking

import com.google.firebase.FirebaseException
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import com.launcher.antiadiccion.domain.ranking.AgregadosMiembro
import com.launcher.antiadiccion.domain.ranking.AgregadosRankingSource
import com.launcher.antiadiccion.domain.ranking.Alias
import com.launcher.antiadiccion.domain.ranking.CodigoGrupo
import com.launcher.antiadiccion.domain.ranking.GrupoAmigos
import com.launcher.antiadiccion.domain.ranking.PerfilAmigo
import com.launcher.antiadiccion.domain.ranking.RankingRepository
import com.launcher.antiadiccion.domain.ranking.ResultadoOperacion
import com.launcher.antiadiccion.domain.ranking.ResultadoRanking
import java.time.LocalDate
import java.util.Date
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirebaseRankingRepository(
    private val services: FirebaseRankingServices,
    private val localStore: RankingLocalStore,
    private val connectivity: ConnectivityMonitor,
    private val aggregateSources: List<AgregadosRankingSource>,
    private val todayProvider: () -> LocalDate = LocalDate::now,
) : RankingRepository {
    private val database get() = services.firestore()

    override fun observarClasificacion(): Flow<ResultadoRanking> =
        combine(
            localStore.state.map { it.groupCodes }.distinctUntilChanged(),
            connectivity.connected,
        ) { groupCodes, connected -> groupCodes to connected }
            .flatMapLatest { (groupCodes, connected) ->
                when {
                    !connected -> flowOf(ResultadoRanking.SinConexion)
                    groupCodes.isEmpty() -> flowOf(ResultadoRanking.Vacio)
                    else -> flow {
                        try {
                            val currentUser = services.ensureAnonymousUser()
                            val groupFlows = groupCodes.map { code -> observeGroup(code) }
                            emitAllGroupResults(groupFlows, currentUser.uid)
                        } catch (cancellation: CancellationException) {
                            throw cancellation
                        } catch (failure: FirebaseException) {
                            emit(ResultadoRanking.Error(failure))
                        } catch (failure: IllegalStateException) {
                            emit(ResultadoRanking.Error(failure))
                        }
                    }
                }
            }

    override suspend fun publicarAgregados(fecha: LocalDate): ResultadoOperacion {
        if (!connectivity.isConnected()) return ResultadoOperacion.SinConexion
        return try {
            val user = services.ensureAnonymousUser()
            val local = localStore.snapshot()
            val alias = local.alias ?: defaultAlias(user.uid).also { localStore.saveAlias(it) }
            val aggregates = aggregateSources.fold(AgregadosMiembro.NoDisponibles) { current, source ->
                current.merge(source.leerAgregadosDelDia(fecha))
            }
            for (groupCode in local.groupCodes) {
                database.document("grupos/$groupCode/miembros/${user.uid}")
                    .set(memberData(alias, aggregates, fecha), SetOptions.merge())
                    .await()
            }
            ResultadoOperacion.Exito
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (failure: FirebaseException) {
            ResultadoOperacion.Error(failure)
        } catch (failure: IllegalStateException) {
            ResultadoOperacion.Error(failure)
        } catch (failure: java.io.IOException) {
            ResultadoOperacion.Error(failure)
        }
    }

    override suspend fun crearGrupo(): CodigoGrupo {
        check(connectivity.isConnected()) { "No hay conexión a internet." }
        val user = services.ensureAnonymousUser()
        val current = localStore.snapshot()
        require(current.groupCodes.size < MAX_GROUPS_PER_USER) {
            "No se pueden unir más de $MAX_GROUPS_PER_USER grupos."
        }
        val alias = current.alias ?: defaultAlias(user.uid).also { localStore.saveAlias(it) }
        val aggregate = aggregatesForToday()
        for (attempt in 0 until MAX_CODE_COLLISION_ATTEMPTS) {
            val code = CodigoGrupo.generar()
            val group = database.document("grupos/${code.value}")
            val member = group.collection(MEMBERS_COLLECTION).document(user.uid)
            try {
                database.runTransaction { transaction ->
                    val existingGroup = transaction.get(group)
                    if (existingGroup.exists()) throw GroupCodeCollision()
                    transaction.set(
                        group,
                        mapOf(
                            "creadoEn" to FieldValue.serverTimestamp(),
                            "cantidadMiembros" to 1,
                        ),
                    )
                    transaction.set(member, memberData(alias, aggregate, todayProvider()))
                }.await()
                localStore.addGroup(code.value)
                return code
            } catch (_: GroupCodeCollision) {
                continue
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (failure: FirebaseException) {
                throw IllegalStateException("No se pudo crear el grupo.", failure)
            }
        }
        error("No se pudo generar un código de grupo único tras varios intentos.")
    }

    override suspend fun unirse(codigo: CodigoGrupo): ResultadoOperacion {
        if (!connectivity.isConnected()) return ResultadoOperacion.SinConexion
        return try {
            val user = services.ensureAnonymousUser()
            val local = localStore.snapshot()
            if (codigo.value in local.groupCodes) return ResultadoOperacion.Exito
            if (local.groupCodes.size >= MAX_GROUPS_PER_USER) return ResultadoOperacion.LimiteGrupos
            val group = database.document("grupos/${codigo.value}")
            val member = group.collection(MEMBERS_COLLECTION).document(user.uid)
            val alias = local.alias ?: defaultAlias(user.uid).also { localStore.saveAlias(it) }
            val aggregates = aggregatesForToday()
            database.runTransaction { transaction ->
                val groupSnapshot = transaction.get(group)
                if (!groupSnapshot.exists()) throw InvalidGroupCode()
                val memberSnapshot = transaction.get(member)
                val currentCount = groupSnapshot.getLong("cantidadMiembros")?.toInt()
                    ?: throw IllegalStateException("El grupo no tiene un contador válido.")
                if (!memberSnapshot.exists() && currentCount >= MAX_GROUP_MEMBERS) {
                    throw GroupIsFull()
                }
                if (!memberSnapshot.exists()) {
                    transaction.update(group, "cantidadMiembros", currentCount + 1)
                }
                transaction.set(member, memberData(alias, aggregates, todayProvider()))
            }.await()
            localStore.addGroup(codigo.value)
            ResultadoOperacion.Exito
        } catch (_: InvalidGroupCode) {
            ResultadoOperacion.CodigoInvalido
        } catch (_: GroupIsFull) {
            ResultadoOperacion.GrupoLleno
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (failure: FirebaseException) {
            ResultadoOperacion.Error(failure)
        } catch (failure: IllegalStateException) {
            if (!connectivity.isConnected()) ResultadoOperacion.SinConexion
            else ResultadoOperacion.Error(failure)
        } catch (failure: java.io.IOException) {
            ResultadoOperacion.Error(failure)
        }
    }

    override suspend fun salir(codigo: CodigoGrupo): ResultadoOperacion {
        if (!connectivity.isConnected()) return ResultadoOperacion.SinConexion
        return try {
            val user = services.ensureAnonymousUser()
            removeMemberFromGroup(codigo, user.uid)
            localStore.removeGroup(codigo.value)
            ResultadoOperacion.Exito
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (failure: FirebaseException) {
            ResultadoOperacion.Error(failure)
        } catch (failure: IllegalStateException) {
            ResultadoOperacion.Error(failure)
        } catch (failure: java.io.IOException) {
            ResultadoOperacion.Error(failure)
        }
    }

    override suspend fun cambiarAlias(alias: Alias): ResultadoOperacion {
        if (!connectivity.isConnected()) return ResultadoOperacion.SinConexion
        return try {
            val user = services.ensureAnonymousUser()
            localStore.saveAlias(alias.value)
            val aggregates = aggregatesForToday()
            for (code in localStore.snapshot().groupCodes) {
                database.document("grupos/$code/miembros/${user.uid}")
                    .set(memberData(alias.value, aggregates, todayProvider()), SetOptions.merge())
                    .await()
            }
            ResultadoOperacion.Exito
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (failure: FirebaseException) {
            ResultadoOperacion.Error(failure)
        } catch (failure: IllegalStateException) {
            ResultadoOperacion.Error(failure)
        } catch (failure: java.io.IOException) {
            ResultadoOperacion.Error(failure)
        }
    }

    override suspend fun borrarDatosEnNube(): ResultadoOperacion {
        if (!connectivity.isConnected()) return ResultadoOperacion.SinConexion
        return try {
            localStore.markDeletionPending()
            val user = services.currentUser()
            if (user != null) {
                for (code in localStore.snapshot().groupCodes) {
                    removeMemberFromGroup(CodigoGrupo.desdeTextoOLink(code), user.uid)
                }
                user.delete().await()
            }
            localStore.clearAfterRemoteDeletion()
            ResultadoOperacion.Exito
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (failure: FirebaseException) {
            ResultadoOperacion.Error(failure)
        } catch (failure: IllegalStateException) {
            ResultadoOperacion.Error(failure)
        } catch (failure: java.io.IOException) {
            ResultadoOperacion.Error(failure)
        }
    }

    private suspend fun removeMemberFromGroup(code: CodigoGrupo, uid: String) {
        val group = database.document("grupos/${code.value}")
        val member = group.collection(MEMBERS_COLLECTION).document(uid)
        database.runTransaction { transaction ->
            val groupSnapshot = transaction.get(group)
            if (!groupSnapshot.exists()) return@runTransaction
            val memberSnapshot = transaction.get(member)
            if (!memberSnapshot.exists()) return@runTransaction
            val count = groupSnapshot.getLong("cantidadMiembros")?.toInt()
                ?: throw IllegalStateException("El grupo no tiene un contador válido.")
            if (count <= 1) {
                transaction.delete(member)
                transaction.delete(group)
            } else {
                transaction.update(group, "cantidadMiembros", count - 1)
                transaction.delete(member)
            }
        }.await()
    }

    private fun observeGroup(code: String): Flow<GroupSnapshotResult> =
        kotlinx.coroutines.flow.callbackFlow {
            val registration: ListenerRegistration =
                database.collection("grupos/$code/$MEMBERS_COLLECTION")
                    .addSnapshotListener { snapshot, failure ->
                        when {
                            failure != null -> trySend(GroupSnapshotResult.Error(failure))
                            snapshot == null -> trySend(
                                GroupSnapshotResult.Error(
                                    IllegalStateException("Firestore devolvió un snapshot vacío."),
                                ),
                            )
                            else -> {
                                try {
                                    val members = snapshot.documents.map(::profileFromSnapshot)
                                    val group = GrupoAmigos(
                                        codigo = CodigoGrupo.desdeTextoOLink(code),
                                        miembros = members,
                                        cantidadMiembros = members.size,
                                    )
                                    trySend(GroupSnapshotResult.Data(group))
                                } catch (failure: IllegalArgumentException) {
                                    trySend(GroupSnapshotResult.Error(failure))
                                }
                            }
                        }
                    }
            awaitClose { registration.remove() }
        }

    private suspend fun kotlinx.coroutines.flow.FlowCollector<ResultadoRanking>.emitAllGroupResults(
        groupFlows: List<Flow<GroupSnapshotResult>>,
        uid: String,
    ) {
        emit(ResultadoRanking.Cargando)
        emitAll(
            combine(groupFlows) { results -> results.toList() }
                .map { results ->
                    val error = results.filterIsInstance<GroupSnapshotResult.Error>().firstOrNull()
                    if (error != null) return@map ResultadoRanking.Error(error.cause)
                    val groups = results.filterIsInstance<GroupSnapshotResult.Data>()
                        .map(GroupSnapshotResult.Data::group)
                    if (groups.sumOf { it.miembros.size } <= 1) {
                        ResultadoRanking.Vacio
                    } else {
                        ResultadoRanking.Datos(groups, uid)
                    }
                },
        )
    }

    private fun profileFromSnapshot(snapshot: DocumentSnapshot): PerfilAmigo {
        val data = snapshot.data ?: throw IllegalArgumentException("Falta el documento de miembro.")
        val alias = data["alias"] as? String
            ?: throw IllegalArgumentException("El alias del miembro no es válido.")
        val date = data["fecha"] as? String
            ?: throw IllegalArgumentException("La fecha del miembro no es válida.")
        return PerfilAmigo(
            uid = snapshot.id,
            alias = alias,
            agregados = AgregadosMiembro(
                tiempoUsoMs = data["tiempoUsoMs"] as? Long,
                tareasCompletadas = (data["tareasCompletadas"] as? Long)?.toInt(),
                rachaDias = (data["rachaDias"] as? Long)?.toInt(),
            ),
            fecha = date,
        )
    }

    private suspend fun aggregatesForToday(): AgregadosMiembro =
        aggregateSources.fold(AgregadosMiembro.NoDisponibles) { current, source ->
            current.merge(source.leerAgregadosDelDia(todayProvider()))
        }

    private fun memberData(
        alias: String,
        aggregates: AgregadosMiembro,
        date: LocalDate,
    ): Map<String, Any?> = mapOf(
        "alias" to alias,
        "tiempoUsoMs" to aggregates.tiempoUsoMs,
        "tareasCompletadas" to aggregates.tareasCompletadas,
        "rachaDias" to aggregates.rachaDias,
        "fecha" to date.toString(),
        "actualizadoEn" to FieldValue.serverTimestamp(),
        "expiraEn" to Date(System.currentTimeMillis() + MEMBER_TTL_MILLIS),
    )

    private fun defaultAlias(uid: String) = "Amigo-${uid.takeLast(4)}"

    private class GroupCodeCollision : RuntimeException()
    private class InvalidGroupCode : RuntimeException()
    private class GroupIsFull : RuntimeException()

    private sealed interface GroupSnapshotResult {
        data class Data(val group: GrupoAmigos) : GroupSnapshotResult
        data class Error(val cause: Throwable) : GroupSnapshotResult
    }

    private companion object {
        const val MEMBERS_COLLECTION = "miembros"
        const val MAX_GROUPS_PER_USER = 5
        const val MAX_GROUP_MEMBERS = 20
        const val MAX_CODE_COLLISION_ATTEMPTS = 5
        const val MEMBER_TTL_MILLIS = 30L * 24 * 60 * 60 * 1000
    }
}

private fun AgregadosMiembro.merge(other: AgregadosMiembro) = AgregadosMiembro(
    tiempoUsoMs = other.tiempoUsoMs ?: tiempoUsoMs,
    tareasCompletadas = other.tareasCompletadas ?: tareasCompletadas,
    rachaDias = other.rachaDias ?: rachaDias,
)
