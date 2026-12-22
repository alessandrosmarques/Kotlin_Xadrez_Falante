package io.github.alessandrosmarques.xadrezbruxo.dialogo.selecao

import io.github.alessandrosmarques.xadrezbruxo.dialogo.banco.FalasDoSotaque
import io.github.alessandrosmarques.xadrezbruxo.dialogo.banco.LeitorDeFalas
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.FrequenciaDeFalas
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.MemoriaDeFalas
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.PedidoDeFala
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.SituacaoDaFala
import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.ValorDaVariavel
import io.github.alessandrosmarques.xadrezbruxo.personalidade.catalogo.CarregadorDeCatalogos
import io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade.IdPersonagem
import io.github.alessandrosmarques.xadrezbruxo.regras.Resultado
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Casa
import io.kotest.matchers.doubles.plusOrMinus
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldStartWith
import org.junit.jupiter.api.Test
import java.io.File

/**
 * A seleção da fala (passo 48) com o banco pt-BR de verdade. Critério do passo: os testes cobrem a
 * prioridade, a anti-repetição e o preenchimento das variáveis.
 */
class SeletorDeFalasTest {
    private val catalogos = requireNotNull(CarregadorDeCatalogos.doRecurso().valorOuNull())
    private val banco: List<FalasDoSotaque> =
        File("src/main/assets/falas")
            .walkTopDown()
            .filter { it.isFile && it.extension == "json" }
            .associate { it.relativeTo(File("src/main/assets/falas")).invariantSeparatorsPath to it.readText() }
            .let { arquivos ->
                val leitor =
                    LeitorDeFalas(
                        catalogos.sotaques.map { it.id }.toSet(),
                        catalogos.temperamentos.map { it.id }.toSet(),
                    )
                (leitor.ler(arquivos) as Resultado.Sucesso).valor
            }
    private val leitura = LeituraDeCasas.deJson(File("src/main/assets/leitura/pt-BR.json").readText())
    private val seletor = SeletorDeFalas(banco, catalogos, leitura)

    private fun id(codigo: String): IdPersonagem = requireNotNull(IdPersonagem.doCodigo(codigo))

    private fun casa(nome: String): Casa = requireNotNull(Casa.doNome(nome))

    // Peão de e2: mineiro e medroso. Rei: arcaico e nervoso-cauteloso.
    private val zezinho = id("peao-e2")
    private val tiburcio = id("rei-e1")

    private fun pedido(
        situacao: SituacaoDaFala,
        quem: IdPersonagem = zezinho,
        ply: Int = 10,
        semente: Long = 7L,
        variaveis: Map<String, ValorDaVariavel> = emptyMap(),
    ) = PedidoDeFala(situacao, quem, semente, ply, variaveis)

    @Test
    fun `deve calar as situacoes abaixo da prioridade da frequencia`() {
        val muita = SituacaoDaFala.entries.filter { seletor.selecionar(pedido(it), FrequenciaDeFalas.MUITA) != null }
        val normal = SituacaoDaFala.entries.filter { seletor.selecionar(pedido(it), FrequenciaDeFalas.NORMAL) != null }
        val pouca = SituacaoDaFala.entries.filter { seletor.selecionar(pedido(it), FrequenciaDeFalas.POUCA) != null }

        muita shouldBe SituacaoDaFala.entries
        normal.toSet() shouldBe
            setOf(
                SituacaoDaFala.RECUSA,
                SituacaoDaFala.ALERTA_AMEACA,
                SituacaoDaFala.TATICA,
                SituacaoDaFala.DICA,
                SituacaoDaFala.RECLAMACAO,
                // O comentário do lance calmo sai já na frequência normal (02/12/2026)
                SituacaoDaFala.LANCE,
            )
        pouca.toSet() shouldBe setOf(SituacaoDaFala.RECUSA, SituacaoDaFala.ALERTA_AMEACA, SituacaoDaFala.TATICA)
    }

    @Test
    fun `deve por a recusa na frente de alerta, dica, reclamacao e comentario`() {
        val prioridades =
            listOf(
                SituacaoDaFala.RECUSA,
                SituacaoDaFala.TATICA,
                SituacaoDaFala.DICA,
                SituacaoDaFala.RECLAMACAO,
                SituacaoDaFala.XEQUE,
            )

        prioridades.map { requireNotNull(seletor.selecionar(pedido(it), FrequenciaDeFalas.MUITA)).prioridade } shouldBe
            listOf(5, 4, 3, 2, 1)
    }

    @Test
    fun `deve preferir as falas do temperamento de quem fala e nunca usar as de outro`() {
        val recusasDoPeaoE2 =
            (0 until 2_000).map {
                requireNotNull(seletor.selecionar(pedido(SituacaoDaFala.RECUSA, ply = it), FrequenciaDeFalas.MUITA)).id
            }
        val recusasDoTiburcio =
            (0 until 500).map {
                requireNotNull(
                    seletor.selecionar(pedido(SituacaoDaFala.RECUSA, tiburcio, ply = it), FrequenciaDeFalas.MUITA),
                ).id
            }

        // A do medroso pesa 3 contra 1 de cada uma das 3 gerais: metade das vezes
        (recusasDoPeaoE2.count { it == "mineiro.recusa.004" } / 2_000.0) shouldBe (0.5 plusOrMinus 0.04)
        recusasDoPeaoE2.toSet().size shouldBe 4
        // O rei diz as 3 gerais do arcaico e a do temperamento dele (004), nunca as dos outros nobres
        recusasDoTiburcio.toSet() shouldBe
            setOf("arcaico.recusa.001", "arcaico.recusa.002", "arcaico.recusa.003", "arcaico.recusa.004")
    }

