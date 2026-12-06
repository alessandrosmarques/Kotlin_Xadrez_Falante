package io.github.alessandrosmarques.xadrezbruxo.dominio.personalidade

import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.EstadoPartida
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.ModoDePartida
import io.github.alessandrosmarques.xadrezbruxo.personalidade.balanceamento.BalanceamentoDaPersonalidade
import io.github.alessandrosmarques.xadrezbruxo.personalidade.confianca.ModeloDeConfianca
import io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade.IdPersonagem
import io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade.Identidades
import io.github.alessandrosmarques.xadrezbruxo.personalidade.obediencia.ContextoDoToque
import io.github.alessandrosmarques.xadrezbruxo.personalidade.obediencia.DecisorDeObediencia
import io.github.alessandrosmarques.xadrezbruxo.personalidade.obediencia.Obediencia
import io.github.alessandrosmarques.xadrezbruxo.personalidade.partida.EstadoDoExercito
import io.github.alessandrosmarques.xadrezbruxo.personalidade.partida.ExercitoSalvo
import io.github.alessandrosmarques.xadrezbruxo.personalidade.partida.ModeloDaPartida
import io.github.alessandrosmarques.xadrezbruxo.personalidade.partida.Registro
import io.github.alessandrosmarques.xadrezbruxo.personalidade.partida.ResumoDoExercito
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Casa
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor

/**
 * O que a peça tocada fez (passo 42).
 *
 * @property personalidade a personalidade depois do toque (com a recusa ou a insistência
 *   registrada, se houve).
 * @property cedeu a peça tinha recusado e cedeu à insistência: vai, reclamando, e perde confiança
 *   se jogar.
 */
data class ReacaoAoToque(
    val quem: IdPersonagem,
    val obediencia: Obediencia,
    val personalidade: PersonalidadeDaPartida,
    val cedeu: Boolean = false,
)

/**
 * A personalidade ligada à partida (passo 42): quem tem personalidade em cada modo, o estado de
 * cada exército pelo histórico, o toque na peça (obedece, reclama ou recusa) e o exército a
 * guardar. Puro: quem chama grava o resultado junto com o lance (RNF-10).
 */
class PersonalidadeEmJogo(balanceamento: BalanceamentoDaPersonalidade) {
    private val modelo = ModeloDaPartida(balanceamento)
    private val confiancas = ModeloDeConfianca(balanceamento.confianca)
    private val decisor = DecisorDeObediencia(balanceamento.confianca)

    /** Um exército novo, para quem ainda não tem um guardado. */
    fun exercitoNovo(): ExercitoSalvo = modelo.exercitoNovo()

    /**
     * A personalidade de uma partida que começa: contra a IA, só o exército do jogador, a partir
     * do [guardado]; no modo local, os dois lados do zero e sem guardar (decidido em 19/11/2026).
     */
    fun nova(
        modo: ModoDePartida,
        guardado: ExercitoSalvo,
    ): PersonalidadeDaPartida =
        when (modo) {
            is ModoDePartida.ContraIa -> {
                PersonalidadeDaPartida(listOf(LadoDaPartida(modo.corDoJogador, guardado, salvar = true)))
            }

            ModoDePartida.DoisJogadores -> {
                PersonalidadeDaPartida(Cor.entries.map { LadoDaPartida(it, modelo.exercitoNovo(), salvar = false) })
            }
        }

    /** O exército da [cor] agora, com o fim da partida se ela acabou; `null` se ele não tem personalidade. */
    fun estado(
        personalidade: PersonalidadeDaPartida,
        cor: Cor,
        partida: EstadoPartida,
    ): EstadoDoExercito? {
        val lado = personalidade.lado(cor) ?: return null
        return modelo.estado(
            lado.inicio,
            cor,
            partida.inicial,
            partida.lances,
            lado.registros,
            partida.resultado?.desfechoPara(cor),
        )
    }

    /**
     * O resumo de cada exército com personalidade numa partida encerrada (passo 44, RF-28), na
     * ordem dos lados; vazio enquanto a partida não acabou.
     */
    fun resumo(
        personalidade: PersonalidadeDaPartida,
        partida: EstadoPartida,
    ): List<ResumoDoExercito> {
        val resultado = partida.resultado ?: return emptyList()
        return personalidade.lados.map { lado ->
            modelo.resumo(
                lado.inicio,
                lado.cor,
                partida.inicial,
                partida.lances,
                lado.registros,
                resultado.desfechoPara(lado.cor),
            )
        }
    }

