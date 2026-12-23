pluginManagement {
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

rootProject.name = "apptrace-android"

include(
    ":core:common",
    ":core:network",
    ":core:ui",
    ":domain",
    ":data",
    ":feature:inspector",
    ":feature:feed",
    ":feature:mock",
    ":feature:db",
    ":feature:settings",
    ":feature:detail",
    ":apptrace",
    ":apptrace-no-op",
    ":apptrace-logcat",
    ":apptrace-leaks",
    ":apptrace-profiler",
    ":sample",
)
