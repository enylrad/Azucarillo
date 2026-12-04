plugins {
    alias(libs.plugins.azucarillo.android.library)
    alias(libs.plugins.azucarillo.hilt)
}

android {
    namespace = "es.enylrad.azucarillo.core.reminders"
}

dependencies {
    implementation(projects.core.rotation)
    implementation(projects.core.designsystem)
    implementation(projects.core.preferences)
    implementation(projects.core.sync)
    implementation(libs.androidx.core.ktx)
    implementation(libs.kotlinx.coroutines.android)
}
