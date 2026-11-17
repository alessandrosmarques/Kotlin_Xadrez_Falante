package io.github.alessandrosmarques.xadrezbruxo.e2e

import android.content.Context
import android.os.SystemClock
import android.util.Log
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import io.github.alessandrosmarques.xadrezbruxo.regras.geracao.GeradorLegal
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Lance
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Posicao
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.TipoPeca
import io.github.alessandrosmarques.xadrezbruxo.regras.notacao.San
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.random.Random

private const val ETIQUETA = "PartidaContraIa"
private const val TAG_RESULTADO = "resultado"
private const val TAG_FALHA_IA = "falha-ia"
private const val TAG_LANCES = "lances"

/** Botão do cartão de resultado, que abre num diálogo por cima da tela no fim da partida. */
private const val VER_TABULEIRO = "Ver tabuleiro"

/** Os níveis, como o menu os mostra (doc 07 §4). */
private val NIVEIS = listOf("Aprendiz", "Iniciado", "Adepto", "Feiticeiro", "Mago", "Grão-Mago", "Arquimago")

/** Quanto esperar o lance do computador: o tempo do Arquimago (1,8 s) com muita folga. */
private const val ESPERA_DA_IA_MS = 15_000L

/** De quanto em quanto tempo a tela é lida enquanto o computador pensa. */
private const val INTERVALO_MS = 100L

/** Limite de segurança por partida; a regra dos 75 lances acaba com qualquer partida antes. */
private const val LIMITE_DA_PARTIDA_MS = 15 * 60_000L

private const val MS_POR_SEGUNDO = 1_000L

/** Textos do diálogo de ANR do sistema (pt-BR e inglês). */
private val TEXTOS_DE_ANR = listOf("não está respondendo", "isn't responding")

/**
 * Passo 33, "uma partida completa contra cada nível roda sem ANR": o teste joga as brancas tocando
 * no tabuleiro como um jogador, com lances legais sorteados (semente fixa por nível), e o
 * computador responde até a partida acabar. Confere que o computador sempre joga a tempo, que o
 * diálogo de ANR nunca aparece e que o sistema não registra ANR do app.
 *
 * Demora (até ~15 min para os 7 níveis no `Pixel_7`). Para rodar só alguns níveis:
 * `-Pandroid.testInstrumentationRunnerArguments.niveis=1-2-3`.
 * Com o emulador ligado: `.\gradlew.bat :e2e:connectedDebugAndroidTest`.
 */
@RunWith(AndroidJUnit4::class)
class PartidaContraIaTest {
    private val dispositivo = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
    private val contexto = ApplicationProvider.getApplicationContext<Context>()
    private val app = AppNaTela(dispositivo, contexto)

    /** Cada rodada começa sem partida gravada e com o logcat limpo, para achar só ANRs dela. */
    @Before
    fun comecarDoZero() {
        dispositivo.executeShellCommand("pm clear $PACOTE")
        dispositivo.executeShellCommand("logcat -c")
    }

    /** Critério do passo 33: uma partida completa contra cada nível, sem ANR. */
    @Test
    fun deveJogarUmaPartidaCompletaContraCadaNivelSemAnr() {
        for (numero in niveisPedidos()) {
            app.abrir(limparTarefa = true)
            jogarPartidaContra(numero)
        }

        val anr = dispositivo.executeShellCommand("logcat -d -s ActivityManager:E")
        assertFalse("o sistema registrou ANR do app:\n$anr", anr.contains("ANR in $PACOTE"))
    }

    private fun niveisPedidos(): List<Int> =
        InstrumentationRegistry
            .getArguments()
            .getString("niveis")
            ?.split('-')
            ?.map { it.trim().toInt() }
            ?: (1..NIVEIS.size).toList()

