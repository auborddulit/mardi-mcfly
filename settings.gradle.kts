// Où la fabrication télécharge ses outils. Maven Central répond parfois « trop de demandes » (429)
// aux machines de GitHub : sa copie officielle hébergée par Google est donc essayée avant lui.
// Ça ne concerne que la fabrication : rien de tout ça n'est dans l'app.
pluginManagement {
    repositories {
        google()
        maven(url = "https://maven-central.storage-download.googleapis.com/maven2/") { name = "CopieDeMavenCentral" }
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        maven(url = "https://maven-central.storage-download.googleapis.com/maven2/") { name = "CopieDeMavenCentral" }
        mavenCentral()
    }
}
rootProject.name = "mardi-mcfly"
include(":app")

// Kit graphisme commun, en sous-module Git (kit-graphisme-app/) : thème, couleurs, police et composants.
include(":kit-base")
project(":kit-base").projectDir = file("kit-graphisme-app/kit-base")
include(":kit-compose")
project(":kit-compose").projectDir = file("kit-graphisme-app/kit-compose")
