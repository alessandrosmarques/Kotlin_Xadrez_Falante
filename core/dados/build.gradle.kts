// Room (perfis, personagens, partidas) e DataStore (configurações) (doc 08).
plugins {
    alias(libs.plugins.xadrezbruxo.android.library)
    // Hilt liga o repositório Room à interface do domínio (o KSP vem junto)
    alias(libs.plugins.xadrezbruxo.android.hilt)
    alias(libs.plugins.room)
}

android {
    namespace = "io.github.alessandrosmarques.xadrezbruxo.dados"
    // O MigrationTestHelper lê os esquemas exportados como assets; só nos testes, não no APK
    sourceSets.getByName("test").assets.srcDir("$projectDir/schemas")
    testOptions.unitTests.isIncludeAndroidResources = true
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
    // Configurações do jogador (doc 08, passo 52)
    implementation(libs.androidx.datastore.preferences)

    // Banco em memória na JVM com Robolectric, para os testes rodarem no CI sem emulador
    testImplementation(libs.robolectric)
    // MigrationTestHelper: cria o banco numa versão antiga e confere a migração contra o esquema
    testImplementation(libs.androidx.room.testing)
    testImplementation(libs.androidx.test.junit)
    testImplementation(libs.junit4)
    testRuntimeOnly(libs.junit.vintage.engine)
}

// Com os recursos Android nos testes, o Robolectric monta o ambiente completo e mexe em internos
// do JDK; mesmas opções dos módulos Compose (build-logic, Testes.kt)
tasks.withType<Test>().configureEach {
    jvmArgs(
        "--add-exports=java.base/jdk.internal.access=ALL-UNNAMED",
        "--add-opens=java.base/java.io=ALL-UNNAMED",
    )
}
