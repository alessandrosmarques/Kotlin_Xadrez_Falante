package io.github.alessandrosmarques.xadrezbruxo.di

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.alessandrosmarques.xadrezbruxo.dominio.balanceamento.Balanceamento
import io.github.alessandrosmarques.xadrezbruxo.dominio.balanceamento.CarregadorDeBalanceamento
import io.github.alessandrosmarques.xadrezbruxo.dominio.balanceamento.RECURSO_DO_BALANCEAMENTO
import io.github.alessandrosmarques.xadrezbruxo.dominio.dica.MotorDeDicas
import io.github.alessandrosmarques.xadrezbruxo.dominio.dica.PedirDica
import io.github.alessandrosmarques.xadrezbruxo.personalidade.catalogo.CarregadorDeCatalogos
import io.github.alessandrosmarques.xadrezbruxo.personalidade.catalogo.Catalogos
import io.github.alessandrosmarques.xadrezbruxo.personalidade.catalogo.PASTA_DOS_CATALOGOS
import io.github.alessandrosmarques.xadrezbruxo.regras.Resultado
import javax.inject.Singleton

/**
 * Os números de jogo do `balanceamento.json` (passo 32) e os catálogos dos personagens (passo 37),
 * lidos uma vez por execução do app.
 *
 * Lidos dos assets, não do classpath (passo 58): no Android, o primeiro `getResource` abre e varre
 * o APK inteiro, uns 300 ms na thread principal durante a abertura. O `app/build.gradle.kts` põe
 * os mesmos arquivos dos módulos de origem nos assets.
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
    fun balanceamento(
        @ApplicationContext contexto: Context,
    ): Balanceamento =
        when (val lido = CarregadorDeBalanceamento.ler(contexto.lerAsset(RECURSO_DO_BALANCEAMENTO))) {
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
    fun catalogos(
        @ApplicationContext contexto: Context,
    ): Catalogos {
        val (sotaques, temperamentos, elenco) =
            listOf("sotaques.json", "temperamentos.json", "elenco.json")
                .map { contexto.lerAsset("$PASTA_DOS_CATALOGOS/$it") }
        return when (val lido = CarregadorDeCatalogos.ler(sotaques, temperamentos, elenco)) {
            is Resultado.Sucesso -> lido.valor
            is Resultado.Falha -> error(lido.erro.mensagem)
        }
    }

    /** O asset no [caminho] do classpath ("/catalogo/elenco.json"); nos assets não há a barra inicial. */
    private fun Context.lerAsset(caminho: String): String =
        assets.open(caminho.removePrefix("/")).bufferedReader(Charsets.UTF_8).use { it.readText() }
}
