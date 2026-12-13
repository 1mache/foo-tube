// Where Gradle looks for plugins and libraries, and which modules make up the build.
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    // Modules may not declare their own repositories: one place to audit where code comes from.
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        // JitPack builds GitHub repos on demand. Only used for NewPipe Extractor and its
        // GitHub-hosted dependencies (e.g. nanojson), so other libraries can't sneak in from it.
        maven("https://jitpack.io") {
            content { includeGroupByRegex("com\\.github\\..*") }
        }
    }
}

rootProject.name = "foo-tube"
include(":app")
