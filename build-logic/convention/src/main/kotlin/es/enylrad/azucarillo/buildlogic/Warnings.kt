package es.enylrad.azucarillo.buildlogic

import com.android.build.api.dsl.Lint
import org.jetbrains.kotlin.gradle.dsl.KotlinJvmCompilerOptions

/** The Kotlin compiler refuses any warning, including its extra ones: an unused variable is only reported there. */
internal fun KotlinJvmCompilerOptions.refuseWarnings() {
    allWarningsAsErrors.set(true)
    extraWarnings.set(true)
}

/** Android Lint refuses any warning, except what only says that a newer version exists. */
internal fun Lint.refuseWarnings() {
    warningsAsErrors = true
    // They depend on the day and not on the change: as errors, they would stop a pull request that did nothing wrong.
    informational += listOf("AndroidGradlePluginVersion", "GradleDependency", "NewerVersionAvailable")
}
