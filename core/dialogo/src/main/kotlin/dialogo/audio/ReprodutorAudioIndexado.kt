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

/** As falas gravadas pelo jogador (ADR-012), vistas pelo reprodutor. */
fun interface FonteDaVozDoJogador {
    /** O arquivo da fala [id] gravada pelo [perfil] para a peça [codigo], ou `null` se não há. */
    fun arquivo(
        perfil: Long,
        codigo: String,
        id: String,
    ): String?
}

/** De onde vem o áudio que o [Tocador] toca. */
sealed interface OrigemDoAudio {
    /** Um asset do APK: a voz padrão. */
    data class NoApk(val caminho: String) : OrigemDoAudio

    /** Um arquivo no aparelho: a voz gravada pelo jogador (ADR-012). */
    data class NoArquivo(val caminho: String) : OrigemDoAudio
}

/** Quem toca um arquivo de áudio. */
interface Tocador {
    /**
     * Toca o áudio da [origem]. `false` se não tocou: aparelho no silencioso, foco de áudio negado
     * ou arquivo que não abre. Nunca derruba o app.
     */
    fun tocar(origem: OrigemDoAudio): Boolean

    /** Para o que estiver tocando. */
    fun parar()
}

/**
 * O áudio pelo id da fala e pela peça que fala (passo 50, ADR-007): com o arquivo
 * `audio/<idioma>/<peça>/<id>.ogg` existindo, toca e o balão mostra o `textoAudio`; sem o arquivo,
 * só o balão. Para dar voz a uma peça, basta pôr os arquivos na pasta, sem mexer no código.
 *
 * A voz do jogador vem antes (ADR-012): se o perfil que joga gravou a fala para a peça, toca a
 * gravação; senão, a voz padrão.
 *
 * A configuração "Áudio das falas" fica com quem chama (`BaloesDaPartida`), que só pede o áudio
 * com ela ligada.
 *
 * @param perfilAtivo o perfil que joga agora, lido a cada fala (o reprodutor vive o app inteiro).
 */
class ReprodutorAudioIndexado(
    private val fonte: FonteDeAudio,
    private val tocador: Tocador,
    private val idioma: String = "pt-BR",
    private val vozDoJogador: FonteDaVozDoJogador = FonteDaVozDoJogador { _, _, _ -> null },
    private val perfilAtivo: () -> Long = { 0L },
) : ReprodutorDeFala {
    override fun tocar(
        id: String,
        quem: IdPersonagem,
    ): Boolean {
        tocador.parar()
        val gravada = vozDoJogador.arquivo(perfilAtivo(), quem.codigo, id)
        // A gravação que não toca (arquivo estragado) cai na voz padrão, como se não existisse
        return (gravada != null && tocador.tocar(OrigemDoAudio.NoArquivo(gravada))) || tocarPadrao(id, quem)
    }

    override fun tocarOriginal(
        id: String,
        quem: IdPersonagem,
    ): Boolean {
        tocador.parar()
        return tocarPadrao(id, quem)
    }

    private fun tocarPadrao(
        id: String,
        quem: IdPersonagem,
    ): Boolean {
        val caminho = caminhoDoAudio(idioma, quem.codigo, id)
        return fonte.existe(caminho) && tocador.tocar(OrigemDoAudio.NoApk(caminho))
    }

    override fun parar() = tocador.parar()

    override fun temAudio(
        id: String,
        quem: IdPersonagem,
    ): Boolean =
        vozDoJogador.arquivo(perfilAtivo(), quem.codigo, id) != null ||
            fonte.existe(caminhoDoAudio(idioma, quem.codigo, id))
}
