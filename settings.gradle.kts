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
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "PizzeriaApp"
// Estructura modular:
//  :ui          -> aplicación Android (Jetpack Compose, ViewModel, LiveData)
//  :datos       -> entidades, reglas de negocio y repositorio (Kotlin puro + corrutinas)
//  :utilidades  -> validaciones, formato y manejo de errores (Kotlin puro)
include(":ui")
include(":datos")
include(":utilidades")
