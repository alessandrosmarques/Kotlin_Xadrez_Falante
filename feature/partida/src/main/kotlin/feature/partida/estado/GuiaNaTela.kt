package io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado

import io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade.IdPersonagem
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Casa
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor

/** O que cada passo da primeira partida guiada explica; a tela escolhe a frase no `strings.xml`. */
enum class AssuntoDoGuia {
    OPINIAO,
    CONFIANCA,
    RECUSA,
    DICA,
    ROSTO,
}

/** Quem explica cada assunto, pela ordem: o rei abre e fecha, e cada peça fala do que sabe. */
private val ROTEIRO =
    listOf(
        AssuntoDoGuia.OPINIAO to "rei-e1",
        AssuntoDoGuia.CONFIANCA to "cavalo-g1",
        AssuntoDoGuia.RECUSA to "peao-e2",
        AssuntoDoGuia.DICA to "dama-d1",
        AssuntoDoGuia.ROSTO to "rei-e1",
    )

/**
 * Um passo da primeira partida guiada (passo 52): uma peça do jogador explica, num balão, que as
 * peças têm opinião, que podem recusar e como pedir dica.
 *
 * @property quem o nome do personagem que explica.
 * @property casa onde ele está, para o balão.
 * @property numero o passo, de 1 a [total].
 */
data class GuiaNaTela(
    val assunto: AssuntoDoGuia,
    val quem: String,
    val casa: Casa,
    val numero: Int,
    val total: Int,
)

/** O roteiro da primeira partida guiada para o exército da [cor], com o nome de cada personagem. */
internal fun roteiroDoGuia(
    cor: Cor,
    nomeDe: (IdPersonagem) -> String,
): List<GuiaNaTela> =
    ROTEIRO.mapIndexed { i, (assunto, codigo) ->
        val id = requireNotNull(IdPersonagem.doCodigo(codigo))
        GuiaNaTela(assunto, nomeDe(id), id.casaInicial(cor), i + 1, ROTEIRO.size)
    }
