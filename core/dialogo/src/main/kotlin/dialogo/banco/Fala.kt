package io.github.alessandrosmarques.xadrezbruxo.dialogo.banco

import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.SituacaoDaFala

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
