package io.github.alessandrosmarques.xadrezbruxo.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.alessandrosmarques.xadrezbruxo.dominio.balanceamento.Balanceamento
import io.github.alessandrosmarques.xadrezbruxo.dominio.balanceamento.CarregadorDeBalanceamento
import io.github.alessandrosmarques.xadrezbruxo.regras.Resultado
import javax.inject.Singleton

/** Os números de jogo do `balanceamento.json`, lidos uma vez por execução do app (passo 32). */
@Module
@InstallIn(SingletonComponent::class)
object ModuloBalanceamento {
    /**
     * O arquivo vem dentro do APK e é validado pelos testes do `:core:dominio`: falhar aqui é bug de
     * empacotamento, não erro do jogador (doc 15 §6), por isso para o app com a mensagem do erro.
     */
    @Provides
    @Singleton
    fun balanceamento(): Balanceamento =
        when (val lido = CarregadorDeBalanceamento.doRecurso()) {
            is Resultado.Sucesso -> lido.valor
            is Resultado.Falha -> error(lido.erro.mensagem)
        }
}
