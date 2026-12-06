package io.github.alessandrosmarques.xadrezbruxo.personalidade.catalogo

import io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade.IdPersonagem
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.types.shouldBeInstanceOf
import org.junit.jupiter.api.Test

/**
 * Catálogos de sotaque e temperamento e o elenco (passo 37, ADR-008): o conteúdo do doc 05 §1.1 e
 * §1.2 e, critério do passo, um id de sotaque ou temperamento inexistente quebrando a carga.
 */
class CarregadorDeCatalogosTest {
    private fun texto(arquivo: String): String =
        requireNotNull(CarregadorDeCatalogos::class.java.getResource("$PASTA_DOS_CATALOGOS/$arquivo")).readText()

    private val sotaques = texto("sotaques.json")
    private val temperamentos = texto("temperamentos.json")
    private val elenco = texto("elenco.json")

    private fun catalogos() = requireNotNull(CarregadorDeCatalogos.doRecurso().valorOuNull())

    /** Lê os três arquivos com uma troca de texto em um deles. */
    private fun lerComTroca(
        arquivo: String,
        de: String,
        para: String,
    ): ErroCatalogo? {
        fun trocado(texto: String) = texto.replace(de, para).also { check(it != texto) { "troca sem efeito: $de" } }
        return when (arquivo) {
            "sotaques" -> CarregadorDeCatalogos.ler(trocado(sotaques), temperamentos, elenco)
            "temperamentos" -> CarregadorDeCatalogos.ler(sotaques, trocado(temperamentos), elenco)
            else -> CarregadorDeCatalogos.ler(sotaques, temperamentos, trocado(elenco))
        }.erroOuNull()
    }

    @Test
    fun `deve carregar o elenco aprovado no doc 05`() {
        val catalogos = catalogos()
        val rei = catalogos.personagem(IdPersonagem.TODOS.first())

        catalogos.sotaques.size shouldBe 8
        catalogos.temperamentos.size shouldBe 16
        catalogos.elenco.map { it.id } shouldBe IdPersonagem.TODOS
        rei.nome shouldBe "Rei"
        catalogos.sotaqueDe(rei).nome shouldBe "Arcaico"
        catalogos.temperamentoDe(rei).expressaoBase.sobrancelha shouldBe "preocupado"
    }

    @Test
    fun `deve ter a distribuicao de sotaques do doc 05 e um temperamento por personagem`() {
        val catalogos = catalogos()

        catalogos.elenco.groupingBy { it.sotaqueId }.eachCount() shouldBe
            mapOf(
                // Rei, Dama, Torres, Bispos e Cavalos falam o português culto e arcaico (06/12/2026)
                "arcaico" to 8,
                "caipira" to 2,
                "nordestino" to 1,
                "carioca" to 1,
                "gaucho" to 1,
                "mineiro" to 1,
                "italiano" to 1,
                "ingles" to 1,
            )
        catalogos.elenco.map { it.temperamentoId }.toSet() shouldBe catalogos.temperamentos.map { it.id }.toSet()
    }

    @Test
    fun `deve ler a voz dos estrangeiros e o ajuste de tom e velocidade`() {
        val sotaques = catalogos().sotaques.associateBy { it.id }

        sotaques.getValue("italiano").voz.locale shouldBe "it-IT"
        sotaques.getValue("nordestino").voz shouldBe VozDoSotaque(Ajuste.MAIOR, Ajuste.MAIOR, null)
        sotaques.getValue("gaucho").voz.velocidade shouldBe Ajuste.MENOR
    }

    /** Critério do passo 37: id de sotaque inexistente quebra a carga, com o personagem na mensagem. */
    @Test
    fun `deve recusar personagem com sotaque inexistente`() {
        val erro =
            lerComTroca(
                "elenco",
                "\"sotaque_id\": \"mineiro\", \"temperamento_id\": \"medroso\"",
                "\"sotaque_id\": \"baiano\", \"temperamento_id\": \"medroso\"",
            )

        erro shouldBe ErroCatalogo.ReferenciaInexistente("peao-e2", "sotaque_id", "baiano")
        erro?.mensagem.orEmpty() shouldContain "peao-e2"
    }

    /** Critério do passo 37: id de temperamento inexistente quebra a carga. */
    @Test
    fun `deve recusar personagem com temperamento inexistente`() {
        val erro = lerComTroca("elenco", "\"temperamento_id\": \"preguicoso\"", "\"temperamento_id\": \"sonolento\"")

        erro shouldBe ErroCatalogo.ReferenciaInexistente("peao-h2", "temperamento_id", "sonolento")
    }

    @Test
    fun `deve recusar personagem que aponta para um sotaque aposentado`() {
        val erro =
            lerComTroca(
                "sotaques",
                "\"id\": \"gaucho\", \"nome\": \"Gaúcho\"",
                "\"id\": \"gaucho\", \"ativo\": false, \"nome\": \"Gaúcho\"",
            )

        erro.shouldBeInstanceOf<ErroCatalogo.ReferenciaInexistente>()
        erro.campo shouldBe "sotaque_id"
        erro.id shouldBe "gaucho"
    }

    @Test
    fun `deve recusar elenco com personagem faltando, repetido ou desconhecido`() {
        val semPeaoA2 = elenco.lines().filterNot { "\"peao-a2\"" in it }.joinToString("\n")
        val faltando = CarregadorDeCatalogos.ler(sotaques, temperamentos, semPeaoA2).erroOuNull()
        val repetido = lerComTroca("elenco", "\"id\": \"peao-b2\"", "\"id\": \"peao-a2\"")
        val desconhecido = lerComTroca("elenco", "\"id\": \"peao-b2\"", "\"id\": \"peao-b3\"")

        faltando?.mensagem.orEmpty() shouldContain "faltam personagens: [peao-a2]"
        repetido?.mensagem.orEmpty() shouldContain "personagem repetido"
        desconhecido?.mensagem.orEmpty() shouldContain "id de personagem desconhecido: 'peao-b3'"
    }

    @Test
    fun `deve recusar ids e codigos fora do formato`() {
        val casos =
            listOf(
                lerComTroca("sotaques", "\"id\": \"carioca\"", "\"id\": \"Carioca\"") to "kebab-case",
                lerComTroca("temperamentos", "\"id\": \"otimista\"", "\"id\": \"agitado\"") to "id repetido",
                lerComTroca("temperamentos", "\"boca\": \"torto\"", "\"boca\": \"bigode\"") to "expressao_base.boca",
                lerComTroca("sotaques", "\"tom\": \"maior\"", "\"tom\": \"agudo\"") to "voz.tom",
                lerComTroca("sotaques", "\"locale\": \"it-IT\"", "\"locale\": \"italiano\"") to "voz.locale",
                lerComTroca("elenco", "\"nome\": \"Dama\"", "\"nome\": \" \"") to "precisa de um nome",
            )

        casos.forEach { (erro, trecho) ->
            erro.shouldBeInstanceOf<ErroCatalogo.Invalido>()
            erro.mensagem shouldContain trecho
        }
    }

    @Test
    fun `deve recusar campo desconhecido e JSON quebrado`() {
        lerComTroca("sotaques", "\"marca\": \"gírias do Rio\"", "\"sotaque\": \"gírias do Rio\"")
            .shouldBeInstanceOf<ErroCatalogo.JsonInvalido>()
        CarregadorDeCatalogos
            .ler(
                "{",
                temperamentos,
                elenco,
            ).erroOuNull()
            .shouldBeInstanceOf<ErroCatalogo.JsonInvalido>()
    }
}
