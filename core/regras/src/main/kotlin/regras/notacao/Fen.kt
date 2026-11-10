package io.github.alessandrosmarques.xadrezbruxo.regras.notacao

import io.github.alessandrosmarques.xadrezbruxo.regras.Resultado
import io.github.alessandrosmarques.xadrezbruxo.regras.geracao.Ataques
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Casa
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.DireitosRoque
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.LADO
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.LARGURA_0X88
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Peca
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Posicao
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.TipoPeca
import io.github.alessandrosmarques.xadrezbruxo.regras.ouSenao

private val ESPACOS = Regex("\\s+")
private const val CAMPOS_COMPLETOS = 6
private const val CAMPOS_SEM_CONTADORES = 4
private const val SEM_VALOR = "-"

/** Posição de cada campo no FEN. */
private const val CAMPO_DISPOSICAO = 0
private const val CAMPO_VEZ = 1
private const val CAMPO_ROQUES = 2
private const val CAMPO_EN_PASSANT = 3
private const val CAMPO_MEIOS_LANCES = 4
private const val CAMPO_NUMERO_LANCE = 5

/** Máximo de peças e de peões de um exército (16 peças, 8 delas peões). */
private const val MAXIMO_PECAS = 16
private const val MAXIMO_PEOES = 8

/** Fileira (0 a 7) da casa de en passant quando as brancas jogam (o peão preto passou pela 6ª). */
private const val FILEIRA_EP_BRANCAS_JOGAM = 5

/** Fileira (0 a 7) da casa de en passant quando as pretas jogam (o peão branco passou pela 3ª). */
private const val FILEIRA_EP_PRETAS_JOGAM = 2

/**
 * Leitura e escrita de FEN (Forsyth–Edwards Notation), o formato de posição usado em testes,
 * partidas salvas e na conversa com o Stockfish.
 *
 * A leitura valida a estrutura e as regras que toda posição alcançável cumpre: um rei de cada
 * cor, nenhum peão na 1ª ou 8ª fileira, exércitos de no máximo 16 peças e 8 peões, direitos de
 * roque com rei e torre nas casas de origem, en passant vindo de um avanço duplo real e o lado
 * que não joga fora de xeque.
 */
object Fen {
    /**
     * Lê [texto] como FEN. Aceita 6 campos ou 4 (sem os contadores, que viram `0 1`) e espaços
     * extras entre eles.
     *
     * Cada etapa sai no primeiro erro (`ouSenao { return it }`), por isso os vários `return`:
     * aninhar um `when` por campo esconderia a ordem da leitura, que é a dos campos do FEN.
     */
    @Suppress("ReturnCount")
    fun ler(texto: String): Resultado<Posicao, ErroFen> {
        val campos = texto.trim().split(ESPACOS)
        if (campos.size != CAMPOS_COMPLETOS && campos.size != CAMPOS_SEM_CONTADORES) {
            return Resultado.Falha(ErroFen.QuantidadeDeCampos(if (texto.isBlank()) 0 else campos.size))
        }
        val pecas = lerDisposicao(campos[CAMPO_DISPOSICAO]).ouSenao { return it }
        validarExercitos(pecas)?.let { return Resultado.Falha(it) }
        val vez = lerVez(campos[CAMPO_VEZ]).ouSenao { return it }
        val roques = lerRoques(campos[CAMPO_ROQUES], pecas).ouSenao { return it }
        val enPassant = lerEnPassant(campos[CAMPO_EN_PASSANT], vez, pecas).ouSenao { return it }
        val meiosLances =
            lerContador(campos.getOrElse(CAMPO_MEIOS_LANCES) { "0" }, "meios-lances", minimo = 0).ouSenao { return it }
        val numeroLance =
            lerContador(
                campos.getOrElse(CAMPO_NUMERO_LANCE) { "1" },
                "número do lance",
                minimo = 1,
            ).ouSenao { return it }
        val posicao = Posicao.criar(pecas, vez, roques, enPassant, meiosLances, numeroLance)
        // Se quem não joga está em xeque, o lance anterior foi ilegal (FIDE 3.9.2)
        if (Ataques.emXeque(posicao, vez.oposta)) return Resultado.Falha(ErroFen.LadoQueNaoJogaEmXeque(vez.oposta))
        return Resultado.Sucesso(posicao)
    }

