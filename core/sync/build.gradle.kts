plugins {
    alias(libs.plugins.azucarillo.android.library)
    alias(libs.plugins.azucarillo.hilt)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "es.enylrad.azucarillo.core.sync"
    buildFeatures {
        buildConfig = true
    }
    defaultConfig {
        // Debug builds can use the local Firebase emulators instead of a real project, to test
        // sharing between two emulators: -Pazucarillo.firebaseEmulator=127.0.0.1, with
        // `adb reverse tcp:9099 tcp:9099` and `tcp:8080` on each one. (10.0.2.2 doesn't work:
        // apps go out through the emulator's Wi-Fi, which can't reach the host PC.)
        val emulatorHost = providers.gradleProperty("azucarillo.firebaseEmulator").orNull.orEmpty()
        buildConfigField("String", "FIREBASE_EMULATOR_HOST", "\"$emulatorHost\"")
    }
    buildTypes {
        release {
            buildConfigField("String", "FIREBASE_EMULATOR_HOST", "\"\"")
        }
    }
}

dependencies {
    api(project(":core:backup"))
    api(project(":core:rotation"))
    implementation(project(":core:crypto"))
    implementation(project(":core:designsystem"))
    implementation(project(":core:preferences"))
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.play.services)
    implementation(libs.kotlinx.serialization.json)
}
