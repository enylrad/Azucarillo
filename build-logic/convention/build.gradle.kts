plugins {
    `kotlin-dsl`
}

group = "es.enylrad.azucarillo.buildlogic"

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    compileOnly(libs.android.gradlePlugin)
    compileOnly(libs.kotlin.gradlePlugin)
    compileOnly(libs.compose.gradlePlugin)
    compileOnly(libs.ksp.gradlePlugin)
    compileOnly(libs.hilt.gradlePlugin)
    compileOnly(libs.ktlint.gradlePlugin)
}

gradlePlugin {
    plugins {
        register("androidApplication") {
            id = "azucarillo.android.application"
            implementationClass = "es.enylrad.azucarillo.buildlogic.AndroidApplicationConventionPlugin"
        }
        register("androidLibrary") {
            id = "azucarillo.android.library"
            implementationClass = "es.enylrad.azucarillo.buildlogic.AndroidLibraryConventionPlugin"
        }
        register("androidCompose") {
            id = "azucarillo.android.compose"
            implementationClass = "es.enylrad.azucarillo.buildlogic.AndroidComposeConventionPlugin"
        }
        register("androidFeature") {
            id = "azucarillo.android.feature"
            implementationClass = "es.enylrad.azucarillo.buildlogic.AndroidFeatureConventionPlugin"
        }
        register("hilt") {
            id = "azucarillo.hilt"
            implementationClass = "es.enylrad.azucarillo.buildlogic.HiltConventionPlugin"
        }
        register("jvmLibrary") {
            id = "azucarillo.jvm.library"
            implementationClass = "es.enylrad.azucarillo.buildlogic.JvmLibraryConventionPlugin"
        }
    }
}
