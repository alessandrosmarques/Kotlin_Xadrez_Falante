package io.github.alessandrosmarques.xadrezbruxo.dialogo.audio

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade.IdPersonagem
import io.kotest.matchers.shouldBe
import org.junit.Test
import org.junit.runner.RunWith

/** Um tocador que registra o que mandaram tocar e responde [consegue]. */
private class TocadorDeTeste(private val consegue: Boolean = true) : Tocador {
    val tocados = mutableListOf<String>()
    var paradas = 0

    override fun tocar(origem: OrigemDoAudio): Boolean {
        tocados +=
            when (origem) {
                is OrigemDoAudio.NoApk -> origem.caminho
                is OrigemDoAudio.NoArquivo -> "arquivo:" + origem.caminho
            }
        return consegue
    }

    override fun parar() {
        paradas++
    }
}

private fun peca(codigo: String): IdPersonagem = requireNotNull(IdPersonagem.doCodigo(codigo))

/**
 * O reprodutor de áudio indexado (passo 50, ADR-007; áudio por peça desde 02/12/2026), com os assets
 * de verdade (Robolectric). Os exemplos ficam em `src/test/assets/`: a recusa gaúcha do Cavalo de g1
 * e a dica mineira do Rei. Critério: presente/ausente, por peça, e nenhum crash sem os arquivos.
 */
@RunWith(AndroidJUnit4::class)
class ReprodutorAudioIndexadoTest {
    private val contexto = ApplicationProvider.getApplicationContext<Context>()
    private val fonte = FonteDeAudioNosAssets(contexto.assets)
    private val cavalo = peca("cavalo-g1")
    private val rei = peca("rei-e1")

    // Uma fala sem áudio
    private val ausente = "gaucho.recusa.002"

    @Test
    fun `deve achar so os audios que existem pela peca e pelo id`() {
        fonte.existe(caminhoDoAudio("pt-BR", "cavalo-g1", "gaucho.recusa.001")) shouldBe true
        fonte.existe(caminhoDoAudio("pt-BR", "rei-e1", "mineiro.dica.001")) shouldBe true
        fonte.existe(caminhoDoAudio("pt-BR", "cavalo-g1", ausente)) shouldBe false
        fonte.existe(caminhoDoAudio("en", "cavalo-g1", "gaucho.recusa.001")) shouldBe false
    }

    @Test
    fun `presente - toca o audio da peca`() {
        val tocador = TocadorDeTeste()
        val reprodutor = ReprodutorAudioIndexado(fonte, tocador)

        reprodutor.tocar("gaucho.recusa.001", cavalo) shouldBe true
        reprodutor.tocar("mineiro.dica.001", rei) shouldBe true

        tocador.tocados shouldBe
            listOf("audio/pt-BR/cavalo-g1/gaucho.recusa.001.ogg", "audio/pt-BR/rei-e1/mineiro.dica.001.ogg")
    }

    @Test
    fun `a mesma fala em outra peca do sotaque fica so no balao`() {
        val tocador = TocadorDeTeste()
        val reprodutor = ReprodutorAudioIndexado(fonte, tocador)

        // A fala caipira tem voz nos peões de a2 e h2; a Torre de a1 (arcaica desde 06/12/2026) não tem esse áudio
        reprodutor.tocar("caipira.recusa.001", peca("torre-a1")) shouldBe false

        tocador.tocados shouldBe emptyList()
    }

    @Test
    fun `ausente - so o balao, sem erro`() {
        val tocador = TocadorDeTeste()
        val reprodutor = ReprodutorAudioIndexado(fonte, tocador)

        reprodutor.tocar(ausente, cavalo) shouldBe false

        tocador.tocados shouldBe emptyList()
    }

