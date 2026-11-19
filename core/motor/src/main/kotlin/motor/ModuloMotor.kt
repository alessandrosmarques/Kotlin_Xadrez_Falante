package io.github.alessandrosmarques.xadrezbruxo.motor

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.alessandrosmarques.xadrezbruxo.dominio.balanceamento.Balanceamento
import io.github.alessandrosmarques.xadrezbruxo.dominio.dica.MotorDeDicas
import io.github.alessandrosmarques.xadrezbruxo.dominio.ia.AdversarioIa
import io.github.alessandrosmarques.xadrezbruxo.dominio.ia.AnalisadorDeLances
import io.github.alessandrosmarques.xadrezbruxo.motor.ia.AdversarioStockfish
import io.github.alessandrosmarques.xadrezbruxo.motor.ia.AnalisadorStockfish
import io.github.alessandrosmarques.xadrezbruxo.motor.ia.DicasStockfish
import io.github.alessandrosmarques.xadrezbruxo.motor.uci.ClienteUci
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import javax.inject.Qualifier
import javax.inject.Singleton

/** O [ClienteUci] do processo da análise (CPL e dicas), separado do processo do jogo (ADR-011). */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class ProcessoDaAnalise

/**
 * Liga o motor às interfaces do domínio (doc 04): um [ClienteUci] para o jogo, o que garante um
 * processo só e a fila de consultas para o adversário (doc 07 §3), e outro só para a análise.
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

    /**
     * O **segundo processo**, só da análise (ADR-011): roda enquanto o adversário pensa sem atrasar
     * o lance dele. Mesma configuração do jogo (uma thread, 16 MB, passo 35): as buscas são rasas.
     * Serve à análise dos lances (CPL) e às dicas; a fila do cliente põe uma depois da outra.
     */
    @Provides
    @Singleton
    @ProcessoDaAnalise
    fun clienteDaAnalise(
        @ApplicationContext contexto: Context,
    ): ClienteUci = ClienteUci(ExecutavelStockfish(contexto), Dispatchers.IO)

    /** A análise dos lances do jogador (CPL, passo 34). */
    @Provides
    @Singleton
    fun analisadorDeLances(
        @ProcessoDaAnalise cliente: ClienteUci,
        balanceamento: Balanceamento,
    ): AnalisadorDeLances =
        AnalisadorStockfish(cliente, balanceamento.cpl, CoroutineScope(SupervisorJob() + Dispatchers.IO))

    /** As dicas das peças (passo 41), no mesmo processo da análise. */
    @Provides
    @Singleton
    fun motorDeDicas(
        @ProcessoDaAnalise cliente: ClienteUci,
    ): MotorDeDicas = DicasStockfish(cliente)
}
