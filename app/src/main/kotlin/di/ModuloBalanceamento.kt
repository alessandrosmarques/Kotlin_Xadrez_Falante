package io.github.alessandrosmarques.xadrezbruxo.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.alessandrosmarques.xadrezbruxo.dominio.balanceamento.Balanceamento
import io.github.alessandrosmarques.xadrezbruxo.dominio.balanceamento.CarregadorDeBalanceamento
import io.github.alessandrosmarques.xadrezbruxo.dominio.dica.MotorDeDicas
import io.github.alessandrosmarques.xadrezbruxo.dominio.dica.PedirDica
import io.github.alessandrosmarques.xadrezbruxo.personalidade.catalogo.CarregadorDeCatalogos
import io.github.alessandrosmarques.xadrezbruxo.personalidade.catalogo.Catalogos
import io.github.alessandrosmarques.xadrezbruxo.regras.Resultado
import javax.inject.Singleton

/**
 * Os números de jogo do `balanceamento.json` (passo 32) e os catálogos dos personagens (passo 37),
 * lidos uma vez por execução do app.
 */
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

    /** A dica das peças (passo 41), com o motor no processo da análise. */
    @Provides
    @Singleton
    fun pedirDica(
        motor: MotorDeDicas,
        balanceamento: Balanceamento,
        catalogos: Catalogos,
    ): PedirDica = PedirDica(motor, balanceamento.personalidade, catalogos)

    /** Sotaques, temperamentos e o elenco (passo 37), validados pelos testes do `:core:personalidade`. */
    @Provides
    @Singleton
    fun catalogos(): Catalogos =
        when (val lido = CarregadorDeCatalogos.doRecurso()) {
            is Resultado.Sucesso -> lido.valor
            is Resultado.Falha -> error(lido.erro.mensagem)
        }
}
