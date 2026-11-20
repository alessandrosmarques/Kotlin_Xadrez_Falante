// Banco de falas, seleção e reprodutor de fala com áudio opcional (doc 06, ADR-007).
plugins {
    alias(libs.plugins.xadrezbruxo.android.library)
    // O seletor de falas injetado como a interface Falas do domínio (passo 48)
    alias(libs.plugins.xadrezbruxo.android.hilt)
    // Leitura e validação do banco de falas em JSON (passo 46)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "io.github.alessandrosmarques.xadrezbruxo.dialogo"
}

dependencies {
    implementation(project(":core:dominio"))
    implementation(libs.kotlinx.serialization.json)
}

// O teste do banco lê os JSON direto da pasta: mudar uma fala tem de rodar o teste de novo
tasks.withType<Test>().configureEach {
    inputs.files(fileTree("src/main/assets/falas")).withPropertyName("bancoDeFalas")
}
