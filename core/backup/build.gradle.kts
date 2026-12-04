plugins {
    alias(libs.plugins.azucarillo.android.library)
    alias(libs.plugins.azucarillo.hilt)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "es.enylrad.azucarillo.core.backup"
}

dependencies {
    api(projects.core.common)
    api(projects.core.rotation)
    implementation(projects.core.preferences)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.documentfile)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)
}
