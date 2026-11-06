// Regras FIDE: tabuleiro, lances, FEN, PGN, SAN e detector de táticas. Kotlin/JVM puro.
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
