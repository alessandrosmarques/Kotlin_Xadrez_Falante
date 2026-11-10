package io.github.alessandrosmarques.xadrezbruxo.ui.tabuleiro

import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.Boca
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.Expressao
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.FiguraPeca
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.LadoPeca
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.Pose
import io.github.alessandrosmarques.xadrezbruxo.ui.pecas.Sobrancelha

/** Semente de `docs/visual/pecas.js`: a mesma sequência de sorteios dá os mesmos olhares. */
private const val SEMENTE_DO_WIREFRAME = 42

/** Constante do gerador mulberry32 usado em `pecas.js`. */
private const val INCREMENTO_MULBERRY = 0x6D2B79F5
private const val DESLOCAMENTO_1 = 15
private const val DESLOCAMENTO_2 = 7
private const val DESLOCAMENTO_3 = 14
private const val MULTIPLICADOR = 61
private const val DOIS_ELEVADO_A_32 = 4_294_967_296.0

/** Fileiras da posição inicial: 0 = 1ª, 1 = 2ª, 6 = 7ª, 7 = 8ª. */
private const val PRIMEIRA = 0
private const val SEGUNDA = 1
private const val SETIMA = 6
private const val OITAVA = 7

/** Coluna do peão de e2, o medroso que sempre vai na frente. */
private const val COLUNA_E = 4

private val NOBRES =
    listOf(
        FiguraPeca.TORRE,
        FiguraPeca.CAVALO,
        FiguraPeca.BISPO,
        FiguraPeca.DAMA,
        FiguraPeca.REI,
        FiguraPeca.BISPO,
        FiguraPeca.CAVALO,
        FiguraPeca.TORRE,
    )

// Humores dos peões, na ordem de pecas.js/wireframe-tabuleiro.html
private val HUMOR_PEAO_BRANCO =
    listOf(
        Expressao(boca = Boca.O, sobrancelha = Sobrancelha.PREOCUPADO),
        Expressao(boca = Boca.SORRISO),
        Expressao(boca = Boca.RETO, sobrancelha = Sobrancelha.NEUTRO),
        Expressao(boca = Boca.TRISTE, sobrancelha = Sobrancelha.PREOCUPADO),
        Expressao(boca = Boca.DENTES),
        Expressao(boca = Boca.SORRISO, sobrancelha = Sobrancelha.NEUTRO),
    )

private val HUMOR_PEAO_PRETO =
    listOf(
        Expressao(boca = Boca.RETO, sobrancelha = Sobrancelha.BRAVO),
        Expressao(boca = Boca.CARETA, sobrancelha = Sobrancelha.BRAVO),
        Expressao(boca = Boca.TORTO, sobrancelha = Sobrancelha.BRAVO),
        Expressao(boca = Boca.O),
        Expressao(boca = Boca.RETO),
    )

/** O peão de e2 do wireframe: suando, braços para cima ("Por que eu sempre vou na frente?!"). */
private val PEAO_MEDROSO =
    Expressao(
        olharX = 0.7f,
        olharY = -0.6f,
        sobrancelha = Sobrancelha.PREOCUPADO,
        boca = Boca.O,
        pose = Pose.ACIMA,
        suor = true,
    )

/**
 * A posição inicial exatamente como no wireframe aprovado (`docs/visual/wireframe-tabuleiro.jpg`):
 * mesmas expressões e mesmos olhares, porque repete os sorteios de `pecas.js` na mesma ordem.
 * Serve de referência visual (prévias e capturas) até a personalidade escolher as expressões.
 */
fun posicaoInicialDoWireframe(): List<PecaNaCasa> {
    val sorteio = Mulberry32(SEMENTE_DO_WIREFRAME)
    val pecas = mutableListOf<PecaNaCasa>()
    // Mesma ordem do HTML: da 8ª fileira para a 1ª, de a para h
    for (fileira in OITAVA downTo PRIMEIRA) {
        for (coluna in 0 until CASAS) {
            val peca = pecaDoWireframe(coluna, fileira, sorteio) ?: continue
            pecas += peca
        }
    }
    return pecas
}

private fun pecaDoWireframe(
    coluna: Int,
    fileira: Int,
    sorteio: Mulberry32,
): PecaNaCasa? {
    val (figura, lado, humor) =
        when (fileira) {
            OITAVA -> Triple(NOBRES[coluna], LadoPeca.PRETO, Expressao.doWireframe(NOBRES[coluna], LadoPeca.PRETO))
            SETIMA -> Triple(FiguraPeca.PEAO, LadoPeca.PRETO, sorteio.escolher(HUMOR_PEAO_PRETO))
            SEGUNDA -> Triple(FiguraPeca.PEAO, LadoPeca.BRANCO, sorteio.escolher(HUMOR_PEAO_BRANCO))
            PRIMEIRA -> Triple(NOBRES[coluna], LadoPeca.BRANCO, Expressao.doWireframe(NOBRES[coluna], LadoPeca.BRANCO))
            else -> return null
        }
    // As pretas olham para baixo; as brancas, para qualquer lado
    var expressao =
        if (lado == LadoPeca.PRETO) {
            humor.copy(olharX = (sorteio.proximo() * 1.2 - 0.6).toFloat(), olharY = 0.5f)
        } else {
            humor.copy(
                olharX = (sorteio.proximo() * 2 - 1).toFloat(),
                olharY = (sorteio.proximo() * 1.4 - 0.7).toFloat(),
            )
        }
    if (fileira == SEGUNDA && coluna == COLUNA_E) expressao = PEAO_MEDROSO
    if (figura == FiguraPeca.REI && lado == LadoPeca.BRANCO) expressao = Expressao.doWireframe(figura, lado)
    return PecaNaCasa(coluna, fileira, figura, lado, expressao)
}

/** Gerador mulberry32, idêntico ao `rnd()` de `pecas.js` (mesmas operações em 32 bits). */
private class Mulberry32(private var semente: Int) {
    fun proximo(): Double {
        semente += INCREMENTO_MULBERRY
        var t = (semente xor (semente ushr DESLOCAMENTO_1)) * (1 or semente)
        t = (t + (t xor (t ushr DESLOCAMENTO_2)) * (MULTIPLICADOR or t)) xor t
        return (t xor (t ushr DESLOCAMENTO_3)).toUInt().toDouble() / DOIS_ELEVADO_A_32
    }

    fun <T> escolher(opcoes: List<T>): T = opcoes[(proximo() * opcoes.size).toInt()]
}
