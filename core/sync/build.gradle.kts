plugins {
    alias(libs.plugins.azucarillo.android.library)
    alias(libs.plugins.azucarillo.hilt)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "es.enylrad.azucarillo.core.sync"
}

dependencies {
    api(project(":core:backup"))
    api(project(":core:rotation"))
    implementation(project(":core:crypto"))
    implementation(project(":core:preferences"))
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.play.services)
    implementation(libs.kotlinx.serialization.json)
}
