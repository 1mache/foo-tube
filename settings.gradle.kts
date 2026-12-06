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
        // JitPack is added in step 1, for NewPipe Extractor.
    }
}

rootProject.name = "foo-tube"
include(":app")
