package io.github.alessandrosmarques.xadrezbruxo.personalidade.balanceamento

import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.TipoPeca

/**
 * XP de cada evento (doc 05 §3.3). XP nunca diminui: todo valor é zero ou positivo.
 *
 * @property capturaPorValor multiplicado pelo [valorDaPeca] capturada.
 * @property valorDaPeca valor de cada peça capturável (o rei não é capturado).
 * @property capturada XP da peça que foi capturada: ela aprende com o erro.
 * @property sobreviver XP de quem está no tabuleiro no fim da partida.
 */
data class TabelaDeXp(
    val participar: Int,
    val lance: Int,
    val capturaPorValor: Int,
    val valorDaPeca: Map<TipoPeca, Int>,
    val xeque: Int,
    val xequeMate: Int,
    val dicaSeguida: Int,
    val capturada: Int,
    val sobreviver: Int,
    val vitoria: Int,
    val empate: Int,
    val promocao: Int,
) {
    init {
        val valores =
            mapOf(
                "participar" to participar,
                "lance" to lance,
                "captura_por_valor" to capturaPorValor,
                "xeque" to xeque,
                "xeque_mate" to xequeMate,
                "dica_seguida" to dicaSeguida,
                "capturada" to capturada,
                "sobreviver" to sobreviver,
                "vitoria" to vitoria,
                "empate" to empate,
                "promocao" to promocao,
            )
        valores.forEach { (campo, valor) -> exigir(valor >= 0, "xp.$campo") { "XP nunca diminui: $valor" } }
        val capturaveis = TipoPeca.entries.toSet() - TipoPeca.REI
        exigir(valorDaPeca.keys == capturaveis, "xp.valor_da_peca") {
            "precisa de um valor para cada peça menos o rei (${capturaveis.joinToString { it.name.lowercase() }})"
        }
        exigir(valorDaPeca.values.all { it > 0 }, "xp.valor_da_peca") { "valores precisam ser positivos: $valorDaPeca" }
    }

    /** XP por capturar uma peça do [tipo]. */
    fun porCaptura(tipo: TipoPeca): Int = capturaPorValor * valorDaPeca.getValue(tipo)
}
