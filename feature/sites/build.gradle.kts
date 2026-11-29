plugins {
    alias(libs.plugins.azucarillo.android.feature)
}

android {
    namespace = "es.enylrad.azucarillo.feature.sites"
}

dependencies {
    implementation(project(":core:bodymap"))
    implementation(project(":core:rotation"))
}
