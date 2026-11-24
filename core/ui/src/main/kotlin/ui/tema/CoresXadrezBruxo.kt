package io.github.alessandrosmarques.xadrezbruxo.ui.tema

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/**
 * Paleta do wireframe aprovado (docs/13-identidade-visual.md). Toda cor do app sai daqui:
 * nada de `Color(0xFF...)` solto nas telas (doc 15 §8).
 */
object CoresXadrezBruxo {
    /** Fundo de papel. */
    val Papel = Color(0xFFEEEAE0)

    /** Nanquim: contornos e texto principal. */
    val Tinta = Color(0xFF2A2420)

    /** Azul caneta: destaques, falas e último lance. */
    val AzulCaneta = Color(0xFF2C4A7A)

    /** Superfícies claras: balões, cartões e olhos das peças. */
    val Claro = Color(0xFFFBF8F1)

    /** Superfície neutra: relógios, trilhos de barras e fundos de retrato. */
    val Neutro = Color(0xFFE4DFD3)

    /** Casa clara do tabuleiro. */
    val CasaClara = Color(0xFFF5F2EB)

    /** Casa escura do tabuleiro. */
    val CasaEscura = Color(0xFFA8A49E)

    /** Borda frontal do tabuleiro, a "espessura" da mesa. */
    val BordaTabuleiro = Color(0xFF8E8A84)

    /** Amarelo de apoio: seleção, XP, estrelas e botão Dica. */
    val Ouro = Color(0xFFD4A63A)

    /** Fundo do botão em destaque (Dica). */
    val OuroClaro = Color(0xFFF3E6BF)

    /** Vermelho de apoio: confiança baixa e captura. */
    val Vermelho = Color(0xFFB9533F)

    /** Verde de apoio: confiança alta (reservado). */
    val Verde = Color(0xFF6E9A5B)

    // Texto colorido (passo 57): os tons de apoio escurecidos até o contraste AA (4,5:1) sobre o
    // papel e os cartões. O ouro, o verde e o vermelho de apoio ficam para barras, estrelas
    // desenhadas e destaques, que não são texto

    /** Ouro para texto: estrelas da sabedoria, XP e subida de nível (5,1:1 sobre o papel). */
    val OuroTexto = Color(0xFF7D5C14)

    /** Verde para texto e barra da confiança alta (4,8:1 sobre o papel). */
    val VerdeTexto = Color(0xFF46703A)

    /** Vermelho para texto e barra da confiança baixa e dos avisos (5,2:1 sobre o papel). */
    val VermelhoTexto = Color(0xFFA3412E)

    // Peças (docs/visual/pecas.js): cel shading 60/40 com corte seco entre luz e sombra

    /** Peça branca, lado da luz (60 % da largura). */
    val PecaBrancaLuz = Color(0xFFE3D3B8)

    /** Peça branca, lado da sombra (40 %). */
    val PecaBrancaSombra = Color(0xFFC8B391)

    /** Peça preta, lado da luz. */
    val PecaPretaLuz = Color(0xFF7A7068)

    /** Peça preta, lado da sombra. */
    val PecaPretaSombra = Color(0xFF5C544D)

    /** Pálpebra da peça branca (bispo sábio e expressões sonolentas). */
    val PalpebraBranca = Color(0xFFCDB996)

    /** Pálpebra da peça preta. */
    val PalpebraPreta = Color(0xFF5E564F)

    /** Crina do cavalo branco. */
    val CrinaBranca = Color(0xFFB9A27D)

    /** Crina do cavalo preto. */
    val CrinaPreta = Color(0xFF3F3934)

    /** Barba e bigode do rei. */
    val Barba = Color(0xFFF4F0E8)

    /** Gota de suor da peça nervosa. */
    val Suor = Color(0xFFCFE6F2)

    /** Brilho na pupila. */
    val Brilho = Color(0xFFFFFFFF)

    /** Sombra de contato no chão (tinta marrom a 18 %). */
    val SombraDeContato = Color(0x2E281E14)
}

/**
 * Esquema do Material 3 montado com a paleta. Só existe o tema claro: o visual do jogo é papel
 * e nanquim, e um tema escuro precisa de arte própria (fica para depois da v1).
 */
internal val EsquemaDeCores: ColorScheme =
    lightColorScheme(
        primary = CoresXadrezBruxo.AzulCaneta,
        onPrimary = CoresXadrezBruxo.Claro,
        secondary = CoresXadrezBruxo.Ouro,
        onSecondary = CoresXadrezBruxo.Tinta,
        secondaryContainer = CoresXadrezBruxo.OuroClaro,
        onSecondaryContainer = CoresXadrezBruxo.Tinta,
        background = CoresXadrezBruxo.Papel,
        onBackground = CoresXadrezBruxo.Tinta,
        surface = CoresXadrezBruxo.Claro,
        onSurface = CoresXadrezBruxo.Tinta,
        surfaceVariant = CoresXadrezBruxo.Neutro,
        onSurfaceVariant = CoresXadrezBruxo.Tinta,
        outline = CoresXadrezBruxo.Tinta,
        error = CoresXadrezBruxo.VermelhoTexto,
        onError = CoresXadrezBruxo.Claro,
    )
