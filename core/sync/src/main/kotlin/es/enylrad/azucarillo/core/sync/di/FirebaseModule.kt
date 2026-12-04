package es.enylrad.azucarillo.core.sync.di

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import es.enylrad.azucarillo.core.sync.BuildConfig
import es.enylrad.azucarillo.core.sync.data.SyncBackend
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal object FirebaseModule {
    /**
     * The project from `app/google-services.json` when the build has one; otherwise the local
     * emulators, in a debug build made with `-Pazucarillo.firebaseEmulator=<host>`; otherwise none,
     * and sharing is unavailable.
     */
    @Provides
    @Singleton
    fun syncBackend(@ApplicationContext context: Context): SyncBackend? {
        val app = FirebaseApp.getApps(context).firstOrNull() ?: emulatorApp(context) ?: return null
        return SyncBackend(FirebaseAuth.getInstance(app), FirebaseFirestore.getInstance(app))
    }

    private fun emulatorApp(context: Context): FirebaseApp? {
        val host = BuildConfig.FIREBASE_EMULATOR_HOST.takeIf { it.isNotEmpty() } ?: return null
        val options = FirebaseOptions.Builder()
            .setProjectId(EMULATOR_PROJECT_ID)
            .setApplicationId(EMULATOR_APP_ID)
            .setApiKey(EMULATOR_API_KEY)
            .build()
        return FirebaseApp.initializeApp(context, options).also { app ->
            FirebaseFirestore.getInstance(app).useEmulator(host, EMULATOR_FIRESTORE_PORT)
            FirebaseAuth.getInstance(app).useEmulator(host, EMULATOR_AUTH_PORT)
        }
    }
}

/**
 * The emulators' project. Firebase treats any `demo-` project as emulator-only, so nothing can
 * reach a real one. The rules tests (`firebase/test/rules.test.mjs`) and the emulator commands in
 * CLAUDE.md use the same id.
 */
private const val EMULATOR_PROJECT_ID = "demo-azucarillo"

/**
 * The SDK won't start without an app id and an API key, but the emulators ignore them: these are
 * well-formed placeholders, not credentials.
 */
private const val EMULATOR_APP_ID = "1:000000000000:android:0000000000000000"
private const val EMULATOR_API_KEY = "emulator"

/** The emulators' ports, as set under `emulators` in `firebase.json`; change both together. */
private const val EMULATOR_FIRESTORE_PORT = 8080
private const val EMULATOR_AUTH_PORT = 9099
