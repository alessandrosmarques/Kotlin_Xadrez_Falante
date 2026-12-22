package io.github.alessandrosmarques.xadrezbruxo.dialogo.voz

import io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade.IdPersonagem
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.ints.shouldBeInRange
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/** Um tom de [ms] milissegundos com a [amplitude] dada, a 16 kHz. */
private fun tom(
    ms: Int,
    amplitude: Int,
): ShortArray =
    ShortArray(TAXA_DA_VOZ * ms / 1_000) { i -> (amplitude * sin(2 * PI * 440 * i / TAXA_DA_VOZ)).toInt().toShort() }

private fun silencio(ms: Int): ShortArray = ShortArray(TAXA_DA_VOZ * ms / 1_000)

/** O ajuste automático e o WAV da voz do jogador (ADR-012). */
class AjusteDeAudioTest {
    @Test
    fun `deve cortar o silencio das pontas deixando a margem`() {
        val gravacao = silencio(1_000) + tom(500, 8_000) + silencio(1_500)

        val ajustada = AjusteDeAudio.ajustar(gravacao).shouldNotBeNull()

        // 500 ms de voz mais ~100 ms de margem de cada lado (a janela é de 20 ms)
        val ms = ajustada.size * 1_000 / TAXA_DA_VOZ
        ms shouldBeInRange 680..760
    }

    @Test
    fun `deve levar o pico a menos 1 dBFS, sem estourar`() {
        val baixa = AjusteDeAudio.ajustar(tom(300, 8_000)).shouldNotBeNull()
        val alta = AjusteDeAudio.ajustar(tom(300, 32_000)).shouldNotBeNull()

        baixa.maxOf { abs(it.toInt()) } shouldBeInRange 29_000..29_200
        alta.maxOf { abs(it.toInt()) } shouldBeInRange 29_000..29_200
    }

    @Test
    fun `so silencio, ou chiado baixo, nao vira gravacao`() {
        AjusteDeAudio.ajustar(silencio(2_000)).shouldBeNull()
        AjusteDeAudio.ajustar(tom(2_000, 200)).shouldBeNull()
        AjusteDeAudio.ajustar(ShortArray(0)).shouldBeNull()
    }

    @Test
    fun `o WAV tem o cabecalho de PCM 16 bit mono a 16 kHz e as amostras em little-endian`() {
        val saida = ByteArrayOutputStream()

        EscritorWav.escrever(shortArrayOf(1, -2, 300), saida)

        val bytes = saida.toByteArray()
        val leitor = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        bytes.size shouldBe 44 + 6
        String(bytes, 0, 4, Charsets.US_ASCII) shouldBe "RIFF"
        leitor.getInt(4) shouldBe 36 + 6
        String(bytes, 8, 8, Charsets.US_ASCII) shouldBe "WAVEfmt "
        leitor.getShort(20) shouldBe 1.toShort()
        leitor.getShort(22) shouldBe 1.toShort()
        leitor.getInt(24) shouldBe TAXA_DA_VOZ
        leitor.getShort(34) shouldBe 16.toShort()
        String(bytes, 36, 4, Charsets.US_ASCII) shouldBe "data"
        leitor.getInt(40) shouldBe 6
        listOf(leitor.getShort(44), leitor.getShort(46), leitor.getShort(48)) shouldBe listOf<Short>(1, -2, 300)
    }
}

/** As gravações em arquivo, por perfil e por peça (ADR-012). */
class VozesEmArquivosTest {
    @TempDir
    lateinit var pasta: File

    private val rei = requireNotNull(IdPersonagem.doCodigo("rei-e1"))
    private val dama = requireNotNull(IdPersonagem.doCodigo("dama-d1"))

    private fun rascunho(): File = File(pasta, "rascunho.wav").apply { writeBytes(byteArrayOf(1, 2, 3)) }

    @Test
    fun `deve guardar por perfil e por peca e achar o arquivo`() {
        val vozes = VozesEmArquivos(File(pasta, "vozes"))

        vozes.guardar(rascunho(), 1, rei, "arcaico.recusa.001") shouldBe true

        vozes.gravadas(1, rei) shouldBe setOf("arcaico.recusa.001")
        vozes.gravadas(2, rei).shouldBeEmpty()
        vozes.gravadas(1, dama).shouldBeEmpty()
        File(vozes.arquivo(1, "rei-e1", "arcaico.recusa.001").shouldNotBeNull()).readBytes() shouldBe
            byteArrayOf(1, 2, 3)
        vozes.arquivo(2, "rei-e1", "arcaico.recusa.001").shouldBeNull()
    }

    @Test
    fun `o que foi gravado continua la quando o app abre de novo`() {
        VozesEmArquivos(File(pasta, "vozes")).guardar(rascunho(), 1, rei, "arcaico.dica.001")

        VozesEmArquivos(File(pasta, "vozes")).gravadas(1, rei) shouldBe setOf("arcaico.dica.001")
    }

    @Test
    fun `deve apagar uma fala ou todas as da peca, sem mexer nas outras`() {
        val vozes = VozesEmArquivos(File(pasta, "vozes"))
        listOf("arcaico.dica.001", "arcaico.dica.002").forEach { vozes.guardar(rascunho(), 1, rei, it) }
        vozes.guardar(rascunho(), 1, dama, "arcaico.dica.001")

        vozes.apagar(1, rei, "arcaico.dica.001")
        vozes.gravadas(1, rei) shouldBe setOf("arcaico.dica.002")

        vozes.apagarTodas(1, rei)
        vozes.gravadas(1, rei).shouldBeEmpty()
        VozesEmArquivos(File(pasta, "vozes")).gravadas(1, rei).shouldBeEmpty()
        vozes.gravadas(1, dama) shouldBe setOf("arcaico.dica.001")
    }
}
