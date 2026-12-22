package io.github.alessandrosmarques.xadrezbruxo.dominio.fala

import io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade.IdPersonagem
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Casa

/** Quantas falas recentes do personagem o sorteio evita repetir (doc 06 §1). */
const val FALAS_SEM_REPETIR = 3

/** As prioridades da fila de balões (doc 06 §1). */
object Prioridade {
    /** Comentários: captura, xeque, promoção, nível e fim da partida. */
    const val COMENTARIO = 1

    /** A peça reclama, mas vai. */
    const val RECLAMACAO = 2

    /** A dica pedida ou espontânea. */
    const val DICA = 3

    /** Ameaça ou tática do adversário. */
    const val ALERTA = 4

    /** A recusa sempre aparece (passo 49). */
    const val RECUSA = 5
}

/**
 * Em que momento a peça fala (doc 06 §1), com a prioridade da fila de balões: a fala de prioridade
 * maior interrompe a atual (recusa 5 > alerta e tática 4 > dica 3 > reclamação 2 > comentários 1).
 *
 * @property codigo o nome no JSON e no id da fala (`gaucho.recusa.003`), estável.
 */
enum class SituacaoDaFala(
    val codigo: String,
    val prioridade: Int,
) {
    DICA("dica", Prioridade.DICA),
    RECUSA("recusa", Prioridade.RECUSA),
    RECLAMACAO("reclamacao", Prioridade.RECLAMACAO),
    CAPTURA_FEITA("captura_feita", Prioridade.COMENTARIO),
    CAPTURADO("capturado", Prioridade.COMENTARIO),
    ALERTA_AMEACA("alerta_ameaca", Prioridade.ALERTA),
    TATICA("tatica", Prioridade.ALERTA),
    XEQUE("xeque", Prioridade.COMENTARIO),
    PROMOCAO("promocao", Prioridade.COMENTARIO),
    SUBIU_NIVEL("subiu_nivel", Prioridade.COMENTARIO),
    VITORIA("vitoria", Prioridade.COMENTARIO),
    DERROTA("derrota", Prioridade.COMENTARIO),
    EMPATE("empate", Prioridade.COMENTARIO),

    /**
     * O lance calmo (02/12/2026): a peça comenta que andou. Tem a prioridade da reclamação para
     * aparecer já na frequência normal, mas só sai numa parte dos lances (`falas` no balanceamento).
     */
    LANCE("lance", Prioridade.RECLAMACAO),
    ;

    /** A situação de cada código. */
    companion object {
        /** A situação do [codigo], ou `null` se ele não existe. */
        fun doCodigo(codigo: String): SituacaoDaFala? = entries.firstOrNull { it.codigo == codigo }
    }
}

/**
 * Quanto as peças falam (RF-34, doc 06 §1): a prioridade mínima da fala que aparece.
 *
 * @property prioridadeMinima pouca = só alerta, tática e recusa; normal = também dica, reclamação e o
 *   comentário do lance calmo; muita = também os outros comentários.
 * @property codigo o valor gravado nas configurações, estável (doc 08).
 */
enum class FrequenciaDeFalas(
    val prioridadeMinima: Int,
    val codigo: String,
) {
    POUCA(Prioridade.ALERTA, "pouca"),
    NORMAL(Prioridade.RECLAMACAO, "normal"),
    MUITA(Prioridade.COMENTARIO, "muita"),
    ;

    /** A frequência de cada código gravado. */
    companion object {
        /** A frequência do [codigo], ou a normal se ele não existe (configuração de outra versão). */
        fun doCodigo(codigo: String?): FrequenciaDeFalas = entries.firstOrNull { it.codigo == codigo } ?: NORMAL
    }
}

/** Um valor para preencher uma variável da fala. */
sealed interface ValorDaVariavel {
    /** Texto pronto, como o nome de uma peça. */
    data class Texto(val texto: String) : ValorDaVariavel

    /** Uma casa, dita por extenso ("é quatro"). */
    data class NaCasa(val casa: Casa) : ValorDaVariavel
}

/**
 * O que a peça vai dizer.
 *
 * @property texto o texto com as variáveis preenchidas, para o balão.
 * @property textoDoAudio o que se grava e, com o áudio ligado, o que o balão mostra (ADR-007).
 */
data class FalaEscolhida(
    val id: String,
    val situacao: SituacaoDaFala,
    val texto: String,
    val textoDoAudio: String,
) {
    /** A prioridade na fila de balões. */
    val prioridade: Int
        get() = situacao.prioridade
}

/**
 * As últimas falas de cada personagem, para o sorteio não repetir. Imutável.
 */
data class MemoriaDeFalas(private val ultimas: Map<IdPersonagem, List<String>> = emptyMap()) {
    /** As últimas falas de [quem], da mais recente para a mais antiga. */
    fun recentes(quem: IdPersonagem): List<String> = ultimas[quem].orEmpty()

    /** A memória depois de [quem] dizer a fala [id]. */
    fun lembrar(
        quem: IdPersonagem,
        id: String,
    ): MemoriaDeFalas = MemoriaDeFalas(ultimas + (quem to (listOf(id) + recentes(quem)).take(FALAS_SEM_REPETIR)))
}

/**
 * O pedido de uma fala: a situação, quem fala e onde estamos na partida (para o sorteio).
 *
 * @property variaveis os valores das variáveis da situação; a que faltar faz a fala usar o
 *   `textoAudio`, que não tem variável.
 */
data class PedidoDeFala(
    val situacao: SituacaoDaFala,
    val quem: IdPersonagem,
    val semente: Long,
    val ply: Int,
    val variaveis: Map<String, ValorDaVariavel> = emptyMap(),
)

/**
 * As falas das peças (passo 48, doc 06): escolhe o que a peça diz numa situação. Implementada no
 * `:core:dialogo` com o banco de falas; as telas só conhecem esta interface (doc 04).
 */
interface Falas {
    /**
     * A fala do [pedido], ou `null` se a [frequencia] cala a situação ou não há fala para ela.
     *
     * @param memoria as últimas falas de cada personagem, para não repetir.
     */
    fun selecionar(
        pedido: PedidoDeFala,
        frequencia: FrequenciaDeFalas,
        memoria: MemoriaDeFalas = MemoriaDeFalas(),
    ): FalaEscolhida?

    /**
     * Todas as falas que [quem] pode dizer, para o jogador gravar com a própria voz (ADR-012): as
     * gerais do sotaque e as do temperamento da peça, na ordem do banco. A promoção só entra para os
     * peões, os únicos que promovem.
     */
    fun falasDaPeca(quem: IdPersonagem): List<FalaParaGravar> = emptyList()
}
