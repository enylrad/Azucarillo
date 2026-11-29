plugins {
    alias(libs.plugins.azucarillo.android.feature)
}

android {
    namespace = "es.enylrad.azucarillo.feature.editor"
}

dependencies {
    implementation(project(":core:bodymap"))
    implementation(project(":core:rotation"))
}
