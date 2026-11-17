package io.github.alessandrosmarques.xadrezbruxo.dados.partida

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.alessandrosmarques.xadrezbruxo.dados.BancoXadrezBruxo
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.ControleDeTempo
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.ModoDePartida
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.MotivoEmpate
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.PartidaSalva
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.ResultadoPartida
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Repositório de partidas sobre um banco Room em memória (Robolectric, na JVM): o que é gravado
 * volta igual, e nunca há duas partidas em andamento.
 */
@RunWith(AndroidJUnit4::class)
class RepositorioDePartidasRoomTest {
    private lateinit var banco: BancoXadrezBruxo
    private lateinit var repositorio: RepositorioDePartidasRoom
    private var relogio = 1_000L

    private val nova =
        PartidaSalva(
            controle = ControleDeTempo.DEZ_MAIS_CINCO,
            girar = true,
            semente = 7L,
            fenInicial = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1",
            tempoBrancasMs = 600_000,
            tempoPretasMs = 600_000,
        )

    @Before
    fun abrirBanco() {
        val contexto = ApplicationProvider.getApplicationContext<Context>()
        // allowMainThreadQueries: o runTest roda no fio do teste, que o Robolectric trata como principal
        banco = Room.inMemoryDatabaseBuilder(contexto, BancoXadrezBruxo::class.java).allowMainThreadQueries().build()
        repositorio = RepositorioDePartidasRoom(banco.partidaDao()) { relogio }
    }

    @After
    fun fecharBanco() {
        banco.close()
    }

    @Test
    fun `deve devolver a partida exatamente como foi gravada`() =
        runTest {
            // Dado
            val id = repositorio.iniciar(nova)

            // Quando: dois lances e o relógio gravados
            val jogada = nova.copy(id = id, lances = listOf("e2e4", "e7e5"), tempoBrancasMs = 590_000)
            repositorio.salvar(jogada)

            // Então
            repositorio.buscar(id) shouldBe jogada
            repositorio.emAndamento() shouldBe jogada
            repositorio.existeEmAndamento().first() shouldBe true
        }

    @Test
    fun `deve devolver o modo contra a IA com o nivel e a cor do computador`() =
        runTest {
            // Dado: o jogador de pretas contra o Mago
            val contraIa = nova.copy(modo = ModoDePartida.ContraIa(nivel = 5, corDaIa = Cor.BRANCA))

            // Quando
            val id = repositorio.iniciar(contraIa)
            repositorio.salvar(contraIa.copy(id = id, lances = listOf("e2e4")))

            // Então: o modo vem do início e não se perde ao gravar os lances
            repositorio.buscar(id)?.modo shouldBe ModoDePartida.ContraIa(5, Cor.BRANCA)
        }

    @Test
    fun `deve abrir como 2 jogadores uma linha do modo IA sem nivel ou cor validos`() {
        val base =
            PartidaEntidade(
                modo = "IA",
                nivelIa = 3,
                corIa = "pretas",
                semente = 1,
                fenInicial = nova.fenInicial,
                lancesUci = "",
                resultado = null,
                motivoFim = null,
                controleTempo = "-",
                girarTabuleiro = false,
                tempoBrancasMs = null,
                tempoPretasMs = null,
                iniciadaEm = 0,
                encerradaEm = null,
                emAndamento = true,
            )

        base.modoDePartida() shouldBe ModoDePartida.ContraIa(3, Cor.PRETA)
        base.copy(corIa = "roxas").modoDePartida() shouldBe ModoDePartida.DoisJogadores
        base.copy(nivelIa = null).modoDePartida() shouldBe ModoDePartida.DoisJogadores
        base.copy(nivelIa = 0).modoDePartida() shouldBe ModoDePartida.DoisJogadores
        base.copy(modo = "LOCAL").modoDePartida() shouldBe ModoDePartida.DoisJogadores
    }

    @Test
    fun `deve interromper a partida anterior ao comecar outra`() =
        runTest {
            val primeira = repositorio.iniciar(nova)

            val segunda = repositorio.iniciar(nova.copy(controle = ControleDeTempo.SEM_RELOGIO))

            repositorio.emAndamento()?.id shouldBe segunda
            // A primeira continua gravada, mas não está mais em andamento (passo 28: histórico)
            repositorio.buscar(primeira)?.id shouldBe primeira
            banco.partidaDao().buscar(primeira)?.emAndamento shouldBe false
        }

    @Test
    fun `deve registrar o fim e reabrir a partida se o fim for desfeito`() =
        runTest {
            val id = repositorio.iniciar(nova)
            val desistida =
                nova.copy(
                    id = id,
                    lances = listOf("e2e4"),
                    resultado = ResultadoPartida.Abandono(Cor.PRETA),
                )

            relogio = 5_000L
            repositorio.salvar(desistida)

            val linha = requireNotNull(banco.partidaDao().buscar(id))
            linha.resultado shouldBe "1-0"
            linha.motivoFim shouldBe "abandono:PRETA"
            linha.encerradaEm shouldBe 5_000L
            linha.iniciadaEm shouldBe 1_000L
            repositorio.emAndamento().shouldBeNull()
            repositorio.existeEmAndamento().first() shouldBe false

            // Desfazer o fim volta a partida para "em andamento"
            repositorio.salvar(desistida.copy(resultado = null))
            requireNotNull(banco.partidaDao().buscar(id)).encerradaEm.shouldBeNull()
            repositorio.emAndamento()?.id shouldBe id
        }

    @Test
    fun `deve gravar empate e partida sem relogio`() =
        runTest {
            val semRelogio =
                nova.copy(
                    controle = ControleDeTempo.SEM_RELOGIO,
                    tempoBrancasMs = null,
                    tempoPretasMs = null,
                )
            val id = repositorio.iniciar(semRelogio)
            val empatada = semRelogio.copy(id = id, resultado = ResultadoPartida.Empate(MotivoEmpate.ACORDO))

            repositorio.salvar(empatada)

            repositorio.buscar(id) shouldBe empatada
        }

    @Test
    fun `deve listar o historico da mais recente para a mais antiga`() =
        runTest {
            val primeira = repositorio.iniciar(nova)
            repositorio.salvar(
                nova.copy(
                    id = primeira,
                    lances = listOf("e2e4", "e7e5", "g1f3"),
                    resultado = ResultadoPartida.Abandono(Cor.BRANCA),
                ),
            )
            relogio = 9_000L
            val segunda = repositorio.iniciar(nova)

            val lista = repositorio.listar().first()

            lista.map { it.id } shouldBe listOf(segunda, primeira)
            lista.last().meiosLances shouldBe 3
            lista.last().resultado shouldBe ResultadoPartida.Abandono(Cor.BRANCA)
            lista.last().iniciadaEm shouldBe 1_000L
            lista.first().emAndamento shouldBe true
            lista.first().controle shouldBe ControleDeTempo.DEZ_MAIS_CINCO
        }
}