    /** FEN completo da [posicao], com os seis campos e os roques na ordem `KQkq`. */
    fun escrever(posicao: Posicao): String =
        listOf(
            disposicao(posicao),
            if (posicao.vez == Cor.BRANCA) "w" else "b",
            posicao.roques.fen,
            posicao.enPassant?.nome ?: SEM_VALOR,
            posicao.meiosLances.toString(),
            posicao.numeroLance.toString(),
        ).joinToString(" ")

    // O FEN descreve da 8ª fileira para a 1ª; casas vazias seguidas viram um número
    private fun disposicao(posicao: Posicao): String =
        (LADO - 1 downTo 0).joinToString("/") { fileira ->
            buildString {
                var vazias = 0
                for (coluna in 0 until LADO) {
                    val peca = posicao[Casa.de(coluna, fileira)]
                    if (peca == null) {
                        vazias++
                    } else {
                        if (vazias > 0) append(vazias)
                        vazias = 0
                        append(peca.simboloFen)
                    }
                }
                if (vazias > 0) append(vazias)
            }
        }

    private fun lerDisposicao(campo: String): Resultado<Map<Casa, Peca>, ErroFen> {
        val fileiras = campo.split('/')
        if (fileiras.size != LADO) return Resultado.Falha(ErroFen.QuantidadeDeFileiras(fileiras.size))
        val pecas = linkedMapOf<Casa, Peca>()
        fileiras.forEachIndexed { i, texto ->
            // A primeira fileira do texto é a 8ª do tabuleiro
            val fileira = LADO - 1 - i
            lerFileira(texto, fileira, pecas)?.let { return Resultado.Falha(it) }
        }
        return Resultado.Sucesso(pecas)
    }

    /** Põe em [pecas] as peças de uma fileira; devolve o erro, se houver. */
    private fun lerFileira(
        texto: String,
        fileira: Int,
        pecas: MutableMap<Casa, Peca>,
    ): ErroFen? {
        var coluna = 0
        for (simbolo in texto) {
            val vazias = simbolo.digitToIntOrNull()
            val peca = Peca.daLetraFen(simbolo)
            when {
                vazias != null && vazias in 1..LADO -> coluna += vazias
                peca != null && coluna < LADO -> pecas[Casa.de(coluna++, fileira)] = peca
                peca != null -> coluna++
                else -> return ErroFen.SimboloInvalido(simbolo, fileira + 1)
            }
        }
        return if (coluna == LADO) null else ErroFen.FileiraComCasasErradas(fileira + 1, coluna)
    }

    private fun validarExercitos(pecas: Map<Casa, Peca>): ErroFen? {
        for (cor in Cor.entries) {
            val doLado = pecas.values.filter { it.cor == cor }
            val reis = doLado.count { it.tipo == TipoPeca.REI }
            if (reis != 1) return ErroFen.QuantidadeDeReis(cor, reis)
            val peoes = doLado.count { it.tipo == TipoPeca.PEAO }
            if (doLado.size > MAXIMO_PECAS || peoes > MAXIMO_PEOES) {
                return ErroFen.ExercitoGrandeDemais(cor, doLado.size, peoes)
            }
        }
        // FIDE 3.7.5: o peão que chega à última fileira é trocado na hora
        val peaoNaPonta =
            pecas.entries.firstOrNull { (casa, peca) ->
                peca.tipo == TipoPeca.PEAO && (casa.fileira == 0 || casa.fileira == LADO - 1)
            }
        return peaoNaPonta?.let { ErroFen.PeaoNaUltimaFileira(it.key) }
    }

    private fun lerVez(campo: String): Resultado<Cor, ErroFen> =
        when (campo) {
            "w" -> Resultado.Sucesso(Cor.BRANCA)
            "b" -> Resultado.Sucesso(Cor.PRETA)
            else -> Resultado.Falha(ErroFen.VezInvalida(campo))
        }

