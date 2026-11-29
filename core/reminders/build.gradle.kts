plugins {
    alias(libs.plugins.azucarillo.android.library)
    alias(libs.plugins.azucarillo.hilt)
}

android {
    namespace = "es.enylrad.azucarillo.core.reminders"
}

dependencies {
    implementation(project(":core:rotation"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.kotlinx.coroutines.android)
}
