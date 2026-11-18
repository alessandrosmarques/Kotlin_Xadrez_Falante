// Confiança, moral, recusa, sabedoria e XP (doc 05). Kotlin/JVM puro.
plugins {
    alias(libs.plugins.xadrezbruxo.jvm.library)
    alias(libs.plugins.kover)
}

dependencies {
    // Tipos de peça e, nos passos 38 a 41, posições e lances: regras FIDE, também Kotlin/JVM puro
    api(project(":core:regras"))
}

// Meta de cobertura do doc 09: o domínio do jogo é onde um erro estraga a partida.
kover {
    reports {
        verify {
            rule {
                minBound(80)
            }
        }
    }
}
