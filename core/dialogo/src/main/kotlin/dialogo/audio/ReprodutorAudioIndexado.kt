package io.github.alessandrosmarques.xadrezbruxo.dialogo.audio

import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.ReprodutorDeFala
import io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade.IdPersonagem

/**
 * Onde fica o áudio da fala [id] dita pela peça [codigo] ("peao-a2"):
 * `audio/<idioma>/<peça>/<id>.ogg` nos assets (ADR-007, áudio por peça desde 02/12/2026).
 */
fun caminhoDoAudio(
    idioma: String,
    codigo: String,
    id: String,
): String = "audio/$idioma/$codigo/$id.ogg"

/** Os arquivos de áudio que o app tem. Arquivo ausente nunca é erro (ADR-007). */
fun interface FonteDeAudio {
    /** Se o arquivo do [caminho] existe. */
    fun existe(caminho: String): Boolean
}

/** Quem toca um arquivo de áudio. */
interface Tocador {
    /**
     * Toca o arquivo do [caminho]. `false` se não tocou: aparelho no silencioso, foco de áudio
     * negado ou arquivo que não abre. Nunca derruba o app.
     */
    fun tocar(caminho: String): Boolean

    /** Para o que estiver tocando. */
    fun parar()
}

/**
 * O áudio pelo id da fala e pela peça que fala (passo 50, ADR-007): com o arquivo
 * `audio/<idioma>/<peça>/<id>.ogg` existindo, toca e o balão mostra o `textoAudio`; sem o arquivo,
 * só o balão. Para dar voz a uma peça, basta pôr os arquivos na pasta, sem mexer no código.
 *
 * A configuração "Áudio das falas" fica com quem chama (`BaloesDaPartida`), que só pede o áudio
 * com ela ligada.
 */
class ReprodutorAudioIndexado(
    private val fonte: FonteDeAudio,
    private val tocador: Tocador,
    private val idioma: String = "pt-BR",
) : ReprodutorDeFala {
    override fun tocar(
        id: String,
        quem: IdPersonagem,
    ): Boolean {
        tocador.parar()
        val caminho = caminhoDoAudio(idioma, quem.codigo, id)
        return fonte.existe(caminho) && tocador.tocar(caminho)
    }

    override fun parar() = tocador.parar()

    override fun temAudio(
        id: String,
        quem: IdPersonagem,
    ): Boolean = fonte.existe(caminhoDoAudio(idioma, quem.codigo, id))
}
