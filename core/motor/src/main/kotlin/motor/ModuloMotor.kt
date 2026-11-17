package io.github.alessandrosmarques.xadrezbruxo.motor

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.alessandrosmarques.xadrezbruxo.dominio.ia.AdversarioIa
import io.github.alessandrosmarques.xadrezbruxo.motor.ia.AdversarioStockfish
import io.github.alessandrosmarques.xadrezbruxo.motor.uci.ClienteUci
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import javax.inject.Singleton

/**
 * Liga o motor às interfaces do domínio (doc 04): um único [ClienteUci] para o app inteiro, que
 * é o que garante um processo só e a fila de consultas (doc 07 §3).
 *
 * O dispatcher de E/S é escolhido aqui, na borda com o sistema; as classes o recebem pelo
 * construtor e podem ser testadas com outro (doc 15 §7).
 */
@Module
@InstallIn(SingletonComponent::class)
object ModuloMotor {
    /** O cliente do Stockfish instalado com o app. */
    @Provides
    @Singleton
    fun clienteUci(
        @ApplicationContext contexto: Context,
    ): ClienteUci = ClienteUci(ExecutavelStockfish(contexto), Dispatchers.IO)

    /** O adversário do modo contra a IA; o escopo serve só para encerrar o processo sem esperar. */
    @Provides
    @Singleton
    fun adversarioIa(cliente: ClienteUci): AdversarioIa =
        AdversarioStockfish(cliente, CoroutineScope(SupervisorJob() + Dispatchers.IO))
}
