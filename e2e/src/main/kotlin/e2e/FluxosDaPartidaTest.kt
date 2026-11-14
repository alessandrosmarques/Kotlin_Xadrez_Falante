package io.github.alessandrosmarques.xadrezbruxo.e2e

import android.content.Context
import android.content.Intent
import android.graphics.Rect
import android.os.SystemClock
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

private const val PACOTE = "io.github.alessandrosmarques.xadrezbruxo"
private const val TAG_TABULEIRO = "tabuleiro"
private const val TAG_LANCES = "lances"
private const val ESPERA_MS = 10_000L

/** Tempo para o lance animar (220 ms) e ser gravado antes do próximo toque. */
private const val PAUSA_ENTRE_TOQUES_MS = 400L

/** Tempo para o app chegar ao segundo plano e para o processo morto sumir da lista. */
private const val PAUSA_APOS_MATAR_MS = 1_000L
private const val TENTATIVAS_DE_MATAR = 5

// Geometria do tabuleiro (core/ui/.../GeometriaTabuleiro.kt), em casas
private const val MARGEM_LATERAL = 68f / 118f
private const val ESPACO_ACIMA = 0.6f
private const val CASAS = 8
private const val LARGURA_EM_CASAS = CASAS + 2 * MARGEM_LATERAL
private const val MEIA_CASA = 0.5f

/** Lances da abertura jogada antes de matar o app, e como a faixa de lances os mostra. */
private val ABERTURA = listOf("e2e4", "e7e5", "g1f3")
private const val ABERTURA_NA_FAIXA = "1. e4 e5 2. Cf3"

/**
 * Fluxos de ponta a ponta da partida, controlando o app de fora como um jogador:
 * - passo 27, "matar o processo no meio da partida e retomar" (RF-07): joga uma abertura, mata o
 *   processo do app e confere que a partida volta exatamente onde parou, lida do banco Room;
 * - passo 28: o PGN sai pelo Sharesheet sem o app fechar.
 *
 * Roda no próprio processo (módulo `com.android.test` que se instrumenta sozinho), por isso pode
 * matar o app sem morrer junto. Com o emulador ligado: `.\gradlew.bat :e2e:connectedDebugAndroidTest`.
 */
@RunWith(AndroidJUnit4::class)
class FluxosDaPartidaTest {
    private val dispositivo = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
    private val contexto = ApplicationProvider.getApplicationContext<Context>()

    /** Cada teste começa sem partida gravada e com o app aberto no menu. */
    @Before
    fun comecarDoZero() {
        // Apaga o banco e as preferências do app: cada teste começa sem partida gravada
        dispositivo.executeShellCommand("pm clear $PACOTE")
        abrirApp(limparTarefa = true)
    }

    /** O sistema mata o app em segundo plano; ao voltar, a tela da partida é recriada do banco. */
    @Test
    fun deveVoltarAPartidaQuandoOSistemaMataOProcessoEmSegundoPlano() {
        // Dado: uma partida com três lances, e o app em segundo plano
        comecarPartidaEJogarAbertura()
        dispositivo.pressHome()

        // Quando: o sistema mata o processo (como faz para liberar memória)
        assertTrue("o processo do app devia ter morrido", matarEmSegundoPlano())
        abrirApp(limparTarefa = false)

        // Então: o Android recria a tela da partida, e ela volta do banco igual
        assertEquals(ABERTURA_NA_FAIXA, textoDosLances())
        jogarEConferir("b8c6", "$ABERTURA_NA_FAIXA Cc6")
    }

    /** O app é fechado de vez; ao abrir de novo, "Continuar partida" no menu traz a partida. */
    @Test
    fun deveContinuarPeloMenuDepoisDeFecharOApp() {
        // Dado
        comecarPartidaEJogarAbertura()

        // Quando: o app é fechado de vez e aberto de novo (volta ao menu)
        dispositivo.executeShellCommand("am force-stop $PACOTE")
        abrirApp(limparTarefa = true)
        clicarNoTexto("Continuar partida")

        // Então
        assertEquals(ABERTURA_NA_FAIXA, textoDosLances())
        jogarEConferir("b8c6", "$ABERTURA_NA_FAIXA Cc6")
    }

