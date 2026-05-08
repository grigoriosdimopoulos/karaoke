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

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "KaraokeFlow"

include(":app")

include(":core:audio")
include(":core:ml")
include(":core:data")
include(":core:database")
include(":core:domain")
include(":core:ui")
include(":core:network")
include(":core:common")

include(":feature:library")
include(":feature:processing")
include(":feature:player")
include(":feature:settings")