    /**
     * O exército a guardar com este estado da partida, ou `null` se nenhum lado é guardado. Com a
     * partida encerrada, já vai com a regressão entre partidas (doc 05 §2.1); desfazer o fim
     * recalcula sem ela.
     */
    fun exercitoParaGuardar(
        personalidade: PersonalidadeDaPartida,
        partida: EstadoPartida,
    ): ExercitoSalvo? {
        val lado = personalidade.lados.firstOrNull { it.salvar } ?: return null
        val estado = requireNotNull(estado(personalidade, lado.cor, partida))
        return if (partida.acabou) modelo.paraAProxima(estado) else ExercitoSalvo(estado.confianca, estado.xp)
    }

    /**
     * O jogador tocou na peça da [casa], na vez dela (passos 39 e 42). Tocar de novo a peça que já
     * recusou neste lance é insistir: ela recusa até o número sorteado de insistências e então
     * cede ([insistir]). As outras decidem pela confiança efetiva, com a obediência forçada e o
     * limite de frustração. `null` se a peça não tem personalidade.
     *
     * @param recusasLigadas falso com "Recusas desligadas" (Q3): a peça só reclama.
     */
    fun tocar(
        personalidade: PersonalidadeDaPartida,
        partida: EstadoPartida,
        casa: Casa,
        recusasLigadas: Boolean = true,
    ): ReacaoAoToque? {
        val vez = partida.posicao.vez
        val lado = personalidade.lado(vez)
        val quem =
            Identidades
                .aposLances(partida.inicial, partida.lances)[casa]
                ?.takeIf { it.cor == vez }
                ?.personagem
        if (lado == null || quem == null || partida.acabou) return null
        val ply = partida.lances.size
        val contexto =
            ContextoDoToque(partida.semente, ply, modelo.lancesDesdeAUltimaRecusa(lado.registros, ply), recusasLigadas)
        // Insistir só existe com as recusas ligadas: desligadas no meio do lance (a partida salva com
        // a recusa e retomada), a peça decide de novo e, sem recusa, só reclama (visto no celular)
        val recusouNesteLance = lado.registros.any { it is Registro.Recusa && it.ply == ply && it.quem == quem }
        if (recusasLigadas && recusouNesteLance) {
            return insistir(personalidade, vez, quem, contexto)
        }
        val estado = requireNotNull(estado(personalidade, vez, partida))
        val decisao =
            decisor.decidir(
                quem,
                confiancas.efetiva(estado.confianca, quem, estado.vivas),
                contexto,
                decisor.obrigacao(partida.posicao, casa),
            )
        val depois =
            if (decisao ==
                Obediencia.RECUSA
            ) {
                personalidade.registrar(vez, Registro.Recusa(ply, quem))
            } else {
                personalidade
            }
        return ReacaoAoToque(quem, decisao, depois)
    }

    /**
     * Mais um toque na peça [quem], que recusou neste lance (doc 05 §2.5): conta a insistência e,
     * ao chegar no número sorteado, a peça cede e vai reclamando. Depois de ceder, segue cedida no
     * lance, sem contar mais nada.
     */
    private fun insistir(
        personalidade: PersonalidadeDaPartida,
        vez: Cor,
        quem: IdPersonagem,
        contexto: ContextoDoToque,
    ): ReacaoAoToque {
        val antes =
            requireNotNull(personalidade.lado(vez)).registros.count {
                it is Registro.Insistencia && it.ply == contexto.ply && it.quem == quem
            }
        val precisa = decisor.insistenciasParaCeder(quem, contexto)
        if (antes >= precisa) return ReacaoAoToque(quem, Obediencia.RECLAMA, personalidade, cedeu = true)
        val depois = personalidade.registrar(vez, Registro.Insistencia(contexto.ply, quem))
        return if (antes + 1 >= precisa) {
            ReacaoAoToque(quem, Obediencia.RECLAMA, depois, cedeu = true)
        } else {
            ReacaoAoToque(quem, Obediencia.RECUSA, depois)
        }
    }
}
