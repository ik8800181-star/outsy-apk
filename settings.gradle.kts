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
    // Use Google's Maven Central mirror for Robolectric's SDK and native runtime.
    maven("https://maven-central.storage-download.googleapis.com/maven2/") {
      content {
        includeModule("org.robolectric", "android-all-instrumented")
        includeModule("org.robolectric", "nativeruntime-dist-compat")
      }
    }
    mavenCentral()
  }
}

rootProject.name = "Outsy"

include(":app")
