plugins {
    alias(libs.plugins.azucarillo.android.feature)
}

android {
    namespace = "es.enylrad.azucarillo.feature.settings"
}

dependencies {
    implementation(projects.core.backup)
    implementation(projects.core.preferences)
    implementation(projects.core.bodymap)
    implementation(projects.core.rotation)
    implementation(projects.core.sync)
    implementation(libs.androidx.activity.compose)
    // Embeds the updater's settings block; :feature:update exposes it as a public composable.
    implementation(projects.feature.update)
    // Embeds the sharing block; :feature:pairing exposes it as a public composable.
    implementation(projects.feature.pairing)
}
