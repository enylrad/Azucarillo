import java.util.Properties

plugins {
    alias(libs.plugins.azucarillo.android.application)
    alias(libs.plugins.azucarillo.android.compose)
    alias(libs.plugins.azucarillo.hilt)
    alias(libs.plugins.kotlin.serialization)
}

// Firebase configuration for sharing with the parents' phones (core:sync). Downloaded from the
// Firebase console to app/google-services.json and never committed. Without it the app builds the
// same, with sharing unavailable, so tests and debug builds don't need it.
if (file("google-services.json").exists()) {
    apply(plugin = libs.plugins.google.services.get().pluginId)
}

// Release signing from keystore.properties at the project root (storeFile, storePassword, keyAlias,
// keyPassword). It holds the keystore passwords, so it is never committed; without it the release
// build is left unsigned. Every release must be signed with the same key, or Android refuses to
// install it over the previous one and the in-app updater stops working.
val keystoreProperties = rootProject.file("keystore.properties").takeIf { it.exists() }?.let { file ->
    Properties().apply { file.inputStream().use { load(it) } }
}

android {
    namespace = "es.enylrad.azucarillo"

    defaultConfig {
        applicationId = "es.enylrad.azucarillo"
        versionCode = 8
        versionName = "0.6.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (keystoreProperties != null) {
            create("release") {
                storeFile = rootProject.file(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.findByName("release")
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }

    androidResources {
        // English is the default; Spanish or Valencian is used when the device or the per-app language
        // setting (Settings > Apps > Azucarillo > Language, Android 13+) asks for it. The generated locale
        // config is what makes the app show up in that system page.
        generateLocaleConfig = true
        localeFilters += listOf("en", "es", "ca")
    }

    buildFeatures {
        buildConfig = true
    }

    testOptions {
        // The localization test reads every module's sources; never serve it from the cache.
        unitTests.all { it.outputs.upToDateWhen { false } }
    }
}

dependencies {
    implementation(projects.core.backup)
    implementation(projects.core.common)
    implementation(projects.core.designsystem)
    implementation(projects.core.preferences)
    implementation(projects.core.reminders)
    implementation(projects.core.sync)
    implementation(projects.core.update)
    implementation(projects.feature.editor)
    implementation(projects.feature.fingers)
    implementation(projects.feature.history)
    implementation(projects.feature.home)
    implementation(projects.feature.pairing)
    implementation(projects.feature.settings)
    implementation(projects.feature.sites)
    implementation(projects.feature.update)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.hilt.navigation.compose)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.junit)
    testImplementation(libs.kotlin.test.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
