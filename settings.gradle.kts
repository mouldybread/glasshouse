pluginManagement {
    // The module build conventions, glassworks.android and glassworks.jvm (#282).
    includeBuild("build-logic")
    repositories {
        google()
        // Google's mirror of Maven Central first, Central itself after it: Central answers bursts with 429 (too many
        // requests), which failed CI's downloads. Gradle picks a repository per module: it moves on to Central only
        // when the mirror doesn't have a module's metadata (a 404), then takes all of that module's files from where
        // it found it. Any other error from the mirror fails the build (docs/ci.md, Caches).
        maven("https://maven-central.storage-download.googleapis.com/maven2/")
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        // Google's mirror of Maven Central first, then Central (why: the comment in pluginManagement above).
        maven("https://maven-central.storage-download.googleapis.com/maven2/")
        mavenCentral()
        // GeckoView comes from Mozilla's repository only. Without exclusiveContent Gradle asks Google and Maven
        // Central for it first, and any error there other than a 404 drops GeckoView from the build (2026-11-17).
        exclusiveContent {
            forRepository { maven("https://maven.mozilla.org/maven2/") }
            filter { includeGroup("org.mozilla.geckoview") }
        }
    }
}

rootProject.name = "glassworks"
// Glassworks for generic Android (#23): its own app, dev.glassworks.generic_android.
include(":generic-android")
project(":generic-android").projectDir = file("frames/generic-android/android")

// Reusable libraries extracted from the app (each has its own README).
include(":esphome-api")
project(":esphome-api").projectDir = file("libs/esphome-api")
include(":esphome-api-android")
project(":esphome-api-android").projectDir = file("libs/esphome-api-android")

// Glassworks modules (#21): the pane API, the core, engines and panes. The generic app above depends on them.
include(":glassworks-pane-api")
project(":glassworks-pane-api").projectDir = file("pane-api")
include(":glassworks-core")
project(":glassworks-core").projectDir = file("core")
include(":engine-gecko")
project(":engine-gecko").projectDir = file("engines/engine-gecko")
// Vitro, the native renderer the app tries before Gecko.
include(":engine-vitro")
project(":engine-vitro").projectDir = file("engines/engine-vitro")
// Libraries upstream's Vitro depends on, copied unmodified with it (docs/vitro-sync.md).
include(":sendspin")
project(":sendspin").projectDir = file("libs/sendspin")
include(":synced-audio")
project(":synced-audio").projectDir = file("libs/synced-audio")
include(":ha-webrtc")
project(":ha-webrtc").projectDir = file("libs/ha-webrtc")
