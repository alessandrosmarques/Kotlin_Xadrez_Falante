package io.github.alessandrosmarques.xadrezbruxo.regras.notacao

import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Casa
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor

/**
 * Por que um FEN foi recusado. Cada caso traz o trecho problemático e uma [mensagem] para quem
 * vai corrigir o FEN (desenvolvedor ou arquivo de dados), não para o jogador.
 */
sealed interface ErroFen {
    /** Explicação em português, com o valor que causou o erro. */
    val mensagem: String

    /** O FEN não tem 6 campos (ou 4, sem os contadores). */
    data class QuantidadeDeCampos(val quantidade: Int) : ErroFen {
        override val mensagem = "o FEN tem $quantidade campo(s); esperados 6 (ou 4, sem os contadores)"
    }

    /** A disposição das peças não tem 8 fileiras separadas por `/`. */
    data class QuantidadeDeFileiras(val quantidade: Int) : ErroFen {
        override val mensagem = "a disposição tem $quantidade fileira(s); esperadas 8"
    }

    /** A [fileira] (de 1 a 8) não soma 8 casas. */
    data class FileiraComCasasErradas(
        val fileira: Int,
        val casas: Int,
    ) : ErroFen {
        override val mensagem = "a fileira $fileira tem $casas casa(s); esperadas 8"
    }

    /** [simbolo] não é peça nem número de casas vazias (1 a 8). */
    data class SimboloInvalido(
        val simbolo: Char,
        val fileira: Int,
    ) : ErroFen {
        override val mensagem = "símbolo '$simbolo' inválido na fileira $fileira (use KQRBNPkqrbnp ou 1 a 8)"
    }

    /** A vez não é `w` nem `b`. */
    data class VezInvalida(val valor: String) : ErroFen {
        override val mensagem = "vez '$valor' inválida (use w ou b)"
    }

    /** O campo de roque não é `-` nem uma combinação sem repetição de `KQkq`. */
    data class RoquesInvalidos(val valor: String) : ErroFen {
        override val mensagem = "roques '$valor' inválidos (use combinação de KQkq sem repetir, ou -)"
    }

    /** Há direito de roque [direito], mas o rei ou a torre não está na casa de origem. */
    data class RoqueSemReiOuTorre(val direito: Char) : ErroFen {
        override val mensagem = "direito de roque '$direito' sem o rei ou a torre na casa de origem"
    }

    /** A casa de en passant não é uma casa, ou não está na fileira certa para a vez. */
    data class EnPassantInvalido(val valor: String) : ErroFen {
        override val mensagem =
            "en passant '$valor' inválido (casa da 6ª fileira se as brancas jogam, da 3ª se as pretas)"
    }

    /** A casa de en passant [casa] não vem de um avanço duplo: falta o peão ou a passagem não está livre. */
    data class EnPassantSemPeao(val casa: Casa) : ErroFen {
        override val mensagem = "en passant em $casa sem peão que tenha acabado de avançar duas casas"
    }

    /** Um contador ([campo]) não é número inteiro na faixa permitida. */
    data class ContadorInvalido(
        val campo: String,
        val valor: String,
    ) : ErroFen {
        override val mensagem = "$campo '$valor' inválido"
    }

    /** [cor] não tem exatamente um rei. */
    data class QuantidadeDeReis(
        val cor: Cor,
        val quantidade: Int,
    ) : ErroFen {
        override val mensagem = "${nomeDo(cor)} têm $quantidade rei(s); esperado 1"
    }

    /** Peão na 1ª ou na 8ª fileira, onde ele nunca pode estar (FIDE 3.7.5). */
    data class PeaoNaUltimaFileira(val casa: Casa) : ErroFen {
        override val mensagem = "peão em $casa: peão nunca fica na 1ª nem na 8ª fileira"
    }

    /** O rei de [cor], que não tem a vez, está em xeque: a posição não pode surgir numa partida. */
    data class LadoQueNaoJogaEmXeque(val cor: Cor) : ErroFen {
        override val mensagem = "o rei d${nomeDo(cor)} está em xeque, mas a vez é do adversário"
    }

    /** [cor] tem mais peças ou peões do que um exército pode ter. */
    data class ExercitoGrandeDemais(
        val cor: Cor,
        val pecas: Int,
        val peoes: Int,
    ) : ErroFen {
        override val mensagem = "${nomeDo(cor)} têm $pecas peças e $peoes peões; máximo 16 peças e 8 peões"
    }
}

private fun nomeDo(cor: Cor) = if (cor == Cor.BRANCA) "as brancas" else "as pretas"
