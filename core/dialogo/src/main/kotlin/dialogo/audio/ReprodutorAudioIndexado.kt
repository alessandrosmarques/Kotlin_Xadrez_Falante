package io.github.alessandrosmarques.xadrezbruxo.dialogo.audio

import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.ReprodutorDeFala

/** Onde ficam os áudios: `audio/<idioma>/<id>.ogg` dentro dos assets (ADR-007). */
fun caminhoDoAudio(
    idioma: String,
    id: String,
): String = "audio/$idioma/$id.ogg"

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
 * O áudio pelo id da fala (passo 50, ADR-007): com o áudio ligado e o arquivo
 * `audio/<idioma>/<id>.ogg` existindo, toca e o balão mostra o `textoAudio`; em qualquer outro
 * caso, só o balão. Para ganhar voz, basta pôr os arquivos na pasta, sem mexer no código.
 *
 * @param audioLigado a configuração "Áudio das falas", desligada por padrão (configurações, passo 55).
 */
class ReprodutorAudioIndexado(
    private val fonte: FonteDeAudio,
    private val tocador: Tocador,
    private val audioLigado: () -> Boolean,
    private val idioma: String = "pt-BR",
) : ReprodutorDeFala {
    override fun tocar(id: String): Boolean {
        tocador.parar()
        if (!audioLigado()) return false
        val caminho = caminhoDoAudio(idioma, id)
        return fonte.existe(caminho) && tocador.tocar(caminho)
    }

    override fun parar() = tocador.parar()
}