    @Test
    fun `deve seguir so com o balao quando o tocador nao consegue e parar o audio anterior`() {
        val tocador = TocadorDeTeste(consegue = false)
        val reprodutor = ReprodutorAudioIndexado(fonte, tocador)

        reprodutor.tocar("gaucho.recusa.001", cavalo) shouldBe false
        reprodutor.parar()

        // Cada fala nova para a anterior antes de tocar
        tocador.paradas shouldBe 2
    }

    @Test
    fun `nao deve derrubar o app com o tocador de verdade, com ou sem arquivo`() {
        val reprodutor = ReprodutorAudioIndexado(fonte, TocadorAndroid(contexto))

        // Sem arquivo: nem abre. Com o exemplo (só cabeçalho, sem som): o tocador desiste sem erro
        reprodutor.tocar(ausente, cavalo) shouldBe false
        reprodutor.tocar("gaucho.recusa.001", cavalo)
        reprodutor.parar()
        ReprodutorAudioIndexado(FonteDeAudioNosAssets(contexto.assets), TocadorAndroid(contexto))
            .tocar("qualquer.coisa.001", rei) shouldBe false
    }

    // A voz do jogador (ADR-012): a Torre de a1 gravou no perfil 7 uma fala que não tem voz padrão
    private val vozDoJogador =
        FonteDaVozDoJogador { perfil, codigo, id ->
            if (perfil == 7L && codigo == "torre-a1" &&
                id == "arcaico.sem-voz.001"
            ) {
                "vozes/7/torre-a1/arcaico.sem-voz.001.wav"
            } else {
                null
            }
        }

    @Test
    fun `a voz do jogador vem antes da voz padrao, so no perfil que gravou`() {
        val tocador = TocadorDeTeste()
        var perfil = 7L
        val reprodutor = ReprodutorAudioIndexado(fonte, tocador, vozDoJogador = vozDoJogador, perfilAtivo = { perfil })
        val torre = peca("torre-a1")

        reprodutor.temAudio("arcaico.sem-voz.001", torre) shouldBe true
        reprodutor.tocar("arcaico.sem-voz.001", torre) shouldBe true
        perfil = 8L
        reprodutor.temAudio("arcaico.sem-voz.001", torre) shouldBe false
        reprodutor.tocar("arcaico.sem-voz.001", torre) shouldBe false

        tocador.tocados shouldBe listOf("arquivo:vozes/7/torre-a1/arcaico.sem-voz.001.wav")
    }

    @Test
    fun `sem a gravacao, ou com ela estragada, toca a voz padrao`() {
        val consegue = mutableListOf(false, true)
        val tocados = mutableListOf<OrigemDoAudio>()
        val tocador =
            object : Tocador {
                override fun tocar(origem: OrigemDoAudio): Boolean {
                    tocados += origem
                    return consegue.removeFirst()
                }

                override fun parar() = Unit
            }
        val gravouTudo = FonteDaVozDoJogador { _, _, id -> "vozes/$id.wav" }
        val reprodutor = ReprodutorAudioIndexado(fonte, tocador, vozDoJogador = gravouTudo)

        reprodutor.tocar("gaucho.recusa.001", cavalo) shouldBe true

        tocados shouldBe
            listOf(
                OrigemDoAudio.NoArquivo("vozes/gaucho.recusa.001.wav"),
                OrigemDoAudio.NoApk("audio/pt-BR/cavalo-g1/gaucho.recusa.001.ogg"),
            )
    }

    @Test
    fun `ouvir a original toca a voz padrao mesmo com a gravacao do jogador`() {
        val tocador = TocadorDeTeste()
        val gravouTudo = FonteDaVozDoJogador { _, _, id -> "vozes/$id.wav" }
        val reprodutor = ReprodutorAudioIndexado(fonte, tocador, vozDoJogador = gravouTudo)

        reprodutor.tocarOriginal("gaucho.recusa.001", cavalo) shouldBe true
        reprodutor.tocarOriginal(ausente, cavalo) shouldBe false

        tocador.tocados shouldBe listOf("audio/pt-BR/cavalo-g1/gaucho.recusa.001.ogg")
    }
}
