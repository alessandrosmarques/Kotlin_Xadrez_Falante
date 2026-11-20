package io.github.alessandrosmarques.xadrezbruxo.dialogo.audio

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.kotest.matchers.shouldBe
import org.junit.Test
import org.junit.runner.RunWith

/** Um tocador que registra o que mandaram tocar e responde [consegue]. */
private class TocadorDeTeste(private val consegue: Boolean = true) : Tocador {
    val tocados = mutableListOf<String>()
    var paradas = 0

    override fun tocar(caminho: String): Boolean {
        tocados += caminho
        return consegue
    }

    override fun parar() {
        paradas++
    }
}

/**
 * O reprodutor de áudio indexado (passo 50, ADR-007), com os assets de verdade (Robolectric). Os 2
 * áudios de exemplo ficam em `src/test/assets/audio/pt-BR/`. Critério do passo: passam os testes
 * presente/ausente × ligado/desligado, e não há crash sem os arquivos.
 */
@RunWith(AndroidJUnit4::class)
class ReprodutorAudioIndexadoTest {
    private val contexto = ApplicationProvider.getApplicationContext<Context>()
    private val fonte = FonteDeAudioNosAssets(contexto.assets)

    // Os dois áudios de exemplo e uma fala sem áudio
    private val presentes = listOf("gaucho.recusa.001", "mineiro.dica.001")
    private val ausente = "gaucho.recusa.002"

    @Test
    fun `deve achar so os audios que existem pelo id`() {
        presentes.forEach { fonte.existe(caminhoDoAudio("pt-BR", it)) shouldBe true }
        fonte.existe(caminhoDoAudio("pt-BR", ausente)) shouldBe false
        fonte.existe(caminhoDoAudio("en", "gaucho.recusa.001")) shouldBe false
    }

    @Test
    fun `presente e ligado - toca o audio`() {
        val tocador = TocadorDeTeste()
        val reprodutor = ReprodutorAudioIndexado(fonte, tocador, audioLigado = { true })

        presentes.forEach { reprodutor.tocar(it) shouldBe true }

        tocador.tocados shouldBe listOf("audio/pt-BR/gaucho.recusa.001.ogg", "audio/pt-BR/mineiro.dica.001.ogg")
    }

    @Test
    fun `presente e desligado - so o balao`() {
        val tocador = TocadorDeTeste()
        val reprodutor = ReprodutorAudioIndexado(fonte, tocador, audioLigado = { false })

        presentes.forEach { reprodutor.tocar(it) shouldBe false }

        tocador.tocados shouldBe emptyList()
    }

    @Test
    fun `ausente e ligado - so o balao, sem erro`() {
        val tocador = TocadorDeTeste()
        val reprodutor = ReprodutorAudioIndexado(fonte, tocador, audioLigado = { true })

        reprodutor.tocar(ausente) shouldBe false

        tocador.tocados shouldBe emptyList()
    }

    @Test
    fun `ausente e desligado - so o balao`() {
        val reprodutor = ReprodutorAudioIndexado(fonte, TocadorDeTeste(), audioLigado = { false })

        reprodutor.tocar(ausente) shouldBe false
    }

    @Test
    fun `deve seguir so com o balao quando o tocador nao consegue e parar o audio anterior`() {
        val tocador = TocadorDeTeste(consegue = false)
        val reprodutor = ReprodutorAudioIndexado(fonte, tocador, audioLigado = { true })

        reprodutor.tocar("gaucho.recusa.001") shouldBe false
        reprodutor.parar()

        // Cada fala nova para a anterior antes de tocar
        tocador.paradas shouldBe 2
    }

    @Test
    fun `nao deve derrubar o app com o tocador de verdade, com ou sem arquivo`() {
        val reprodutor = ReprodutorAudioIndexado(fonte, TocadorAndroid(contexto), audioLigado = { true })

        // Sem arquivo: nem abre. Com o exemplo (só cabeçalho, sem som): o tocador desiste sem erro
        reprodutor.tocar(ausente) shouldBe false
        reprodutor.tocar("gaucho.recusa.001")
        reprodutor.parar()
        ReprodutorAudioIndexado(FonteDeAudioNosAssets(contexto.assets), TocadorAndroid(contexto), { true })
            .tocar("qualquer.coisa.001") shouldBe false
    }
}
