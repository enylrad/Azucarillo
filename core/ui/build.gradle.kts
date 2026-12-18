plugins {
    alias(libs.plugins.azucarillo.android.library)
    alias(libs.plugins.azucarillo.android.compose)
}

android {
    namespace = "es.enylrad.azucarillo.core.ui"
}

dependencies {
    implementation(libs.androidx.activity.compose)
    constraints {
        implementation(libs.androidx.lifecycle.runtime.compose) {
            because("the older Lifecycle that Compose brings has Lint checks that current Lint can't load")
        }
    }
}
