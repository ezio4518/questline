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

rootProject.name = "Questline"
include(":androidApp")
include(":androidPanel")
include(":benchmark")
include(":androidSystem")
include(":core:model")
include(":core:rules")
include(":core:sync")
include(":core:words")
include(":core:analytics")
include(":core:data")
include(":core:logging")
include(":core:notices")
include(":core:testing")
include(":feature:components")
include(":feature:details")
include(":feature:today")
include(":feature:upcoming")
include(":feature:vault")
include(":feature:onboarding")
include(":feature:panel")
include(":feature:prompts")
include(":feature:rituals")
include(":feature:settings")
include(":feature:shell")
