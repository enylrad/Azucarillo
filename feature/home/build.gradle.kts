plugins {
    alias(libs.plugins.azucarillo.android.feature)
}

android {
    namespace = "es.enylrad.azucarillo.feature.home"
}

dependencies {
    implementation(project(":core:bodymap"))
    implementation(project(":core:rotation"))
    implementation(project(":core:sync"))
    implementation(project(":feature:pairing"))
    implementation(project(":feature:editor"))
}
