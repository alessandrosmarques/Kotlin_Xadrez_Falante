// Personagens, skins, renomear e reiniciar o exército.
plugins {
    alias(libs.plugins.xadrezbruxo.android.library)
    alias(libs.plugins.xadrezbruxo.android.compose)
}

android {
    namespace = "io.github.alessandrosmarques.xadrezbruxo.feature.exercito"
}

dependencies {
    implementation(project(":core:dominio"))
    implementation(project(":core:ui"))
}
