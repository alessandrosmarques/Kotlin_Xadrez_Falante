package io.github.alessandrosmarques.xadrezbruxo.dialogo.voz

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import io.github.alessandrosmarques.xadrezbruxo.dialogo.audio.OrigemDoAudio
import io.github.alessandrosmarques.xadrezbruxo.dialogo.audio.Tocador
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.EstadoDaGravacao
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.GravadorDeVoz
import io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade.IdPersonagem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.io.IOException
import kotlin.math.max
import kotlin.math.min

/** Milissegundos num segundo, para converter amostras em tempo. */
private const val MS_POR_SEGUNDO = 1_000L

/** Bloco mínimo de leitura do microfone, em amostras (64 ms a 16 kHz): a contagem anda liso. */
private const val BLOCO_MINIMO = 1_024

/**
 * Grava a fala do jogador com o `AudioRecord` (ADR-012): PCM 16 bit mono a 16 kHz, até o limite.
 * Ao parar, o [AjusteDeAudio] corta o silêncio e iguala o volume, e o resultado vai para o
 * [rascunho] (no `cacheDir`) até o jogador salvar, que copia para as [vozes].
 *
 * A permissão do microfone é pedida pela tela antes de gravar; sem ela, o estado vira
 * [EstadoDaGravacao.SemMicrofone] e nada é gravado.
 *
 * @param escopo onde a leitura do microfone roda, fora da thread da tela.
 */
class GravadorAndroid(
    private val contexto: Context,
    private val vozes: VozesEmArquivos,
    private val tocador: Tocador,
    private val rascunho: File,
    private val escopo: CoroutineScope,
) : GravadorDeVoz {
    private val _estado = MutableStateFlow<EstadoDaGravacao>(EstadoDaGravacao.Parada)
    override val estado: StateFlow<EstadoDaGravacao> = _estado

    private var trabalho: Job? = null

    @Volatile
    private var gravando = false

    override fun comecar(limiteMs: Long) {
        descartar()
        val microfone = abrirMicrofone()
        if (microfone == null) {
            _estado.value = EstadoDaGravacao.SemMicrofone
            return
        }
        gravando = true
        _estado.value = EstadoDaGravacao.Gravando(0, limiteMs)
        trabalho = escopo.launch { gravar(microfone, limiteMs) }
    }

    /** O microfone pronto, ou `null` sem permissão ou com ele ocupado por outro app. */
    private fun abrirMicrofone(): AudioRecord? {
        val minimo =
            AudioRecord.getMinBufferSize(
                TAXA_DA_VOZ,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            )
        val microfone =
            try {
                if (contexto.checkSelfPermission(
                        Manifest.permission.RECORD_AUDIO,
                    ) == PackageManager.PERMISSION_GRANTED &&
                    minimo > 0
                ) {
                    AudioRecord(
                        MediaRecorder.AudioSource.MIC,
                        TAXA_DA_VOZ,
                        AudioFormat.CHANNEL_IN_MONO,
                        AudioFormat.ENCODING_PCM_16BIT,
                        max(minimo, BLOCO_MINIMO * 2),
                    )
                } else {
                    null
                }
            } catch (_: SecurityException) {
                // A permissão foi retirada entre a checagem e a abertura
                null
            } catch (_: IllegalArgumentException) {
                null
            }
        if (microfone != null && microfone.state != AudioRecord.STATE_INITIALIZED) {
            microfone.release()
            return null
        }
        return microfone
    }

    private fun CoroutineScope.gravar(
        microfone: AudioRecord,
        limiteMs: Long,
    ) {
        val limite = (TAXA_DA_VOZ * limiteMs / MS_POR_SEGUNDO).toInt()
        val amostras = ShortArray(limite)
        var lidas = 0
        try {
            microfone.startRecording()
            if (microfone.recordingState != AudioRecord.RECORDSTATE_RECORDING) {
                // Outro app (uma ligação, um gravador) está com o microfone
                _estado.value = EstadoDaGravacao.SemMicrofone
                return
            }
            while (gravando && isActive && lidas < limite) {
                val lido = microfone.read(amostras, lidas, min(BLOCO_MINIMO, limite - lidas))
                if (lido < 0) break
                lidas += lido
                _estado.value = EstadoDaGravacao.Gravando(lidas * MS_POR_SEGUNDO / TAXA_DA_VOZ, limiteMs)
            }
        } finally {
            gravando = false
            microfone.stop()
            microfone.release()
        }
        if (!isActive) return
        _estado.value = rascunhoDe(amostras.copyOf(lidas))
    }

    private fun rascunhoDe(amostras: ShortArray): EstadoDaGravacao {
        val ajustada = AjusteDeAudio.ajustar(amostras) ?: return EstadoDaGravacao.Muda
        return try {
            rascunho.outputStream().buffered().use { EscritorWav.escrever(ajustada, it) }
            EstadoDaGravacao.Rascunho(ajustada.size * MS_POR_SEGUNDO / TAXA_DA_VOZ)
        } catch (_: IOException) {
            // Sem espaço no cache: como se nada tivesse sido gravado
            EstadoDaGravacao.Muda
        }
    }

    override fun parar() {
        // A leitura termina o bloco em andamento e publica o rascunho
        gravando = false
    }

    override fun ouvirRascunho() {
        if (_estado.value is EstadoDaGravacao.Rascunho) tocador.tocar(OrigemDoAudio.NoArquivo(rascunho.path))
    }

    override fun salvar(
        perfil: Long,
        quem: IdPersonagem,
        id: String,
    ): Boolean {
        if (_estado.value !is EstadoDaGravacao.Rascunho) return false
        tocador.parar()
        val salvo = vozes.guardar(rascunho, perfil, quem, id)
        if (salvo) descartar()
        return salvo
    }

    override fun descartar() {
        gravando = false
        trabalho?.cancel()
        trabalho = null
        tocador.parar()
        rascunho.delete()
        _estado.value = EstadoDaGravacao.Parada
    }
}
