package io.github.alessandrosmarques.xadrezbruxo.personalidade.partida

import io.github.alessandrosmarques.xadrezbruxo.personalidade.balanceamento.BalanceamentoDaPersonalidade
import io.github.alessandrosmarques.xadrezbruxo.personalidade.confianca.ConfiancaDoExercito
import io.github.alessandrosmarques.xadrezbruxo.personalidade.confianca.Desfecho
import io.github.alessandrosmarques.xadrezbruxo.personalidade.confianca.EventoDeConfianca
import io.github.alessandrosmarques.xadrezbruxo.personalidade.confianca.ModeloDeConfianca
import io.github.alessandrosmarques.xadrezbruxo.personalidade.confianca.PecaEmJogo
import io.github.alessandrosmarques.xadrezbruxo.personalidade.confianca.Sacrificio
import io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade.IdPersonagem
import io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade.Identidades
import io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade.PecaComIdentidade
import io.github.alessandrosmarques.xadrezbruxo.personalidade.sabedoria.ModeloDeXp
import io.github.alessandrosmarques.xadrezbruxo.personalidade.sabedoria.XpDoExercito
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Casa
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Lance
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.LanceEspecial
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Posicao
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.TipoPeca
import kotlin.math.roundToInt

/**
 * Um fato da partida que não sai só dos lances: vem do motor ou do jogador (passo 42). Com os
 * lances e o exército do começo, os registros refazem toda a personalidade (RNF-12).
 */
sealed interface Registro {
    /** O meio-lance a que o registro pertence (contado do início da partida). */
    val ply: Int

    /**
     * A análise do lance do [ply] (passo 34), do ponto de vista de quem jogou.
     *
     * @property melhor avaliação do melhor lance da posição, em centipeões.
     * @property jogado avaliação do lance jogado.
     */
    data class LanceAnalisado(
        override val ply: Int,
        val melhor: Int,
        val jogado: Int,
    ) : Registro {
        /** Quanto o lance perdeu (CPL). */
        val cpl: Int
            get() = (melhor - jogado).coerceAtLeast(0)
    }

    /** A peça [quem] sugeriu o [lance] (UCI) antes do lance do [ply] (passo 41). */
    data class DicaMostrada(
        override val ply: Int,
        val quem: IdPersonagem,
        val lance: String,
    ) : Registro

    /** O CPL do lance da dica, quando o jogador jogou outro: mede se ele jogou pior que a dica. */
    data class DicaAvaliada(
        override val ply: Int,
        val cpl: Int,
    ) : Registro

    /** A peça [quem] recusou o lance no [ply] (passo 39): conta para o limite de frustração. */
    data class Recusa(
        override val ply: Int,
        val quem: IdPersonagem,
    ) : Registro

    /**
     * O jogador tocou de novo a peça [quem], que recusou no [ply]: insistiu. Com insistências
     * suficientes ela cede; se jogar o lance, perde confiança (doc 05 §2.5).
     */
    data class Insistencia(
        override val ply: Int,
        val quem: IdPersonagem,
    ) : Registro
}

/**
 * O exército guardado entre partidas: a confiança e o XP de cada personagem (doc 08).
 */
data class ExercitoSalvo(
    val confianca: ConfiancaDoExercito,
    val xp: XpDoExercito,
)

/**
 * A personalidade de um exército num ponto da partida.
 *
 * @property xpNoInicio o XP com que a partida começou: o nível só muda entre partidas (passo 40).
 * @property vivas as peças do exército no tabuleiro, com o tipo atual e a casa.
 * @property dicasSeguidas quem deu cada dica que o jogador seguiu, em ordem.
 */
data class EstadoDoExercito(
    val confianca: ConfiancaDoExercito,
    val xp: XpDoExercito,
    val xpNoInicio: XpDoExercito,
    val vivas: Map<IdPersonagem, PecaEmJogo>,
    val dicasSeguidas: List<IdPersonagem>,
)

/**
 * Junta confiança, moral e XP numa partida (passo 42): o estado do exército da cor é sempre
 * refeito do começo, com os lances e os [Registro]. Desfazer é refazer com menos lances; nada é
 * desfeito à mão (doc 04, RNF-12).
 *
 * Os eventos de cada lance, na ordem: a dica seguida ou ignorada, a qualidade do lance (CPL) e, nos
 * lances do adversário, o sacrifício resolvido `lances_depois` lances depois de uma captura. No fim,
 * o resultado. O XP vem do [ModeloDeXp].
 */
