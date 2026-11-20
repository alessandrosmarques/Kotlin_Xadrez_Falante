package io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado

import io.github.alessandrosmarques.xadrezbruxo.personalidade.catalogo.ExpressaoBase
import io.github.alessandrosmarques.xadrezbruxo.personalidade.confianca.FaixaDeComportamento
import io.github.alessandrosmarques.xadrezbruxo.personalidade.humor.Humor
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Casa
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.TipoPeca

/**
 * O painel da peça tocada (passo 43, doc 13): quem ela é, como está e o quanto sabe. Os números
 * vêm prontos; a tela só desenha.
 *
 * @property codigo a identidade pela casa de origem (`cavalo-g1`).
 * @property sotaque o nome do sotaque no catálogo (`Gaúcho`).
 * @property confianca a confiança efetiva arredondada (a que decide reclamação e recusa).
 * @property nivel o nível de sabedoria com que a peça começou a partida (sobe só no fim).
 * @property xpDoNivel o XP mínimo do [nivel]; [xpDoProximo] é o do seguinte, ou `null` no último.
 */
data class PainelDaPeca(
    val nome: String,
    val codigo: String,
    val sotaque: String,
    val tipo: TipoPeca,
    val cor: Cor,
    val rosto: ExpressaoBase,
    val humor: Humor,
    val confianca: Int,
    val faixa: FaixaDeComportamento,
    val nivel: Int,
    val niveis: Int,
    val xp: Int,
    val xpDoNivel: Int,
    val xpDoProximo: Int?,
)

/**
 * A personalidade como a tela mostra (passo 43).
 *
 * @property moral a moral do exército em foco, de 0 a 100, ou `null` sem personalidade.
 * @property rostos o rosto de cada peça com personalidade, pela casa.
 * @property painel a última peça tocada, enquanto ela estiver no tabuleiro.
 */
data class PersonalidadeNaTela(
    val moral: Int? = null,
    val rostos: Map<Casa, ExpressaoBase> = emptyMap(),
    val painel: PainelDaPeca? = null,
)
