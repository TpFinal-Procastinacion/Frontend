package com.launcher.antiadiccion.account

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.launcher.antiadiccion.data.account.DefaultAccountCoordinator
import com.launcher.antiadiccion.data.account.FirebaseAuthRepository
import com.launcher.antiadiccion.data.account.FirestorePerfilRepository
import com.launcher.antiadiccion.data.account.FakeRankingAccountCleanup
import com.launcher.antiadiccion.data.account.InMemoryProgressStore
import com.launcher.antiadiccion.data.ranking.FirebaseRankingServices
import com.launcher.antiadiccion.domain.account.Genero
import com.launcher.antiadiccion.domain.account.RegistrationDraft
import com.launcher.antiadiccion.domain.account.Secret
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URL
import java.time.LocalDate
import java.util.concurrent.TimeUnit
import org.junit.Assume.assumeTrue

/**
 * Conecta la app a los emuladores de Firebase del equipo anfitrión (10.0.2.2). Si no están
 * levantados (`npm run test:emulator` con proyecto `demo-antiadiccion`) las pruebas se omiten.
 */
class FirebaseEmulatorSupport(clear: Boolean = true) {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val services: FirebaseRankingServices

    init {
        assumeTrue("Emulador de Auth no disponible en 10.0.2.2:9099", reachable(9099))
        assumeTrue("Emulador de Firestore no disponible en 10.0.2.2:8080", reachable(8080))
        System.setProperty(FirebaseRankingServices.EMULATOR_PROPERTY, "true")
        services = FirebaseRankingServices(context)
        if (clear) clearEmulators()
    }

    fun authRepository() = FirebaseAuthRepository { services.auth() }

    /** Deja una sesión anónima como la que creaba la versión 005 y devuelve su UID. */
    fun signInLegacyAnonymously(): String =
        com.google.android.gms.tasks.Tasks.await(
            services.auth().signInAnonymously(), 30, TimeUnit.SECONDS,
        ).user!!.uid

    /** Un «cliente» nuevo: comparte Auth y Firestore del proceso, como tras reiniciar la app. */
    fun newCoordinator() = DefaultAccountCoordinator(
        FirebaseAuthRepository { services.auth() },
        FirestorePerfilRepository { services.firestore() },
        FakeRankingAccountCleanup(),
        InMemoryProgressStore(),
    )

    fun draft(username: String) = RegistrationDraft(
        "Martina", "Gómez", username, Genero.FEMENINO, "AR", LocalDate.of(2010, 5, 20),
    )

    fun password(value: String = "clave1234") = Secret(value)

    private fun reachable(port: Int) = try {
        Socket().use { it.connect(InetSocketAddress("10.0.2.2", port), 1_000) }
        true
    } catch (_: Exception) {
        false
    }

    private fun clearEmulators() {
        for (url in listOf(
            "http://10.0.2.2:9099/emulator/v1/projects/demo-antiadiccion/accounts",
            "http://10.0.2.2:8080/emulator/v1/projects/demo-antiadiccion/databases/(default)/documents",
        )) {
            (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "DELETE"
                connectTimeout = 3_000
                readTimeout = 3_000
            }.also { it.responseCode; it.disconnect() }
        }
    }

    companion object {
        fun <T> await(stage: java.util.concurrent.CompletionStage<T>): T =
            stage.toCompletableFuture().get(30, TimeUnit.SECONDS)
    }
}
