plugins {
    alias(libs.plugins.azucarillo.android.feature)
}

android {
    namespace = "es.enylrad.azucarillo.feature.editor"
}

dependencies {
    implementation(projects.core.bodymap)
    implementation(projects.core.rotation)
}