    @Test
    fun `nao deve repetir as 3 ultimas falas do personagem`() {
        var memoria = MemoriaDeFalas()
        val ditas =
            (0 until 40).map { ply ->
                val fala =
                    requireNotNull(
                        seletor.selecionar(pedido(SituacaoDaFala.RECUSA, ply = ply), FrequenciaDeFalas.MUITA, memoria),
                    )
                memoria = memoria.lembrar(zezinho, fala.id)
                fala.id
            }

        // O peão de e2 tem 4 recusas: cada uma só volta depois das outras 3
        ditas.windowed(4).forEach { janela -> janela.toSet().size shouldBe 4 }
        memoria.recentes(zezinho).size shouldBe 3
        // Com 3 recusas só, o Tibúrcio não repete a última, mesmo tendo dito todas
        val doTiburcio =
            memoria
                .lembrar(
                    tiburcio,
                    "mineiro.recusa.001",
                ).lembrar(tiburcio, "mineiro.recusa.002")
                .lembrar(tiburcio, "mineiro.recusa.003")
        (0 until 50).forEach { ply ->
            seletor
                .selecionar(
                    pedido(SituacaoDaFala.RECUSA, tiburcio, ply = ply),
                    FrequenciaDeFalas.MUITA,
                    doTiburcio,
                )?.id shouldNotBe
                "mineiro.recusa.003"
        }
    }

    @Test
    fun `deve dar a mesma fala para o mesmo pedido e variar com o lance`() {
        val primeira =
            (0 until 30).map {
                seletor.selecionar(pedido(SituacaoDaFala.XEQUE, ply = it), FrequenciaDeFalas.MUITA)?.id
            }
        val segunda =
            (0 until 30).map {
                seletor.selecionar(pedido(SituacaoDaFala.XEQUE, ply = it), FrequenciaDeFalas.MUITA)?.id
            }

        segunda shouldBe primeira
        primeira.toSet().size shouldBe 3
    }

    @Test
    fun `deve preencher as variaveis com a casa por extenso`() {
        val variaveis =
            mapOf(
                "destino" to ValorDaVariavel.NaCasa(casa("e4")),
                "nova_peca" to ValorDaVariavel.Texto("dama"),
                "nivel" to ValorDaVariavel.Texto("3"),
            )
        val dicas =
            (0 until 200)
                .mapNotNull {
                    seletor.selecionar(
                        pedido(SituacaoDaFala.DICA, ply = it, variaveis = variaveis),
                        FrequenciaDeFalas.MUITA,
                    )
                }.associateBy { it.id }

        val dica = dicas.getValue("mineiro.dica.001")
        dica.texto shouldBe "Uai, sô, me põe em é quatro que é bão demais!"
        dica.textoDoAudio shouldBe "Uai, sô, me põe ali que é bão demais!"
        leitura.ler(casa("a1")) shouldBe "á um"
        leitura.ler(casa("h8")) shouldBe "agá oito"
        seletor
            .selecionar(pedido(SituacaoDaFala.PROMOCAO, ply = 1, variaveis = variaveis), FrequenciaDeFalas.MUITA)
            .shouldNotBeNull()
            .texto
            .contains("{") shouldBe false
    }

    @Test
    fun `deve usar o textoAudio quando falta o valor de uma variavel`() {
        val dicas =
            (0 until 200)
                .mapNotNull { seletor.selecionar(pedido(SituacaoDaFala.DICA, ply = it), FrequenciaDeFalas.MUITA) }
                .associateBy { it.id }

        dicas.getValue("mineiro.dica.001").texto shouldBe "Uai, sô, me põe ali que é bão demais!"
        dicas.values.forEach { it.texto.contains("{") shouldBe false }
    }

    @Test
    fun `deve falar no sotaque de quem fala`() {
        val galopante = seletor.selecionar(pedido(SituacaoDaFala.XEQUE, id("cavalo-g1")), FrequenciaDeFalas.MUITA)
        val peaoD2 = seletor.selecionar(pedido(SituacaoDaFala.XEQUE, id("peao-d2")), FrequenciaDeFalas.MUITA)

        galopante.shouldNotBeNull().id shouldStartWith "arcaico.xeque."
        peaoD2.shouldNotBeNull().id shouldStartWith "gaucho.xeque."
        SeletorDeFalas(
            emptyList(),
            catalogos,
            leitura,
        ).selecionar(pedido(SituacaoDaFala.XEQUE), FrequenciaDeFalas.MUITA).shouldBeNull()
    }

    @Test
    fun `as falas para gravar sao as mesmas que tem a voz padrao, peca por peca`() {
        // A voz padrão é gerada pela mesma regra (gerar_vozes_neurais.py): os ids batem com os .ogg
        IdPersonagem.TODOS.forEach { quem ->
            val comVoz =
                File("src/main/assets/audio/pt-BR/${quem.codigo}")
                    .listFiles()
                    .orEmpty()
                    .map { it.name.removeSuffix(".ogg") }
                    .toSet()
            seletor.falasDaPeca(quem).map { it.id }.toSet() shouldBe comVoz
        }
        seletor.falasDaPeca(id("peao-a2")).size shouldBe 42
        seletor.falasDaPeca(tiburcio).size shouldBe 46
    }

    @Test
    fun `a fala para gravar e lida sem variavel e a promocao fica so com os peoes`() {
        val doRei = seletor.falasDaPeca(tiburcio)
        doRei.none { it.situacao == SituacaoDaFala.PROMOCAO } shouldBe true
        doRei.none { '{' in it.texto } shouldBe true
        seletor.falasDaPeca(zezinho).any { it.situacao == SituacaoDaFala.PROMOCAO } shouldBe true
    }
}
