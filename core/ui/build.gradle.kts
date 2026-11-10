// Tema, componentes Compose e desenho do tabuleiro e das peças (doc 13).
plugins {
    alias(libs.plugins.xadrezbruxo.android.library)
    alias(libs.plugins.xadrezbruxo.android.compose)
    // Capturas de tela que protegem a arte de regressões (passo 19)
    alias(libs.plugins.roborazzi)
}

android {
    namespace = "io.github.alessandrosmarques.xadrezbruxo.ui"
}

roborazzi {
    // Referências versionadas junto do código: a captura aprovada é a que fica no Git
    outputDir.set(layout.projectDirectory.dir("src/test/screenshots"))
}

dependencies {
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
}
