package io.github.alessandrosmarques.xadrezbruxo.ui.pecas

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.vector.toPath
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.CoresXadrezBruxo
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

/** Espessura do contorno principal, em unidades da peça (a casa tem 100). */
private const val TRACO = 3f

/** A estrela da Bruxaria tem cinco pontas; o miolo fica a 45 % do raio. */
private const val PONTAS_DA_ESTRELA = 5
private const val MIOLO_DA_ESTRELA = 0.45f

/** Fração da largura no lado da luz: o corte seco do cel shading (doc 13). */
private const val CORTE_DA_LUZ = 0.6f

/**
 * Uma forma da peça já pronta para desenhar: caminho, pintura e contorno. Tudo é calculado ao
 * montar o desenho, para que desenhar um quadro não aloque nada (doc 15 §8).
 */
class Forma internal constructor(
    /** Caminho em unidades da peça, com a origem no centro da base e o eixo y para baixo. */
    val caminho: Path,
    /** Pintura do interior, ou `null` para traço sem preenchimento. */
    val pintura: Brush?,
    /** Contorno em nanquim, ou `null` para forma sem contorno (pupila, brilho). */
    val contorno: Stroke?,
)

/**
 * Desenho completo de uma peça com uma expressão, na ordem de pintura (de trás para a frente).
 * Monte com [montarDesenho] e guarde: a mesma peça com a mesma expressão reaproveita o desenho.
 */
class DesenhoPeca internal constructor(
    /** Formas na ordem em que são pintadas. */
    val formas: List<Forma>,
)

/**
 * Monta o desenho da [figura] do [lado] com a [expressao] e a [skin]. É o porte de
 * `docs/visual/pecas.js`: os caminhos SVG de lá são os mesmos aqui, para que a peça no app fique
 * igual ao wireframe. A skin muda só cores e enfeites (passo 56): a figura continua reconhecível.
 */
fun montarDesenho(
    figura: FiguraPeca,
    lado: LadoPeca,
    expressao: Expressao,
    skin: SkinPeca = SkinPeca.CLASSICA,
): DesenhoPeca {
    val montador = Montador(paletaDe(skin, lado), enfeitada = skin == SkinPeca.BRUXARIA)
    with(montador) {
        when (figura) {
            FiguraPeca.PEAO -> peao(expressao)
            FiguraPeca.TORRE -> torre(expressao)
            FiguraPeca.BISPO -> bispo(expressao)
            FiguraPeca.CAVALO -> cavalo(expressao)
            FiguraPeca.DAMA -> dama(expressao)
            FiguraPeca.REI -> rei(expressao)
        }
    }
    return DesenhoPeca(montador.formas.toList())
}

/** Medidas do rosto de cada figura: altura dos olhos, distância entre eles, raio e altura da boca. */
private data class MedidasRosto(
    val y: Float,
    val dx: Float,
    val r: Float,
    val bocaY: Float,
    val cilios: Boolean = false,
    val bigode: Boolean = false,
)

