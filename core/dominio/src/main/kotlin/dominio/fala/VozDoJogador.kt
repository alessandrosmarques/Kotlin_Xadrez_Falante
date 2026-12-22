package io.github.alessandrosmarques.xadrezbruxo.dominio.fala

import io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade.IdPersonagem
import kotlinx.coroutines.flow.StateFlow

/**
 * Uma fala que o jogador pode gravar com a própria voz (voz do jogador, 08/12/2026, ADR-012).
 *
 * @property texto o que se lê em voz alta: o `textoAudio` da fala, sem variável, ou o texto dela.
 */
data class FalaParaGravar(
    val id: String,
    val situacao: SituacaoDaFala,
    val texto: String,
)

/**
 * As falas gravadas pelo jogador, por perfil e por peça (ADR-012). Ficam só no aparelho: fora do
 * backup e sem exportar. A gravação vale na partida no lugar da voz padrão da peça; a fala sem
 * gravação segue com a voz padrão.
 */
interface GravacoesDoJogador {
    /** Os ids das falas de [quem] que o [perfil] gravou. */
    fun gravadas(
        perfil: Long,
        quem: IdPersonagem,
    ): Set<String>

    /** Apaga a gravação da fala [id] de [quem]: ela volta à voz padrão. */
    fun apagar(
        perfil: Long,
        quem: IdPersonagem,
        id: String,
    )

    /** Apaga todas as gravações de [quem] no [perfil]. */
    fun apagarTodas(
        perfil: Long,
        quem: IdPersonagem,
    )
}

/** Em que pé está a gravação da fala. */
sealed interface EstadoDaGravacao {
    /** Nada gravando nem esperando decisão. */
    data object Parada : EstadoDaGravacao

    /** O microfone está aberto; para sozinho no [limiteMs]. */
    data class Gravando(
        val decorridoMs: Long,
        val limiteMs: Long,
    ) : EstadoDaGravacao

    /** A gravação terminou e espera o jogador ouvir, salvar ou regravar. */
    data class Rascunho(val duracaoMs: Long) : EstadoDaGravacao

    /** Só silêncio: não há o que salvar. */
    data object Muda : EstadoDaGravacao

    /** O microfone não abriu (sem permissão ou ocupado por outro app). */
    data object SemMicrofone : EstadoDaGravacao
}

/**
 * Grava uma fala por vez com o microfone (ADR-012): tocar para começar e para parar, com limite. Ao
 * parar, corta o silêncio das pontas e iguala o volume; o resultado fica como rascunho até o
 * jogador salvar ou descartar.
 */
interface GravadorDeVoz {
    /** O estado da gravação, para a tela. */
    val estado: StateFlow<EstadoDaGravacao>

    /** Abre o microfone e grava até [parar] ou até [limiteMs]. Descarta o rascunho anterior. */
    fun comecar(limiteMs: Long)

    /** Fecha o microfone; o que foi gravado vira rascunho (ou [EstadoDaGravacao.Muda]). */
    fun parar()

    /** Toca o rascunho. */
    fun ouvirRascunho()

    /**
     * Guarda o rascunho como a voz do [perfil] para a fala [id] de [quem], no lugar da anterior.
     *
     * @return `false` se não havia rascunho ou o arquivo não pôde ser gravado.
     */
    fun salvar(
        perfil: Long,
        quem: IdPersonagem,
        id: String,
    ): Boolean

    /** Joga fora o rascunho e para o que estiver gravando ou tocando. */
    fun descartar()
}
