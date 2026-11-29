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

include(":core:common")
include(":core:crypto")
include(":core:preferences")
include(":core:ui")
include(":core:designsystem")
include(":core:update")
include(":feature:update")
include(":core:rotation")
include(":core:bodymap")
include(":feature:home")
include(":feature:sites")
include(":feature:history")
include(":core:reminders")
include(":feature:settings")