/** Monta as formas de uma peça; cada função espelha uma parte de `pecas.js`. */
@Suppress("MagicNumber") // coordenadas do desenho, copiadas de docs/visual/pecas.js
private class Montador(
    paleta: PaletaDaPeca,
    // Os enfeites da Bruxaria: estrela no peito e o chapéu do peão
    private val enfeitada: Boolean,
) {
    val formas = mutableListOf<Forma>()

    private val luz = paleta.luz
    private val sombra = paleta.sombra
    private val palpebra = paleta.palpebra
    private val crina = paleta.crina

    fun peao(e: Expressao) {
        base(34f)
        corpo("M-20,-18 Q-14,-42 -11,-54 L11,-54 Q14,-42 20,-18Z")
        estrela(-34f, 6f)
        bracos(-40f, 16f, e.pose)
        corpo(oval(0f, -56f, 17f, 5f))
        corpo(oval(0f, -79f, 24f, 24f))
        // O chapéu vem antes do rosto: as sobrancelhas ficam por cima da aba
        if (enfeitada) chapeu()
        rosto(e, MedidasRosto(y = -82f, dx = 9f, r = 7.5f, bocaY = 13f))
        if (e.suor) cor("M22,-96 Q18,-88 22,-85 Q26,-88 22,-96Z", CoresXadrezBruxo.Suor, 1.8f)
    }

    fun torre(e: Expressao) {
        base(38f)
        corpo("M-24,-18 L-20,-84 L20,-84 L24,-18Z")
        // Na Bruxaria a estrela toma o lugar dos tijolos
        if (enfeitada) estrela(-33f, 7f) else linha("M-14,-32 L-5,-32 M6,-26 L15,-26 M-8,-42 L2,-42", 1.6f)
        bracos(-44f, 21f, e.pose)
        // Ameias: três dentes separados por duas fendas
        val ameias = "M-28,-84 L-28,-114 L-17,-114 L-17,-104 L-6,-104 L-6,-114 L6,-114 "
        corpo(ameias + "L6,-104 L17,-104 L17,-114 L28,-114 L28,-84Z")
        rosto(e, MedidasRosto(y = -66f, dx = 10f, r = 8f, bocaY = 15f))
    }

    fun bispo(e: Expressao) {
        base(36f)
        corpo("M-21,-18 Q-14,-50 -10,-66 L10,-66 Q14,-50 21,-18Z")
        estrela(-38f, 6.5f)
        bracos(-42f, 15f, e.pose)
        corpo(oval(0f, -68f, 16f, 5f))
        corpo("M0,-134 C26,-114 28,-88 17,-72 L-17,-72 C-28,-88 -26,-114 0,-134Z")
        linha("M10,-120 L-1,-104", 2.6f)
        corpo(oval(0f, -139f, 5f, 5f), 2.4f)
        rosto(e, MedidasRosto(y = -94f, dx = 8f, r = 7f, bocaY = 12f))
    }

    fun cavalo(e: Expressao) {
        base(36f)
        corpo(
            "M-24,-18 C-26,-50 -30,-70 -14,-96 C-4,-110 10,-118 22,-112 C30,-106 40,-90 46,-78 " +
                "C50,-70 44,-63 36,-65 C28,-67 22,-70 16,-66 C10,-58 18,-40 26,-18Z",
        )
        estrela(-38f, 7f)
        cor("M-14,-96 L-26,-92 L-19,-86 L-30,-78 L-22,-74 L-32,-62 L-24,-58 L-31,-44 L-25,-36", crina, 2.4f)
        corpo("M-4,-106 L1,-128 L11,-111", 2.6f)
        cor(oval(16f, -95f, 8f, 8f), CoresXadrezBruxo.Claro, 2.2f)
        cor(oval(18f + e.olharX * 3f, -95f + e.olharY * 3f, 3.6f, 3.6f), CoresXadrezBruxo.Tinta, null)
        if (e.palpebra) cor("M7.5,-94 A8.5,8.5 0 0 1 24.5,-94 Z", palpebra, 2.2f)
        val bravo = e.sobrancelha == Sobrancelha.BRAVO
        linha("M6,${if (bravo) -110 else -106} L27,${if (bravo) -103 else -108}", 3f)
        cor(oval(40f, -75f, 2f, 3f), CoresXadrezBruxo.Tinta, null)
        linha("M28,-67 Q35,-62 43,-67", 2.4f)
    }

    fun dama(e: Expressao) {
        base(40f)
        corpo("M-24,-18 C-18,-60 -14,-88 -12,-98 L12,-98 C14,-88 18,-60 24,-18Z")
        estrela(-48f, 7f)
        bracos(-60f, 16f, e.pose)
        corpo(oval(0f, -100f, 18f, 5f))
        corpo(oval(0f, -121f, 22f, 22f))
        corpo("M-20,-136 L-26,-162 L-13,-149 L-7,-168 L0,-152 L7,-168 L13,-149 L26,-162 L20,-136Z")
        for ((x, y) in listOf(
            -26f to -162f,
            -7f to -168f,
            7f to -168f,
            26f to -162f,
        )) {
            corpo(oval(x, y - 3f, 4f, 4f), 2.2f)
        }
        rosto(e, MedidasRosto(y = -123f, dx = 9f, r = 8f, bocaY = 13f, cilios = true))
    }

    fun rei(e: Expressao) {
        base(42f)
        corpo("M-26,-18 C-20,-62 -15,-92 -13,-104 L13,-104 C15,-92 20,-62 26,-18Z")
        estrela(-52f, 7.5f)
        bracos(-66f, 17f, e.pose)
        corpo(oval(0f, -106f, 19f, 5f))
        corpo(oval(0f, -128f, 23f, 23f))
        cor("M-19,-122 Q-22,-96 0,-90 Q22,-96 19,-122 Q0,-112 -19,-122Z", CoresXadrezBruxo.Barba, 2.4f)
        corpo("M-22,-144 L-25,-168 L-12,-157 L0,-172 L12,-157 L25,-168 L22,-144Z")
        linha("M0,-172 L0,-189 M-7,-182 L7,-182", 3.2f)
        rosto(e, MedidasRosto(y = -133f, dx = 9f, r = 8f, bocaY = 17f, bigode = true))
    }

    /** Estrela dourada de cinco pontas no centro do corpo, à altura [y] (só na Bruxaria). */
    private fun estrela(
        y: Float,
        raio: Float,
    ) {
        if (!enfeitada) return
        val pontas =
            (0 until PONTAS_DA_ESTRELA * 2).joinToString(" ") { i ->
                val r = if (i % 2 == 0) raio else raio * MIOLO_DA_ESTRELA
                val angulo = Math.PI * i / PONTAS_DA_ESTRELA - Math.PI / 2
                val comando = if (i == 0) "M" else "L"
                "$comando${f((r * cos(angulo)).toFloat())},${f(y + (r * sin(angulo)).toFloat())}"
            }
        cor("${pontas}Z", CoresXadrezBruxo.Ouro, 1.8f)
    }

    /** O chapéu de bruxo do peão: aba larga, cone com a ponta caída e faixa dourada. */
    private fun chapeu() {
        val aba = oval(0f, -103f, 29f, 5f)
        val cone = caminho("M-15,-105 Q-8,-122 2,-136 Q9,-145 19,-137 Q10,-132 10,-118 L15,-105 Q0,-101 -15,-105Z")
        for (parte in listOf(aba, cone)) {
            val pintura = celShading(CoresXadrezBruxo.ChapeuLuz, CoresXadrezBruxo.ChapeuSombra, parte.getBounds())
            formas += Forma(parte, pintura, contorno(2.6f))
        }
        cor("M-14,-108 Q0,-104 14,-108 L13,-113 Q0,-110 -13,-113Z", CoresXadrezBruxo.Ouro, 1.8f)
    }

    private fun base(w: Float) {
        corpo(
            "M${f(
                -w,
            )},0 Q${f(-w - 2)},-14 ${f(-w + 10)},-18 L${f(w - 10)},-18 Q${f(w + 2)},-14 ${f(w)},0 Q0,9 ${f(-w)},0Z",
        )
        linha("M${f(-w + 6)},-9 Q0,-3 ${f(w - 6)},-9", 2f)
    }

    private fun bracos(
        y: Float,
        w: Float,
        pose: Pose,
    ) {
        for (sx in listOf(-1f, 1f)) {
            val (fimX, fimY) =
                when (pose) {
                    Pose.ACIMA -> sx * (w + 18) to y - 16
                    Pose.CINTURA -> sx * (w + 3) to y + 16
                    Pose.BAIXO -> sx * (w + 15) to y + 20
                }
            val (ctrlX, ctrlY) = if (pose == Pose.CINTURA) sx * (w + 20) to y + 4 else sx * (w + 12) to y + 2
            linha("M${f(sx * w)},${f(y)} Q${f(ctrlX)},${f(ctrlY)} ${f(fimX)},${f(fimY)}", 2.6f)
            cor(oval(fimX, fimY, 5f, 5f), CoresXadrezBruxo.Claro, 2.2f)
        }
    }

    private fun rosto(
        e: Expressao,
        m: MedidasRosto,
    ) {
        for (sx in listOf(-1f, 1f)) olho(e, m, sx)
        if (m.bigode) bigode(m.y)
        boca(e.boca, m.y + m.bocaY)
    }

    /** Um olho ([sx] = -1 esquerdo, 1 direito): globo, pupila, brilho, pálpebra, sobrancelha e cílios. */
    private fun olho(
        e: Expressao,
        m: MedidasRosto,
        sx: Float,
    ) {
        val (y, dx, r) = m
        val ex = sx * dx
        cor(oval(ex, y, r, r), CoresXadrezBruxo.Claro, 2.2f)
        val px = ex + e.olharX * r * 0.42f
        val py = y + e.olharY * r * 0.42f
        cor(oval(px, py, r * 0.43f, r * 0.43f), CoresXadrezBruxo.Tinta, null)
        cor(oval(px - r * 0.15f, py - r * 0.17f, r * 0.13f, r * 0.13f), CoresXadrezBruxo.Brilho, null)
        if (e.palpebra) {
            val esquerda = f(ex - r - 0.5f)
            val direita = f(ex + r + 0.5f)
            val raio = f(r + 0.5f)
            val base = f(y + 1)
            cor("M$esquerda,$base A$raio,$raio 0 0 1 $direita,$base Z", palpebra, 2.2f)
        }
        sobrancelha(e.sobrancelha, sx, ex, y, r)
        if (m.cilios) {
            val cilio1 = "M${f(ex + sx * r * 0.6f)},${f(y - r * 0.8f)} l${f(sx * 5)},-6"
            val cilio2 = "M${f(ex + sx * r * 0.95f)},${f(y - r * 0.3f)} l${f(sx * 6)},-3"
            linha("$cilio1 $cilio2", 2f)
        }
    }

    // Bigode do rei: duas asas em curva que se encontram embaixo do nariz
    private fun bigode(y: Float) {
        fun abaixo(n: Int) = f(y + n)
        val asaEsquerda = "M0,${abaixo(11)} C-5,${abaixo(6)} -15,${abaixo(7)} -19,${abaixo(15)}"
        val voltaEsquerda = "C-13,${abaixo(12)} -6,${abaixo(15)} 0,${abaixo(13)}"
        val asaDireita = "C6,${abaixo(15)} 13,${abaixo(12)} 19,${abaixo(15)}"
        val voltaDireita = "C15,${abaixo(7)} 5,${abaixo(6)} 0,${abaixo(11)}Z"
        cor("$asaEsquerda $voltaEsquerda $asaDireita $voltaDireita", CoresXadrezBruxo.Barba, 2.2f)
    }

    private fun sobrancelha(
        tipo: Sobrancelha,
        sx: Float,
        ex: Float,
        y: Float,
        r: Float,
    ) {
        when (tipo) {
            // Sem sobrancelha: o rosto fica só com os olhos
            Sobrancelha.NENHUMA -> {}

            Sobrancelha.BRAVO -> {
                linha("M${f(ex + sx * r * 1.1f)},${f(y - r - 8)} L${f(ex - sx * r * 0.7f)},${f(y - r - 1)}", 3.2f)
            }

            Sobrancelha.PREOCUPADO -> {
                linha(
                    "M${f(
                        ex + sx * r * 1.1f,
                    )},${f(y - r - 2)} Q${f(ex)},${f(y - r - 7)} ${f(ex - sx * r * 0.8f)},${f(y - r - 10)}",
                    2.8f,
                )
            }

            Sobrancelha.NEUTRO -> {
                linha("M${f(ex - r)},${f(y - r - 5)} Q${f(ex)},${f(y - r - 9)} ${f(ex + r)},${f(y - r - 5)}", 2.6f)
            }
        }
    }

    private fun boca(
        tipo: Boca,
        my: Float,
    ) {
        when (tipo) {
            Boca.SORRISO -> {
                linha("M-8,${f(my)} Q0,${f(my + 8)} 8,${f(my)}", 2.6f)
            }

            Boca.RETO -> {
                linha("M-6,${f(my + 1)} L6,${f(my)}", 2.6f)
            }

            Boca.O -> {
                cor(oval(0f, my + 2, 3.5f, 4.5f), CoresXadrezBruxo.Tinta, null)
            }

            Boca.DENTES -> {
                cor("M-11,${f(my - 1)} Q0,${f(my + 12)} 11,${f(my - 1)} Z", CoresXadrezBruxo.Claro, 2.4f)
                linha(
                    "M-10,${f(
                        my + 1,
                    )} L10,${f(my + 1)} M-4,${f(my - 1)} L-4,${f(my + 6)} M3,${f(my - 1)} L3,${f(my + 6)}",
                    1.6f,
                )
            }

            Boca.CARETA -> {
                linha("M-9,${f(my + 2)} L-4,${f(my - 2)} L0,${f(my + 2)} L4,${f(my - 2)} L9,${f(my + 2)}", 2.4f)
            }

            Boca.TORTO -> {
                linha("M-7,${f(my + 2)} Q2,${f(my + 5)} 9,${f(my - 3)}", 2.6f)
            }

            Boca.TRISTE -> {
                linha("M-7,${f(my + 4)} Q0,${f(my - 3)} 7,${f(my + 4)}", 2.6f)
            }
        }
    }

    // Formas pintadas com o cel shading do lado (o "FILL" de pecas.js)
    private fun corpo(
        d: String,
        traco: Float = TRACO,
    ) = corpo(caminho(d), traco)

    private fun corpo(
        caminho: Path,
        traco: Float = TRACO,
    ) {
        val limites = caminho.getBounds()
        formas += Forma(caminho, celShading(limites), contorno(traco))
    }

    private fun cor(
        d: String,
        cor: Color,
        traco: Float?,
    ) = cor(caminho(d), cor, traco)

    private fun cor(
        caminho: Path,
        cor: Color,
        traco: Float?,
    ) {
        formas += Forma(caminho, SolidColor(cor), traco?.let { contorno(it) })
    }

    private fun linha(
        d: String,
        traco: Float,
    ) {
        formas += Forma(caminho(d), null, contorno(traco))
    }

    // Luz nos primeiros 60 % da largura de cada forma e sombra no resto, com corte seco: é o
    // gradiente "gB"/"gP" de pecas.js, que o SVG aplica à caixa de cada forma
    private fun celShading(limites: Rect): Brush = celShading(luz, sombra, limites)

    private fun celShading(
        claro: Color,
        escuro: Color,
        limites: Rect,
    ): Brush =
        Brush.horizontalGradient(
            0f to claro,
            CORTE_DA_LUZ to claro,
            CORTE_DA_LUZ to escuro,
            1f to escuro,
            startX = limites.left,
            endX = limites.right,
        )

    private fun contorno(espessura: Float) = Stroke(width = espessura, cap = StrokeCap.Round, join = StrokeJoin.Round)

    private fun caminho(d: String): Path = tremer(PathParser().parsePathString(d).toNodes()).toPath()

    private fun oval(
        cx: Float,
        cy: Float,
        rx: Float,
        ry: Float,
    ): Path = tremer(elipse(cx, cy, rx, ry)).toPath()
}

/** Número com ponto decimal, sempre, para o texto do caminho SVG não depender do idioma do aparelho. */
private fun f(valor: Float): String = String.format(Locale.ROOT, "%.2f", valor)
