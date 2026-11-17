package io.github.alessandrosmarques.xadrezbruxo.motor

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.alessandrosmarques.xadrezbruxo.dominio.balanceamento.Balanceamento
import io.github.alessandrosmarques.xadrezbruxo.dominio.ia.AdversarioIa
import io.github.alessandrosmarques.xadrezbruxo.dominio.ia.AnalisadorDeLances
import io.github.alessandrosmarques.xadrezbruxo.motor.ia.AdversarioStockfish
import io.github.alessandrosmarques.xadrezbruxo.motor.ia.AnalisadorStockfish
import io.github.alessandrosmarques.xadrezbruxo.motor.uci.ClienteUci
import io.github.alessandrosmarques.xadrezbruxo.motor.uci.ConfiguracaoUci
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import javax.inject.Singleton

/** Hash do processo de análise em MB: a busca é rasa (profundidade ~10). */
private const val HASH_DA_ANALISE_MB = 16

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
     * A análise dos lances do jogador (CPL, passo 34) num **segundo processo**, só dela (ADR-011):
     * roda enquanto o adversário pensa sem atrasar o lance dele. Uma thread e hash pequena, porque
     * a busca é rasa e o outro processo já usa os núcleos que sobram.
     */
    @Provides
    @Singleton
    fun analisadorDeLances(
        @ApplicationContext contexto: Context,
        balanceamento: Balanceamento,
    ): AnalisadorDeLances =
        AnalisadorStockfish(
            ClienteUci(
                ExecutavelStockfish(contexto),
                Dispatchers.IO,
                ConfiguracaoUci(threads = 1, hashMb = HASH_DA_ANALISE_MB),
            ),
            balanceamento.cpl,
            CoroutineScope(SupervisorJob() + Dispatchers.IO),
        )
}
