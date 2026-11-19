package io.github.alessandrosmarques.xadrezbruxo.personalidade.dica

import io.github.alessandrosmarques.xadrezbruxo.personalidade.balanceamento.AlcanceDaDica
import io.github.alessandrosmarques.xadrezbruxo.personalidade.balanceamento.DicaEspontanea
import io.github.alessandrosmarques.xadrezbruxo.personalidade.balanceamento.EscopoDaDica
import io.github.alessandrosmarques.xadrezbruxo.personalidade.balanceamento.NivelDeSabedoria
import io.github.alessandrosmarques.xadrezbruxo.personalidade.confianca.FaixaDeComportamento
import io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade.IdPersonagem
import io.github.alessandrosmarques.xadrezbruxo.regras.geracao.GeradorLegal
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Casa
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Lance
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Posicao
import io.github.alessandrosmarques.xadrezbruxo.regras.taticas.DetectorDeTaticas
import io.github.alessandrosmarques.xadrezbruxo.regras.taticas.Tatica
import kotlin.random.Random

/** Quantos lances da linha principal o arquimago mostra como plano (texto curto na faixa). */
private const val LANCES_DO_PLANO = 4

/**
 * Sal do sorteio da dica espontânea: o mesmo toque também sorteia a obediência (passo 39), e os
 * dois sorteios não podem andar juntos.
 */
private const val SAL_DA_DICA_ESPONTANEA = 0x5D1CA_E5L

/**
 * O que perguntar ao motor para a dica de uma peça (doc 05 §3.2, doc 07 §5).
 *
 * @property lancesProcurados `searchmoves`: só estes lances; vazio é todos os lances do jogador.
 */
data class PedidoDeDica(
    val lancesProcurados: List<Lance>,
    val profundidade: Int,
    val multipv: Int,
)

/** Uma linha que o motor respondeu: o lance, a avaliação (cp, de quem joga) e a continuação. */
data class LinhaDoMotor(
    val lance: Lance,
    val avaliacao: Int,
    val variante: List<Lance>,
)

/** Um aviso que vem junto da dica, conforme o alcance do nível (doc 05 §3.2). */
sealed interface Alerta {
    /** A peça do exército na [casa] está atacada e sem defesa. */
    data class PecaAmeacada(val casa: Casa) : Alerta

    /** Tática do adversário contra nós (garfo, cravada, ameaça de mate…). */
    data class TaticaContra(val tatica: Tatica) : Alerta

    /** Tática a nosso favor. */
    data class TaticaAFavor(val tatica: Tatica) : Alerta
}

/**
 * A dica de uma peça (RF-30, RF-31): o lance sugerido, os alertas e, no arquimago, o plano.
 *
 * @property lance o lance sugerido, ou `null` se a peça não tem o que sugerir (sem lance próprio
 *   no nível baixo, ou o motor não respondeu a tempo).
 * @property plano a continuação da linha principal, a partir do lance sugerido (só no [AlcanceDaDica.PLANO]).
 * @property alternativas os outros lances bons que o motor viu (`MultiPV`).
 */
data class Dica(
    val quem: IdPersonagem,
    val casa: Casa,
    val nivel: NivelDeSabedoria,
    val lance: Lance?,
    val alertas: List<Alerta>,
    val plano: List<Lance>,
    val alternativas: List<Lance>,
)

/**
 * Monta a dica de uma peça a partir do nível de sabedoria (passo 41, doc 05 §3.2). Puro: o motor
 * é chamado por quem usa ([PedidoDeDica] → [LinhaDoMotor]).
 *
 * Peças pouco sábias às vezes dão dicas ruins de propósito: o nível 1 só vê os próprios lances e
 * busca raso ("só conheço meu movimento"); o jogador aprende em quem confiar.
 */
