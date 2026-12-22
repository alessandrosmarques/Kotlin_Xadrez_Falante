package io.github.alessandrosmarques.xadrezbruxo.dominio.fala

import io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade.IdPersonagem

/**
 * Quem dá voz à fala (passo 50, ADR-007). O balão aparece sempre; o reprodutor só decide se toca
 * um áudio junto. Na v1 há o [ReprodutorSomenteTexto] e o reprodutor de áudio indexado do
 * `:core:dialogo`; um TTS pode entrar depois sem mudar quem chama.
 *
 * Desde 02/12/2026 o áudio é **por peça**: a mesma fala do sotaque pode ter voz numa peça e não em
 * outra do mesmo sotaque (ADR-007, atualização).
 */
interface ReprodutorDeFala {
    /**
     * A fala [id], dita por [quem], vai aparecer: toca o áudio dela para essa peça, se houver.
     *
     * @return `true` se o áudio está tocando: aí o balão mostra o `textoAudio`, para o que se lê
     *   ser igual ao que se ouve.
     */
    fun tocar(
        id: String,
        quem: IdPersonagem,
    ): Boolean

    /** A fala saiu da tela antes do fim: o áudio dela para. */
    fun parar()

    /**
     * Se a fala [id] tem áudio para a peça [quem]. Com os balões desligados e o áudio ligado, só a
     * fala com áudio entra na fila: a peça fala em voz, sem balão (03/12/2026).
     */
    fun temAudio(
        id: String,
        quem: IdPersonagem,
    ): Boolean = false

    /**
     * Toca a voz padrão da fala [id] para [quem], mesmo que o jogador tenha gravado a dele: é a
     * referência de entonação na tela de gravação (ADR-012).
     *
     * @return `true` se o áudio está tocando.
     */
    fun tocarOriginal(
        id: String,
        quem: IdPersonagem,
    ): Boolean = false
}

/** Só o balão, nunca áudio (ADR-007): o padrão, e o que vale com o áudio desligado. */
object ReprodutorSomenteTexto : ReprodutorDeFala {
    override fun tocar(
        id: String,
        quem: IdPersonagem,
    ): Boolean = false

    override fun parar() = Unit
}
