// Utilitários de teste compartilhados: semente fixa, posições por FEN e dispatcher principal
// de teste (passo 8). Kotlin/JVM puro; os outros módulos só o usam em testImplementation.
plugins {
    alias(libs.plugins.xadrezbruxo.jvm.library)
}

dependencies {
    // api: quem usa a extensão do dispatcher também precisa ver as APIs do JUnit e das coroutines
    api(platform(libs.junit.bom))
    api(libs.junit.jupiter)
    api(libs.kotlinx.coroutines.test)
}
