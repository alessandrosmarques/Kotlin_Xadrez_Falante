package io.github.alessandrosmarques.xadrezbruxo.feature.exercito

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.alessandrosmarques.xadrezbruxo.dominio.balanceamento.Balanceamento
import io.github.alessandrosmarques.xadrezbruxo.dominio.config.RepositorioDeConfiguracoes
import io.github.alessandrosmarques.xadrezbruxo.dominio.exercito.HistoricoDoExercito
import io.github.alessandrosmarques.xadrezbruxo.dominio.exercito.RepositorioDoExercito
import io.github.alessandrosmarques.xadrezbruxo.dominio.exercito.SkinDaPeca
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.RepositorioDePartidas
import io.github.alessandrosmarques.xadrezbruxo.dominio.personalidade.PersonalidadeEmJogo
import io.github.alessandrosmarques.xadrezbruxo.personalidade.catalogo.Catalogos
import io.github.alessandrosmarques.xadrezbruxo.personalidade.catalogo.ExpressaoBase
import io.github.alessandrosmarques.xadrezbruxo.personalidade.confianca.FaixaDeComportamento
import io.github.alessandrosmarques.xadrezbruxo.personalidade.confianca.ModeloDeConfianca
import io.github.alessandrosmarques.xadrezbruxo.personalidade.confianca.PecaEmJogo
import io.github.alessandrosmarques.xadrezbruxo.personalidade.humor.Humor
import io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade.IdPersonagem
import io.github.alessandrosmarques.xadrezbruxo.personalidade.partida.ExercitoSalvo
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.TipoPeca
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
import kotlin.math.roundToInt

/** Tempo que o fluxo continua ativo depois que a tela some (rotação não refaz a leitura). */
private const val ESPERA_AO_SAIR_MS = 5_000L

/**
 * A ficha de um personagem (passo 54, RF-40), pronta para desenhar.
 *
 * @property nome o apelido dado pelo jogador ou, sem apelido, o nome do elenco ([nomeDoElenco]).
 * @property confianca a confiança efetiva, arredondada (a que decide reclamação e recusa).
 * @property xpDoProximo o XP do próximo nível, ou `null` no último.
 * @property skin o visual escolhido (passo 56).
 */
data class FichaNaTela(
    val id: IdPersonagem,
    val nome: String,
    val nomeDoElenco: String,
    val sotaque: String,
    val temperamento: String,
    val tipo: TipoPeca,
    val rosto: ExpressaoBase,
    val humor: Humor,
    val confianca: Int,
    val faixa: FaixaDeComportamento,
    val nivel: Int,
    val niveis: Int,
    val xp: Int,
    val xpDoProximo: Int?,
    val skin: SkinDaPeca = SkinDaPeca.CLASSICA,
)

/**
 * O exército do perfil que joga (passo 54).
 *
 * @property moral a moral, de 0 a 100, com todas as peças no tabuleiro.
 */
data class ExercitoNaTela(
    val moral: Int,
    val historico: HistoricoDoExercito,
    val fichas: List<FichaNaTela>,
)

/**
 * A tela do exército (passo 54, RF-40, RF-42 e RF-45): as fichas dos 16 personagens do perfil que
 * joga, com os apelidos; renomear; e reiniciar, que zera confiança e XP. Sem exército guardado
 * (perfil novo ou reiniciado), mostra o exército novo, que é o que a próxima partida usa.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ExercitoViewModel
    @Inject
    @Suppress("LongParameterList") // O Hilt injeta cada fonte do que a tela mostra
    constructor(
        private val partidas: RepositorioDePartidas,
        private val exercito: RepositorioDoExercito,
        private val configuracoes: RepositorioDeConfiguracoes,
        private val catalogos: Catalogos,
        balanceamento: Balanceamento,
    ) : ViewModel() {
        private val regras = balanceamento.personalidade
        private val confiancas = ModeloDeConfianca(regras.confianca)
        private val emJogo = PersonalidadeEmJogo(regras)

        // Reiniciar não muda os apelidos: este contador refaz a leitura do exército
        private val versao = MutableStateFlow(0)

        /** O exército na tela, ou `null` enquanto carrega. */
        val estado: StateFlow<ExercitoNaTela?> =
            configuracoes.configuracoes
                .map { it.perfilAtivo }
                .distinctUntilChanged()
                .flatMapLatest { perfil ->
                    combine(exercito.apelidos(perfil), exercito.skins(perfil), versao) { apelidos, skins, _ ->
                        montar(perfil, apelidos, skins)
                    }
                }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(ESPERA_AO_SAIR_MS), initialValue = null)

        /** Dá ao personagem [id] o apelido [nome]; vazio, ele volta ao nome do elenco. */
        fun renomear(
            id: IdPersonagem,
            nome: String,
        ) {
            viewModelScope.launch { exercito.renomear(perfil(), id, nome) }
        }

        /** Veste os personagens [ids] com a [skin] (passo 56, RF-41): um só ou o exército inteiro. */
        fun vestir(
            ids: List<IdPersonagem>,
            skin: SkinDaPeca,
        ) {
            viewModelScope.launch { exercito.trocarSkin(perfil(), ids, skin) }
        }

        /** Zera a confiança e o XP do exército do perfil que joga (RF-45). */
        fun reiniciar() {
            viewModelScope.launch {
                exercito.reiniciar(perfil())
                versao.value++
            }
        }

        private suspend fun perfil(): Long = configuracoes.configuracoes.first().perfilAtivo

        private suspend fun montar(
            perfil: Long,
            apelidos: Map<IdPersonagem, String>,
            skins: Map<IdPersonagem, SkinDaPeca>,
        ): ExercitoNaTela {
            val salvo = partidas.exercito(perfil) ?: emJogo.exercitoNovo()
            // Fora da partida, todos no tabuleiro: a moral e a confiança efetiva de quem começa a próxima
            val vivas = IdPersonagem.TODOS.associateWith { PecaEmJogo(it.tipo, it.casaDeOrigem) }
            return ExercitoNaTela(
                moral = confiancas.moral(salvo.confianca, vivas).roundToInt(),
                historico = exercito.historico(perfil),
                fichas =
                    IdPersonagem.TODOS.map {
                        ficha(it, salvo, vivas, apelidos).copy(skin = skins[it] ?: SkinDaPeca.CLASSICA)
                    },
            )
        }

        private fun ficha(
            id: IdPersonagem,
            salvo: ExercitoSalvo,
            vivas: Map<IdPersonagem, PecaEmJogo>,
            apelidos: Map<IdPersonagem, String>,
        ): FichaNaTela {
            val personagem = catalogos.personagem(id)
            val temperamento = catalogos.temperamentoDe(personagem)
            val efetiva = confiancas.efetiva(salvo.confianca, id, vivas)
            val faixa = confiancas.faixa(efetiva)
            val humor = Humor.de(faixa, ameacada = false)
            val escada = regras.sabedoria
            val nivel = escada.nivelPara(salvo.xp.de(id))
            return FichaNaTela(
                id = id,
                nome = apelidos[id] ?: personagem.nome,
                nomeDoElenco = personagem.nome,
                sotaque = catalogos.sotaqueDe(personagem).nome,
                temperamento = temperamento.nome,
                tipo = id.tipo,
                rosto = Humor.modular(temperamento.expressaoBase, humor),
                humor = humor,
                confianca = efetiva.roundToInt(),
                faixa = faixa,
                nivel = nivel.nivel,
                niveis = escada.niveis.size,
                xp = salvo.xp.de(id),
                xpDoProximo = escada.niveis.getOrNull(nivel.nivel)?.xpMinimo,
            )
        }
    }