    private fun lerRoques(
        campo: String,
        pecas: Map<Casa, Peca>,
    ): Resultado<DireitosRoque, ErroFen> {
        if (campo == SEM_VALOR) return Resultado.Sucesso(DireitosRoque.NENHUM)
        if (campo.isEmpty() || campo.any { it !in "KQkq" } || campo.toSet().size != campo.length) {
            return Resultado.Falha(ErroFen.RoquesInvalidos(campo))
        }
        // FIDE 3.8.2.1: o direito só existe com rei e torre nas casas de origem
        val semPecas =
            campo.firstOrNull { letra ->
                ORIGENS_DO_ROQUE.getValue(letra).any { (casa, peca) -> pecas[casa] != peca }
            }
        if (semPecas != null) return Resultado.Falha(ErroFen.RoqueSemReiOuTorre(semPecas))
        return Resultado.Sucesso(
            DireitosRoque(
                brancasCurto = 'K' in campo,
                brancasLongo = 'Q' in campo,
                pretasCurto = 'k' in campo,
                pretasLongo = 'q' in campo,
            ),
        )
    }

    private fun lerEnPassant(
        campo: String,
        vez: Cor,
        pecas: Map<Casa, Peca>,
    ): Resultado<Casa?, ErroFen> {
        if (campo == SEM_VALOR) return Resultado.Sucesso(null)
        val casa = Casa.doNome(campo)
        val fileiraEsperada = if (vez == Cor.BRANCA) FILEIRA_EP_BRANCAS_JOGAM else FILEIRA_EP_PRETAS_JOGAM
        if (casa == null || casa.fileira != fileiraEsperada) return Resultado.Falha(ErroFen.EnPassantInvalido(campo))
        // O peão de quem acabou de jogar passou por `casa`: está uma fileira à frente dela, e
        // a casa de onde saiu, uma fileira atrás, ficou vazia
        val sentidoDoPeao = if (vez == Cor.BRANCA) -LARGURA_0X88 else LARGURA_0X88
        val peao = casa.deslocar(sentidoDoPeao)
        val saida = casa.deslocar(-sentidoDoPeao)
        val avancoDuploReal =
            peao != null &&
                saida != null &&
                pecas[peao] == Peca(vez.oposta, TipoPeca.PEAO) &&
                pecas[casa] == null &&
                pecas[saida] == null
        return if (avancoDuploReal) Resultado.Sucesso(casa) else Resultado.Falha(ErroFen.EnPassantSemPeao(casa))
    }

    private fun lerContador(
        campo: String,
        nome: String,
        minimo: Int,
    ): Resultado<Int, ErroFen> {
        val valor = campo.toIntOrNull()
        return if (valor != null && valor >= minimo) {
            Resultado.Sucesso(valor)
        } else {
            Resultado.Falha(ErroFen.ContadorInvalido(nome, campo))
        }
    }

    /** Rei e torre que cada direito de roque exige nas casas de origem. */
    private val ORIGENS_DO_ROQUE: Map<Char, List<Pair<Casa, Peca>>> =
        mapOf(
            'K' to listOf(casa("e1") to Peca(Cor.BRANCA, TipoPeca.REI), casa("h1") to Peca(Cor.BRANCA, TipoPeca.TORRE)),
            'Q' to listOf(casa("e1") to Peca(Cor.BRANCA, TipoPeca.REI), casa("a1") to Peca(Cor.BRANCA, TipoPeca.TORRE)),
            'k' to listOf(casa("e8") to Peca(Cor.PRETA, TipoPeca.REI), casa("h8") to Peca(Cor.PRETA, TipoPeca.TORRE)),
            'q' to listOf(casa("e8") to Peca(Cor.PRETA, TipoPeca.REI), casa("a8") to Peca(Cor.PRETA, TipoPeca.TORRE)),
        )

    private fun casa(nome: String) = requireNotNull(Casa.doNome(nome)) { "casa fixa inválida: $nome" }
}
