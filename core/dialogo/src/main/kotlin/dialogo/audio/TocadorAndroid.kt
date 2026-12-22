package io.github.alessandrosmarques.xadrezbruxo.dialogo.audio

import android.content.Context
import android.content.res.AssetManager
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import java.io.IOException

/**
 * Os áudios nos assets do APK. A lista de cada pasta é lida uma vez: procurar um áudio que não
 * existe não abre arquivo nenhum.
 */
class FonteDeAudioNosAssets(private val assets: AssetManager) : FonteDeAudio {
    private val pastas = mutableMapOf<String, Set<String>>()

    override fun existe(caminho: String): Boolean {
        val pasta = caminho.substringBeforeLast('/', "")
        val nome = caminho.substringAfterLast('/')
        val arquivos =
            pastas.getOrPut(pasta) {
                // Pasta que não existe: o AssetManager devolve lista vazia ou falha conforme a versão
                try {
                    assets.list(pasta).orEmpty().toSet()
                } catch (_: IOException) {
                    emptySet()
                }
            }
        return nome in arquivos
    }
}

/**
 * Toca o áudio da fala com `MediaPlayer` (passo 50, doc 06 §3): uso de jogo e conteúdo de fala, foco
 * de áudio passageiro (a música de outro app só abaixa) e nada no silencioso ou no vibrar.
 */
class TocadorAndroid(contexto: Context) : Tocador {
    private val assets = contexto.assets
    private val audio = contexto.getSystemService(AudioManager::class.java)
    private val atributos =
        AudioAttributes
            .Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
    private val foco =
        AudioFocusRequest
            .Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            .setAudioAttributes(atributos)
            .build()
    private var tocando: MediaPlayer? = null

    override fun tocar(origem: OrigemDoAudio): Boolean {
        parar()
        val silencioso = audio == null || audio.ringerMode != AudioManager.RINGER_MODE_NORMAL
        if (silencioso || audio.requestAudioFocus(foco) != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) return false
        val player = MediaPlayer()
        return try {
            when (origem) {
                is OrigemDoAudio.NoApk -> assets.openFd(origem.caminho).use { arquivo -> player.setDataSource(arquivo) }

                // A voz do jogador fica em filesDir, do próprio app: o MediaPlayer abre pelo caminho
                is OrigemDoAudio.NoArquivo -> player.setDataSource(origem.caminho)
            }
            player.setAudioAttributes(atributos)
            player.setOnCompletionListener { parar() }
            player.prepare()
            player.start()
            tocando = player
            true
        } catch (_: IOException) {
            // Arquivo que não abre (corrompido, comprimido no APK): a fala segue só no balão
            desistir(player)
        } catch (_: IllegalArgumentException) {
            // Formato que o aparelho não reconhece
            desistir(player)
        } catch (_: IllegalStateException) {
            desistir(player)
        }
    }

    private fun desistir(player: MediaPlayer): Boolean {
        player.release()
        audio?.abandonAudioFocusRequest(foco)
        return false
    }

    override fun parar() {
        val player = tocando ?: return
        tocando = null
        player.release()
        audio?.abandonAudioFocusRequest(foco)
    }
}
