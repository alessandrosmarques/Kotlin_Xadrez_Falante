// Build incluído com os plugins de convenção do XadrezBruxo. Usa o mesmo catálogo de versões
// do projeto principal, para que as versões dos plugins fiquem num lugar só.
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
    versionCatalogs {
        create("libs") {
            from(files("../gradle/libs.versions.toml"))
        }
    }
}

rootProject.name = "build-logic"
include(":convention")
