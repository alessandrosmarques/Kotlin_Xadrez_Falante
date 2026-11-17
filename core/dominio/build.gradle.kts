// Casos de uso e interfaces de repositório. Kotlin/JVM puro.
plugins {
    alias(libs.plugins.xadrezbruxo.jvm.library)
    // Carregador tipado do balanceamento.json (doc 15 §10, passo 32)
    alias(libs.plugins.kotlin.serialization)
    // Dublês de teste (repositório em memória) que as features usam nos testes delas (passo 28)
    `java-test-fixtures`
}

dependencies {
    api(project(":core:regras"))
    api(project(":core:personalidade"))
    // Flow nas interfaces de repositório (o menu observa a partida em andamento, passo 27)
    api(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.serialization.json)
}
