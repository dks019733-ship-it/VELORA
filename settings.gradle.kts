pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        // NewPipeExtractor is published via JitPack.
        maven("https://jitpack.io")
    }
}

rootProject.name = "VELORA"

// Build speed: reuse task outputs from earlier builds and run modules in parallel.
// Needs ~/.gradle/caches/build-cache-1 persisted between CI runs (see workflow).
gradle.startParameter.isBuildCacheEnabled = true
gradle.startParameter.isParallelProjectExecutionEnabled = true
include(":shared")
include(":sharedUi")

// Optional Apple Music blur renderer.
// Public VELORA checkouts must remain buildable without the private reference repo.
// app/build.gradle.kts adds the project dependency only when this module is present.
if (file("private/applemusicblur/build.gradle.kts").exists()) {
    include(":applemusicblur")
    project(":applemusicblur").projectDir = file("private/applemusicblur")
}

include(":app")
