// Confiança, moral, recusa, sabedoria e XP (doc 05). Kotlin/JVM puro.
plugins {
    alias(libs.plugins.xadrezbruxo.jvm.library)
    alias(libs.plugins.kover)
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
