package io.github.alessandrosmarques.xadrezbruxo.feature.partida.estado

import io.github.alessandrosmarques.xadrezbruxo.personalidade.dica.Alerta
import io.github.alessandrosmarques.xadrezbruxo.personalidade.dica.Dica
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Lance
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Posicao
import io.github.alessandrosmarques.xadrezbruxo.regras.notacao.San
import io.github.alessandrosmarques.xadrezbruxo.regras.taticas.Tatica

/** O tipo de aviso que vem com a dica; a tela escolhe a frase no `strings.xml` (regra 4). */
enum class TipoDeAviso {
    PECA_AMEACADA,
    GARFO,
    CRAVADA,
    PECA_PENDURADA,
    AMEACA_DE_MATE,
    ATAQUE_DESCOBERTO,
}

/**
 * Um aviso da dica, pronto para a tela.
 *
 * @property contra se é uma ameaça contra o exército (`false`: uma chance a nosso favor).
 * @property casa onde olhar, em notação algébrica (`c2`).
 */
data class AvisoNaTela(
    val tipo: TipoDeAviso,
    val contra: Boolean,
    val casa: String,
)

/**
 * A dica de uma peça, pronta para a tela (passo 41). O balão com a fala da peça vem no passo 43;
 * por ora a dica aparece na faixa sob o tabuleiro.
 *
 * @property quem nome do personagem que deu a dica (do `elenco.json`).
 * @property lanceSan o lance sugerido em notação algébrica em português, ou `null`.
 * @property plano a continuação, no arquimago, em notação algébrica.
 * @property espontanea a peça ofereceu a dica ao ser tocada, sem o jogador pedir (RF-30).
 */
data class DicaNaTela(
    val quem: String,
    val lanceSan: String?,
    val avisos: List<AvisoNaTela>,
    val plano: List<String>,
    val espontanea: Boolean,
)

/** A [Dica] do domínio como a tela mostra, com o [nome] do personagem e a notação da [posicao]. */
internal fun Dica.paraTela(
    nome: String,
    posicao: Posicao,
    espontanea: Boolean,
): DicaNaTela =
    DicaNaTela(
        quem = nome,
        lanceSan = lance?.let { San.escrever(posicao, it) },
        avisos = alertas.map { it.paraTela() },
        // O plano começa no lance sugerido: cada lance é escrito na posição de antes dele
        plano = sanDaLinha(posicao, plano),
        espontanea = espontanea,
    )

private fun sanDaLinha(
    posicao: Posicao,
    lances: List<Lance>,
): List<String> {
    var atual = posicao
    return lances.map { lance -> San.escrever(atual, lance).also { atual = atual.aplicar(lance) } }
}

private fun Alerta.paraTela(): AvisoNaTela =
    when (this) {
        is Alerta.PecaAmeacada -> AvisoNaTela(TipoDeAviso.PECA_AMEACADA, contra = true, casa.nome)
        is Alerta.TaticaContra -> tatica.paraTela(contra = true)
        is Alerta.TaticaAFavor -> tatica.paraTela(contra = false)
    }

private fun Tatica.paraTela(contra: Boolean): AvisoNaTela {
    val (tipo, casa) =
        when (this) {
            is Tatica.Garfo -> TipoDeAviso.GARFO to atacante
            is Tatica.Cravada -> TipoDeAviso.CRAVADA to cravada
            is Tatica.PecaPendurada -> TipoDeAviso.PECA_PENDURADA to this.casa
            is Tatica.AmeacaDeMate -> TipoDeAviso.AMEACA_DE_MATE to lance.destino
            is Tatica.AtaqueDescoberto -> TipoDeAviso.ATAQUE_DESCOBERTO to frente
        }
    return AvisoNaTela(tipo, contra, casa.nome)
}
