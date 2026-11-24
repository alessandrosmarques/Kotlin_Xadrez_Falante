package io.github.alessandrosmarques.xadrezbruxo.e2e

import android.content.Context
import android.content.Intent
import android.graphics.Rect
import android.os.SystemClock
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import org.junit.Assert.assertNotNull

/** Pacote do app controlado pelos testes. */
const val PACOTE = "io.github.alessandrosmarques.xadrezbruxo"

/** Tempo máximo de espera por um elemento da tela. */
const val ESPERA_MS = 10_000L

private const val TAG_TABULEIRO = "tabuleiro"
private const val TAG_LANCES = "lances"

/** Começo do botão que pula a primeira partida guiada ("Pular apresentação (1 de 5)"). */
private const val TEXTO_PULAR = "Pular apresentação"

/** Quanto o primeiro lance espera a apresentação aparecer. */
private const val ESPERA_DA_APRESENTACAO_MS = 3_000L

/** Tempo para o lance animar (220 ms) e ser gravado antes do próximo toque. */
private const val PAUSA_ENTRE_TOQUES_MS = 400L

// Geometria do tabuleiro (core/ui/.../GeometriaTabuleiro.kt), em casas
private const val MARGEM_LATERAL = 68f / 118f
private const val ESPACO_ACIMA = 0.6f
private const val CASAS = 8
private const val LARGURA_EM_CASAS = CASAS + 2 * MARGEM_LATERAL
private const val MEIA_CASA = 0.5f

/**
 * O app visto de fora, como um jogador o usa (UiAutomator): abrir, tocar em textos, ler a faixa
 * de lances e jogar tocando nas casas do tabuleiro. Compartilhado pelos testes do `:e2e`.
 */
class AppNaTela(
    private val dispositivo: UiDevice,
    private val contexto: Context,
) {
    /**
     * Abre o app pelo ícone. Com [limparTarefa], começa do menu; sem, o Android devolve a tarefa
     * que existia (e recria a tela em que o jogador estava, se o processo morreu).
     */
    fun abrir(limparTarefa: Boolean) {
        val intencao = requireNotNull(contexto.packageManager.getLaunchIntentForPackage(PACOTE))
        if (limparTarefa) intencao.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK)
        intencao.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        contexto.startActivity(intencao)
        dispositivo.wait(Until.hasObject(By.pkg(PACOTE).depth(0)), ESPERA_MS)
    }

    // Cada teste limpa o app e cria o seu AppNaTela: o primeiro lance é o da primeira partida
    private var primeiroLance = true

    /** Toca no elemento com o [texto] exato, esperando ele aparecer. */
    fun clicarNoTexto(texto: String) {
        val alvo = dispositivo.wait(Until.findObject(By.text(texto)), ESPERA_MS)
        assertNotNull("não achei \"$texto\"", alvo)
        alvo.click()
    }

    /** O elemento de testTag [id] (as testTags viram resource-id na tela da partida). */
    fun objeto(id: String): UiObject2 {
        val achado = dispositivo.wait(Until.findObject(By.res(id)), ESPERA_MS)
        assertNotNull("não achei o elemento \"$id\"", achado)
        return achado
    }

    /** Se o elemento de testTag [id] está na tela agora, sem esperar. */
    fun existe(id: String): Boolean = dispositivo.hasObject(By.res(id))

    /** O texto inteiro da faixa de lances (`1. e4 e5 2. Cf3`), mesmo a parte rolada para fora. */
    fun textoDosLances(): String = objeto(TAG_LANCES).text.orEmpty()

    /**
     * Joga o [lance] em UCI tocando na origem e no destino; com [girado], o tabuleiro está visto
     * pelas pretas (o jogador de pretas contra a IA).
     */
    fun jogar(
        lance: String,
        girado: Boolean = false,
    ) {
        // Pula antes de medir: sem o botão da apresentação, o tabuleiro muda de lugar
        pularApresentacao()
        val area = objeto(TAG_TABULEIRO).visibleBounds
        tocar(area, lance.take(2), girado)
        tocar(area, lance.drop(2).take(2), girado)
    }

    /**
     * Na primeira partida do app instalado, as peças se apresentam e o tabuleiro espera (passo 52).
     * Os testes pulam a apresentação, como um jogador pode fazer.
     */
    private fun pularApresentacao() {
        // A apresentação aparece um instante depois do tabuleiro: no primeiro lance, espera por ela
        val espera = if (primeiroLance) ESPERA_DA_APRESENTACAO_MS else 0L
        primeiroLance = false
        val pular = dispositivo.wait(Until.findObject(By.textStartsWith(TEXTO_PULAR)), espera) ?: return
        pular.click()
        SystemClock.sleep(PAUSA_ENTRE_TOQUES_MS)
    }

    /** Toca no centro da [casa] ("e2") e espera a animação acabar. */
    private fun tocar(
        area: Rect,
        casa: String,
        girado: Boolean,
    ) {
        val lado = area.width() / LARGURA_EM_CASAS
        val colunaReal = "abcdefgh".indexOf(casa[0])
        val linhaReal = CASAS - casa[1].digitToInt()
        val coluna = if (girado) CASAS - 1 - colunaReal else colunaReal
        val linhaDeCima = if (girado) CASAS - 1 - linhaReal else linhaReal
        val x = area.left + (MARGEM_LATERAL + coluna + MEIA_CASA) * lado
        val y = area.top + (ESPACO_ACIMA + linhaDeCima + MEIA_CASA) * lado
        dispositivo.click(x.toInt(), y.toInt())
        SystemClock.sleep(PAUSA_ENTRE_TOQUES_MS)
    }
}