class ModeloDaPartida(private val balanceamento: BalanceamentoDaPersonalidade) {
    private val confiancas = ModeloDeConfianca(balanceamento.confianca)
    private val modeloDeXp = ModeloDeXp(balanceamento.xp, balanceamento.sabedoria)

    /** Um exército novo: confiança inicial e nenhum XP. */
    fun exercitoNovo(): ExercitoSalvo = ExercitoSalvo(confiancas.exercitoNovo(), XpDoExercito.novo())

    /**
     * O exército da [cor] depois dos [lances], a partir do [inicio] e com os [registros] desse
     * exército. Com [desfecho], aplica também o fim da partida (confiança e XP).
     */
    fun estado(
        inicio: ExercitoSalvo,
        cor: Cor,
        inicial: Posicao,
        lances: List<Lance>,
        registros: List<Registro>,
        desfecho: Desfecho? = null,
    ): EstadoDoExercito {
        val caminho = Caminho.percorrer(inicial, lances)
        val porPly = registros.groupBy { it.ply }
        val dicasSeguidas = mutableListOf<IdPersonagem>()
        var confianca = inicio.confianca
        lances.forEachIndexed { ply, lance ->
            val eventos = mutableListOf<EventoDeConfianca>()
            if (caminho.posicoes[ply].vez == cor) {
                val doPly = porPly[ply].orEmpty()
                eventoDaDica(doPly, lance)?.let { evento ->
                    if (evento is EventoDeConfianca.DicaSeguida) dicasSeguidas += evento.quemDeu
                    eventos += evento
                }
                val quem = caminho.identidades[ply][lance.origem]?.personagem
                // A peça que recusou só joga neste lance se cedeu à insistência
                if (doPly.any { it is Registro.Recusa && it.quem == quem }) {
                    eventos += EventoDeConfianca.CedeuAInsistencia(requireNotNull(quem))
                }
                val analise = doPly.filterIsInstance<Registro.LanceAnalisado>().lastOrNull()
                if (quem != null && analise != null) eventos += EventoDeConfianca.LanceAvaliado(quem, analise.cpl)
            }
            eventoDoSacrificio(caminho, porPly, cor, ply)?.let { eventos += it }
            val vivas = caminho.vivas(ply + 1, cor)
            eventos.forEach { confianca = confiancas.aplicar(confianca, it, vivas) }
        }
        val vivas = caminho.vivas(lances.size, cor)
        if (desfecho != null) confianca = confiancas.aplicar(confianca, EventoDeConfianca.FimDaPartida(desfecho), vivas)
        val eventosDeXp = modeloDeXp.eventosDaPartida(inicial, lances, cor, dicasSeguidas, desfecho)
        val xp = modeloDeXp.encerrar(inicio.xp, eventosDeXp).xp
        return EstadoDoExercito(confianca, xp, inicio.xp, vivas, dicasSeguidas)
    }

    /**
     * O resumo do exército da [cor] numa partida encerrada com o [desfecho] (passo 44, RF-28): cada
     * personagem com a confiança, o XP e o nível do começo e do fim, a moral antes e depois e quem
     * faz a fala de encerramento. Sai do mesmo [estado] que é guardado, então bate com os eventos.
     *
     * A fala é de quem aparece primeiro no resumo: quem subiu de nível comenta a subida (doc 05
     * §3.3); sem subida, quem mais ganhou XP comenta o resultado.
     */
    @Suppress("LongParameterList") // Os mesmos dados do estado, mais o desfecho obrigatório
    fun resumo(
        inicio: ExercitoSalvo,
        cor: Cor,
        inicial: Posicao,
        lances: List<Lance>,
        registros: List<Registro>,
        desfecho: Desfecho,
    ): ResumoDoExercito {
        val comeco = estado(inicio, cor, inicial, emptyList(), emptyList())
        val fim = estado(inicio, cor, inicial, lances, registros, desfecho)
        val pecas =
            IdPersonagem.TODOS
                .map { resumoDaPeca(it, inicio, fim) }
                // sortedWith é estável: o empate fica na ordem do doc 05 §1
                .sortedWith(PRIMEIRO_QUEM_SUBIU_E_QUEM_GANHOU_MAIS)
        val destaque = pecas.first()
        val situacao =
            when {
                destaque.subiuDeNivel -> SituacaoDoEncerramento.SUBIU_NIVEL
                desfecho == Desfecho.VITORIA -> SituacaoDoEncerramento.VITORIA
                desfecho == Desfecho.EMPATE -> SituacaoDoEncerramento.EMPATE
                else -> SituacaoDoEncerramento.DERROTA
            }
        return ResumoDoExercito(
            cor = cor,
            desfecho = desfecho,
            moralAntes = confiancas.moral(inicio.confianca, comeco.vivas).roundToInt(),
            moralDepois = confiancas.moral(fim.confianca, fim.vivas).roundToInt(),
            pecas = pecas,
            fala = FalaDeEncerramento(destaque.id, situacao, destaque.nivelDepois),
        )
    }

