package com.launcher.antiadiccion.account

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.launcher.antiadiccion.data.account.DataStoreOperationProgressStore
import com.launcher.antiadiccion.domain.account.ProgresoOperacion
import com.launcher.antiadiccion.domain.account.Secret
import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AccountPrivacyTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun appFiles(): List<File> =
        listOf(context.filesDir, context.cacheDir, File(context.applicationInfo.dataDir, "shared_prefs"))
            .flatMap { it.walkTopDown().filter(File::isFile).toList() }

    @Test
    fun progressStoredOnDiskNeverContainsSecretsOrPersonalData() {
        val store = DataStoreOperationProgressStore(context)
        store.save(
            ProgresoOperacion("uid-privacidad", ProgresoOperacion.Tipo.ELIMINACION, ProgresoOperacion.Etapa.PERFIL_MARCADO),
        ).toCompletableFuture().get()
        val password = Secret("clave-super-secreta-1")

        val leaks = appFiles().filter { file ->
            val raw = runCatching { file.readBytes().toString(Charsets.ISO_8859_1) }.getOrDefault("")
            listOf("clave-super-secreta-1", "martina@correo.com", "2010-05-20").any(raw::contains)
        }

        assertFalse("Archivos con datos privados: $leaks", leaks.isNotEmpty())
        assertFalse(password.toString().contains("clave"))
        store.clear("uid-privacidad").toCompletableFuture().get()
    }

    @Test
    fun secretsAreRedactedWhenPrintedAndClearedAfterUse() {
        val secret = Secret("clave-super-secreta-1")

        assertFalse(secret.toString().contains("clave"))
        secret.clear()
        assertFalse(secret.length() > 0)
    }
}