class Conselheiro(private val espontanea: DicaEspontanea) {
    /**
     * O pedido ao motor para a peça na [origem], ou `null` se o nível só deixa a peça olhar os
     * próprios lances e ela não tem nenhum (aí a dica só traz alertas).
     */
    fun pedido(
        nivel: NivelDeSabedoria,
        posicao: Posicao,
        origem: Casa,
    ): PedidoDeDica? {
        val procurados =
            when (nivel.escopo) {
                EscopoDaDica.PROPRIA_PECA -> GeradorLegal.lancesDa(posicao, origem).ifEmpty { return null }
                EscopoDaDica.TODOS -> emptyList()
            }
        return PedidoDeDica(procurados, nivel.profundidade, nivel.multipv)
    }

    /**
     * A dica da peça [quem], na [origem], com as [linhas] do motor (vazias se ele não foi
     * consultado ou falhou). Os alertas saem do detector de táticas do `:core:regras`.
     */
    fun montar(
        posicao: Posicao,
        quem: IdPersonagem,
        origem: Casa,
        nivel: NivelDeSabedoria,
        linhas: List<LinhaDoMotor>,
    ): Dica {
        // O motor respeita o searchmoves, mas a regra do nível não depende disso
        val validas =
            if (nivel.escopo ==
                EscopoDaDica.PROPRIA_PECA
            ) {
                linhas.filter { it.lance.origem == origem }
            } else {
                linhas
            }
        val principal = validas.firstOrNull()
        val comPlano = nivel.alcance >= AlcanceDaDica.PLANO
        return Dica(
            quem = quem,
            casa = origem,
            nivel = nivel,
            lance = principal?.lance,
            alertas = alertas(posicao, origem, nivel.alcance),
            plano = if (comPlano) principal?.variante.orEmpty().take(LANCES_DO_PLANO) else emptyList(),
            alternativas = if (comPlano) validas.drop(1).map { it.lance } else emptyList(),
        )
    }

    /**
     * Se a peça tocada oferece uma dica sem o jogador pedir (RF-30): a leal e a neutra às vezes,
     * a desconfiada e a rebelde nunca. Sorteio com semente, como a recusa (RF-25): tocar de novo
     * no mesmo lance dá o mesmo resultado.
     */
    fun ofereceSozinha(
        faixa: FaixaDeComportamento,
        quem: IdPersonagem,
        semente: Long,
        ply: Int,
    ): Boolean {
        val chance =
            when (faixa) {
                FaixaDeComportamento.LEAL -> espontanea.leal
                FaixaDeComportamento.NEUTRA -> espontanea.neutra
                FaixaDeComportamento.DESCONFIADA, FaixaDeComportamento.REBELDE -> 0.0
            }
        val sorteio = Random(semente xor quem.codigo.hashCode().toLong() xor ply.toLong() xor SAL_DA_DICA_ESPONTANEA)
        return sorteio.nextDouble() < chance
    }

    private fun alertas(
        posicao: Posicao,
        origem: Casa,
        alcance: AlcanceDaDica,
    ): List<Alerta> {
        if (alcance < AlcanceDaDica.AMEACAS_A_SI) return emptyList()
        // O que o adversário pode fazer contra nós são as táticas a favor dele
        val adversario = posicao.vez.oposta
        val penduradas =
            DetectorDeTaticas
                .pecasPenduradas(posicao, adversario)
                .map { it.casa }
                .filter { alcance >= AlcanceDaDica.AMEACAS_A_TODAS || it == origem }
                .map { Alerta.PecaAmeacada(it) }
        if (alcance < AlcanceDaDica.TATICAS) return penduradas
        val contra = DetectorDeTaticas.detectar(posicao, adversario).filterNot { it is Tatica.PecaPendurada }
        val aFavor = DetectorDeTaticas.detectar(posicao, posicao.vez)
        return penduradas + contra.map { Alerta.TaticaContra(it) } + aFavor.map { Alerta.TaticaAFavor(it) }
    }
}
