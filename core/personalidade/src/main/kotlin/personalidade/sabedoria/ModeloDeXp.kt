package io.github.alessandrosmarques.xadrezbruxo.personalidade.sabedoria

import io.github.alessandrosmarques.xadrezbruxo.personalidade.balanceamento.EscadaDeSabedoria
import io.github.alessandrosmarques.xadrezbruxo.personalidade.balanceamento.NivelDeSabedoria
import io.github.alessandrosmarques.xadrezbruxo.personalidade.balanceamento.TabelaDeXp
import io.github.alessandrosmarques.xadrezbruxo.personalidade.confianca.Desfecho
import io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade.IdPersonagem
import io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade.Identidades
import io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade.PecaComIdentidade
import io.github.alessandrosmarques.xadrezbruxo.regras.geracao.Ataques
import io.github.alessandrosmarques.xadrezbruxo.regras.geracao.GeradorLegal
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Casa
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Lance
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.LanceEspecial
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Posicao
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.TipoPeca

/** O que rende XP a uma peça (doc 05 §3.3, RF-27). */
sealed interface EventoDeXp {
    /** Quem ganha. */
    val peca: IdPersonagem

    /** Começou a partida no tabuleiro. */
    data class Participou(override val peca: IdPersonagem) : EventoDeXp

    /** Fez um lance (no roque, o rei). */
    data class FezLance(override val peca: IdPersonagem) : EventoDeXp

    /** Capturou uma peça do [tipo]. */
    data class Capturou(
        override val peca: IdPersonagem,
        val tipo: TipoPeca,
    ) : EventoDeXp

    /** Deu xeque (sem ser mate). */
    data class DeuXeque(override val peca: IdPersonagem) : EventoDeXp

    /** Deu xeque-mate. */
    data class DeuXequeMate(override val peca: IdPersonagem) : EventoDeXp

    /** O jogador seguiu a dica dela. */
    data class TeveDicaSeguida(override val peca: IdPersonagem) : EventoDeXp

    /** Foi capturada: aprende com o erro. */
    data class FoiCapturada(override val peca: IdPersonagem) : EventoDeXp

    /** Estava no tabuleiro no fim. */
    data class Sobreviveu(override val peca: IdPersonagem) : EventoDeXp

    /** O peão foi promovido. */
    data class FoiPromovida(override val peca: IdPersonagem) : EventoDeXp

    /** Bônus de vitória ou empate, para quem participou. */
    data class Bonus(
        override val peca: IdPersonagem,
        val desfecho: Desfecho,
    ) : EventoDeXp
}

/** O XP acumulado de cada personagem de um exército (doc 05 §3). XP nunca diminui. */
data class XpDoExercito(val valores: Map<IdPersonagem, Int>) {
    init {
        require(valores.keys == IdPersonagem.TODOS.toSet()) { "o exército tem os 16 personagens" }
        require(valores.values.all { it >= 0 }) { "XP nunca é negativo" }
    }

    /** O XP de [id]. */
    fun de(id: IdPersonagem): Int = valores.getValue(id)

    /** Um exército novo, todos com 0 XP (nível 1). */
    companion object {
        /** Todos os 16 com 0 XP. */
        fun novo(): XpDoExercito = XpDoExercito(IdPersonagem.TODOS.associateWith { 0 })
    }
}

/**
 * Um personagem subiu de nível ao fim da partida (doc 05 §3.3): gera fala própria e aparece no
 * resumo. Pode pular mais de um nível numa partida só.
 */
data class SubidaDeNivel(
    val peca: IdPersonagem,
    val de: NivelDeSabedoria,
    val para: NivelDeSabedoria,
)

/** O fim de uma partida para a sabedoria do exército: o XP novo e quem subiu de nível. */
data class FimDaPartidaDeXp(
    val xp: XpDoExercito,
    val ganho: Map<IdPersonagem, Int>,
    val subidas: List<SubidaDeNivel>,
)

/**
 * XP e sabedoria (passo 40, doc 05 §3), com os números da [tabela] e da [escada]
 * (`balanceamento.json`). Puro e determinístico.
 *
 * O nível só muda **entre partidas**: durante a partida a peça usa o nível com que começou (a dica
 * não muda de alcance no meio do jogo), e [encerrar] diz quem subiu.
 */
