package io.github.alessandrosmarques.xadrezbruxo.feature.exercito.voz

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.alessandrosmarques.xadrezbruxo.dominio.balanceamento.Balanceamento
import io.github.alessandrosmarques.xadrezbruxo.dominio.config.RepositorioDeConfiguracoes
import io.github.alessandrosmarques.xadrezbruxo.dominio.exercito.RepositorioDoExercito
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.EstadoDaGravacao
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.Falas
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.GravacoesDoJogador
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.GravadorDeVoz
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.ReprodutorDeFala
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.SituacaoDaFala
import io.github.alessandrosmarques.xadrezbruxo.personalidade.catalogo.Catalogos
import io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade.IdPersonagem
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Chave da peça no `SavedStateHandle`: a propriedade `peca` da rota (`RotaVozDaPeca` no `:app`). */
const val ARGUMENTO_PECA = "peca"

/** Tempo que o fluxo continua ativo depois que a tela some (rotação não refaz a leitura). */
private const val ESPERA_AO_SAIR_MS = 5_000L

/** Uma fala na lista de gravação. */
data class FalaNaTela(
    val id: String,
    val texto: String,
    val gravada: Boolean,
)

/** As falas de uma situação ("Quando recusa"), na ordem do banco. */
data class GrupoDeFalas(
    val situacao: SituacaoDaFala,
    val falas: List<FalaNaTela>,
)

/**
 * A tela da voz de uma peça (ADR-012).
 *
 * @property emGravacao a fala que está sendo gravada ou espera salvar; `null` com nada em andamento.
 * @property naoSalvou o último "Salvar" falhou (sem espaço, por exemplo).
 */
data class VozDaPecaNaTela(
    val quem: IdPersonagem,
    val nome: String,
    val grupos: List<GrupoDeFalas>,
    val emGravacao: String? = null,
    val gravacao: EstadoDaGravacao = EstadoDaGravacao.Parada,
    val naoSalvou: Boolean = false,
) {
    /** Quantas falas a peça tem. */
    val total: Int
        get() = grupos.sumOf { it.falas.size }

    /** Quantas o jogador já gravou. */
    val gravadas: Int
        get() = grupos.sumOf { grupo -> grupo.falas.count { it.gravada } }
}

/**
 * A voz do jogador numa peça (ADR-012): a lista completa das falas que a peça diz, por situação,
 * para gravar, ouvir, regravar e apagar, uma por vez e em qualquer ordem. As gravações são do
 * perfil que joga; a fala sem gravação segue com a voz padrão.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class VozDaPecaViewModel
    @Inject
    @Suppress("LongParameterList") // O Hilt injeta cada fonte do que a tela mostra
    constructor(
        estadoSalvo: SavedStateHandle,
        private val falas: Falas,
        private val gravacoes: GravacoesDoJogador,
        private val gravador: GravadorDeVoz,
        private val reprodutor: ReprodutorDeFala,
        private val configuracoes: RepositorioDeConfiguracoes,
        exercito: RepositorioDoExercito,
        catalogos: Catalogos,
        balanceamento: Balanceamento,
    ) : ViewModel() {
        private val quem: IdPersonagem =
            requireNotNull(IdPersonagem.doCodigo(requireNotNull(estadoSalvo.get<String>(ARGUMENTO_PECA))))
        private val limiteMs = balanceamento.falas.limiteDaVozDoJogadorMs
        private val nomeDoElenco = catalogos.personagem(quem).nome
        private val falasDaPeca = falas.falasDaPeca(quem)

        // Gravar e apagar mexem nos arquivos, que não avisam: este contador refaz a leitura
        private val versao = MutableStateFlow(0)
        private val emGravacao = MutableStateFlow<String?>(null)
        private val naoSalvou = MutableStateFlow(false)

        /** A tela, ou `null` enquanto carrega. */
        val estado: StateFlow<VozDaPecaNaTela?> =
            configuracoes.configuracoes
                .map { it.perfilAtivo }
                .distinctUntilChanged()
                .flatMapLatest { perfil ->
                    combine(
                        exercito.apelidos(perfil),
                        versao,
                        gravador.estado,
                        emGravacao,
                        naoSalvou,
                    ) { apelidos, _, gravacao, fala, falhou ->
                        VozDaPecaNaTela(
                            quem = quem,
                            nome = apelidos[quem] ?: nomeDoElenco,
                            grupos = agrupar(gravacoes.gravadas(perfil, quem)),
                            emGravacao = fala,
                            gravacao = gravacao,
                            naoSalvou = falhou,
                        )
                    }
                }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(ESPERA_AO_SAIR_MS), initialValue = null)

        private fun agrupar(gravadas: Set<String>): List<GrupoDeFalas> =
            falasDaPeca
                .groupBy { it.situacao }
                .map { (situacao, daSituacao) ->
                    GrupoDeFalas(situacao, daSituacao.map { FalaNaTela(it.id, it.texto, it.id in gravadas) })
                }

        /** Toca a voz padrão da fala, a referência de entonação. */
        fun ouvirOriginal(id: String) {
            reprodutor.tocarOriginal(id, quem)
        }

        /** Toca a gravação salva da fala (a tela só oferece com ela gravada). */
        fun ouvirMinha(id: String) {
            reprodutor.tocar(id, quem)
        }

        /** Começa a gravar a fala [id]; o que estava em rascunho de outra fala é descartado. */
        fun gravar(id: String) {
            reprodutor.parar()
            naoSalvou.value = false
            emGravacao.value = id
            gravador.comecar(limiteMs)
        }

        /** Para a gravação; o que foi gravado vira rascunho. */
        fun parar() = gravador.parar()

        /** Toca o rascunho. */
        fun ouvirRascunho() = gravador.ouvirRascunho()

        /** Guarda o rascunho como a voz da fala em gravação. */
        fun salvar() {
            val id = emGravacao.value ?: return
            viewModelScope.launch {
                val salvou = gravador.salvar(perfil(), quem, id)
                naoSalvou.value = !salvou
                if (salvou) emGravacao.value = null
                versao.value++
            }
        }

        /** Grava de novo a mesma fala. */
        fun regravar() {
            emGravacao.value?.let(::gravar)
        }

        /** Desiste do rascunho: a fala fica como estava. */
        fun descartar() {
            gravador.descartar()
            emGravacao.value = null
        }

        /** Apaga a gravação da fala [id]: ela volta à voz padrão. */
        fun apagar(id: String) {
            viewModelScope.launch {
                gravacoes.apagar(perfil(), quem, id)
                versao.value++
            }
        }

        /** Apaga todas as gravações da peça no perfil. */
        fun apagarTodas() {
            descartar()
            viewModelScope.launch {
                gravacoes.apagarTodas(perfil(), quem)
                versao.value++
            }
        }

        /** A tela saiu de vista (outro app, tela apagada): nada grava nem toca escondido. */
        fun saiuDeVista() {
            descartar()
            reprodutor.parar()
        }

        private suspend fun perfil(): Long = configuracoes.configuracoes.first().perfilAtivo

        override fun onCleared() {
            saiuDeVista()
        }
    }
