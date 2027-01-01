package com.delata.data.firebase

import android.content.Context
import com.delata.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase

object FirebaseBootstrap {
    private const val EMULATOR_APP_NAME = "delata_emulator"
    private const val EMULATOR_PROJECT_ID = "delata-spark-dev"
    private const val EMULATOR_AUTH_PORT = 9099
    private const val EMULATOR_RTDB_PORT = 9000

    @Volatile
    private var emulatorConfiguredHost: String? = null

    sealed interface Status {
        data class Ready(
            val auth: FirebaseAuth,
            val database: FirebaseDatabase,
            val isEmulator: Boolean
        ) : Status

        data object NotConfigured : Status
    }

    fun hasDefaultGoogleServices(context: Context): Boolean =
        FirebaseApp.getApps(context).any { it.name == FirebaseApp.DEFAULT_APP_NAME }

    @Synchronized
    fun resolve(
        context: Context,
        useLocalEmulator: Boolean,
        emulatorHost: String
    ): Status {
        // In debug builds, allow explicit connection to local Firebase Emulator Suite (zero cost).
        if (BuildConfig.DEBUG && useLocalEmulator) {
            val host = emulatorHost.trim().ifBlank { "10.0.2.2" }
            val existingApp = FirebaseApp.getApps(context).firstOrNull { it.name == EMULATOR_APP_NAME }
            if (existingApp != null && emulatorConfiguredHost != null && emulatorConfiguredHost != host) {
                runCatching { existingApp.delete() }
                emulatorConfiguredHost = null
            }
            val app = FirebaseApp.getApps(context).firstOrNull { it.name == EMULATOR_APP_NAME }
                ?: run {
                    val options = FirebaseOptions.Builder()
                        .setProjectId(EMULATOR_PROJECT_ID)
                        .setApplicationId("1:123456789000:android:delatalocalemulator")
                        .setApiKey("demo-emulator-api-key")
                        .setDatabaseUrl("http://$host:$EMULATOR_RTDB_PORT/?ns=$EMULATOR_PROJECT_ID-default-rtdb")
                        .build()
                    FirebaseApp.initializeApp(context, options, EMULATOR_APP_NAME)
                }
            val auth = FirebaseAuth.getInstance(app)
            val db = FirebaseDatabase.getInstance(app)
            if (emulatorConfiguredHost != host) {
                runCatching {
                    auth.useEmulator(host, EMULATOR_AUTH_PORT)
                    db.useEmulator(host, EMULATOR_RTDB_PORT)
                    db.setPersistenceEnabled(false)
                }
                emulatorConfiguredHost = host
            }
            return Status.Ready(auth = auth, database = db, isEmulator = true)
        }

        // Production / standard Spark project configured via app/google-services.json
        val defaultApp = FirebaseApp.getApps(context).firstOrNull { it.name == FirebaseApp.DEFAULT_APP_NAME }
            ?: runCatching { FirebaseApp.initializeApp(context) }.getOrNull()
            ?: return Status.NotConfigured

        return runCatching {
            val auth = FirebaseAuth.getInstance(defaultApp)
            val db = FirebaseDatabase.getInstance(defaultApp)
            Status.Ready(auth = auth, database = db, isEmulator = false)
        }.getOrDefault(Status.NotConfigured)
    }
}
