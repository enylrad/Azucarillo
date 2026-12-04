plugins {
    alias(libs.plugins.azucarillo.android.library)
    alias(libs.plugins.azucarillo.android.compose)
}

android {
    namespace = "es.enylrad.azucarillo.core.ui"
}

dependencies {
    implementation(libs.androidx.activity.compose)
}
