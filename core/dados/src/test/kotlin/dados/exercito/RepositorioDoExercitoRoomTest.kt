package io.github.alessandrosmarques.xadrezbruxo.dados.exercito

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.alessandrosmarques.xadrezbruxo.dados.BancoXadrezBruxo
import io.github.alessandrosmarques.xadrezbruxo.dados.partida.RepositorioDePartidasRoom
import io.github.alessandrosmarques.xadrezbruxo.dominio.exercito.HistoricoDoExercito
import io.github.alessandrosmarques.xadrezbruxo.dominio.exercito.SkinDaPeca
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.ControleDeTempo
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.ModoDePartida
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.MotivoEmpate
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.PartidaSalva
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.ResultadoPartida
import io.github.alessandrosmarques.xadrezbruxo.personalidade.confianca.ConfiancaDoExercito
import io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade.IdPersonagem
import io.github.alessandrosmarques.xadrezbruxo.personalidade.partida.ExercitoSalvo
import io.github.alessandrosmarques.xadrezbruxo.personalidade.sabedoria.XpDoExercito
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** O exército no Room (passos 54 e 56): apelidos e skins por perfil, reiniciar e o histórico resumido. */
@RunWith(AndroidJUnit4::class)
class RepositorioDoExercitoRoomTest {
    private lateinit var banco: BancoXadrezBruxo
    private lateinit var exercito: RepositorioDoExercitoRoom
    private lateinit var partidas: RepositorioDePartidasRoom

    private val cavalo = requireNotNull(IdPersonagem.doCodigo("cavalo-g1"))
    private val novo =
        ExercitoSalvo(ConfiancaDoExercito(IdPersonagem.TODOS.associateWith { 60 }), XpDoExercito.novo())

    private fun partida(
        perfil: Long,
        corDaIa: Cor,
        resultado: ResultadoPartida?,
    ) = PartidaSalva(
        controle = ControleDeTempo.SEM_RELOGIO,
        girar = false,
        semente = 1L,
        fenInicial = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1",
        resultado = resultado,
        modo = ModoDePartida.ContraIa(1, corDaIa),
        perfilId = perfil,
    )

    @Before
    fun abrirBanco() {
        val contexto = ApplicationProvider.getApplicationContext<Context>()
        banco = Room.inMemoryDatabaseBuilder(contexto, BancoXadrezBruxo::class.java).allowMainThreadQueries().build()
        exercito = RepositorioDoExercitoRoom(banco.exercitoDao())
        partidas = RepositorioDePartidasRoom(banco.partidaDao()) { 0L }
    }

    @After
    fun fecharBanco() {
        banco.close()
    }

    @Test
    fun `deve guardar o apelido por perfil e apagar com o nome vazio`() =
        runTest {
            exercito.renomear(1L, cavalo, "  Relâmpago ")
            exercito.renomear(2L, cavalo, "Trovão")

            exercito.apelidos(1L).first() shouldBe mapOf(cavalo to "Relâmpago")
            exercito.apelidos(2L).first() shouldBe mapOf(cavalo to "Trovão")

            exercito.renomear(1L, cavalo, "   ")
            exercito.apelidos(1L).first() shouldBe emptyMap()
        }

    @Test
    fun `deve vestir uma peca ou o exercito inteiro por perfil e voltar a classica`() =
        runTest {
            val dama = requireNotNull(IdPersonagem.doCodigo("dama-d1"))
            exercito.skins(1L).first() shouldBe emptyMap()

            exercito.trocarSkin(1L, listOf(cavalo), SkinDaPeca.BRUXARIA)
            exercito.skins(1L).first() shouldBe mapOf(cavalo to SkinDaPeca.BRUXARIA)
            exercito.skins(2L).first() shouldBe emptyMap()

            exercito.trocarSkin(1L, IdPersonagem.TODOS, SkinDaPeca.BRUXARIA)
            exercito.skins(1L).first() shouldBe IdPersonagem.TODOS.associateWith { SkinDaPeca.BRUXARIA }

            exercito.trocarSkin(1L, listOf(dama), SkinDaPeca.CLASSICA)
            exercito.skins(1L).first().keys shouldBe (IdPersonagem.TODOS - dama).toSet()
        }

    @Test
    fun `deve zerar so o exercito do perfil e manter os apelidos`() =
        runTest {
            val id1 = partidas.iniciar(partida(1L, Cor.PRETA, null))
            partidas.salvar(partida(1L, Cor.PRETA, null).copy(id = id1), novo)
            val id2 = partidas.iniciar(partida(2L, Cor.PRETA, null))
            partidas.salvar(partida(2L, Cor.PRETA, null).copy(id = id2), novo)
            exercito.renomear(1L, cavalo, "Relâmpago")
            exercito.trocarSkin(1L, listOf(cavalo), SkinDaPeca.BRUXARIA)

            exercito.reiniciar(1L)

            partidas.exercito(1L).shouldBeNull()
            partidas.exercito(2L) shouldBe novo
            exercito.apelidos(1L).first() shouldBe mapOf(cavalo to "Relâmpago")
            exercito.skins(1L).first() shouldBe mapOf(cavalo to SkinDaPeca.BRUXARIA)
        }

    @Test
    fun `deve contar as partidas do perfil contra a IA pelo lado do jogador`() =
        runTest {
            // Perfil 1: vitória de brancas (IA de pretas), derrota por abandono, empate; perfil 2: uma vitória
            partidas.iniciar(partida(1L, Cor.PRETA, ResultadoPartida.XequeMate(Cor.BRANCA)))
            partidas.iniciar(partida(1L, Cor.PRETA, ResultadoPartida.Abandono(Cor.BRANCA)))
            partidas.iniciar(partida(1L, Cor.BRANCA, ResultadoPartida.Empate(MotivoEmpate.AFOGAMENTO)))
            partidas.iniciar(partida(2L, Cor.BRANCA, ResultadoPartida.XequeMate(Cor.PRETA)))
            partidas.iniciar(partida(1L, Cor.PRETA, null))

            exercito.historico(1L) shouldBe HistoricoDoExercito(vitorias = 1, empates = 1, derrotas = 1)
            exercito.historico(2L) shouldBe HistoricoDoExercito(vitorias = 1)
        }
}
