// Módulos do XadrezBruxo (docs/04-arquitetura.md). As regras de dependência entre eles
// são conferidas pela tarefa `verificarArquitetura` (build-logic/.../Arquitetura.kt).
pluginManagement {
    // Plugins de convenção: configuração comum de build, compartilhada pelos módulos
    includeBuild("build-logic")
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    // Repositórios só aqui, para que nenhum módulo traga fontes de dependência por conta própria
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "XadrezBruxo"

include(":app")
include(":feature:menu", ":feature:partida", ":feature:exercito")
include(
    ":core:ui",
    ":core:dominio",
    ":core:regras",
    ":core:personalidade",
    ":core:motor",
    ":core:dialogo",
    ":core:dados",
)
// Utilitários de teste compartilhados; só entra em testImplementation (passo 8)
include(":core:testes")
// Macrobenchmark no aparelho (passo 22): roda à mão, fora do CI
include(":benchmark")
include(":e2e")
