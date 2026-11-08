// Room (perfis, personagens, partidas) e DataStore (configurações) (doc 08).
plugins {
    alias(libs.plugins.xadrezbruxo.android.library)
}

android {
    namespace = "io.github.alessandrosmarques.xadrezbruxo.dados"
}

dependencies {
    implementation(project(":core:dominio"))
}