class ModeloDeXp(
    private val tabela: TabelaDeXp,
    private val escada: EscadaDeSabedoria,
) {
    /** Quanto o [evento] rende (doc 05 §3.3). */
    fun ganho(evento: EventoDeXp): Int =
        when (evento) {
            is EventoDeXp.Participou -> tabela.participar
            is EventoDeXp.FezLance -> tabela.lance
            is EventoDeXp.Capturou -> tabela.porCaptura(evento.tipo)
            is EventoDeXp.DeuXeque -> tabela.xeque
            is EventoDeXp.DeuXequeMate -> tabela.xequeMate
            is EventoDeXp.TeveDicaSeguida -> tabela.dicaSeguida
            is EventoDeXp.FoiCapturada -> tabela.capturada
            is EventoDeXp.Sobreviveu -> tabela.sobreviver
            is EventoDeXp.FoiPromovida -> tabela.promocao
            is EventoDeXp.Bonus -> bonus(evento.desfecho)
        }

    /** O nível de quem tem [xp] (doc 05 §3.1). */
    fun nivel(xp: Int): NivelDeSabedoria = escada.nivelPara(xp)

    /**
     * Os eventos de XP do exército da [cor] numa partida, lidos do histórico (RNF-12): quem
     * começou, cada lance, captura, xeque, mate e promoção, quem foi capturado e quem sobreviveu,
     * as dicas seguidas e o bônus do [desfecho]. Numa posição montada, só as peças com identidade
     * (na casa de origem) contam.
     *
     * @param dicasSeguidas quem deu cada dica que o jogador seguiu, em ordem.
     * @param desfecho como acabou para este exército, ou `null` se a partida não acabou.
     */
    fun eventosDaPartida(
        inicial: Posicao,
        lances: List<Lance>,
        cor: Cor,
        dicasSeguidas: List<IdPersonagem> = emptyList(),
        desfecho: Desfecho? = null,
    ): List<EventoDeXp> {
        var identidades = Identidades.naPosicao(inicial)
        val participantes = identidades.values.filter { it.cor == cor }.map { it.personagem }
        val eventos = participantes.map<IdPersonagem, EventoDeXp> { EventoDeXp.Participou(it) }.toMutableList()
        var posicao = inicial
        for (lance in lances) {
            val quem = identidades[lance.origem]
            val capturada =
                if (lance.especial ==
                    LanceEspecial.EN_PASSANT
                ) {
                    TipoPeca.PEAO
                } else {
                    posicao[lance.destino]?.tipo
                }
            val depois = posicao.aplicar(lance)
            if (posicao.vez == cor && quem != null) {
                eventos += eventosDoLance(quem.personagem, lance, capturada, depois)
            } else if (posicao.vez != cor) {
                eventos += capturadasPelo(lance, identidades, cor)
            }
            identidades = Identidades.aplicar(identidades, lance)
            posicao = depois
        }
        eventos += dicasSeguidas.map { EventoDeXp.TeveDicaSeguida(it) }
        if (desfecho != null) {
            eventos += identidades.values.filter { it.cor == cor }.map { EventoDeXp.Sobreviveu(it.personagem) }
            if (bonus(desfecho) > 0) eventos += participantes.map { EventoDeXp.Bonus(it, desfecho) }
        }
        return eventos
    }

    /**
     * Soma o XP dos [eventos] ao exército e diz quem subiu de nível (a subida é entre partidas,
     * então compara o nível do começo com o do fim).
     */
    fun encerrar(
        antes: XpDoExercito,
        eventos: List<EventoDeXp>,
    ): FimDaPartidaDeXp {
        val ganho = eventos.groupBy { it.peca }.mapValues { (_, doPersonagem) -> doPersonagem.sumOf(::ganho) }
        val depois = XpDoExercito(antes.valores.mapValues { (id, xp) -> xp + (ganho[id] ?: 0) })
        val subidas =
            IdPersonagem.TODOS.mapNotNull { id ->
                val de = nivel(antes.de(id))
                val para = nivel(depois.de(id))
                if (para.nivel > de.nivel) SubidaDeNivel(id, de, para) else null
            }
        return FimDaPartidaDeXp(depois, ganho.filterValues { it > 0 }, subidas)
    }

    private fun eventosDoLance(
        quem: IdPersonagem,
        lance: Lance,
        capturada: TipoPeca?,
        depois: Posicao,
    ): List<EventoDeXp> {
        val eventos = mutableListOf<EventoDeXp>(EventoDeXp.FezLance(quem))
        if (capturada != null) eventos += EventoDeXp.Capturou(quem, capturada)
        if (lance.promocao != null) eventos += EventoDeXp.FoiPromovida(quem)
        if (Ataques.emXeque(depois)) {
            val mate = GeradorLegal.lances(depois).isEmpty()
            eventos += if (mate) EventoDeXp.DeuXequeMate(quem) else EventoDeXp.DeuXeque(quem)
        }
        return eventos
    }

    // O adversário jogou: a peça nossa na casa capturada (ou ao lado, no en passant) aprende com o erro
    private fun capturadasPelo(
        lance: Lance,
        identidades: Map<Casa, PecaComIdentidade>,
        cor: Cor,
    ): List<EventoDeXp> {
        val depois = Identidades.aplicar(identidades, lance)
        return identidades.values
            .filter { it.cor == cor && it !in depois.values }
            .map { EventoDeXp.FoiCapturada(it.personagem) }
    }

    private fun bonus(desfecho: Desfecho): Int =
        when (desfecho) {
            Desfecho.VITORIA -> tabela.vitoria
            Desfecho.EMPATE -> tabela.empate
            Desfecho.DERROTA, Desfecho.ABANDONO -> 0
        }
}
