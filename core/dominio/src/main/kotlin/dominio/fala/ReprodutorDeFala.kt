package io.github.alessandrosmarques.xadrezbruxo.dominio.fala

/**
 * Quem dá voz à fala (passo 50, ADR-007). O balão aparece sempre; o reprodutor só decide se toca
 * um áudio junto. Na v1 há o [ReprodutorSomenteTexto] e o reprodutor de áudio indexado do
 * `:core:dialogo`; um TTS pode entrar depois sem mudar quem chama.
 */
interface ReprodutorDeFala {
    /**
     * A fala [id] vai aparecer: toca o áudio dela, se houver e se o áudio estiver ligado.
     *
     * @return `true` se o áudio está tocando: aí o balão mostra o `textoAudio`, para o que se lê
     *   ser igual ao que se ouve.
     */
    fun tocar(id: String): Boolean

    /** A fala saiu da tela antes do fim: o áudio dela para. */
    fun parar()
}

/** Só o balão, nunca áudio (ADR-007): o padrão, e o que vale com o áudio desligado. */
object ReprodutorSomenteTexto : ReprodutorDeFala {
    override fun tocar(id: String): Boolean = false

    override fun parar() = Unit
}
