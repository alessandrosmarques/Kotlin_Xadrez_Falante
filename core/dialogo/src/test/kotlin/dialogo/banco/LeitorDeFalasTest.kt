package io.github.alessandrosmarques.xadrezbruxo.dialogo.banco

import io.github.alessandrosmarques.xadrezbruxo.dominio.fala.SituacaoDaFala
import io.github.alessandrosmarques.xadrezbruxo.regras.Resultado
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import org.junit.jupiter.api.Test

/**
 * O esquema e a validação do banco de falas (passo 46). Critério do passo: um JSON com erro quebra
 * o CI com uma mensagem clara, que diz o arquivo, a fala e o que corrigir.
 */
class LeitorDeFalasTest {
    private val leitor =
        LeitorDeFalas(sotaques = setOf("gaucho", "mineiro"), temperamentos = setOf("valente", "medroso"))

    /** Uma fala em JSON. */
    private fun fala(
        id: String,
        situacao: String = id.split(".")[1],
        texto: String = "Frase de $id",
        extra: String = "",
    ) = """{ "id": "$id", "situacao": "$situacao", "texto": "$texto"$extra }"""

    /** Um arquivo válido: 3 falas de cada situação, mais as [extras]. */
    private fun arquivo(
        sotaque: String = "gaucho",
        idioma: String = "pt-BR",
        extras: List<String> = emptyList(),
        tirar: Set<String> = emptySet(),
    ): String {
        val falas =
            SituacaoDaFala.entries
                .flatMap { s -> (1..3).map { n -> "$sotaque.${s.codigo}.00$n" } }
                .filter { it !in tirar }
                .map { fala(it) } + extras
        return """{ "sotaque": "$sotaque", "idioma": "$idioma", "versao": 1, "falas": [ ${falas.joinToString(
            ",\n",
        )} ] }"""
    }

    private fun erros(vararg arquivos: Pair<String, String>): List<String> =
        (leitor.ler(arquivos.toMap()) as Resultado.Falha).erro

    @Test
    fun `deve ler um arquivo valido com todas as situacoes`() {
        val extra =
            fala(
                "gaucho.dica.004",
                texto = "Me bota em {destino}, tchê!",
                extra = """, "textoAudio": "Me bota lá, tchê!", "temperamentos": ["valente"]""",
            )

        val lido = leitor.ler(mapOf("pt-BR/gaucho.json" to arquivo(extras = listOf(extra))))

        val falas = lido.shouldBeInstanceOf<Resultado.Sucesso<List<FalasDoSotaque>>>().valor.single()
        falas.sotaque shouldBe "gaucho"
        falas.falas.size shouldBe SituacaoDaFala.entries.size * 3 + 1
        falas.falas.last() shouldBe
            Fala(
                "gaucho.dica.004",
                SituacaoDaFala.DICA,
                "Me bota em {destino}, tchê!",
                "Me bota lá, tchê!",
                setOf("valente"),
            )
    }

    @Test
    fun `deve apontar JSON fora do esquema com o nome do arquivo`() {
        val erro =
            erros(
                "pt-BR/gaucho.json" to
                    """{ "sotaque": "gaucho", "idioma": "pt-BR", "versao": 1,
                   "falas": [ { "id": "gaucho.dica.001", "situacao": "dica", "txto": "Bah" } ] }""",
            )

        erro.single().startsWith("pt-BR/gaucho.json: JSON fora do esquema") shouldBe true
    }

    @Test
    fun `deve exigir arquivo, idioma e sotaque coerentes e do catalogo`() {
        erros("pt-BR/gaucho.json" to arquivo(idioma = "pt-PT")) shouldContain
            "pt-BR/gaucho.json: idioma 'pt-PT' diferente da pasta 'pt-BR'"
        erros("pt-BR/gaucho.json" to arquivo(sotaque = "mineiro")) shouldContain
            "pt-BR/gaucho.json: sotaque 'mineiro' diferente do nome do arquivo"
        erros("pt-BR/baiano.json" to arquivo(sotaque = "baiano")) shouldContain
            "pt-BR/baiano.json: sotaque 'baiano' não existe no catálogo sotaques.json (ou está inativo)"
        erros("gaucho.json" to arquivo()) shouldContain
            "gaucho.json: o arquivo deve ficar em falas/<idioma>/<sotaque>.json"
    }

