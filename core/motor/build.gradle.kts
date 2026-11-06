// Processo Stockfish, cliente UCI, níveis de ELO e análise (doc 07).
plugins {
    alias(libs.plugins.xadrezbruxo.android.library)
}

android {
    namespace = "io.github.alessandrosmarques.xadrezbruxo.motor"
}

dependencies {
    implementation(project(":core:dominio"))
}
