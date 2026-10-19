package com.launcher.antiadiccion.data.ranking

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import kotlinx.coroutines.tasks.await

class FirebaseRankingServices(context: Context) {
    private val app = FirebaseApp.getApps(context).firstOrNull()
        ?: FirebaseApp.initializeApp(context)
    private var firestore: FirebaseFirestore? = null

    fun currentUser(): FirebaseUser? = auth().currentUser

    suspend fun ensureAnonymousUser(): FirebaseUser {
        val authentication = auth()
        val existingUser = authentication.currentUser
        if (existingUser != null) return existingUser
        return authentication.signInAnonymously().await().user
            ?: error("Firebase Authentication no devolvió un usuario anónimo.")
    }

    fun auth(): FirebaseAuth = FirebaseAuth.getInstance(requireConfiguredApp())

    @Synchronized
    fun firestore(): FirebaseFirestore {
        firestore?.let { return it }
        return FirebaseFirestore.getInstance(requireConfiguredApp()).also { database ->
            database.firestoreSettings = FirebaseFirestoreSettings.Builder()
                .setPersistenceEnabled(false)
                .build()
            firestore = database
        }
    }

    private fun requireConfiguredApp(): FirebaseApp =
        app ?: error(
            "Firebase no está configurado. Añade app/google-services.json para habilitar el ranking.",
        )
}