    /**
     * Passo 28: o PGN da partida sai pelo Sharesheet sem o app fechar, e o arquivo entregue tem os
     * lances. Pegou um regex que a JVM aceitava e o Android recusava.
     */
    @Test
    fun deveCompartilharOPgnPeloHistorico() {
        // Dado
        comecarPartidaEJogarAbertura()
        dispositivo.pressBack()
        clicarNoTexto("Partidas jogadas")

        // Quando
        clicarNoTexto("Compartilhar PGN")

        // Então: o Sharesheet abre mostrando o arquivo (o Android 10+ não mostra o título do envio),
        // o app continua vivo e o arquivo tem o PGN
        assertNotNull(
            "o Sharesheet não abriu",
            dispositivo.wait(Until.findObject(By.textEndsWith(".pgn")), ESPERA_MS),
        )
        assertTrue("o app fechou ao compartilhar", processoDoApp().isNotBlank())
        // O executeShellCommand não passa por um shell (sem curinga): lista a pasta e lê pelo nome
        val arquivo =
            dispositivo
                .executeShellCommand("run-as $PACOTE ls cache/pgn")
                .trim()
                .lines()
                .first()
        val pgn = dispositivo.executeShellCommand("run-as $PACOTE cat cache/pgn/$arquivo")
        assertTrue("PGN sem os lances: $pgn", pgn.contains("1. e4 e5 2. Nf3 *"))
        dispositivo.pressBack()
    }

    private fun comecarPartidaEJogarAbertura() {
        clicarNoTexto("Nova partida")
        for (lance in ABERTURA) jogar(lance)
        assertEquals(ABERTURA_NA_FAIXA, textoDosLances())
    }

    private fun jogarEConferir(
        lance: String,
        faixaEsperada: String,
    ) {
        jogar(lance)
        assertEquals(faixaEsperada, textoDosLances())
    }

    /**
     * Abre o app pelo ícone. Com [limparTarefa], começa do menu; sem, o Android devolve a tarefa
     * que existia (e recria a tela em que o jogador estava, se o processo morreu).
     */
    private fun abrirApp(limparTarefa: Boolean) {
        val intencao = requireNotNull(contexto.packageManager.getLaunchIntentForPackage(PACOTE))
        if (limparTarefa) intencao.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK)
        intencao.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        contexto.startActivity(intencao)
        dispositivo.wait(Until.hasObject(By.pkg(PACOTE).depth(0)), ESPERA_MS)
    }

    private fun processoDoApp(): String = dispositivo.executeShellCommand("pidof $PACOTE").trim()

    /**
     * Mata o processo como o sistema faz por falta de memória. O `am kill` só mata processo em
     * segundo plano, e o app leva um instante para chegar lá depois do Home: por isso tenta de novo.
     */
    private fun matarEmSegundoPlano(): Boolean {
        repeat(TENTATIVAS_DE_MATAR) {
            SystemClock.sleep(PAUSA_APOS_MATAR_MS)
            dispositivo.executeShellCommand("am kill $PACOTE")
            SystemClock.sleep(PAUSA_APOS_MATAR_MS)
            if (processoDoApp().isBlank()) return true
        }
        return false
    }

    private fun clicarNoTexto(texto: String) {
        val alvo = dispositivo.wait(Until.findObject(By.text(texto)), ESPERA_MS)
        assertNotNull("não achei \"$texto\"", alvo)
        alvo.click()
    }

    private fun objeto(id: String): UiObject2 {
        val achado = dispositivo.wait(Until.findObject(By.res(id)), ESPERA_MS)
        assertNotNull("não achei o elemento \"$id\"", achado)
        return achado
    }

    private fun textoDosLances(): String = objeto(TAG_LANCES).text.orEmpty()

    /** Joga o [lance] em UCI tocando na origem e no destino, com o tabuleiro sem girar. */
    private fun jogar(lance: String) {
        val area = objeto(TAG_TABULEIRO).visibleBounds
        tocar(area, lance.take(2))
        tocar(area, lance.drop(2).take(2))
    }

    /** Toca no centro da [casa] ("e2") e espera a animação acabar. */
    private fun tocar(
        area: Rect,
        casa: String,
    ) {
        val lado = area.width() / LARGURA_EM_CASAS
        val coluna = "abcdefgh".indexOf(casa[0])
        val linhaDeCima = CASAS - casa[1].digitToInt()
        val x = area.left + (MARGEM_LATERAL + coluna + MEIA_CASA) * lado
        val y = area.top + (ESPACO_ACIMA + linhaDeCima + MEIA_CASA) * lado
        dispositivo.click(x.toInt(), y.toInt())
        SystemClock.sleep(PAUSA_ENTRE_TOQUES_MS)
    }
}
