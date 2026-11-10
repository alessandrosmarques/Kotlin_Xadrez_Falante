// Tela do tabuleiro, balões de fala e resumo da partida.
plugins {
    alias(libs.plugins.xadrezbruxo.android.library)
    alias(libs.plugins.xadrezbruxo.android.compose)
}

android {
    namespace = "io.github.alessandrosmarques.xadrezbruxo.feature.partida"
}

dependencies {
    implementation(project(":core:dominio"))
    implementation(project(":core:ui"))

    // Exemplo de teste de ViewModel (passo 8); vira implementation com o PartidaViewModel (passo 20)
    testImplementation(libs.androidx.lifecycle.viewmodel)
}
