package com.launcher.antiadiccion.data.ranking

import android.content.Context
import android.content.pm.ApplicationInfo
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings

class FirebaseRankingServices(private val context: Context) {
    private val emulatorEnabled = isEmulatorRequested(context)
    private val app = FirebaseApp.getApps(context).firstOrNull()
        ?: FirebaseApp.initializeApp(context)
        ?: if (emulatorEnabled) initializeDemoApp(context) else null
    private var firestore: FirebaseFirestore? = null

    fun currentUser(): FirebaseUser? = auth().currentUser

    @Synchronized
    fun auth(): FirebaseAuth {
        val authentication = FirebaseAuth.getInstance(requireConfiguredApp())
        if (emulatorEnabled && !authEmulatorConnected) {
            authentication.useEmulator(EMULATOR_HOST, AUTH_EMULATOR_PORT)
            authEmulatorConnected = true
        }
        return authentication
    }

    @Synchronized
    fun firestore(): FirebaseFirestore {
        firestore?.let { return it }
        return FirebaseFirestore.getInstance(requireConfiguredApp()).also { database ->
            database.firestoreSettings = FirebaseFirestoreSettings.Builder()
                .setPersistenceEnabled(false)
                .build()
            if (emulatorEnabled && !firestoreEmulatorConnected) {
                database.useEmulator(EMULATOR_HOST, FIRESTORE_EMULATOR_PORT)
                firestoreEmulatorConnected = true
            }
            firestore = database
        }
    }

    private fun requireConfiguredApp(): FirebaseApp =
        app ?: error(
            "Firebase no está configurado. Añade app/google-services.json para habilitar el ranking.",
        )

    companion object {
        /** Propiedad que activan solo las pruebas instrumentadas; se ignora en compilaciones release. */
        const val EMULATOR_PROPERTY = "antiadiccion.firebase.emulator"
        private const val EMULATOR_HOST = "10.0.2.2"
        private const val AUTH_EMULATOR_PORT = 9099
        private const val FIRESTORE_EMULATOR_PORT = 8080

        @Volatile
        private var authEmulatorConnected = false

        @Volatile
        private var firestoreEmulatorConnected = false

        private fun isEmulatorRequested(context: Context): Boolean {
            val debuggable = context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
            return debuggable && System.getProperty(EMULATOR_PROPERTY) == "true"
        }

        private fun initializeDemoApp(context: Context): FirebaseApp? = try {
            FirebaseApp.initializeApp(
                context,
                FirebaseOptions.Builder()
                    .setApplicationId("1:1:android:demo")
                    .setApiKey("demo-key")
                    .setProjectId("demo-antiadiccion")
                    .build(),
                "emulator",
            )
        } catch (_: IllegalStateException) {
            FirebaseApp.getInstance("emulator")
        }
    }
}
