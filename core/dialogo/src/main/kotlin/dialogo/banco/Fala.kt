package io.github.alessandrosmarques.xadrezbruxo.dialogo.banco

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
    ;

    /** A situação de cada código. */
    companion object {
        /** A situação do [codigo], ou `null` se ele não existe. */
        fun doCodigo(codigo: String): SituacaoDaFala? = entries.firstOrNull { it.codigo == codigo }
    }
}

/**
 * As variáveis que uma fala pode usar (doc 06 §1): o nome entre chaves no texto. As casas são
 * ditas por extenso no preenchimento ("é quatro"), no passo 48.
 */
object VariaveisDaFala {
    /** Os nomes permitidos, sem as chaves. */
    val PERMITIDAS: Set<String> =
        setOf("peca", "origem", "destino", "alvo", "atacante", "tatica", "nova_peca", "nivel", "jogador")

    private val VARIAVEL = Regex("""\{([^{}]*)\}""")

    /** Os nomes das variáveis usadas no [texto], na ordem, sem as chaves. */
    fun doTexto(texto: String): List<String> = VARIAVEL.findAll(texto).map { it.groupValues[1] }.toList()

    /** O [texto] sem as variáveis, para medir o que é fixo. */
    fun semVariaveis(texto: String): String = VARIAVEL.replace(texto, "")
}

/**
 * Uma fala do banco (doc 06, ADR-007).
 *
 * @property id estável e único: `<sotaque>.<situacao>.<nnn>`. Nunca é reaproveitado; é também o
 *   nome do áudio opcional (`audio/<idioma>/<id>.ogg`).
 * @property textoAudio a versão sem variável, a que se grava; obrigatória quando o [texto] tem
 *   variável.
 * @property temperamentos os temperamentos que preferem esta fala; vazio, ela é geral do sotaque.
 */
data class Fala(
    val id: String,
    val situacao: SituacaoDaFala,
    val texto: String,
    val textoAudio: String? = null,
    val temperamentos: Set<String> = emptySet(),
)

/** As falas de um sotaque num idioma: um arquivo `falas/<idioma>/<sotaque>.json`. */
data class FalasDoSotaque(
    val sotaque: String,
    val idioma: String,
    val versao: Int,
    val falas: List<Fala>,
)
