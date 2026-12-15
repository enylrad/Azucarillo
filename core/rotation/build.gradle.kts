plugins {
    alias(libs.plugins.azucarillo.android.library)
    alias(libs.plugins.azucarillo.hilt)
    alias(libs.plugins.room)
}

android {
    namespace = "es.enylrad.azucarillo.core.rotation"
}

room {
    // Exported schemas let later versions write tested migrations, so the history keeps loading.
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    api(projects.core.common)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.kotlin.test.junit)
    androidTestImplementation(libs.room.testing)
}
