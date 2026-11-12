package io.github.alessandrosmarques.xadrezbruxo.dominio.partida

import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.github.alessandrosmarques.xadrezbruxo.regras.notacao.Fen
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class RetomarPartidaTest {
    private val retomar = RetomarPartida()
    private val inicial = Fen.escrever(EstadoPartida.doHistorico().posicao)

    private fun salva(
        vararg lances: String,
        resultado: ResultadoPartida? = null,
    ) = PartidaSalva(
        controle = ControleDeTempo.SEM_RELOGIO,
        girar = false,
        semente = 42L,
        fenInicial = inicial,
        lances = lances.toList(),
        resultado = resultado,
    )

    @Test
    fun `deve refazer a partida igual a jogada lance a lance`() {
        val jogar = JogarLance()
        val esperado =
            listOf("e2e4", "e7e5", "g1f3").fold(EstadoPartida.doHistorico(semente = 42L)) { e, uci ->
                requireNotNull(jogar(e, uci).valorOuNull())
            }

        retomar(salva("e2e4", "e7e5", "g1f3")).valorOuNull() shouldBe esperado
    }

    @Test
    fun `deve recalcular o mate e manter o fim que nao vem do tabuleiro`() {
        retomar(salva("f2f3", "e7e5", "g2g4", "d8h4")).valorOuNull()?.resultado shouldBe
            ResultadoPartida.XequeMate(Cor.PRETA)

        val desistida = salva("e2e4", resultado = ResultadoPartida.Abandono(Cor.PRETA))
        retomar(desistida).valorOuNull()?.resultado shouldBe ResultadoPartida.Abandono(Cor.PRETA)
    }

    @Test
    fun `deve recusar registro corrompido`() {
        retomar(salva("e2e4", "e2e4")).erroOuNull() shouldBe ErroRetomada.LanceInvalido(1, "e2e4")
        retomar(salva().copy(fenInicial = "lixo")).erroOuNull() shouldBe ErroRetomada.FenInvalido("lixo")
    }

    @Test
    fun `deve gravar e ler o codigo de todo resultado`() {
        val todos =
            Cor.entries.flatMap {
                listOf(
                    ResultadoPartida.XequeMate(it),
                    ResultadoPartida.Abandono(it),
                    ResultadoPartida.TempoEsgotado(it),
                )
            } + MotivoEmpate.entries.map { ResultadoPartida.Empate(it) }

        todos.forEach { ResultadoPartida.doCodigo(it.codigo) shouldBe it }
        ResultadoPartida.doCodigo("mate:AZUL") shouldBe null
        ResultadoPartida.doCodigo("qualquer") shouldBe null
    }
}
