package io.github.alessandrosmarques.xadrezbruxo.dialogo

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.alessandrosmarques.xadrezbruxo.dialogo.audio.FonteDeAudioNosAssets
import io.github.alessandrosmarques.xadrezbruxo.dialogo.audio.ReprodutorAudioIndexado
import io.github.alessandrosmarques.xadrezbruxo.dialogo.audio.TocadorAndroid
import io.github.alessandrosmarques.xadrezbruxo.dialogo.banco.LeitorDeFalas
import io.github.alessandrosmarques.xadrezbruxo.dialogo.selecao.LeituraDeCasas
import io.github.alessandrosmarques.xadrezbruxo.dialogo.selecao.SeletorDeFalas
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.Falas
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.ReprodutorDeFala
import io.github.alessandrosmarques.xadrezbruxo.personalidade.catalogo.Catalogos
import io.github.alessandrosmarques.xadrezbruxo.regras.Resultado
import javax.inject.Singleton

/** Idioma das falas na v1 (doc 06 §4): os outros chegam com a tradução dos sotaques. */
private const val IDIOMA = "pt-BR"

/** As falas das peças (passo 48): o banco dos assets, lido e validado uma vez. */
@Module
@InstallIn(SingletonComponent::class)
object ModuloDialogo {
    /**
     * O banco vem dentro do APK e é validado no CI (`BancoDeFalasTest`): falhar aqui é bug de
     * empacotamento, não erro do jogador (doc 15 §6), por isso para o app com a lista do que corrigir.
     */
    @Provides
    @Singleton
    fun falas(
        @ApplicationContext contexto: Context,
        catalogos: Catalogos,
    ): Falas {
        val assets = contexto.assets

        fun ler(caminho: String): String = assets.open(caminho).bufferedReader(Charsets.UTF_8).use { it.readText() }
        val arquivos =
            assets
                .list("falas/$IDIOMA")
                .orEmpty()
                .filter { it.endsWith(".json") }
                .associate { "$IDIOMA/$it" to ler("falas/$IDIOMA/$it") }
        val leitor =
            LeitorDeFalas(
                sotaques =
                    catalogos.sotaques
                        .filter { it.ativo }
                        .map { it.id }
                        .toSet(),
                temperamentos =
                    catalogos.temperamentos
                        .filter { it.ativo }
                        .map { it.id }
                        .toSet(),
            )
        val banco =
            when (val lido = leitor.ler(arquivos)) {
                is Resultado.Sucesso -> lido.valor
                is Resultado.Falha -> error(lido.erro.joinToString("\n"))
            }
        return SeletorDeFalas(banco, catalogos, LeituraDeCasas.deJson(ler("leitura/$IDIOMA.json")))
    }

    /**
     * O áudio das falas (passo 50, ADR-007): toca `audio/<idioma>/<peça>/<id>.ogg` quando existe
     * (áudio por peça desde 02/12/2026). A
     * configuração "Áudio das falas" (passo 55, desligada por padrão) é aplicada pela partida, que só
     * pede o áudio com ela ligada.
     */
    @Provides
    @Singleton
    fun reprodutor(
        @ApplicationContext contexto: Context,
    ): ReprodutorDeFala =
        ReprodutorAudioIndexado(
            fonte = FonteDeAudioNosAssets(contexto.assets),
            tocador = TocadorAndroid(contexto),
            idioma = IDIOMA,
        )
}
