plugins {
    alias(libs.plugins.azucarillo.android.feature)
}

android {
    namespace = "es.enylrad.azucarillo.feature.fingers"
}

dependencies {
    implementation(projects.core.bodymap)
    implementation(projects.core.rotation)
    implementation(projects.core.sync)
}
