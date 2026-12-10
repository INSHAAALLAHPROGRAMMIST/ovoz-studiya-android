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
        // Gapiring kutubxonasi (model ichida) Hugging Face'dagi Maven omborida
        maven {
            url = uri("https://huggingface.co/islomov/gapi-uz-gapiring-v2/resolve/main/android/maven")
            content { includeGroup("uz.gapi") }
        }
    }
}

rootProject.name = "ovoz-studiya"
include(":app")