    private fun resumoDaPeca(
        id: IdPersonagem,
        inicio: ExercitoSalvo,
        fim: EstadoDoExercito,
    ): ResumoDaPeca {
        val escada = balanceamento.sabedoria
        return ResumoDaPeca(
            id = id,
            confiancaAntes = inicio.confianca.de(id),
            confiancaDepois = fim.confianca.de(id),
            xpAntes = inicio.xp.de(id),
            xpDepois = fim.xp.de(id),
            nivelAntes = escada.nivelPara(inicio.xp.de(id)).nivel,
            nivelDepois = escada.nivelPara(fim.xp.de(id)).nivel,
            sobreviveu = id in fim.vivas,
        )
    }

    /**
     * O exército para guardar depois de uma partida encerrada: a confiança regride em direção à
     * inicial (doc 05 §2.1) e o XP fica.
     */
    fun paraAProxima(estado: EstadoDoExercito): ExercitoSalvo =
        ExercitoSalvo(confiancas.entrePartidas(estado.confianca), estado.xp)

    /**
     * Lances do jogador desde a última recusa, no [ply] em que ele vai jogar (0 se ela foi neste
     * mesmo lance; `null` se não houve), para o limite de frustração (passo 39).
     */
    fun lancesDesdeAUltimaRecusa(
        registros: List<Registro>,
        ply: Int,
    ): Int? =
        registros
            .filterIsInstance<Registro.Recusa>()
            .filter { it.ply <= ply }
            .maxOfOrNull { it.ply }
            // Entre dois lances do mesmo lado há sempre um do adversário
            ?.let { (ply - it) / 2 }

    /**
     * A dica do lance: seguida, se o lance é o da última dica mostrada; ignorada, se é outro e já
     * se sabe quanto pior ele foi (CPL do lance menos o da dica). Sem esses dados, nada.
     */
    private fun eventoDaDica(
        doPly: List<Registro>,
        lance: Lance,
    ): EventoDeConfianca? {
        val dica = doPly.filterIsInstance<Registro.DicaMostrada>().lastOrNull()
        val jogado = doPly.filterIsInstance<Registro.LanceAnalisado>().lastOrNull()
        val daDica = doPly.filterIsInstance<Registro.DicaAvaliada>().lastOrNull()
        return when {
            dica == null -> null
            dica.lance == lance.uci -> EventoDeConfianca.DicaSeguida(dica.quem)
            jogado != null && daDica != null -> EventoDeConfianca.DicaIgnorada(dica.quem, jogado.cpl - daDica.cpl)
            else -> null
        }
    }

    /**
     * Se o lance do [ply] fecha a janela de uma captura de peça da [cor] (feita `lances_depois`
     * lances antes), o que ela foi (doc 05 §2.3): compara a avaliação de antes do lance que deixou
     * a peça ser capturada (a melhor que a [cor] tinha) com a de agora, as duas do ponto de vista
     * dela, e vê se o material voltou. A avaliação logo depois daquele lance não serve: o motor já
     * conta a peça perdida. Sem as análises, nada.
     */
    private fun eventoDoSacrificio(
        caminho: Caminho,
        porPly: Map<Int, List<Registro>>,
        cor: Cor,
        ply: Int,
    ): EventoDeConfianca? {
        val captura = ply - balanceamento.confianca.sacrificioAToa.lancesDepois
        val casa = caminho.casaCapturada(captura, cor)
        // O lance de antes da captura é o que deixou a peça ser capturada: precisa ser da cor
        val anterior = captura - 1
        val antes =
            analiseDo(
                anterior,
                porPly,
            )?.melhor?.takeIf { anterior >= 0 && caminho.posicoes[anterior].vez == cor }
        val depois = avaliacaoDepoisDo(ply, caminho, porPly, cor)
        if (casa == null || antes == null || depois == null) return null
        val recuperou = caminho.saldo(ply + 1, cor, ::valorDe) >= caminho.saldo(captura, cor, ::valorDe)
        return when (confiancas.classificarSacrificio(antes - depois, recuperou)) {
            Sacrificio.A_TOA -> EventoDeConfianca.SacrificioAToa(casa)
            Sacrificio.COM_PROPOSITO -> EventoDeConfianca.SacrificioComProposito
            null -> null
        }
    }

