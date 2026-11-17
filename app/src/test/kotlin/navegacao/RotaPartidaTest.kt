package io.github.alessandrosmarques.xadrezbruxo.navegacao

import io.github.alessandrosmarques.xadrezbruxo.feature.partida.ARGUMENTO_CONTINUAR
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.ARGUMENTO_CONTROLE_DE_TEMPO
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.ARGUMENTO_COR_DO_JOGADOR
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.ARGUMENTO_GIRAR
import io.github.alessandrosmarques.xadrezbruxo.feature.partida.ARGUMENTO_NIVEL_IA
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import org.junit.jupiter.api.Test

class RotaPartidaTest {
    @Test
    fun `deve usar os nomes de argumento que o PartidaViewModel le`() {
        // A navegação entrega cada propriedade da rota no SavedStateHandle com o nome dela
        val descritor = RotaPartida.serializer().descriptor
        val nomes = (0 until descritor.elementsCount).map { descritor.getElementName(it) }

        nomes shouldContainExactlyInAnyOrder
            listOf(
                ARGUMENTO_CONTROLE_DE_TEMPO,
                ARGUMENTO_GIRAR,
                ARGUMENTO_CONTINUAR,
                ARGUMENTO_NIVEL_IA,
                ARGUMENTO_COR_DO_JOGADOR,
            )
    }
}
