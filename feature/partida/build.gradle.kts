// Tela do tabuleiro, balões de fala e resumo da partida.
plugins {
    alias(libs.plugins.xadrezbruxo.android.library)
    alias(libs.plugins.xadrezbruxo.android.compose)
    // ViewModel com o repositório injetado (passo 27)
    alias(libs.plugins.xadrezbruxo.android.hilt)
    // Capturas do cartão de resultado (passo 26), como no :core:ui
    alias(libs.plugins.roborazzi)
}

android {
    namespace = "io.github.alessandrosmarques.xadrezbruxo.feature.partida"
}

roborazzi {
    // Referências versionadas junto do código: a captura aprovada é a que fica no Git
    outputDir.set(layout.projectDirectory.dir("src/test/screenshots"))
}

dependencies {
    implementation(project(":core:dominio"))
    testImplementation(testFixtures(project(":core:dominio")))
    implementation(project(":core:ui"))
    implementation(libs.androidx.hilt.navigation.compose)

    // PartidaViewModel (passo 24): ViewModel, viewModel() no Compose e coleta do StateFlow
    implementation(libs.androidx.lifecycle.viewmodel)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)

    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
}
