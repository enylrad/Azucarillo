plugins {
    alias(libs.plugins.azucarillo.android.library)
    alias(libs.plugins.azucarillo.android.compose)
}

android {
    namespace = "es.enylrad.azucarillo.core.designsystem"
}

dependencies {
    implementation(libs.androidx.core.ktx)
}
