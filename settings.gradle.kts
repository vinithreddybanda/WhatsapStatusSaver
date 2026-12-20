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
rootProject.name = "Whatsap Status"
include(":app", ":mochi-compose", ":mochi-ios", ":mochi-icons", ":mochi-lint")
project(":mochi-compose").projectDir = file("mochi-source/mochi-compose")
project(":mochi-ios").projectDir = file("mochi-source/mochi-ios")
project(":mochi-icons").projectDir = file("mochi-source/mochi-icons")
project(":mochi-lint").projectDir = file("mochi-source/mochi-lint")
