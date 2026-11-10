package io.github.alessandrosmarques.xadrezbruxo.testes

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.extension.AfterEachCallback
import org.junit.jupiter.api.extension.BeforeEachCallback
import org.junit.jupiter.api.extension.ExtensionContext

/**
 * Troca o `Dispatchers.Main` por um [TestDispatcher] durante cada teste (JUnit 5).
 *
 * O `viewModelScope` roda no `Main`, que não existe na JVM; com esta extensão o teste de
 * `ViewModel` controla o tempo virtual (`runTest(extensao.dispatcher)`) e não depende do Android.
 *
 * ```kotlin
 * @JvmField @RegisterExtension
 * val principal = ExtensaoDispatcherPrincipal()
 * ```
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ExtensaoDispatcherPrincipal(
    /** Dispatcher que assume o lugar do `Main`; use o mesmo no `runTest`. */
    val dispatcher: TestDispatcher = StandardTestDispatcher(),
) : BeforeEachCallback,
    AfterEachCallback {
    override fun beforeEach(contexto: ExtensionContext) {
        Dispatchers.setMain(dispatcher)
    }

    override fun afterEach(contexto: ExtensionContext) {
        Dispatchers.resetMain()
    }
}
