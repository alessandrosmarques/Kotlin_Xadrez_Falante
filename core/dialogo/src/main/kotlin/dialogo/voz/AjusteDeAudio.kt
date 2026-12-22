package io.github.alessandrosmarques.xadrezbruxo.dialogo.voz

import java.io.OutputStream
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/** Taxa das gravações do jogador: 16 kHz mono basta para a voz e deixa o arquivo pequeno (ADR-012). */
const val TAXA_DA_VOZ = 16_000

/**
 * O ajuste automático da fala gravada pelo jogador (ADR-012): corta o silêncio do começo e do fim e
 * leva o pico ao mesmo volume de todas as gravações. Sem efeito na voz (decisão do responsável).
 */
object AjusteDeAudio {
    /** Janela de análise do silêncio. */
    private const val JANELA_MS = 20

    /** Margem que fica antes e depois da voz, para não cortar o começo da primeira sílaba. */
    private const val MARGEM_MS = 100

    /** Abaixo disso (≈ −36 dBFS) é silêncio, mesmo numa gravação toda baixa. */
    private const val LIMIAR_MINIMO = 500.0

    /** Fração da janela mais alta abaixo da qual a janela é ruído de fundo. */
    private const val FRACAO_DO_PICO = 0.1

    /** O pico vai a −1 dBFS, sem estourar. */
    private const val PICO_ALVO = 0.89 * Short.MAX_VALUE

    /** Ganho máximo: mais que isso só aumentaria o chiado de uma gravação longe do microfone. */
    private const val GANHO_MAXIMO = 8.0

    private const val MS_POR_SEGUNDO = 1_000

    /**
     * As [amostras] (PCM 16 bit mono a [taxa] Hz) cortadas e no volume certo, ou `null` se só há
     * silêncio.
     */
    fun ajustar(
        amostras: ShortArray,
        taxa: Int = TAXA_DA_VOZ,
    ): ShortArray? {
        val janela = max(1, taxa * JANELA_MS / MS_POR_SEGUNDO)
        val energias =
            (amostras.indices step janela).map { inicio ->
                rms(amostras, inicio, min(inicio + janela, amostras.size))
            }
        val maisAlta = energias.maxOrNull() ?: return null
        val limiar = max(LIMIAR_MINIMO, maisAlta * FRACAO_DO_PICO)
        val primeira = energias.indexOfFirst { it >= limiar }
        if (primeira < 0) return null
        val ultima = energias.indexOfLast { it >= limiar }
        val margem = taxa * MARGEM_MS / MS_POR_SEGUNDO
        val inicio = max(0, primeira * janela - margem)
        val fim = min(amostras.size, (ultima + 1) * janela + margem)
        return normalizar(amostras.copyOfRange(inicio, fim))
    }

    private fun normalizar(amostras: ShortArray): ShortArray {
        val pico = amostras.maxOf { abs(it.toInt()) }.coerceAtLeast(1)
        val ganho = min(GANHO_MAXIMO, PICO_ALVO / pico)
        return ShortArray(amostras.size) { i ->
            (amostras[i] * ganho).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    private fun rms(
        amostras: ShortArray,
        inicio: Int,
        fim: Int,
    ): Double {
        var soma = 0.0
        for (i in inicio until fim) soma += amostras[i].toDouble() * amostras[i]
        return sqrt(soma / (fim - inicio))
    }
}

/** Grava PCM 16 bit mono num arquivo WAV, que o `MediaPlayer` de todo Android toca (ADR-012). */
object EscritorWav {
    private const val CABECALHO = 44
    private const val BYTES_POR_AMOSTRA = 2
    private const val TAMANHO_DO_FMT = 16
    private const val FORMATO_PCM: Short = 1
    private const val MONO: Short = 1
    private const val BITS: Short = 16
    private const val BYTE = 0xFF
    private const val BITS_POR_BYTE = 8

    /** Escreve as [amostras] a [taxa] Hz na [saida], com o cabeçalho RIFF de 44 bytes. */
    fun escrever(
        amostras: ShortArray,
        saida: OutputStream,
        taxa: Int = TAXA_DA_VOZ,
    ) {
        val dados = amostras.size * BYTES_POR_AMOSTRA
        val bytes = java.io.ByteArrayOutputStream(CABECALHO + dados)
        bytes.write("RIFF".toByteArray(Charsets.US_ASCII))
        bytes.inteiro(CABECALHO - BITS_POR_BYTE + dados)
        bytes.write("WAVEfmt ".toByteArray(Charsets.US_ASCII))
        bytes.inteiro(TAMANHO_DO_FMT)
        bytes.curto(FORMATO_PCM)
        bytes.curto(MONO)
        bytes.inteiro(taxa)
        bytes.inteiro(taxa * BYTES_POR_AMOSTRA)
        bytes.curto(BYTES_POR_AMOSTRA.toShort())
        bytes.curto(BITS)
        bytes.write("data".toByteArray(Charsets.US_ASCII))
        bytes.inteiro(dados)
        amostras.forEach { bytes.curto(it) }
        bytes.writeTo(saida)
    }

    // O WAV é little-endian: o byte menos significativo primeiro
    private fun OutputStream.inteiro(valor: Int) {
        repeat(Int.SIZE_BYTES) { i -> write((valor shr (i * BITS_POR_BYTE)) and BYTE) }
    }

    private fun OutputStream.curto(valor: Short) {
        repeat(Short.SIZE_BYTES) { i -> write((valor.toInt() shr (i * BITS_POR_BYTE)) and BYTE) }
    }
}
