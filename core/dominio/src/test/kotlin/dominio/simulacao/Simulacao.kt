package io.github.alessandrosmarques.xadrezbruxo.dominio.simulacao

import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.Encerramento
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.EncerrarPartida
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.EstadoPartida
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.JogarLance
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.ModoDePartida
import io.github.alessandrosmarques.xadrezbruxo.dominio.personalidade.PersonalidadeDaPartida
import io.github.alessandrosmarques.xadrezbruxo.dominio.personalidade.PersonalidadeEmJogo
import io.github.alessandrosmarques.xadrezbruxo.personalidade.balanceamento.BalanceamentoDaPersonalidade
import io.github.alessandrosmarques.xadrezbruxo.personalidade.confianca.Desfecho
import io.github.alessandrosmarques.xadrezbruxo.personalidade.confianca.ModeloDeConfianca
import io.github.alessandrosmarques.xadrezbruxo.personalidade.obediencia.Obediencia
import io.github.alessandrosmarques.xadrezbruxo.personalidade.partida.ExercitoSalvo
import io.github.alessandrosmarques.xadrezbruxo.personalidade.partida.Registro
import io.github.alessandrosmarques.xadrezbruxo.personalidade.partida.ResumoDoExercito
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Casa
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import kotlin.math.roundToInt
import kotlin.random.Random

/** Partida longa demais é encerrada como empate combinado: a simulação não precisa do fim natural. */
private const val MEIOS_LANCES_MAXIMOS = 200

/** Teto do CPL de um lance na média do relatório (a confiança usa o CPL inteiro). */
private const val CPL_MAXIMO_NA_MEDIA = 1000

/**
 * Como foi uma partida simulada, do ponto de vista do jogador.
 *
 * @property moralNoInicio a moral do exército quando a partida começou.
 * @property cplMedio a perda média dos lances do jogador, em centipeões da busca simulada.
 */
data class PartidaSimulada(
    val recusas: Int,
    val reclamacoes: Int,
    val lancesDoJogador: Int,
    val desfecho: Desfecho,
    val moralNoInicio: Int,
    val cplMedio: Double,
    val resumo: ResumoDoExercito,
)

/**
 * Simulação de balanceamento (passo 45): um jogador simulado com personalidade contra um
 * adversário sem ela, partida após partida, com o mesmo exército guardado entre elas, pelo mesmo
 * caminho do app: toque na peça (obedece, reclama ou recusa; recusou, escolhe outra), análise do
 * lance registrada, fim da partida e o exército para a próxima com a regressão.
 *
 * Fica de fora o que depende de quem joga: dicas pedidas ou seguidas.
 */
class Simulacao(
    balanceamento: BalanceamentoDaPersonalidade,
    private val jogador: JogadorSimulado,
    private val adversario: JogadorSimulado,
    private val aleatorio: Random,
) {
    private val emJogo = PersonalidadeEmJogo(balanceamento)
    private val confiancas = ModeloDeConfianca(balanceamento.confianca)
    private val jogar = JogarLance()

    /** Joga [partidas] seguidas com o mesmo exército, alternando a cor do jogador. */
    fun carreira(
        partidas: Int,
        inicio: ExercitoSalvo = emJogo.exercitoNovo(),
    ): List<PartidaSimulada> {
        var exercito = inicio
        return List(partidas) { n ->
            val (simulada, guardado) = partida(exercito, if (n % 2 == 0) Cor.BRANCA else Cor.PRETA)
            exercito = guardado
            simulada
        }
    }

    /** Uma partida com o [exercito] do jogador de [cor]; devolve o resultado e o exército a guardar. */
    fun partida(
        exercito: ExercitoSalvo,
        cor: Cor,
    ): Pair<PartidaSimulada, ExercitoSalvo> {
        var estado = EstadoPartida.doHistorico(semente = aleatorio.nextLong())
        var personalidade = emJogo.nova(ModoDePartida.ContraIa(1, cor.oposta), exercito)
        val moral = moralDe(personalidade, estado, cor)
        var recusas = 0
        var reclamacoes = 0
        val cpls = mutableListOf<Int>()
        while (!estado.acabou && estado.lances.size < MEIOS_LANCES_MAXIMOS) {
            val ply = estado.lances.size
            val escolha =
                if (estado.posicao.vez == cor) {
                    val (escolha, depois, contagem) = vezDoJogador(personalidade, estado)
                    personalidade = depois
                    recusas += contagem.first
                    reclamacoes += contagem.second
                    // O mate visto vale 100.000: sem o teto, um lance desses domina a média
                    cpls += (escolha.melhor - escolha.jogado).coerceAtMost(CPL_MAXIMO_NA_MEDIA)
                    escolha
                } else {
                    requireNotNull(adversario.escolher(estado.posicao))
                }
            personalidade = personalidade.aoJogar(ply, escolha.lance)
            if (estado.posicao.vez == cor) {
                personalidade =
                    personalidade.registrar(cor, Registro.LanceAnalisado(ply, escolha.melhor, escolha.jogado))
            }
            estado = requireNotNull(jogar(estado, escolha.lance).valorOuNull())
        }
        val encerrada = if (estado.acabou) estado else empatada(estado)
        val resumo = emJogo.resumo(personalidade, encerrada).single()
        val simulada =
            PartidaSimulada(recusas, reclamacoes, cpls.size, resumo.desfecho, moral, cpls.average(), resumo)
        return simulada to requireNotNull(emJogo.exercitoParaGuardar(personalidade, encerrada))
    }

    private fun empatada(estado: EstadoPartida): EstadoPartida =
        requireNotNull(EncerrarPartida()(estado, Encerramento.EmpateCombinado).valorOuNull())

    /**
     * A vez do jogador: escolhe um lance e toca na peça; se ela recusa, escolhe outro sem ela,
     * como o app obriga (ADR-004). Devolve o lance, a personalidade e (recusas, reclamações).
     */
    private fun vezDoJogador(
        inicio: PersonalidadeDaPartida,
        estado: EstadoPartida,
    ): Triple<Escolha, PersonalidadeDaPartida, Pair<Int, Int>> {
        var personalidade = inicio
        val recusaram = mutableSetOf<Casa>()
        var reclamacoes = 0
        while (true) {
            val escolha = requireNotNull(jogador.escolher(estado.posicao, recusaram))
            val reacao = requireNotNull(emJogo.tocar(personalidade, estado, escolha.lance.origem))
            personalidade = reacao.personalidade
            when (reacao.obediencia) {
                Obediencia.RECUSA -> recusaram += escolha.lance.origem
                Obediencia.RECLAMA -> reclamacoes++
                Obediencia.OBEDECE -> Unit
            }
            if (reacao.obediencia != Obediencia.RECUSA) {
                return Triple(escolha, personalidade, recusaram.size to reclamacoes)
            }
        }
    }

    private fun moralDe(
        personalidade: PersonalidadeDaPartida,
        estado: EstadoPartida,
        cor: Cor,
    ): Int {
        val exercito = requireNotNull(emJogo.estado(personalidade, cor, estado))
        return confiancas.moral(exercito.confianca, exercito.vivas).roundToInt()
    }
}