    private fun jogarPartidaContra(numero: Int) {
        val nome = NIVEIS[numero - 1]
        app.clicarNoTexto("Contra a IA")
        app.clicarNoTexto(nome)
        app.clicarNoTexto("Nova partida")
        val sorteio = Random(numero)
        val inicio = SystemClock.elapsedRealtime()
        var lances = 0
        while (!partidaAcabou()) {
            conferirSemAnr()
            assertTrue(
                "partida contra $nome passou do limite",
                SystemClock.elapsedRealtime() - inicio < LIMITE_DA_PARTIDA_MS,
            )
            // O cartão de resultado pode abrir entre a conferência e a leitura: aí lê de novo
            val (posicao, jogados) = posicaoNaTela() ?: continue
            lances = jogados
            if (posicao.vez == Cor.BRANCA) {
                app.jogar(escolher(posicao, sorteio).uci)
                esperarLance(jogados + 1, "o lance do jogador não entrou ($nome)")
            } else {
                esperarLance(jogados + 1, "o computador ($nome) não jogou em ${ESPERA_DA_IA_MS / MS_POR_SEGUNDO} s")
            }
        }
        // O cartão de resultado cobre a tela (o UiAutomator só vê a janela ativa): fecha para ler a faixa
        if (dispositivo.hasObject(By.text(VER_TABULEIRO))) app.clicarNoTexto(VER_TABULEIRO)
        val resultado = app.objeto(TAG_RESULTADO).text
        Log.i(
            ETIQUETA,
            "$nome: $resultado, $lances meios-lances, ${(SystemClock.elapsedRealtime() - inicio) / MS_POR_SEGUNDO} s",
        )
    }

    /** Lance do jogador: sorteado entre os legais; promove sempre a dama (o balão abre na tela). */
    private fun escolher(
        posicao: Posicao,
        sorteio: Random,
    ): Lance {
        val legais = GeradorLegal.lances(posicao).filter { it.promocao == null || it.promocao == TipoPeca.DAMA }
        return legais[sorteio.nextInt(legais.size)]
    }

    /**
     * A posição e quantos meios-lances há, lidos da faixa de lances (`1. e4 e5 2. Cf3`), ou `null`
     * se a faixa não está visível agora (coberta pelo cartão de resultado).
     */
    private fun posicaoNaTela(): Pair<Posicao, Int>? {
        val faixa = dispositivo.findObject(By.res(TAG_LANCES)) ?: return null
        val textos =
            faixa.text
                .orEmpty()
                .split(' ')
                .filter { it.isNotBlank() && !it.endsWith('.') }
        var posicao = Posicao.inicial()
        for (san in textos) {
            val lance = requireNotNull(San.ler(posicao, san).valorOuNull()) { "lance da faixa ilegível: $san" }
            posicao = posicao.aplicar(lance)
        }
        return posicao to textos.size
    }

    /** Espera a faixa chegar a [esperados] meios-lances ou a partida acabar. */
    private fun esperarLance(
        esperados: Int,
        mensagem: String,
    ) {
        val limite = SystemClock.elapsedRealtime() + ESPERA_DA_IA_MS
        while (SystemClock.elapsedRealtime() < limite) {
            if (app.existe(TAG_FALHA_IA)) fail("o motor falhou: $mensagem")
            if (promocaoAberta()) continue
            if (partidaAcabou() || (posicaoNaTela()?.second ?: 0) >= esperados) return
            conferirSemAnr()
            SystemClock.sleep(INTERVALO_MS)
        }
        fail(mensagem)
    }

    /** A partida acabou: a faixa de resultado ou o cartão de resultado está na tela. */
    private fun partidaAcabou(): Boolean = app.existe(TAG_RESULTADO) || dispositivo.hasObject(By.text(VER_TABULEIRO))

    /** Se o balão de promoção abriu, escolhe a dama pelo nome acessível. */
    private fun promocaoAberta(): Boolean {
        val dama = dispositivo.findObject(By.desc("Dama")) ?: return false
        dama.click()
        SystemClock.sleep(INTERVALO_MS)
        return true
    }

    private fun conferirSemAnr() {
        val dialogo = TEXTOS_DE_ANR.firstNotNullOfOrNull { dispositivo.findObject(By.textContains(it)) }
        assertNotNull("tela inesperada", dispositivo.findObject(By.pkg(PACOTE)))
        if (dialogo != null) fail("ANR: ${dialogo.text}")
    }
}
