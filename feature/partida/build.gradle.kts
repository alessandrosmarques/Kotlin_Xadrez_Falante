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

    // PartidaViewModel (passo 24): ViewModel, viewModel() no Compose e coleta do StateFlow
    implementation(libs.androidx.lifecycle.viewmodel)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
}
