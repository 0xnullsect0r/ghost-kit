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
    }
}
rootProject.name = "GhostKit"
// PLAN §4: app (phone UI), core (pure Kotlin logic), scan (radio sources + service), data (encrypted store),
// guides (renderer + checklist state). car, wear, sources-radar, sources-esp32 and the engine submodule join later.
include(":app", ":core", ":scan", ":data", ":guides")
