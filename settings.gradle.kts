pluginManagement {
    includeBuild("build-logic")
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "Azucarillo"
enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

include(":app")

include(":core:backup")
include(":core:bodymap")
include(":core:common")
include(":core:crypto")
include(":core:designsystem")
include(":core:preferences")
include(":core:reminders")
include(":core:rotation")
include(":core:sync")
include(":core:ui")
include(":core:update")

include(":feature:editor")
include(":feature:fingers")
include(":feature:history")
include(":feature:pairing")
include(":feature:home")
include(":feature:settings")
include(":feature:sites")
include(":feature:update")

// Only tests: what the repository must always hold.
include(":quality")
