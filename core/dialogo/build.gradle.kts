// Banco de falas, seleção e reprodutor de fala com áudio opcional (doc 06, ADR-007).
plugins {
    alias(libs.plugins.xadrezbruxo.android.library)
}

android {
    namespace = "io.github.alessandrosmarques.xadrezbruxo.dialogo"
}

dependencies {
    implementation(project(":core:dominio"))
}
