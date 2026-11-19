package io.github.alessandrosmarques.xadrezbruxo.dominio.personalidade

import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.ResultadoPartida
import io.github.alessandrosmarques.xadrezbruxo.personalidade.confianca.Desfecho
import io.github.alessandrosmarques.xadrezbruxo.personalidade.partida.ExercitoSalvo
import io.github.alessandrosmarques.xadrezbruxo.personalidade.partida.Registro
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Lance

/**
 * Um exército com personalidade na partida (passo 42).
 *
 * @property inicio o exército no começo da partida.
 * @property registros os fatos da partida que não saem só dos lances, em ordem.
 * @property salvar se o exército é o guardado entre partidas (contra a IA). No modo local, até os
 *   perfis (passo 53), os dois lados começam do zero e nada é guardado (decidido em 19/11/2026).
 */
data class LadoDaPartida(
    val cor: Cor,
    val inicio: ExercitoSalvo,
    val registros: List<Registro> = emptyList(),
    val salvar: Boolean,
)

/** Os registros de um meio-lance desfeito, guardados para o caso de o mesmo lance ser refeito. */
private data class Desfeito(
    val uci: String,
    val registros: Map<Cor, List<Registro>>,
)

/**
 * A personalidade de uma partida: os lados com personalidade e os registros de cada um (passo 42).
 * Imutável: cada mudança devolve outra.
 *
 * Desfazer tira os registros dos meios-lances desfeitos e os guarda; refazer **o mesmo lance** no
 * mesmo ponto devolve os mesmos registros (análise, dica, recusa), e o estado volta a ser
 * exatamente o de antes. Outro lance esquece o que foi desfeito dali em diante.
 */
class PersonalidadeDaPartida private constructor(
    val lados: List<LadoDaPartida>,
    private val desfeitos: Map<Int, Desfeito>,
) {
    constructor(lados: List<LadoDaPartida>) : this(lados, emptyMap())

    /** O lado da [cor], se ele tem personalidade. */
    fun lado(cor: Cor): LadoDaPartida? = lados.firstOrNull { it.cor == cor }

    /** Acrescenta o [registro] ao lado da [cor] (nada, se ele não tem personalidade). */
    fun registrar(
        cor: Cor,
        registro: Registro,
    ): PersonalidadeDaPartida =
        PersonalidadeDaPartida(
            lados.map { if (it.cor == cor) it.copy(registros = it.registros + registro) else it },
            desfeitos,
        )

    /**
     * Volta para [meiosLances] lances: os registros dos lances desfeitos ([lances] é o histórico de
     * antes de desfazer) saem e ficam guardados para um refazer.
     */
    fun desfazerAte(
        meiosLances: Int,
        lances: List<Lance>,
    ): PersonalidadeDaPartida {
        val guardados =
            (meiosLances until lances.size).associateWith { ply ->
                Desfeito(
                    lances[ply].uci,
                    lados.associate { lado ->
                        lado.cor to lado.registros.filter { it.ply == ply }
                    },
                )
            }
        return PersonalidadeDaPartida(
            lados.map { lado -> lado.copy(registros = lado.registros.filter { it.ply < meiosLances }) },
            desfeitos + guardados,
        )
    }

    /**
     * O [lance] vai ser jogado no [ply]. Se é o mesmo que foi desfeito ali, os registros dele
     * voltam; se é outro, o que foi desfeito dali em diante é esquecido.
     */
    fun aoJogar(
        ply: Int,
        lance: Lance,
    ): PersonalidadeDaPartida {
        val desfeito = desfeitos[ply]
        if (desfeito == null || desfeito.uci != lance.uci) {
            return PersonalidadeDaPartida(lados, desfeitos.filterKeys { it < ply })
        }
        return PersonalidadeDaPartida(
            lados.map { lado -> lado.copy(registros = lado.registros + desfeito.registros[lado.cor].orEmpty()) },
            desfeitos - ply,
        )
    }

    /** Se o [ply] já tem a análise do lance no lado de quem jogou (refeito ou já analisado). */
    fun jaAnalisado(ply: Int): Boolean =
        lados.any { lado ->
            lado.registros.any {
                it is Registro.LanceAnalisado &&
                    it.ply == ply
            }
        }

    /** O CPL de cada lance analisado, pelo índice do lance (passo 34). */
    val cplPorLance: Map<Int, Int>
        get() =
            lados
                .flatMap { it.registros }
                .filterIsInstance<Registro.LanceAnalisado>()
                .associate { it.ply to it.cpl }

    override fun equals(other: Any?): Boolean = other is PersonalidadeDaPartida && other.lados == lados

    override fun hashCode(): Int = lados.hashCode()

    override fun toString(): String = "PersonalidadeDaPartida($lados)"
}

/** Como a partida acabou para o exército da [cor] (doc 05 §2.3). */
fun ResultadoPartida.desfechoPara(cor: Cor): Desfecho =
    when (this) {
        is ResultadoPartida.XequeMate -> if (vencedor == cor) Desfecho.VITORIA else Desfecho.DERROTA
        is ResultadoPartida.Abandono -> if (perdedor == cor) Desfecho.ABANDONO else Desfecho.VITORIA
        is ResultadoPartida.TempoEsgotado -> if (perdedor == cor) Desfecho.DERROTA else Desfecho.VITORIA
        is ResultadoPartida.Empate -> Desfecho.EMPATE
    }
