package io.github.alessandrosmarques.xadrezbruxo.dialogo.voz

import io.github.alessandrosmarques.xadrezbruxo.dialogo.audio.FonteDaVozDoJogador
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.GravacoesDoJogador
import io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade.IdPersonagem
import java.io.File
import java.io.IOException

/** Extensão das falas gravadas pelo jogador. */
private const val EXTENSAO = ".wav"

/**
 * As falas gravadas pelo jogador em `<pasta>/<perfil>/<peça>/<id>.wav` (ADR-012); no app, a pasta é
 * `filesDir/vozes`, que o backup não leva (`regras_de_extracao.xml` só inclui o banco e o
 * DataStore). A lista de cada peça é lida uma vez e mantida em memória, como na
 * `FonteDeAudioNosAssets`: a partida pergunta por áudio a cada fala.
 */
class VozesEmArquivos(private val pasta: File) :
    GravacoesDoJogador,
    FonteDaVozDoJogador {
    private val lidas = mutableMapOf<Pair<Long, String>, MutableSet<String>>()

    private fun pastaDa(
        perfil: Long,
        codigo: String,
    ) = File(pasta, "$perfil/$codigo")

    @Synchronized
    private fun ids(
        perfil: Long,
        codigo: String,
    ): MutableSet<String> =
        lidas.getOrPut(perfil to codigo) {
            pastaDa(perfil, codigo)
                .listFiles { arquivo -> arquivo.name.endsWith(EXTENSAO) }
                .orEmpty()
                .map { it.name.removeSuffix(EXTENSAO) }
                .toMutableSet()
        }

    override fun gravadas(
        perfil: Long,
        quem: IdPersonagem,
    ): Set<String> = synchronized(this) { ids(perfil, quem.codigo).toSet() }

    override fun arquivo(
        perfil: Long,
        codigo: String,
        id: String,
    ): String? =
        synchronized(this) {
            if (id in ids(perfil, codigo)) File(pastaDa(perfil, codigo), id + EXTENSAO).path else null
        }

    /**
     * Guarda o [rascunho] como a fala [id] de [quem] no [perfil], no lugar da anterior.
     *
     * @return `false` se o arquivo não pôde ser gravado (sem espaço, por exemplo).
     */
    @Synchronized
    fun guardar(
        rascunho: File,
        perfil: Long,
        quem: IdPersonagem,
        id: String,
    ): Boolean {
        val destino = File(pastaDa(perfil, quem.codigo), id + EXTENSAO)
        return try {
            destino.parentFile?.mkdirs()
            rascunho.copyTo(destino, overwrite = true)
            ids(perfil, quem.codigo) += id
            true
        } catch (_: IOException) {
            // Sem espaço ou pasta inacessível: a fala segue com a voz padrão e a tela avisa
            false
        }
    }

    @Synchronized
    override fun apagar(
        perfil: Long,
        quem: IdPersonagem,
        id: String,
    ) {
        File(pastaDa(perfil, quem.codigo), id + EXTENSAO).delete()
        ids(perfil, quem.codigo) -= id
    }

    @Synchronized
    override fun apagarTodas(
        perfil: Long,
        quem: IdPersonagem,
    ) {
        pastaDa(perfil, quem.codigo).deleteRecursively()
        lidas.remove(perfil to quem.codigo)
    }
}
