package io.github.alessandrosmarques.xadrezbruxo.e2e

import android.os.SystemClock
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import io.github.alessandrosmarques.xadrezbruxo.regras.geracao.GeradorLegal
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Lance
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Posicao
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.TipoPeca
import io.github.alessandrosmarques.xadrezbruxo.regras.notacao.San
import org.junit.Assert.assertNotNull
import org.junit.Assert.fail
import java.util.regex.Pattern
import kotlin.random.Random

/** Faixa com o fim da partida, sob o tabuleiro. */
const val TAG_RESULTADO = "resultado"

private const val TAG_FALHA_IA = "falha-ia"

/**
 * Títulos que só aparecem no cartão de resultado (`resultado_titulo_*` e `resumo_titulo*` do
 * strings.xml da partida). O cartão é um diálogo, outra janela, onde a testTag não vira
 * resource-id. "Empate" fica de fora porque também é o botão da fileira de ações; o empate é
 * reconhecido pelo resumo do exército, que vem no mesmo cartão.
 */
private val TITULO_DO_CARTAO =
    Pattern.compile("Xeque-mate!|Desistência|Acabou o tempo|Como o exército saiu|Exército das (brancas|pretas)")
private const val TAG_LANCES = "lances"

/** Botão do cartão de resultado, que abre num diálogo por cima da tela no fim da partida. */
const val VER_TABULEIRO = "Ver tabuleiro"

/** Quanto esperar o lance do computador: o tempo do Arquimago (1,8 s) com muita folga. */
private const val ESPERA_DA_IA_MS = 15_000L

/** Quanto esperar o lance do jogador entrar antes de tentar outro, e quantas vezes tentar. */
private const val ESPERA_DO_JOGADOR_MS = 2_000L
private const val TENTATIVAS_DO_JOGADOR = 5

/** De quanto em quanto tempo a tela é lida enquanto o computador pensa. */
private const val INTERVALO_MS = 100L

/** Textos do diálogo de ANR do sistema (pt-BR e inglês). */
private val TEXTOS_DE_ANR = listOf("não está respondendo", "isn't responding")

/**
 * Um jogador automático das brancas contra a IA, tocando no tabuleiro como uma pessoa (passos 33 e
 * 35): sorteia lances legais com [sorteio], lê a posição da faixa de lances e espera a resposta do
 * computador, conferindo a cada leitura que o diálogo de ANR não apareceu.
 */
