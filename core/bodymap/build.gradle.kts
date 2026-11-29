plugins {
    alias(libs.plugins.azucarillo.android.library)
    alias(libs.plugins.azucarillo.android.compose)
}

android {
    namespace = "es.enylrad.azucarillo.core.bodymap"
}

dependencies {
    api(project(":core:rotation"))
    implementation(project(":core:designsystem"))
}
