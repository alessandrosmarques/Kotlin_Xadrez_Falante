package io.github.alessandrosmarques.xadrezbruxo.feature.exercito

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.filter
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onChildren
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.alessandrosmarques.xadrezbruxo.dominio.exercito.HistoricoDoExercito
import io.github.alessandrosmarques.xadrezbruxo.dominio.exercito.SkinDaPeca
import io.github.alessandrosmarques.xadrezbruxo.personalidade.catalogo.ExpressaoBase
import io.github.alessandrosmarques.xadrezbruxo.personalidade.confianca.FaixaDeComportamento
import io.github.alessandrosmarques.xadrezbruxo.personalidade.humor.Humor
import io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade.IdPersonagem
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.TipoPeca
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.CoresXadrezBruxo
import io.github.alessandrosmarques.xadrezbruxo.ui.tema.XadrezBruxoTheme
import io.kotest.matchers.shouldBe
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * A tela do exército (passo 54): as fichas, o reinício só com confirmação e o novo nome. A captura de
 * referência da tela fica em `src/test/screenshots/`.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w360dp-h800dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TelaExercitoTest {
    @get:Rule
    val compose = createComposeRule()

    @Suppress("LongParameterList") // Monta uma ficha de teste com o que varia entre elas
    private fun ficha(
        codigo: String,
        nome: String,
        tipo: TipoPeca,
        confianca: Int,
        faixa: FaixaDeComportamento,
        humor: Humor,
        nivel: Int,
        xp: Int,
        apelido: String = nome,
    ) = FichaNaTela(
        id = requireNotNull(IdPersonagem.doCodigo(codigo)),
        nome = apelido,
        nomeDoElenco = nome,
        sotaque = "Gaúcho",
        temperamento = "Orgulhoso e desconfiado",
        tipo = tipo,
        rosto = ExpressaoBase("preocupado", "reto", "baixo", "centro", palpebra = true, suor = false),
        humor = humor,
        confianca = confianca,
        faixa = faixa,
        nivel = nivel,
        niveis = 5,
        xp = xp,
        xpDoProximo = 300,
        // A captura mostra as duas skins: o cavalo de Bruxaria, a dama Clássica
        skin = if (codigo == "cavalo-g1") SkinDaPeca.BRUXARIA else SkinDaPeca.CLASSICA,
    )

    private val estado =
        ExercitoNaTela(
            moral = 58,
            historico = HistoricoDoExercito(vitorias = 3, empates = 1, derrotas = 2),
            fichas =
                listOf(
                    ficha(
                        "cavalo-g1",
                        "Cavalo",
                        TipoPeca.CAVALO,
                        28,
                        FaixaDeComportamento.REBELDE,
                        Humor.BRAVO,
                        2,
                        140,
                        "Relâmpago",
                    ),
                    ficha(
                        "dama-d1",
                        "Dama",
                        TipoPeca.DAMA,
                        74,
                        FaixaDeComportamento.LEAL,
                        Humor.CONFIANTE,
                        3,
                        320,
                    ),
                ),
        )

    // Referência gravada no Windows, CI no Linux: 1 % tolera a suavização das bordas e do texto
    private val opcoes = RoborazziOptions(compareOptions = RoborazziOptions.CompareOptions(changeThreshold = 0.01f))

    @Test
    fun `deve mostrar as fichas e reiniciar so depois de confirmar`() {
        var reiniciou = 0
        compose.setContent { XadrezBruxoTheme { ConteudoDoExercito(estado, { _, _ -> }, { reiniciou++ }, {}) } }

        compose.onNodeWithText("6 partidas · 3 vitórias · 1 empates · 2 derrotas").assertIsDisplayed()
        compose.onNodeWithText("Relâmpago").assertIsDisplayed()
        compose.onNodeWithText("(Cavalo)").assertIsDisplayed()
        compose.onNodeWithText("28 · bravo").assertIsDisplayed()
        compose.onNodeWithTag(TAG_REINICIAR).performScrollTo().performClick()
        compose.onNodeWithText("Manter o exército").performClick()
        reiniciou shouldBe 0

        compose.onNodeWithTag(TAG_REINICIAR).performScrollTo().performClick()
        compose.onNodeWithText("Reiniciar").performClick()
        reiniciou shouldBe 1
    }

    @Test
    fun `o carrossel deve trocar a ficha pela peca escolhida e pelas setas`() {
        compose.setContent { XadrezBruxoTheme { ConteudoDoExercito(estado, { _, _ -> }, {}, {}) } }

        // Começa pela primeira peça; a ficha mostra só ela
        compose.onNodeWithText("Relâmpago").assertIsDisplayed()
        compose.onNodeWithText("Dama").assertDoesNotExist()
        compose.onNodeWithContentDescription("Relâmpago, cavalo-g1, 1 de 2").assertIsSelected()

        compose.onNodeWithTag(tagDaPecaNoCarrossel("dama-d1")).performClick()
        compose.onNodeWithText("Dama").assertIsDisplayed()
        compose.onNodeWithText("Relâmpago").assertDoesNotExist()
        compose.onNodeWithContentDescription("Dama, dama-d1, 2 de 2").assertIsSelected()

        compose.onNodeWithContentDescription("Peça anterior").performClick()
        compose.onNodeWithText("Relâmpago").assertIsDisplayed()
    }

    @Test
    fun `deve vestir o exercito inteiro ou so uma peca`() {
        val vestidos = mutableListOf<Pair<List<IdPersonagem>, SkinDaPeca>>()
        compose.setContent {
            XadrezBruxoTheme {
                ConteudoDoExercito(estado, { _, _ -> }, {}, {}, aoVestir = { ids, skin ->
                    vestidos +=
                        ids to skin
                })
            }
        }

        // Misturadas, nenhuma skin aparece marcada no exército inteiro
        compose
            .onNodeWithTag(TAG_SKIN_DO_EXERCITO)
            .onChildren()
            .filter(isSelected())
            .assertCountEquals(0)
        // Para o leitor de tela, cada botão diz a quem se aplica (passo 57)
        compose.onNodeWithContentDescription("Bruxaria para todo o exército").performScrollTo().performClick()
        // A ficha da dama (escolhida no carrossel) volta à clássica sozinha
        compose.onNodeWithTag(tagDaPecaNoCarrossel("dama-d1")).performScrollTo().performClick()
        compose.onNodeWithContentDescription("Clássica para Dama (dama-d1)").performScrollTo().performClick()

        val dama = requireNotNull(IdPersonagem.doCodigo("dama-d1"))
        vestidos shouldBe
            listOf(
                estado.fichas.map { it.id } to SkinDaPeca.BRUXARIA,
                listOf(dama) to SkinDaPeca.CLASSICA,
            )
    }

    @Test
    fun `deve salvar o novo nome`() {
        var novo = ""
        // Fora do Dialog: com o campo de texto dentro dele, o Compose não fica ocioso no Robolectric
        compose.setContent {
            XadrezBruxoTheme {
                Renomear(
                    estado.fichas.first(),
                    aoRenomear = { novo = it },
                    aoFechar = {},
                )
            }
        }

        compose.onNodeWithTag(TAG_APELIDO).performTextClearance()
        compose.onNodeWithTag(TAG_APELIDO).performTextInput("Trovão")
        compose.onNodeWithText("Salvar nome").performClick()

        novo shouldBe "Trovão"
    }

    @Test
    fun `gravar minha voz abre a voz da peca escolhida`() {
        val abertas = mutableListOf<IdPersonagem>()
        compose.setContent {
            XadrezBruxoTheme { ConteudoDoExercito(estado, { _, _ -> }, {}, {}, aoGravarVoz = { abertas += it }) }
        }

        compose.onNodeWithTag(TAG_GRAVAR_VOZ).performScrollTo().performClick()

        abertas shouldBe listOf(estado.fichas.first().id)
    }

    @Test
    fun `captura da tela do exercito`() {
        captureRoboImage("src/test/screenshots/tela-do-exercito.png", opcoes) {
            XadrezBruxoTheme {
                ConteudoDoExercito(
                    estado,
                    { _, _ -> },
                    {},
                    {},
                    Modifier.background(CoresXadrezBruxo.Papel).padding(0.dp),
                )
            }
        }
    }

    /** Passo 57: com a fonte do sistema em 200 %, nada se sobrepõe nem é cortado. */
    @Test
    @Config(qualifiers = "w360dp-h1600dp-xxhdpi", fontScale = 2f)
    fun `captura da tela do exercito com fonte grande`() {
        captureRoboImage("src/test/screenshots/tela-do-exercito-fonte-200.png", opcoes) {
            XadrezBruxoTheme {
                ConteudoDoExercito(
                    estado,
                    { _, _ -> },
                    {},
                    {},
                    Modifier.background(CoresXadrezBruxo.Papel).padding(0.dp),
                )
            }
        }
    }
}
