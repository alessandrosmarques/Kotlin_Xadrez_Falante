package io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado

import io.github.alessandrosmarques.xadrezbruxo.dominio.exercito.SkinDaPeca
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
    val skin: SkinDaPeca = SkinDaPeca.CLASSICA,
)

/**
 * A personalidade como a tela mostra (passo 43).
 *
 * @property moral a moral do exército em foco, de 0 a 100, ou `null` sem personalidade.
 * @property rostos o rosto de cada peça com personalidade, pela casa.
 * @property painel a última peça tocada, enquanto ela estiver no tabuleiro.
 * @property skins a skin de cada peça do exército do perfil, pela casa (passo 56); quem não está
 *   usa a clássica.
 * @property nomes o nome de cada personagem no tabuleiro, pela casa, para o leitor de tela (passo 57).
 */
data class PersonalidadeNaTela(
    val moral: Int? = null,
    val rostos: Map<Casa, ExpressaoBase> = emptyMap(),
    val painel: PainelDaPeca? = null,
    val skins: Map<Casa, SkinDaPeca> = emptyMap(),
    val nomes: Map<Casa, String> = emptyMap(),
)

/**
 * Uma peça no resumo da partida (passo 44): de onde a confiança e o XP saíram e aonde chegaram.
 *
 * @property rosto o rosto do humor com a confiança do fim.
 * @property codigo a casa de origem ("torre-a1"), que separa peças do mesmo tipo para o leitor de tela.
 */
data class PecaNoResumo(
    val nome: String,
    val tipo: TipoPeca,
    val rosto: ExpressaoBase,
    val confiancaAntes: Int,
    val confiancaDepois: Int,
    val xpGanho: Int,
    val nivelAntes: Int,
    val nivelDepois: Int,
    val sobreviveu: Boolean,
    val skin: SkinDaPeca = SkinDaPeca.CLASSICA,
    val codigo: String = "",
) {
    /** Se a peça subiu de nível nesta partida. */
    val subiu: Boolean
        get() = nivelDepois > nivelAntes
}

/**
 * O resumo de um exército no fim da partida (passo 44, RF-28), pronto para desenhar.
 *
 * @property pecas na ordem do domínio: quem subiu de nível, depois quem ganhou mais XP.
 * @property quemFala o nome de quem faz a fala de encerramento.
 * @property fala o texto da fala de encerramento, do banco de falas (passo 48), ou `null` sem fala.
 */
data class ResumoNaTela(
    val cor: Cor,
    val moralAntes: Int,
    val moralDepois: Int,
    val pecas: List<PecaNoResumo>,
    val quemFala: String,
    val fala: String?,
)
