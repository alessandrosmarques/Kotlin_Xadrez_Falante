package io.github.alessandrosmarques.xadrezbruxo.e2e

import android.content.Context
import android.os.SystemClock
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Tempo para o app chegar ao segundo plano e para o processo morto sumir da lista. */
private const val PAUSA_APOS_MATAR_MS = 1_000L
private const val TENTATIVAS_DE_MATAR = 5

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
    private val app = AppNaTela(dispositivo, contexto)

    /** Cada teste começa sem partida gravada e com o app aberto no menu. */
    @Before
    fun comecarDoZero() {
        // Apaga o banco e as preferências do app: cada teste começa sem partida gravada
        dispositivo.executeShellCommand("pm clear $PACOTE")
        app.abrir(limparTarefa = true)
        app.desligarBaloes()
    }

    /** O sistema mata o app em segundo plano; ao voltar, a tela da partida é recriada do banco. */
    @Test
    fun deveVoltarAPartidaQuandoOSistemaMataOProcessoEmSegundoPlano() {
        // Dado: uma partida com três lances, e o app em segundo plano
        comecarPartidaEJogarAbertura()
        dispositivo.pressHome()

        // Quando: o sistema mata o processo (como faz para liberar memória)
        assertTrue("o processo do app devia ter morrido", matarEmSegundoPlano())
        app.abrir(limparTarefa = false)

        // Então: o Android recria a tela da partida, e ela volta do banco igual
        assertEquals(ABERTURA_NA_FAIXA, app.textoDosLances())
        jogarEConferir("b8c6", "$ABERTURA_NA_FAIXA Cc6")
    }

    /** O app é fechado de vez; ao abrir de novo, "Continuar partida" no menu traz a partida. */
    @Test
    fun deveContinuarPeloMenuDepoisDeFecharOApp() {
        // Dado
        comecarPartidaEJogarAbertura()

        // Quando: o app é fechado de vez e aberto de novo (volta ao menu)
        dispositivo.executeShellCommand("am force-stop $PACOTE")
        app.abrir(limparTarefa = true)
        app.clicarNoTexto("Continuar partida")

        // Então
        assertEquals(ABERTURA_NA_FAIXA, app.textoDosLances())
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
        app.clicarNoTexto("Partidas jogadas")

        // Quando
        app.clicarNoTexto("Compartilhar PGN")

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
        app.clicarNoTexto("Nova partida")
        for (lance in ABERTURA) app.jogar(lance)
        assertEquals(ABERTURA_NA_FAIXA, app.textoDosLances())
    }

    private fun jogarEConferir(
        lance: String,
        faixaEsperada: String,
    ) {
        app.jogar(lance)
        assertEquals(faixaEsperada, app.textoDosLances())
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
}
