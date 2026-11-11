package io.github.alessandrosmarques.xadrezbruxo.dominio.partida

import io.github.alessandrosmarques.xadrezbruxo.regras.Resultado
import io.github.alessandrosmarques.xadrezbruxo.regras.geracao.GeradorLegal
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Lance

/**
 * Joga um lance (doc 04, fluxo do lance). Confere que o lance é legal, aplica e avalia o fim:
 * xeque-mate, afogamento, material insuficiente, 75 lances e quíntupla repetição encerram a partida
 * sozinhos. A personalidade entra aqui no passo 42.
 */
class JogarLance {
    /** Estado depois de [lance], ou o erro se a partida acabou ou o lance é ilegal. */
    operator fun invoke(
        estado: EstadoPartida,
        lance: Lance,
    ): Resultado<EstadoPartida, ErroPartida> {
        if (estado.acabou) return Resultado.Falha(ErroPartida.PartidaEncerrada)
        if (lance !in GeradorLegal.lances(estado.posicao)) return Resultado.Falha(ErroPartida.LanceIlegal(lance))
        val provisorio = estado.comLance(lance, resultado = null)
        val fim = provisorio.situacao.fim?.let { ResultadoPartida.de(it) }
        return Resultado.Sucesso(estado.comLance(lance, fim))
    }

    /**
     * Joga o lance escrito em UCI (`e2e4`, `e7e8q`), como vem de uma partida salva. Erro se a
     * notação não corresponder a nenhum lance legal da posição.
     */
    operator fun invoke(
        estado: EstadoPartida,
        uci: String,
    ): Resultado<EstadoPartida, ErroPartida> {
        if (estado.acabou) return Resultado.Falha(ErroPartida.PartidaEncerrada)
        val lance = GeradorLegal.lances(estado.posicao).firstOrNull { it.uci == uci }
        return if (lance == null) Resultado.Falha(ErroPartida.LanceDesconhecido(uci)) else invoke(estado, lance)
    }
}
