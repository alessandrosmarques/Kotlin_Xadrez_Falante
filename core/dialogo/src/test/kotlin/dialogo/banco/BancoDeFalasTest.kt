package io.github.alessandrosmarques.xadrezbruxo.dialogo.banco

import io.github.alessandrosmarques.xadrezbruxo.personalidade.catalogo.CarregadorDeCatalogos
import io.github.alessandrosmarques.xadrezbruxo.regras.Resultado
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Assertions.fail
import org.junit.jupiter.api.Test
import java.io.File

/** Onde o banco fica no módulo (doc 06 §1); os testes rodam na pasta do módulo. */
private val PASTA_DAS_FALAS = File("src/main/assets/falas")

/**
 * O banco de falas do app passa no validador (passo 46). É este teste que quebra o CI quando um
 * JSON tem erro, com uma linha por problema.
 */
class BancoDeFalasTest {
    @Test
    fun `o banco de falas deve passar no validador`() {
        val catalogos = requireNotNull(CarregadorDeCatalogos.doRecurso().valorOuNull())
        val leitor =
            LeitorDeFalas(
                sotaques =
                    catalogos.sotaques
                        .filter { it.ativo }
                        .map { it.id }
                        .toSet(),
                temperamentos =
                    catalogos.temperamentos
                        .filter { it.ativo }
                        .map { it.id }
                        .toSet(),
            )
        val arquivos =
            PASTA_DAS_FALAS
                .walkTopDown()
                .filter { it.isFile && it.extension == "json" }
                .associate { it.relativeTo(PASTA_DAS_FALAS).invariantSeparatorsPath to it.readText(Charsets.UTF_8) }

        val lido = leitor.ler(arquivos)

        if (lido is Resultado.Falha) {
            fail<Unit>("Banco de falas com ${lido.erro.size} problema(s):\n" + lido.erro.joinToString("\n") { "- $it" })
        }
    }
}
