package io.github.alessandrosmarques.xadrezbruxo.feature.menu.historico

import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File

/** Tipo MIME do PGN; os apps de xadrez se registram para ele. */
const val TIPO_PGN = "application/x-chess-pgn"

/** Pasta do cache onde o PGN é gravado antes de ir para o Sharesheet. */
private const val PASTA_PGN = "pgn"

/** Sufixo da autoridade do `FileProvider` declarado no manifesto deste módulo. */
private const val SUFIXO_AUTORIDADE = ".arquivos"

/**
 * Abre o Sharesheet do Android com o [pgn] como arquivo `.pgn` (RF-08). O arquivo fica no cache do
 * app e sai por um `FileProvider`, com permissão de leitura só para o app escolhido: nada vai para
 * a internet por conta do XadrezBruxo (regra 5).
 */
fun compartilharPgn(
    contexto: Context,
    nomeDoArquivo: String,
    pgn: String,
    titulo: String,
) {
    val pasta = File(contexto.cacheDir, PASTA_PGN).apply { mkdirs() }
    val arquivo = File(pasta, nomeDoArquivo).apply { writeText(pgn) }
    val uri = FileProvider.getUriForFile(contexto, contexto.packageName + SUFIXO_AUTORIDADE, arquivo)
    val envio =
        Intent(Intent.ACTION_SEND).apply {
            type = TIPO_PGN
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, nomeDoArquivo)
            // O ClipData faz a permissão de leitura chegar ao app escolhido no Sharesheet
            clipData = ClipData.newRawUri(nomeDoArquivo, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    contexto.startActivity(Intent.createChooser(envio, titulo).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}
