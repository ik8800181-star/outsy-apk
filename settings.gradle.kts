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

// Foojay toolchain resolver is unnecessary; CI and local builds use an installed JDK 17.

dependencyResolutionManagement {
  repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
  repositories {
    google()
    // Use Google's Maven Central mirror for the two large test-only SDK jars.
    maven("https://maven-central.storage-download.googleapis.com/maven2/") {
      content { includeModule("org.robolectric", "android-all-instrumented") }
    }
    mavenCentral()
  }
}

rootProject.name = "Outsy"

include(":app")
