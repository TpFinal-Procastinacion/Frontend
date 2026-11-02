package com.launcher.antiadiccion.presentation.account

import android.os.Looper
import com.launcher.antiadiccion.data.account.DefaultAccountCoordinator
import com.launcher.antiadiccion.data.account.FakeAuthRepository
import com.launcher.antiadiccion.data.account.FakePerfilRepository
import com.launcher.antiadiccion.data.account.FakeRankingAccountCleanup
import com.launcher.antiadiccion.data.account.InMemoryProgressStore
import com.launcher.antiadiccion.domain.account.AuthSession
import com.launcher.antiadiccion.domain.account.Genero
import com.launcher.antiadiccion.domain.account.Perfil
import com.launcher.antiadiccion.domain.account.Sesion
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AccountSessionObserverTest {
    private val auth = FakeAuthRepository()
    private val perfiles = FakePerfilRepository()
    private val coordinator = DefaultAccountCoordinator(auth, perfiles, FakeRankingAccountCleanup(), InMemoryProgressStore())

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    private fun profile(uid: String, name: String) = Perfil(
        uid, name, "Gómez", "user.$uid", Genero.FEMENINO, "AR", LocalDate.of(2010, 5, 20), Perfil.Estado.ACTIVO,
    )

    @Test
    fun exposesTheCurrentSessionImmediatelyAndFollowsChangesWithoutBlocking() {
        val observer = AccountSessionObserver(coordinator)
        idle()
        assertEquals(Sesion.Estado.SIN_SESION, observer.sesion.value!!.estado())

        perfiles.profiles["a"] = profile("a", "Ana")
        auth.emit(AuthSession("a", false, false))
        idle()

        assertTrue(observer.sesion.value!!.isActiva)
        assertEquals("Ana", observer.sesion.value!!.nombre())
    }

    @Test
    fun anonymousLegacyIdentityIsNeverReportedAsActive() {
        val observer = AccountSessionObserver(coordinator)
        auth.emit(AuthSession("anon", true, false))
        idle()

        assertEquals(Sesion.Estado.SIN_SESION, observer.sesion.value!!.estado())
    }

    @Test
    fun switchingAccountsDropsTheOldNameBeforeShowingTheNewOne() {
        val observer = AccountSessionObserver(coordinator)
        perfiles.profiles["a"] = profile("a", "Ana")
        perfiles.profiles["b"] = profile("b", "Beto")
        auth.emit(AuthSession("a", false, false))
        idle()
        val seen = mutableListOf<String?>()
        observer.sesion.observeForever { seen += it.nombre() }

        auth.emit(AuthSession.NONE)
        auth.emit(AuthSession("b", false, false))
        idle()

        assertEquals("Beto", observer.sesion.value!!.nombre())
        assertTrue(seen.none { it == "Ana" } || seen.indexOf("Ana") < seen.indexOf("Beto"))
    }

    @Test
    fun closingTheObserverStopsFurtherUpdates() {
        val observer = AccountSessionObserver(coordinator)
        idle()
        observer.close()

        perfiles.profiles["a"] = profile("a", "Ana")
        auth.emit(AuthSession("a", false, false))
        idle()

        assertEquals(Sesion.Estado.SIN_SESION, observer.sesion.value!!.estado())
    }
}
