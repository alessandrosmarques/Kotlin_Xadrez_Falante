package io.github.alessandrosmarques.xadrezbruxo.regras.notacao

import io.github.alessandrosmarques.xadrezbruxo.regras.Resultado
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Casa
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.DireitosRoque
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Peca
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Posicao
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.TipoPeca
import io.github.alessandrosmarques.xadrezbruxo.testes.PosicoesConhecidas
import io.github.alessandrosmarques.xadrezbruxo.testes.posicao
import io.kotest.assertions.withClue
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.types.shouldBeInstanceOf
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.MethodSource
import kotlin.reflect.KClass

class FenTest {
    private fun casa(nome: String) = requireNotNull(Casa.doNome(nome))

    private fun lerValida(fen: String): Posicao {
        val resultado = Fen.ler(fen)
        return requireNotNull(
            resultado.valorOuNull(),
        ) { "FEN deveria ser válido: $fen → ${resultado.erroOuNull()?.mensagem}" }
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("posicoesDeReferencia")
    fun `deve ir e voltar entre FEN e Posicao sem perder nada`(
        descricao: String,
        fen: String,
    ) {
        // Quando
        val ida = lerValida(fen)
        val volta = Fen.escrever(ida)

        // Então: o texto volta igual e ler de novo dá a mesma posição
        withClue(descricao) {
            volta shouldBe fen
            lerValida(volta) shouldBe ida
        }
    }

    @Test
    fun `deve ler a posicao inicial igual a Posicao inicial`() {
        lerValida(PosicoesConhecidas.INICIAL) shouldBe Posicao.inicial()
        Fen.escrever(Posicao.inicial()) shouldBe PosicoesConhecidas.INICIAL
    }

    @Test
    fun `deve ler cada campo do FEN`() {
        // Dado: depois de 1.e4 c5 2.e5 d5, as brancas podem capturar en passant em d6
        val posicao = lerValida("rnbqkbnr/pp2pppp/8/2ppP3/8/8/PPPP1PPP/RNBQKBNR w Kq d6 0 3")

        // Então
        posicao[casa("e5")] shouldBe Peca(Cor.BRANCA, TipoPeca.PEAO)
        posicao[casa("d5")] shouldBe Peca(Cor.PRETA, TipoPeca.PEAO)
        posicao.vez shouldBe Cor.BRANCA
        posicao.roques shouldBe
            DireitosRoque(brancasCurto = true, brancasLongo = false, pretasCurto = false, pretasLongo = true)
        posicao.enPassant shouldBe casa("d6")
        posicao.meiosLances shouldBe 0
        posicao.numeroLance shouldBe 3
    }

    @Test
    fun `deve aceitar FEN sem os contadores e com espacos extras`() {
        // Dado: só 4 campos, como em muitos livros e no EPD
        val posicao = lerValida("  4k3/8/8/8/8/8/8/4K3   b   -  -  ")

        // Então: os contadores viram 0 e 1
        posicao.vez shouldBe Cor.PRETA
        posicao.meiosLances shouldBe 0
        posicao.numeroLance shouldBe 1
        Fen.escrever(posicao) shouldBe "4k3/8/8/8/8/8/8/4K3 b - - 0 1"
    }

    @Test
    fun `deve aceitar os roques fora da ordem e escrever em KQkq`() {
        val posicao = lerValida("r3k2r/8/8/8/8/8/8/R3K2R w qkQK - 0 1")

        Fen.escrever(posicao) shouldBe "r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1"
    }

    @Test
    fun `deve ler a posicao montada pelo construtor de testes`() {
        // Dado: mate do corredor montado peça a peça
        val fen =
            posicao {
                peca('K', "g1")
                peca('R', "a8")
                peca('k', "g8")
                peca('p', "f7")
                peca('p', "g7")
                peca('p', "h7")
                vezDasBrancas = false
            }

        // Então
        lerValida(fen)[casa("a8")] shouldBe Peca(Cor.BRANCA, TipoPeca.TORRE)
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("fensInvalidos")
    fun `deve recusar FEN invalido com erro tipado e mensagem clara`(
        descricao: String,
        fen: String,
        esperado: KClass<out ErroFen>,
        trecho: String,
    ) {
        // Quando
        val resultado = Fen.ler(fen)

        // Então
        withClue(descricao) {
            val erro = resultado.shouldBeInstanceOf<Resultado.Falha<ErroFen>>().erro
            erro::class shouldBe esperado
            erro.mensagem shouldContain trecho
            resultado.valorOuNull().shouldBeNull()
        }
    }

    @Test
    fun `deve dar acesso ao valor e ao erro do resultado`() {
        Fen.ler(PosicoesConhecidas.INICIAL).erroOuNull().shouldBeNull()
        Fen.ler("").erroOuNull().shouldNotBeNull()
    }

    companion object {
        /**
         * 20 posições de referência: as da wiki Chess Programming (perft) e posições que exercitam
         * cada campo do FEN (en passant para os dois lados, roques parciais, contadores altos).
         */
        @JvmStatic
        fun posicoesDeReferencia(): List<Arguments> =
            listOf(
                "inicial" to PosicoesConhecidas.INICIAL,
                "kiwipete" to PosicoesConhecidas.KIWIPETE,
                "perft 3" to PosicoesConhecidas.PERFT_3,
                "perft 4" to PosicoesConhecidas.PERFT_4,
                "perft 4 espelhada" to "r2q1rk1/pP1p2pp/Q4n2/bbp1p3/Np6/1B3NBn/pPPP1PPP/R3K2R b KQ - 0 1",
                "perft 5" to PosicoesConhecidas.PERFT_5,
                "perft 6" to PosicoesConhecidas.PERFT_6,
                "depois de 1.e4 (en passant em e3)" to "rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b KQkq e3 0 1",
                "depois de 1.e4 c5 (en passant em c6)" to
                    "rnbqkbnr/pp1ppppp/8/2p5/4P3/8/PPPP1PPP/RNBQKBNR w KQkq c6 0 2",
                "depois de 2.Cf3 (meio-lance sem peão)" to
                    "rnbqkbnr/pp1ppppp/8/2p5/4P3/5N2/PPPP1PPP/RNBQKB1R b KQkq - 1 2",
                "en passant em f6 ao lado do peão de e5" to
                    "rnbqkbnr/ppp1p1pp/8/3pPp2/8/8/PPPP1PPP/RNBQKBNR w KQkq f6 0 3",
                "en passant em d3 com cravada horizontal" to "8/8/8/8/k2Pp2Q/8/8/3K4 b - d3 0 1",
                "mate do pastor" to "r1bqkb1r/pppp1Qpp/2n2n2/4p3/2B1P3/8/PPPP1PPP/RNB1K1NR b KQkq - 0 4",
                "fim da partida da ópera (só roque curto preto)" to
                    "1n1Rkb1r/p4ppp/4q3/4p1B1/4P3/8/PPP2PPP/2K5 b k - 1 17",
                "roques parciais Kq" to "r3k2r/8/8/8/8/8/8/R3K2R w Kq - 3 20",
                "rei e peão contra rei" to "8/8/8/4k3/8/8/4P3/4K3 w - - 0 1",
                "posição de Lucena" to "1K1k4/1P6/8/8/8/8/r7/2R5 w - - 0 1",
                "peão preto prestes a promover" to "8/8/8/8/8/8/p6k/K7 b - - 0 50",
                "regra dos 50 lances quase cumprida" to "8/5k2/8/8/8/8/2K5/3R4 w - - 99 120",
                "só os reis" to "8/8/8/8/8/8/8/K6k w - - 0 1",
            ).map { (descricao, fen) -> Arguments.of(descricao, fen) }

        /** Um FEN inválido para cada tipo de [ErroFen]. */
        @JvmStatic
        fun fensInvalidos(): List<Arguments> = FENS_INVALIDOS

        private val FENS_INVALIDOS =
            listOf(
                caso("vazio", "", ErroFen.QuantidadeDeCampos::class, "0 campo"),
                caso("cinco campos", "8/8/8/8/8/8/8/K6k w - - 0", ErroFen.QuantidadeDeCampos::class, "5 campo"),
                caso("sete fileiras", "8/8/8/8/8/8/K6k w - - 0 1", ErroFen.QuantidadeDeFileiras::class, "7 fileira"),
                caso(
                    "fileira curta",
                    "8/8/8/8/8/8/7/K6k w - - 0 1",
                    ErroFen.FileiraComCasasErradas::class,
                    "fileira 2 tem 7",
                ),
                caso(
                    "fileira longa",
                    "8/8/8/8/8/8/8/K6kp w - - 0 1",
                    ErroFen.FileiraComCasasErradas::class,
                    "fileira 1 tem 9",
                ),
                caso("símbolo estranho", "8/8/8/8/8/8/8/K5xk w - - 0 1", ErroFen.SimboloInvalido::class, "'x'"),
                caso("zero casas vazias", "8/8/8/8/8/8/8/K06k w - - 0 1", ErroFen.SimboloInvalido::class, "'0'"),
                caso("vez em maiúscula", "8/8/8/8/8/8/8/K6k W - - 0 1", ErroFen.VezInvalida::class, "'W'"),
                caso("roque repetido", "r3k2r/8/8/8/8/8/8/R3K2R w KKq - 0 1", ErroFen.RoquesInvalidos::class, "KKq"),
                caso(
                    "roque com letra errada",
                    "r3k2r/8/8/8/8/8/8/R3K2R w KX - 0 1",
                    ErroFen.RoquesInvalidos::class,
                    "KX",
                ),
                caso("roque sem torre", "r3k2r/8/8/8/8/8/8/R3K3 w K - 0 1", ErroFen.RoqueSemReiOuTorre::class, "'K'"),
                caso(
                    "roque com rei fora",
                    "r3k2r/8/8/8/8/8/8/R2K3R w Q - 0 1",
                    ErroFen.RoqueSemReiOuTorre::class,
                    "'Q'",
                ),
                caso(
                    "en passant não é casa",
                    "4k3/8/8/8/8/8/8/4K3 w - z9 0 1",
                    ErroFen.EnPassantInvalido::class,
                    "'z9'",
                ),
                caso(
                    "en passant na fileira errada",
                    "4k3/8/8/3p4/8/8/8/4K3 b - d6 0 1",
                    ErroFen.EnPassantInvalido::class,
                    "'d6'",
                ),
                caso("en passant sem peão", "4k3/8/8/8/8/8/8/4K3 w - d6 0 1", ErroFen.EnPassantSemPeao::class, "d6"),
                caso(
                    "en passant com a passagem ocupada",
                    "4k3/3p4/8/3p4/8/8/8/4K3 w - d6 0 1",
                    ErroFen.EnPassantSemPeao::class,
                    "d6",
                ),
                caso(
                    "meios-lances negativo",
                    "8/8/8/8/8/8/8/K6k w - - -1 1",
                    ErroFen.ContadorInvalido::class,
                    "meios-lances",
                ),
                caso("lance zero", "8/8/8/8/8/8/8/K6k w - - 0 0", ErroFen.ContadorInvalido::class, "número do lance"),
                caso("contador com letra", "8/8/8/8/8/8/8/K6k w - - a 1", ErroFen.ContadorInvalido::class, "'a'"),
                caso("sem rei preto", "8/8/8/8/8/8/8/K7 w - - 0 1", ErroFen.QuantidadeDeReis::class, "as pretas têm 0"),
                caso(
                    "dois reis brancos",
                    "8/8/8/8/8/8/8/KK5k w - - 0 1",
                    ErroFen.QuantidadeDeReis::class,
                    "as brancas têm 2",
                ),
                caso("peão na 8ª", "P7/8/8/8/8/8/8/K6k w - - 0 1", ErroFen.PeaoNaUltimaFileira::class, "a8"),
                caso("peão na 1ª", "8/8/8/8/8/8/8/K5pk w - - 0 1", ErroFen.PeaoNaUltimaFileira::class, "g1"),
                caso(
                    "nove peões",
                    "4k3/8/8/8/8/P7/PPPPPPPP/4K3 w - - 0 1",
                    ErroFen.ExercitoGrandeDemais::class,
                    "9 peões",
                ),
                // A torre em e1 dá xeque no rei de e8, mas a vez é das brancas
                caso(
                    "lado que não joga em xeque",
                    "4k3/8/8/8/8/8/8/4RK2 w - - 0 1",
                    ErroFen.LadoQueNaoJogaEmXeque::class,
                    "das pretas",
                ),
            )

        private fun caso(
            descricao: String,
            fen: String,
            esperado: KClass<out ErroFen>,
            trecho: String,
        ) = Arguments.of(descricao, fen, esperado, trecho)
    }
}
