package com.launcher.antiadiccion.data.account

import com.launcher.antiadiccion.domain.account.AccountError
import com.launcher.antiadiccion.domain.account.AuthRepository
import com.launcher.antiadiccion.domain.account.AuthResult
import com.launcher.antiadiccion.domain.account.AuthSession
import com.launcher.antiadiccion.domain.account.Availability
import com.launcher.antiadiccion.domain.account.OperationProgressStore
import com.launcher.antiadiccion.domain.account.OperationResult
import com.launcher.antiadiccion.domain.account.Perfil
import com.launcher.antiadiccion.domain.account.PerfilRepository
import com.launcher.antiadiccion.domain.account.ProgresoOperacion
import com.launcher.antiadiccion.domain.account.RankingAccountCleanup
import com.launcher.antiadiccion.domain.account.RegistrationDraft
import com.launcher.antiadiccion.domain.account.Secret
import com.launcher.antiadiccion.domain.account.Subscription
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CompletionStage

private fun <T> done(value: T): CompletionStage<T> = CompletableFuture.completedFuture(value)

class FakeAuthRepository : AuthRepository {
    var session: AuthSession = AuthSession.NONE
    var createResult: AuthResult = AuthResult.success("uid-1")
    var linkResult: AuthResult = AuthResult.failure(AccountError.UNEXPECTED)
    /** El SDK real no notifica AuthStateListener al enlazar una identidad anónima. */
    var emitOnLink = true
    var signInResult: AuthResult = AuthResult.success("uid-1")
    var resetResult: OperationResult = OperationResult.SUCCESS
    var reauthResult: OperationResult = OperationResult.SUCCESS
    var deleteResult: OperationResult = OperationResult.SUCCESS
    val calls = mutableListOf<String>()
    val secretsSeen = mutableListOf<String>()
    private val observers = mutableListOf<AuthRepository.SessionObserver>()

    fun emit(next: AuthSession) {
        session = next
        observers.toList().forEach { it.onSession(next) }
    }

    override fun observeSession(observer: AuthRepository.SessionObserver): Subscription {
        observers += observer
        observer.onSession(session)
        return Subscription { observers -= observer }
    }

    override fun currentSession() = session

    override fun createAccount(email: String, password: Secret): CompletionStage<AuthResult> {
        calls += "create"
        secretsSeen += String(password.copy())
        if (createResult.isSuccess) emit(AuthSession(createResult.uid(), false, false))
        return done(createResult)
    }

    override fun linkLegacyIdentity(email: String, password: Secret): CompletionStage<AuthResult> {
        calls += "link"
        if (linkResult.isSuccess) {
            session = AuthSession(linkResult.uid(), false, false)
            if (emitOnLink) emit(session)
        }
        return done(linkResult)
    }

    override fun signIn(email: String, password: Secret): CompletionStage<AuthResult> {
        calls += "signIn"
        if (signInResult.isSuccess) emit(AuthSession(signInResult.uid(), false, false))
        return done(signInResult)
    }

    override fun requestPasswordReset(email: String): CompletionStage<OperationResult> {
        calls += "reset"
        return done(resetResult)
    }

    override fun signOut(): CompletionStage<OperationResult> {
        calls += "signOut"
        emit(AuthSession.NONE)
        return done(OperationResult.SUCCESS)
    }

    override fun reauthenticate(password: Secret): CompletionStage<OperationResult> {
        calls += "reauth"
        return done(reauthResult)
    }

    override fun deleteCurrentIdentity(): CompletionStage<OperationResult> {
        calls += "deleteIdentity"
        if (deleteResult.isSuccess) emit(AuthSession.NONE)
        return done(deleteResult)
    }
}

class FakePerfilRepository : PerfilRepository {
    val profiles = mutableMapOf<String, Perfil>()
    val takenUsernames = mutableSetOf<String>()
    var createResult: OperationResult? = null
    var markResult: OperationResult = OperationResult.SUCCESS
    var deleteResult: OperationResult = OperationResult.SUCCESS
    var availability: Availability = Availability.AVAILABLE
    val calls = mutableListOf<String>()
    private val observers = mutableListOf<Pair<String, PerfilRepository.ProfileObserver>>()

    private fun notifyProfile(uid: String) {
        observers.filter { it.first == uid }.forEach { it.second.onProfile(profiles[uid], null) }
    }

    override fun observeOwnProfile(uid: String, observer: PerfilRepository.ProfileObserver): Subscription {
        val entry = uid to observer
        observers += entry
        observer.onProfile(profiles[uid], null)
        return Subscription { observers -= entry }
    }

    override fun checkUsername(username: String): CompletionStage<Availability> = done(availability)

    override fun createProfileAndReserve(uid: String, draft: RegistrationDraft): CompletionStage<OperationResult> {
        calls += "createProfile"
        createResult?.let { return done(it) }
        if (draft.username() in takenUsernames) {
            return done(OperationResult.failure(AccountError.USERNAME_UNAVAILABLE))
        }
        takenUsernames += draft.username()
        profiles[uid] = Perfil(
            uid, draft.nombre(), draft.apellido(), draft.username(), draft.genero(), draft.pais(),
            draft.fechaNacimiento(), Perfil.Estado.ACTIVO,
        )
        notifyProfile(uid)
        return done(OperationResult.SUCCESS)
    }

    override fun markDeleting(uid: String): CompletionStage<OperationResult> {
        calls += "markDeleting"
        if (markResult.isSuccess) {
            profiles[uid]?.let { profiles[uid] = it.copy(estado = Perfil.Estado.ELIMINANDO) }
            notifyProfile(uid)
        }
        return done(markResult)
    }

    override fun deleteOwnProfileAndReservation(uid: String): CompletionStage<OperationResult> {
        calls += "deleteProfile"
        if (deleteResult.isSuccess) {
            profiles.remove(uid)?.let { takenUsernames -= it.username() }
            notifyProfile(uid)
        }
        return done(deleteResult)
    }

    private fun Perfil.copy(estado: Perfil.Estado) = Perfil(
        uid(), nombre(), apellido(), username(), genero(), pais(), fechaNacimiento(), estado,
    )
}

class FakeRankingAccountCleanup : RankingAccountCleanup {
    var result: OperationResult = OperationResult.SUCCESS
    val calls = mutableListOf<String>()

    override fun deleteAllMemberships(uid: String): CompletionStage<OperationResult> {
        calls += uid
        return done(result)
    }
}

class InMemoryProgressStore : OperationProgressStore {
    var stored: ProgresoOperacion? = null
    val history = mutableListOf<ProgresoOperacion.Etapa>()

    override fun read(uid: String): CompletionStage<ProgresoOperacion?> =
        done(stored?.takeIf { it.uid() == uid })

    override fun readAny(): CompletionStage<ProgresoOperacion?> = done(stored)

    override fun save(progreso: ProgresoOperacion): CompletionStage<Void?> {
        stored = progreso
        history += progreso.etapa()
        return done(null)
    }

    override fun clear(uid: String): CompletionStage<Void?> {
        if (stored?.uid() == uid) stored = null
        return done(null)
    }
}
