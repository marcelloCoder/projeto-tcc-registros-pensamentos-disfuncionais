// Onde o Gradle baixa plugins.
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
plugins {
    // Ajuda a achar a versão certa do Java.
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
// Bibliotecas só podem vir destes repositórios.
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

// Nome do projeto e o único módulo compilado.
rootProject.name = "projeto-tcc-registros-pensamentos-disfuncionais"
include(":app")