    /**
     * A avaliação da posição depois do lance do [ply], do ponto de vista da [cor]: a do lance
     * jogado, se o lance foi dela; senão, a do melhor lance dela na posição seguinte.
     */
    private fun avaliacaoDepoisDo(
        ply: Int,
        caminho: Caminho,
        porPly: Map<Int, List<Registro>>,
        cor: Cor,
    ): Int? {
        if (ply < 0) return null
        return if (caminho.posicoes[ply].vez ==
            cor
        ) {
            analiseDo(ply, porPly)?.jogado
        } else {
            analiseDo(ply + 1, porPly)?.melhor
        }
    }

    private fun analiseDo(
        ply: Int,
        porPly: Map<Int, List<Registro>>,
    ): Registro.LanceAnalisado? = porPly[ply].orEmpty().filterIsInstance<Registro.LanceAnalisado>().lastOrNull()

    private fun valorDe(tipo: TipoPeca): Int = balanceamento.xp.valorDaPeca[tipo] ?: 0
}

/** A ordem do resumo: quem subiu mais níveis, depois quem ganhou mais XP. */
private val PRIMEIRO_QUEM_SUBIU_E_QUEM_GANHOU_MAIS: Comparator<ResumoDaPeca> =
    compareByDescending<ResumoDaPeca> { it.nivelDepois - it.nivelAntes }.thenByDescending { it.xpGanho }

/** As posições e identidades antes de cada lance (e depois do último), calculadas uma vez. */
private class Caminho(
    val posicoes: List<Posicao>,
    val identidades: List<Map<Casa, PecaComIdentidade>>,
    val lances: List<Lance>,
) {
    /** As peças da [cor] com identidade depois de [quantos] lances. */
    fun vivas(
        quantos: Int,
        cor: Cor,
    ): Map<IdPersonagem, PecaEmJogo> {
        val posicao = posicoes[quantos]
        return identidades[quantos]
            .filterValues { it.cor == cor }
            .entries
            .associate { (casa, peca) -> peca.personagem to PecaEmJogo(requireNotNull(posicao[casa]).tipo, casa) }
    }

    /** A casa onde o lance do [ply] capturou uma peça da [cor], ou `null`. */
    fun casaCapturada(
        ply: Int,
        cor: Cor,
    ): Casa? {
        if (ply !in lances.indices || posicoes[ply].vez == cor) return null
        val lance = lances[ply]
        val casa =
            if (lance.especial ==
                LanceEspecial.EN_PASSANT
            ) {
                Casa.de(lance.destino.coluna, lance.origem.fileira)
            } else {
                lance.destino
            }
        return casa.takeIf { posicoes[ply][it]?.cor == cor }
    }

    /** O material da [cor] menos o do adversário depois de [quantos] lances. */
    fun saldo(
        quantos: Int,
        cor: Cor,
        valor: (TipoPeca) -> Int,
    ): Int =
        Casa.TODAS.sumOf { casa ->
            val peca = posicoes[quantos][casa] ?: return@sumOf 0
            if (peca.cor == cor) valor(peca.tipo) else -valor(peca.tipo)
        }

    companion object {
        fun percorrer(
            inicial: Posicao,
            lances: List<Lance>,
        ): Caminho {
            val posicoes = mutableListOf(inicial)
            val identidades = mutableListOf(Identidades.naPosicao(inicial))
            for (lance in lances) {
                posicoes += posicoes.last().aplicar(lance)
                identidades += Identidades.aplicar(identidades.last(), lance)
            }
            return Caminho(posicoes, identidades, lances)
        }
    }
}
