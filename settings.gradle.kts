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
    ":core:service",
    ":core:ui",
    ":domain",
    ":data",
    ":feature:inspector",
    ":feature:feed",
    ":feature:mock",
    ":feature:db",
    ":feature:curl",
    ":feature:settings",
    ":feature:detail",
    ":feature:logcat",
    ":feature:leaks",
    ":feature:profiler",
    ":feature:tools",
    ":feature:recomposition",
    ":feature:lifecycle",
    ":apptrace",
    ":apptrace-no-op",
    ":compose-gradle-plugin",
    ":sample",
)
