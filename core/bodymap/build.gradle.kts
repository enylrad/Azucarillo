plugins {
    alias(libs.plugins.azucarillo.android.library)
    alias(libs.plugins.azucarillo.android.compose)
}

android {
    namespace = "es.enylrad.azucarillo.core.bodymap"
}

dependencies {
    api(projects.core.rotation)
    implementation(projects.core.designsystem)
}
