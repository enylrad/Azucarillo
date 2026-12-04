plugins {
    alias(libs.plugins.azucarillo.android.feature)
}

android {
    namespace = "es.enylrad.azucarillo.feature.home"
}

dependencies {
    implementation(projects.core.bodymap)
    implementation(projects.core.rotation)
    implementation(projects.core.sync)
    implementation(projects.feature.pairing)
    implementation(projects.feature.editor)
}
