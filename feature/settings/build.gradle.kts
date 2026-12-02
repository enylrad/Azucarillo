plugins {
    alias(libs.plugins.azucarillo.android.feature)
}

android {
    namespace = "es.enylrad.azucarillo.feature.settings"
}

dependencies {
    implementation(project(":core:backup"))
    implementation(project(":core:preferences"))
    implementation(project(":core:bodymap"))
    implementation(project(":core:rotation"))
    implementation(project(":core:sync"))
    implementation(libs.androidx.activity.compose)
    // Embeds the updater's settings block; :feature:update exposes it as a public composable.
    implementation(project(":feature:update"))
    // Embeds the sharing block; :feature:pairing exposes it as a public composable.
    implementation(project(":feature:pairing"))
}
