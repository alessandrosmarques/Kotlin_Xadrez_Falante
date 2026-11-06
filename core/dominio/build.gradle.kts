// Casos de uso e interfaces de repositório. Kotlin/JVM puro.
plugins {
    alias(libs.plugins.xadrezbruxo.jvm.library)
}

dependencies {
    api(project(":core:regras"))
    api(project(":core:personalidade"))
}