    @Test
    fun `deve exigir id no formato, coerente e unico`() {
        val ruins =
            listOf(
                fala("gaucho.dica.1", situacao = "dica"),
                fala("mineiro.dica.009", situacao = "dica"),
                fala("gaucho.xeque.009", situacao = "dica"),
                fala("gaucho.dica.001", texto = "Outra frase"),
            )

        val erro = erros("pt-BR/gaucho.json" to arquivo(extras = ruins))

        erro shouldContain
            "pt-BR/gaucho.json, gaucho.dica.1: id fora do formato <sotaque>.<situacao>.<nnn> (ex.: gaucho.dica.001)"
        erro shouldContain
            "pt-BR/gaucho.json, mineiro.dica.009: o id começa com 'mineiro', mas o arquivo é do sotaque 'gaucho'"
        erro shouldContain "pt-BR/gaucho.json, gaucho.xeque.009: o id diz 'xeque', mas a situação é 'dica'"
        erro shouldContain "id 'gaucho.dica.001' repetido no banco: cada fala tem um id só seu"
    }

    @Test
    fun `deve exigir 3 frases de cada situacao`() {
        val erro = erros("pt-BR/gaucho.json" to arquivo(tirar = setOf("gaucho.empate.002", "gaucho.empate.003")))

        erro shouldContainExactly listOf("pt-BR/gaucho.json: a situação 'empate' tem 1 frase(s); o mínimo é 3")
    }

    @Test
    fun `deve recusar situacao, variavel e temperamento desconhecidos`() {
        val ruins =
            listOf(
                fala("gaucho.bocejo.001", situacao = "bocejo"),
                fala("gaucho.dica.005", texto = "Vai pra {casa}!", extra = """, "textoAudio": "Vai lá!""""),
                fala("gaucho.dica.006", extra = """, "temperamentos": ["sonhador"]"""),
            )

        val erro = erros("pt-BR/gaucho.json" to arquivo(extras = ruins))

        erro.any {
            it.startsWith(
                "pt-BR/gaucho.json, gaucho.bocejo.001: situação 'bocejo' desconhecida; as conhecidas são dica, recusa",
            )
        } shouldBe
            true
        erro.any {
            it.startsWith("pt-BR/gaucho.json, gaucho.dica.005: variável {casa} desconhecida; as permitidas são {peca}")
        } shouldBe
            true
        erro shouldContain
            "pt-BR/gaucho.json, gaucho.dica.006: temperamento 'sonhador' não existe no catálogo " +
            "temperamentos.json (ou está inativo)"
    }

    @Test
    fun `deve exigir textoAudio sem variavel quando o texto tem variavel`() {
        val ruins =
            listOf(
                fala("gaucho.dica.007", texto = "Me bota em {destino}!"),
                fala(
                    "gaucho.dica.008",
                    texto = "Me bota em {destino}!!",
                    extra = """, "textoAudio": "Me bota em {destino}"""",
                ),
            )

        val erro = erros("pt-BR/gaucho.json" to arquivo(extras = ruins))

        erro shouldContain
            "pt-BR/gaucho.json, gaucho.dica.007: texto com variável precisa de textoAudio, " +
            "a versão sem variável que se grava"
        erro shouldContain "pt-BR/gaucho.json, gaucho.dica.008: textoAudio não pode ter variável"
    }

    @Test
    fun `deve recusar texto longo demais para o balao, vazio ou repetido`() {
        val longo = "Bah, tchê, " + "x".repeat(MAXIMO_DE_CARACTERES)
        val ruins =
            listOf(
                fala("gaucho.dica.009", texto = longo),
                fala("gaucho.dica.010", texto = " "),
                fala("gaucho.dica.011", texto = "Frase de gaucho.dica.001"),
            )

        val erro = erros("pt-BR/gaucho.json" to arquivo(extras = ruins))

        erro shouldContain
            "pt-BR/gaucho.json, gaucho.dica.009: texto longo demais para o balão (${longo.length} de 80 caracteres)"
        erro shouldContain "pt-BR/gaucho.json, gaucho.dica.010: texto vazio"
        erro shouldContain
            "pt-BR/gaucho.json: texto repetido em gaucho.dica.001, gaucho.dica.011: \"Frase de gaucho.dica.001\""
    }

    @Test
    fun `deve contar cada variavel com o tamanho de um nome no balao`() {
        // 60 fixos + 2 variáveis × 12 = 84 > 80
        val texto = "{peca} " + "a".repeat(58) + " {destino}"

        val erro =
            erros(
                "pt-BR/gaucho.json" to
                    arquivo(
                        extras = listOf(fala("gaucho.dica.012", texto = texto, extra = """, "textoAudio": "Vai!"""")),
                    ),
            )

        erro shouldContain "pt-BR/gaucho.json, gaucho.dica.012: texto longo demais para o balão (84 de 80 caracteres)"
    }
}
