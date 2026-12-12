pluginManagement {
    repositories {
        google()
        mavenCentral {
            if (System.getenv("HF_CI_MAVEN_MIRROR") == "1") {
                url = uri("https://maven-central.storage-download.googleapis.com/maven2/")
            }
        }
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral {
            if (System.getenv("HF_CI_MAVEN_MIRROR") == "1") {
                url = uri("https://maven-central.storage-download.googleapis.com/maven2/")
            }
        }
    }
}
rootProject.name = "Hortencioflix"
include(":app")
