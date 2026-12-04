plugins {
    alias(libs.plugins.azucarillo.android.feature)
}

android {
    namespace = "es.enylrad.azucarillo.feature.sites"
}

dependencies {
    implementation(projects.core.bodymap)
    implementation(projects.core.rotation)
}
