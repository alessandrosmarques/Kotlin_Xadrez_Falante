// Casos de uso e interfaces de repositório. Kotlin/JVM puro.
plugins {
    alias(libs.plugins.xadrezbruxo.jvm.library)
}

dependencies {
    api(project(":core:regras"))
    api(project(":core:personalidade"))
    // Flow nas interfaces de repositório (o menu observa a partida em andamento, passo 27)
    api(libs.kotlinx.coroutines.core)
}
