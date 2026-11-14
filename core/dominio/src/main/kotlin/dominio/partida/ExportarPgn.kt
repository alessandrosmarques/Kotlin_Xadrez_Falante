package io.github.alessandrosmarques.xadrezbruxo.dominio.partida

import io.github.alessandrosmarques.xadrezbruxo.regras.notacao.PartidaPgn
import io.github.alessandrosmarques.xadrezbruxo.regras.notacao.Pgn
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** Formato de data do PGN (`2026.11.12`). */
private val DATA_PGN = DateTimeFormatter.ofPattern("yyyy.MM.dd")

private const val MS_POR_SEGUNDO = 1_000L

/**
 * Textos dos cabeçalhos que dependem do idioma do app; vêm do `strings.xml` de quem chama, para
 * o domínio não ter texto fixo (regra 4 do CLAUDE.md).
 *
 * @property evento cabeçalho `Event` ("Partida local").
 * @property local cabeçalho `Site` (o nome do app).
 * @property brancas cabeçalho `White`; no modo local, o nome do lado.
 * @property pretas cabeçalho `Black`.
 */
data class NomesDoPgn(
    val evento: String,
    val local: String,
    val brancas: String,
    val pretas: String,
)

/**
 * Converte partidas gravadas em PGN (RF-08), o formato que os programas de xadrez abrem. Os lances
 * vão em SAN em inglês, como o padrão exige ([Pgn]); a partida é refeita por [RetomarPartida], então
 * só sai PGN de registro válido.
 *
 * Cabeçalhos: os sete obrigatórios, mais `TimeControl` (PGN 9.6: `300+3` ou `-`) e `Termination`
 * (PGN 9.8: `normal`, `time forfeit` ou `unterminated` para partida sem fim).
 */
class ExportarPgn(private val retomarPartida: RetomarPartida = RetomarPartida()) {
    /** PGN de uma partida, ou `null` se o registro estiver corrompido. */
    operator fun invoke(
        partida: PartidaSalva,
        data: LocalDate?,
        nomes: NomesDoPgn,
    ): String? = paraPgn(partida, data, nomes)?.let(Pgn::escrever)

    /** Várias partidas num arquivo só, na ordem dada; as corrompidas ficam de fora. */
    operator fun invoke(
        partidas: List<Pair<PartidaSalva, LocalDate?>>,
        nomes: NomesDoPgn,
    ): String = Pgn.escrever(partidas.mapNotNull { (partida, data) -> paraPgn(partida, data, nomes) })

    private fun paraPgn(
        partida: PartidaSalva,
        data: LocalDate?,
        nomes: NomesDoPgn,
    ): PartidaPgn? {
        val estado = retomarPartida(partida).valorOuNull() ?: return null
        val resultado = estado.resultado
        val cabecalhos =
            linkedMapOf(
                "Event" to nomes.evento,
                "Site" to nomes.local,
                "Date" to (data?.format(DATA_PGN) ?: "????.??.??"),
                "Round" to "-",
                "White" to nomes.brancas,
                "Black" to nomes.pretas,
                "Result" to (resultado?.notacaoPgn ?: "*"),
                "TimeControl" to controleDeTempo(partida.controle),
                "Termination" to terminacao(resultado),
            )
        return PartidaPgn(cabecalhos, estado.inicial, estado.lances)
    }

    private fun controleDeTempo(controle: ControleDeTempo): String =
        if (controle.temRelogio) "${controle.inicialMs / MS_POR_SEGUNDO}+${controle.incrementoSegundos}" else "-"

    private fun terminacao(resultado: ResultadoPartida?): String {
        val porTempo =
            resultado is ResultadoPartida.TempoEsgotado ||
                (resultado is ResultadoPartida.Empate && resultado.motivo == MotivoEmpate.TEMPO_SEM_MATERIAL)
        return when {
            resultado == null -> "unterminated"
            porTempo -> "time forfeit"
            else -> "normal"
        }
    }
}
