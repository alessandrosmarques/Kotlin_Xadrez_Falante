package io.github.alessandrosmarques.xadrezbruxo.feature.menu.historico

import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.ControleDeTempo
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.NomesDoPgn
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.PartidaSalva
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.RepositorioEmMemoria
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.ResultadoPartida
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.github.alessandrosmarques.xadrezbruxo.regras.notacao.Pgn
import io.github.alessandrosmarques.xadrezbruxo.testes.ExtensaoDispatcherPrincipal
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.time.ZoneOffset

/** Histórico de partidas (passo 28): lista e PGN de uma ou de todas. */
@OptIn(ExperimentalCoroutinesApi::class)
class HistoricoViewModelTest {
    @JvmField
    @RegisterExtension
    val principal = ExtensaoDispatcherPrincipal(UnconfinedTestDispatcher())

    // 12/11/2026 10:00 UTC, e a segunda partida um dia depois
    private var relogio = 1_794_477_600_000L
    private val repositorio = RepositorioEmMemoria { relogio }
    private val nomes = NomesDoPgn("Partida local", "XadrezBruxo", "Brancas", "Pretas")

    private fun salva(vararg lances: String) =
        PartidaSalva(
            controle = ControleDeTempo.SEM_RELOGIO,
            girar = false,
            semente = 1L,
            fenInicial = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1",
            lances = lances.toList(),
        )

    private fun viewModel() = HistoricoViewModel(repositorio).apply { fuso = ZoneOffset.UTC }

    @Test
    fun `deve listar da mais recente para a mais antiga`() =
        runTest(principal.dispatcher) {
            val primeira = repositorio.iniciar(salva("e2e4"))
            relogio += 86_400_000L
            val segunda = repositorio.iniciar(salva("d2d4"))

            val lista = viewModel().partidas.filterNotNull().first()

            lista.map { it.id } shouldBe listOf(segunda, primeira)
            lista.first().emAndamento shouldBe true
            lista.last().emAndamento shouldBe false
        }

    @Test
    fun `deve gerar o PGN de uma partida com a data dela`() =
        runTest(principal.dispatcher) {
            val id = repositorio.iniciar(salva())
            repositorio.salvar(
                salva("f2f3", "e7e5", "g2g4", "d8h4").copy(id = id, resultado = ResultadoPartida.XequeMate(Cor.PRETA)),
            )

            val pgn = requireNotNull(viewModel().pgnDa(id, nomes))

            pgn shouldContain "[Date \"2026.11.12\"]"
            pgn shouldContain "2. g4 Qh4# 0-1"
            viewModel().pgnDa(999L, nomes).shouldBeNull()
        }

    @Test
    fun `deve juntar todas da mais antiga para a mais recente`() =
        runTest(principal.dispatcher) {
            repositorio.iniciar(salva("e2e4"))
            relogio += 86_400_000L
            repositorio.iniciar(salva("d2d4"))

            val partidas = requireNotNull(Pgn.ler(viewModel().pgnDeTodas(nomes)).valorOuNull())

            partidas shouldHaveSize 2
            partidas.map { it.lances.single().uci } shouldBe listOf("e2e4", "d2d4")
            partidas.map { it.cabecalhos["Date"] } shouldBe listOf("2026.11.12", "2026.11.13")
        }
}
