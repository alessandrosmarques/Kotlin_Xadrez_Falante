package io.github.alessandrosmarques.xadrezbruxo.dialogo.selecao

import io.github.alessandrosmarques.xadrezbruxo.dialogo.banco.Fala
import io.github.alessandrosmarques.xadrezbruxo.dialogo.banco.FalasDoSotaque
import io.github.alessandrosmarques.xadrezbruxo.dialogo.banco.VariaveisDaFala
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.FalaEscolhida
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.FalaParaGravar
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.Falas
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.FrequenciaDeFalas
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.MemoriaDeFalas
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.PedidoDeFala
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.SituacaoDaFala
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.ValorDaVariavel
import io.github.alessandrosmarques.xadrezbruxo.personalidade.catalogo.Catalogos
import io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade.IdPersonagem
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Casa
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.TipoPeca
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.random.Random

/**
 * Como as casas são ditas num idioma (`assets/leitura/<idioma>.json`).
 *
 * @property colunas de a a h; [fileiras] de 1 a 8.
 */
data class LeituraDeCasas(
    val colunas: List<String>,
    val fileiras: List<String>,
) {
    init {
        require(colunas.size == LADO && fileiras.size == LADO) { "a leitura precisa de 8 colunas e 8 fileiras" }
    }

    /** A [casa] por extenso: `e4` → "é quatro". */
    fun ler(casa: Casa): String = "${colunas[casa.coluna]} ${fileiras[casa.fileira]}"

    /** A leitura de um arquivo `assets/leitura/<idioma>.json`. */
    companion object {
        private const val LADO = 8
        private val json = Json { ignoreUnknownKeys = true }

        /** Lê o [texto] do arquivo; erro de formato é bug do app, não do jogador. */
        fun deJson(texto: String): LeituraDeCasas =
            json.decodeFromString<LeituraJson>(texto).let { LeituraDeCasas(it.colunas, it.fileiras) }
    }
}

@Serializable
private data class LeituraJson(
    val colunas: List<String>,
    val fileiras: List<String>,
)

/** Peso das falas do temperamento de quem fala no sorteio, contra 1 das gerais do sotaque. */
private const val PESO_DO_TEMPERAMENTO = 3

/**
 * Escolhe a fala (passo 48, doc 06 §1).
 *
 * 1. **Frequência:** a situação abaixo da prioridade mínima não fala.
 * 2. **Candidatas:** as falas da situação no sotaque de quem fala. As do temperamento dele pesam
 *    [PESO_DO_TEMPERAMENTO] vezes; as gerais (sem temperamento) ficam de reserva; as de outros
 *    temperamentos ficam de fora.
 * 3. **Sem repetir:** saem as últimas `FALAS_SEM_REPETIR` (3) do personagem; se não sobrar nenhuma,
 *    só a última sai.
 * 4. **Sorteio determinístico** pela semente da partida, pelo lance, por quem fala e pela
 *    situação: o mesmo pedido dá a mesma fala, também ao desfazer e refazer.
 * 5. **Variáveis:** preenchidas, com as casas por extenso.
 *
 * @param banco as falas de cada sotaque, pelo id do sotaque.
 */
class SeletorDeFalas(
    banco: List<FalasDoSotaque>,
    private val catalogos: Catalogos,
    private val leitura: LeituraDeCasas,
) : Falas {
    private val porSotaque = banco.associateBy { it.sotaque }

    /** A fala do [pedido], ou `null` se a [frequencia] cala a situação ou o sotaque não tem falas dela. */
    override fun selecionar(
        pedido: PedidoDeFala,
        frequencia: FrequenciaDeFalas,
        memoria: MemoriaDeFalas,
    ): FalaEscolhida? {
        if (pedido.situacao.prioridade < frequencia.prioridadeMinima) return null
        val personagem = catalogos.personagem(pedido.quem)
        val temperamento = personagem.temperamentoId
        val daSituacao =
            porSotaque[personagem.sotaqueId]
                ?.falas
                .orEmpty()
                .filter { it.situacao == pedido.situacao }
                .filter { it.temperamentos.isEmpty() || temperamento in it.temperamentos }
        if (daSituacao.isEmpty()) return null
        val recentes = memoria.recentes(pedido.quem)
        val candidatas =
            daSituacao
                .filter { it.id !in recentes }
                .ifEmpty { daSituacao.filter { it.id != recentes.firstOrNull() } }
                .ifEmpty { daSituacao }
        val fala = sortear(candidatas, temperamento, pedido)
        return preencher(fala, pedido.variaveis)
    }

    /**
     * As falas que [quem] pode dizer, para gravar com a voz do jogador (ADR-012): as mesmas que o
     * sorteio considera (gerais do sotaque e as do temperamento), e a promoção só para o peão. É a
     * regra de `falas_da_peca` em `ferramentas/voz/gerar_vozes_neurais.py`, que gera a voz padrão.
     */
    override fun falasDaPeca(quem: IdPersonagem): List<FalaParaGravar> {
        val personagem = catalogos.personagem(quem)
        val temperamento = personagem.temperamentoId
        return porSotaque[personagem.sotaqueId]
            ?.falas
            .orEmpty()
            .filter { it.temperamentos.isEmpty() || temperamento in it.temperamentos }
            .filter { it.situacao != SituacaoDaFala.PROMOCAO || quem.tipo == TipoPeca.PEAO }
            .map { FalaParaGravar(it.id, it.situacao, it.textoAudio ?: it.texto) }
    }

    private fun sortear(
        candidatas: List<Fala>,
        temperamento: String,
        pedido: PedidoDeFala,
    ): Fala {
        val pesos = candidatas.map { if (temperamento in it.temperamentos) PESO_DO_TEMPERAMENTO else 1 }
        // Mesma ideia da recusa (doc 05 §2.5): a semente da partida misturada com o lance e com quem fala
        val semente =
            pedido.semente xor pedido.ply.toLong() xor
                (
                    pedido.quem.codigo
                        .hashCode()
                        .toLong() shl SLOT_DE_QUEM
                ) xor
                (pedido.situacao.ordinal.toLong() shl SLOT_DA_SITUACAO)
        var resto = Random(semente).nextInt(pesos.sum())
        candidatas.forEachIndexed { i, fala ->
            resto -= pesos[i]
            if (resto < 0) return fala
        }
        return candidatas.last()
    }

    private fun preencher(
        fala: Fala,
        variaveis: Map<String, ValorDaVariavel>,
    ): FalaEscolhida {
        val usadas = VariaveisDaFala.doTexto(fala.texto)
        val audio = fala.textoAudio ?: fala.texto
        // Falta valor para alguma variável: a versão sem variável diz o mesmo sem buraco no texto
        if (usadas.any { it !in variaveis }) return FalaEscolhida(fala.id, fala.situacao, audio, audio)
        val texto =
            usadas.distinct().fold(fala.texto) { atual, nome ->
                atual.replace("{$nome}", textoDe(variaveis.getValue(nome)))
            }
        return FalaEscolhida(fala.id, fala.situacao, texto, audio)
    }

    private fun textoDe(valor: ValorDaVariavel): String =
        when (valor) {
            is ValorDaVariavel.Texto -> valor.texto
            is ValorDaVariavel.NaCasa -> leitura.ler(valor.casa)
        }

    private companion object {
        /** Deslocamentos para quem fala e a situação não se anularem com o lance no xor. */
        const val SLOT_DE_QUEM = 16
        const val SLOT_DA_SITUACAO = 48
    }
}
