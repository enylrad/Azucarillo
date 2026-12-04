plugins {
    alias(libs.plugins.azucarillo.android.feature)
}

android {
    namespace = "es.enylrad.azucarillo.feature.pairing"
}

dependencies {
    implementation(projects.core.preferences)
    implementation(projects.core.rotation)
    implementation(projects.core.sync)
    // Draws the pairing QR.
    implementation(libs.zxing.core)
    // Google's ready-made scanner: no camera permission or camera code in the app.
    implementation(libs.play.services.code.scanner)
}
