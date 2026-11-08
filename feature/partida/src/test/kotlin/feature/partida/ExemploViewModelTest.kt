package io.github.alessandrosmarques.xadrezbruxo.feature.partida

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.cash.turbine.test
import io.github.alessandrosmarques.xadrezbruxo.testes.ExtensaoDispatcherPrincipal
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

/**
 * Modelo de teste de `ViewModel` (passo 8): estado em `StateFlow`, `viewModelScope` no
 * dispatcher de teste e Turbine para ler cada estado emitido. O `PartidaViewModel` de verdade
 * (passo 20) segue este formato.
 */
class ExemploViewModelTest {
    @JvmField
    @RegisterExtension
    val principal = ExtensaoDispatcherPrincipal()

    @Test
    fun `deve passar por pensando e terminar com o lance da IA`() =
        runTest(principal.dispatcher) {
            // Dado
            val viewModel = ExemploViewModel()

            viewModel.estado.test {
                awaitItem() shouldBe EstadoExemplo(pensando = false, lancesDaIa = 0)

                // Quando
                viewModel.pedirLanceDaIa()

                // Então: o tempo virtual pula a espera, sem atrasar o teste
                awaitItem() shouldBe EstadoExemplo(pensando = true, lancesDaIa = 0)
                awaitItem() shouldBe EstadoExemplo(pensando = false, lancesDaIa = 1)
            }
        }
}

/** Estado de exemplo: a IA está pensando e quantos lances ela já fez. */
private data class EstadoExemplo(
    val pensando: Boolean,
    val lancesDaIa: Int,
)

/** `ViewModel` mínimo que imita a espera pelo motor. */
private class ExemploViewModel : ViewModel() {
    private val estadoMutavel = MutableStateFlow(EstadoExemplo(pensando = false, lancesDaIa = 0))
    val estado: StateFlow<EstadoExemplo> = estadoMutavel.asStateFlow()

    fun pedirLanceDaIa() {
        estadoMutavel.update { it.copy(pensando = true) }
        viewModelScope.launch {
            delay(TEMPO_DO_MOTOR_MS)
            estadoMutavel.update { EstadoExemplo(pensando = false, lancesDaIa = it.lancesDaIa + 1) }
        }
    }

    private companion object {
        const val TEMPO_DO_MOTOR_MS = 1_000L
    }
}
