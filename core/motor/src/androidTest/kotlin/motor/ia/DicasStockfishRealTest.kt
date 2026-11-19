package io.github.alessandrosmarques.xadrezbruxo.motor.ia

import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.alessandrosmarques.xadrezbruxo.dominio.balanceamento.CarregadorDeBalanceamento
import io.github.alessandrosmarques.xadrezbruxo.dominio.dica.PedirDica
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.EstadoPartida
import io.github.alessandrosmarques.xadrezbruxo.motor.ExecutavelStockfish
import io.github.alessandrosmarques.xadrezbruxo.motor.uci.ClienteUci
import io.github.alessandrosmarques.xadrezbruxo.personalidade.catalogo.CarregadorDeCatalogos
import io.github.alessandrosmarques.xadrezbruxo.personalidade.confianca.ModeloDeConfianca
import io.github.alessandrosmarques.xadrezbruxo.personalidade.dica.Alerta
import io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade.IdPersonagem
import io.github.alessandrosmarques.xadrezbruxo.personalidade.sabedoria.XpDoExercito
import io.github.alessandrosmarques.xadrezbruxo.regras.Resultado
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Casa
import io.github.alessandrosmarques.xadrezbruxo.regras.notacao.Fen
import io.github.alessandrosmarques.xadrezbruxo.regras.taticas.Tatica
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.time.TimeSource

private const val ETIQUETA = "DicasStockfish"

/** Orçamento da dica (RNF-04), com folga para o processo ainda abrir na primeira consulta. */
private const val TEMPO_MAXIMO_MS = 1_500L

/**
 * Passo 41 com o Stockfish real: "em posições de teste, nível 1 só sugere o próprio movimento e
 * nível 5 alerta táticas do adversário", dentro do orçamento da dica.
 *
 * Roda à mão, com o emulador ligado: `.\gradlew.bat :core:motor:connectedDebugAndroidTest`.
 */
@RunWith(AndroidJUnit4::class)
class DicasStockfishRealTest {
    private val cliente =
        ClienteUci(ExecutavelStockfish(InstrumentationRegistry.getInstrumentation().targetContext), Dispatchers.IO)
    private val personalidade = (CarregadorDeBalanceamento.doRecurso() as Resultado.Sucesso).valor.personalidade
    private val pedirDica =
        PedirDica(
            DicasStockfish(cliente),
            personalidade,
            (CarregadorDeCatalogos.doRecurso() as Resultado.Sucesso).valor,
        )
    private val confianca = ModeloDeConfianca(personalidade.confianca).exercitoNovo()

    /** Brancas jogam; o cavalo preto em c2 faz garfo na torre de a1 e na dama de e3. */
    private val garfo =
        EstadoPartida.doHistorico((Fen.ler("1r4k1/8/8/8/8/4Q3/1Pn5/R5K1 w - - 0 1") as Resultado.Sucesso).valor)

    private fun xp(
        codigo: String,
        valor: Int,
    ) = XpDoExercito(IdPersonagem.TODOS.associateWith { 0 } + (requireNotNull(IdPersonagem.doCodigo(codigo)) to valor))

    @After
    fun encerrar() {
        runBlocking { cliente.encerrar() }
    }

    /** Abre o processo antes de medir: no app, a análise dos lances já o deixou aberto. */
    private suspend fun aquecer() {
        pedirDica(garfo, Casa.doNome("b2"), xp("peao-b2", 0), confianca)
    }

    @Test
    fun nivel1DeveSugerirSoOProprioMovimento() {
        runBlocking {
            aquecer()
            val inicio = TimeSource.Monotonic.markNow()

            // A torre de a1 no nível 1; a melhor jogada da posição é salvar a dama
            val dica = pedirDica(garfo, Casa.doNome("a1"), xp("torre-a1", 0), confianca).valorOuNull()

            val ms = inicio.elapsedNow().inWholeMilliseconds
            Log.i(ETIQUETA, "nível 1: ${dica?.lance?.uci} em $ms ms")
            assertEquals(Casa.doNome("a1"), dica?.lance?.origem)
            assertTrue("dica em $ms ms", ms <= TEMPO_MAXIMO_MS)
        }
    }

    @Test
    fun nivel5DeveAlertarOGarfoDoAdversario() {
        runBlocking {
            aquecer()
            val inicio = TimeSource.Monotonic.markNow()

            // A mesma torre, agora arquimago (o rei em g1 saiu da casa de origem: não tem identidade)
            val dica = pedirDica(garfo, Casa.doNome("a1"), xp("torre-a1", 1_500), confianca).valorOuNull()

            val ms = inicio.elapsedNow().inWholeMilliseconds
            Log.i(
                ETIQUETA,
                "nível 5: ${dica?.lance?.uci}, plano ${dica?.plano?.map {
                    it.uci
                }}, alternativas ${dica?.alternativas?.map { it.uci }}, $ms ms",
            )
            val garfos =
                dica
                    ?.alertas
                    .orEmpty()
                    .filterIsInstance<Alerta.TaticaContra>()
                    .map {
                        it.tatica
                    }.filterIsInstance<Tatica.Garfo>()
            assertEquals(Casa.doNome("c2"), garfos.singleOrNull()?.atacante)
            assertTrue("o arquimago vê a linha principal", dica?.plano.orEmpty().isNotEmpty())
            assertTrue("dica em $ms ms", ms <= TEMPO_MAXIMO_MS)
        }
    }
}
