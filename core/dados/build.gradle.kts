// Room (perfis, personagens, partidas) e DataStore (configurações) (doc 08).
plugins {
    alias(libs.plugins.xadrezbruxo.android.library)
    // Hilt liga o repositório Room à interface do domínio (o KSP vem junto)
    alias(libs.plugins.xadrezbruxo.android.hilt)
    alias(libs.plugins.room)
}

android {
    namespace = "io.github.alessandrosmarques.xadrezbruxo.dados"
}

room {
    // Esquemas versionados no Git: base dos testes de migração (doc 08)
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    implementation(project(":core:dominio"))

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // Banco em memória na JVM com Robolectric, para os testes rodarem no CI sem emulador
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.junit)
    testImplementation(libs.junit4)
    testRuntimeOnly(libs.junit.vintage.engine)
}
