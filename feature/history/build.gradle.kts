plugins {
    alias(libs.plugins.azucarillo.android.feature)
}

android {
    namespace = "es.enylrad.azucarillo.feature.history"
}

dependencies {
    implementation(projects.core.bodymap)
    implementation(projects.core.rotation)
    implementation(projects.core.sync)
    implementation(projects.feature.editor)
}
