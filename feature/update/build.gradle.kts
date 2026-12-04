plugins {
    alias(libs.plugins.azucarillo.android.feature)
}

android {
    namespace = "es.enylrad.azucarillo.feature.update"
}

dependencies {
    implementation(projects.core.update)
}