class JogadorNaTela(
    private val dispositivo: UiDevice,
    private val app: AppNaTela,
    private val sorteio: Random,
) {
    /**
     * Joga até a partida acabar ou até [limite] lances do jogador. A cada resposta do computador,
     * [aoResponder] recebe quanto ele levou, do lance do jogador na faixa até o dele (com a
     * granularidade da leitura da tela, 100 ms).
     *
     * @return quantos lances o jogador fez.
     */
    fun jogar(
        limite: Int = Int.MAX_VALUE,
        aoResponder: (ms: Long) -> Unit = {},
    ): Int {
        var feitos = 0
        while (!partidaAcabou()) {
            conferirSemAnr()
            // O cartão de resultado pode abrir entre a conferência e a leitura: aí lê de novo
            val (posicao, jogados) = posicaoNaTela() ?: continue
            if (posicao.vez == Cor.BRANCA) {
                if (feitos >= limite) return feitos
                jogarAteEntrar(posicao, jogados + 1)
                feitos++
            } else {
                val inicio = SystemClock.elapsedRealtime()
                esperarLance(jogados + 1, "o computador não jogou em ${ESPERA_DA_IA_MS / MS_POR_SEGUNDO} s")
                if (!partidaAcabou()) aoResponder(SystemClock.elapsedRealtime() - inicio)
            }
        }
        return feitos
    }

    /** Quantos meios-lances a partida tem agora, ou `null` se a faixa está coberta. */
    fun meiosLances(): Int? = posicaoNaTela()?.second

    /**
     * A partida acabou: a faixa de resultado ou o cartão de resultado está na tela. O cartão é
     * reconhecido pelo título, não só pelo botão: com muitas peças subindo de nível, o botão fica
     * abaixo da área visível do cartão (visto no passo 59).
     */
    fun partidaAcabou(): Boolean = app.existe(TAG_RESULTADO) || cartaoAberto()

    private fun cartaoAberto(): Boolean =
        dispositivo.hasObject(By.text(TITULO_DO_CARTAO)) || dispositivo.hasObject(By.text(VER_TABULEIRO))

    /**
     * Fecha o cartão de resultado com "Ver tabuleiro", se ele estiver aberto, rolando o cartão até o
     * botão quando a lista de quem subiu de nível o empurra para baixo.
     */
    fun fecharCartaoDeResultado() {
        if (!cartaoAberto()) return
        val botao =
            dispositivo.findObject(By.text(VER_TABULEIRO))
                ?: dispositivo
                    .findObject(By.scrollable(true))
                    ?.scrollUntil(Direction.DOWN, Until.findObject(By.text(VER_TABULEIRO)))
        requireNotNull(botao) { "não achei \"$VER_TABULEIRO\"; na tela: ${app.textosNaTela()}" }.click()
        dispositivo.wait(Until.gone(By.text(VER_TABULEIRO)), ESPERA_MS)
    }

    /** Confere que o sistema não mostrou o diálogo de ANR e que o app continua na frente. */
    fun conferirSemAnr() {
        val dialogo = TEXTOS_DE_ANR.firstNotNullOfOrNull { dispositivo.findObject(By.textContains(it)) }
        assertNotNull("tela inesperada", dispositivo.findObject(By.pkg(PACOTE)))
        if (dialogo != null) fail("ANR: ${dialogo.text}")
    }

    /**
     * Toca um lance e, se ele não entra, tenta outro: o toque pode ter caído num balão de fala
     * (que só fecha o balão, passo 49) ou a peça pode ter recusado (passo 42).
     */
    private fun jogarAteEntrar(
        posicao: Posicao,
        esperados: Int,
    ) {
        repeat(TENTATIVAS_DO_JOGADOR) {
            app.jogar(escolher(posicao).uci)
            if (esperarLance(esperados, ESPERA_DO_JOGADOR_MS)) return
        }
        fail("o lance do jogador não entrou em $TENTATIVAS_DO_JOGADOR tentativas")
    }

    /** Lance do jogador: sorteado entre os legais; promove sempre a dama (o balão abre na tela). */
    private fun escolher(posicao: Posicao): Lance {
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
        if (!esperarLance(esperados, ESPERA_DA_IA_MS)) fail("$mensagem; na tela: ${app.textosNaTela()}")
    }

    /** Se a faixa chegou a [esperados] meios-lances (ou a partida acabou) em até [espera] ms. */
    private fun esperarLance(
        esperados: Int,
        espera: Long,
    ): Boolean {
        val limite = SystemClock.elapsedRealtime() + espera
        while (SystemClock.elapsedRealtime() < limite) {
            if (app.existe(TAG_FALHA_IA)) fail("o motor falhou")
            if (promocaoAberta()) continue
            if (partidaAcabou() || (posicaoNaTela()?.second ?: 0) >= esperados) return true
            conferirSemAnr()
            SystemClock.sleep(INTERVALO_MS)
        }
        return false
    }

    /** Se o balão de promoção abriu, escolhe a dama pelo nome acessível. */
    private fun promocaoAberta(): Boolean {
        val dama = dispositivo.findObject(By.desc("Dama")) ?: return false
        dama.click()
        SystemClock.sleep(INTERVALO_MS)
        return true
    }
}

/** Milissegundos em um segundo, para as mensagens. */
const val MS_POR_SEGUNDO = 1_000L
