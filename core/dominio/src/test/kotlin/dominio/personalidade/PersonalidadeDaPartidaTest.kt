package io.github.alessandrosmarques.xadrezbruxo.dominio.personalidade

import io.github.alessandrosmarques.xadrezbruxo.dominio.balanceamento.CarregadorDeBalanceamento
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.Encerramento
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.EncerrarPartida
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.EstadoPartida
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.ModoDePartida
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.MotivoEmpate
import io.github.alessandrosmarques.xadrezbruxo.dominio.partida.ResultadoPartida
import io.github.alessandrosmarques.xadrezbruxo.personalidade.confianca.ConfiancaDoExercito
import io.github.alessandrosmarques.xadrezbruxo.personalidade.confianca.Desfecho
import io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade.IdPersonagem
import io.github.alessandrosmarques.xadrezbruxo.personalidade.obediencia.Obediencia
import io.github.alessandrosmarques.xadrezbruxo.personalidade.partida.ExercitoSalvo
import io.github.alessandrosmarques.xadrezbruxo.personalidade.partida.Registro
import io.github.alessandrosmarques.xadrezbruxo.personalidade.sabedoria.XpDoExercito
import io.github.alessandrosmarques.xadrezbruxo.regras.Resultado
import io.github.alessandrosmarques.xadrezbruxo.regras.geracao.GeradorLegal
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Casa
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Cor
import io.github.alessandrosmarques.xadrezbruxo.regras.modelo.Lance
import io.github.alessandrosmarques.xadrezbruxo.regras.notacao.Fen
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import org.junit.jupiter.api.Test

/**
 * A personalidade ligada à partida (passo 42). Critério do passo: desfazer e refazer resulta
 * exatamente no mesmo estado. Também o toque na peça, o exército a guardar e o formato gravado.
 */
class PersonalidadeDaPartidaTest {
    private val emJogo =
        PersonalidadeEmJogo(requireNotNull(CarregadorDeBalanceamento.doRecurso().valorOuNull()).personalidade)

    private fun id(codigo: String): IdPersonagem = requireNotNull(IdPersonagem.doCodigo(codigo))

    private fun casa(nome: String): Casa = requireNotNull(Casa.doNome(nome))

    private fun partida(
        vararg ucis: String,
        semente: Long = 3L,
    ): EstadoPartida {
        val lances = mutableListOf<Lance>()
        var estado = EstadoPartida.doHistorico(semente = semente)
        for (uci in ucis) {
            lances += GeradorLegal.lances(estado.posicao).single { it.uci == uci }
            estado = EstadoPartida.doHistorico(estado.inicial, lances.toList(), semente)
        }
        return estado
    }

    private fun exercito(confianca: Int) =
        ExercitoSalvo(ConfiancaDoExercito(IdPersonagem.TODOS.associateWith { confianca }), XpDoExercito.novo())

    /** Uma partida local com análise, dica, recusa e insistência nos dois lados. */
    private fun comRegistros(lances: List<Lance>): PersonalidadeDaPartida =
        emJogo
            .nova(ModoDePartida.DoisJogadores, emJogo.exercitoNovo())
            .registrar(Cor.BRANCA, Registro.LanceAnalisado(0, 30, 20))
            .registrar(Cor.PRETA, Registro.LanceAnalisado(1, 10, -400))
            .registrar(Cor.BRANCA, Registro.Recusa(2, id("bispo-c1")))
            .registrar(Cor.BRANCA, Registro.Insistencia(2, id("bispo-c1")))
            .registrar(Cor.BRANCA, Registro.DicaMostrada(2, id("dama-d1"), lances[2].uci))
            .registrar(Cor.BRANCA, Registro.LanceAnalisado(2, 40, 40))
            .registrar(Cor.PRETA, Registro.LanceAnalisado(3, 0, -30))

    /** Critério do passo 42: desfazer e refazer os mesmos lances volta exatamente ao mesmo estado. */
    @Test
    fun `deve voltar exatamente ao mesmo estado ao desfazer e refazer`() {
        // Dado
        val estado = partida("e2e4", "e7e5", "g1f3", "b8c6")
        val antes = comRegistros(estado.lances)
        val exercitosAntes = Cor.entries.map { emJogo.estado(antes, it, estado) }

        // Quando: desfaz dois lances e refaz os mesmos
        val desfeita = antes.desfazerAte(2, estado.lances)
        val refeita = desfeita.aoJogar(2, estado.lances[2]).aoJogar(3, estado.lances[3])

        // Então
        refeita shouldBe antes
        Cor.entries.map { emJogo.estado(refeita, it, estado) } shouldBe exercitosAntes
        desfeita.lados.flatMap { it.registros }.all { it.ply < 2 } shouldBe true
        emJogo.estado(desfeita, Cor.BRANCA, partida("e2e4", "e7e5"))?.confianca?.de(id("dama-d1")) shouldBe 60
    }

    @Test
    fun `deve esquecer o que foi desfeito quando outro lance e jogado`() {
        val estado = partida("e2e4", "e7e5", "g1f3", "b8c6")
        val outro = partida("e2e4", "e7e5", "b1c3").lances[2]

        val desfeita = comRegistros(estado.lances).desfazerAte(2, estado.lances)
        val outraLinha = desfeita.aoJogar(2, outro).aoJogar(3, estado.lances[3])

        outraLinha shouldBe desfeita
        outraLinha.jaAnalisado(2) shouldBe false
        desfeita.aoJogar(2, estado.lances[2]).jaAnalisado(2) shouldBe true
    }

    @Test
    fun `deve dar personalidade so ao jogador contra a IA e aos dois lados no modo local`() {
        val guardado = exercito(33)

        val contraIa = emJogo.nova(ModoDePartida.ContraIa(4, Cor.BRANCA), guardado)
        val local = emJogo.nova(ModoDePartida.DoisJogadores, guardado)

        contraIa.lados.map { Triple(it.cor, it.salvar, it.inicio) } shouldBe listOf(Triple(Cor.PRETA, true, guardado))
        local.lados.map { it.cor } shouldBe listOf(Cor.BRANCA, Cor.PRETA)
        local.lados.all { !it.salvar && it.inicio == emJogo.exercitoNovo() } shouldBe true
    }

    @Test
    fun `deve guardar o exercito com a regressao so quando a partida acaba`() {
        val personalidade = emJogo.nova(ModoDePartida.ContraIa(1, Cor.PRETA), exercito(20))
        val emAndamento = partida("e2e4")
        val encerrada = requireNotNull(EncerrarPartida()(emAndamento, Encerramento.Abandonar(Cor.BRANCA)).valorOuNull())

        // Abandono: 20 − 8 = 12, e para a próxima 12 + 0,2 × 48 = 21,6 → 22
        emJogo.exercitoParaGuardar(personalidade, emAndamento)?.confianca?.de(id("rei-e1")) shouldBe 20
        emJogo.exercitoParaGuardar(personalidade, encerrada)?.confianca?.de(id("rei-e1")) shouldBe 22
        emJogo.exercitoParaGuardar(emJogo.nova(ModoDePartida.DoisJogadores, exercito(20)), emAndamento).shouldBeNull()
    }

    /** Passo 44: o resumo só existe com a partida encerrada e bate com o exército guardado. */
    @Test
    fun `deve resumir cada lado so com a partida encerrada`() {
        val contraIa = emJogo.nova(ModoDePartida.ContraIa(1, Cor.PRETA), exercito(20))
        val local = comRegistros(partida("e2e4", "e7e5", "g1f3", "b8c6").lances)
        val emAndamento = partida("e2e4", "e7e5", "g1f3", "b8c6")
        val encerrada = requireNotNull(EncerrarPartida()(emAndamento, Encerramento.Abandonar(Cor.BRANCA)).valorOuNull())

        emJogo.resumo(contraIa, emAndamento) shouldBe emptyList()
        val doJogador = emJogo.resumo(contraIa, encerrada).single()
        doJogador.cor shouldBe Cor.BRANCA
        doJogador.desfecho shouldBe Desfecho.ABANDONO
        doJogador.pecas.single { it.id == id("rei-e1") }.confiancaDepois shouldBe 12
        val guardado = requireNotNull(emJogo.exercitoParaGuardar(contraIa, encerrada))
        doJogador.pecas.forEach { it.xpDepois shouldBe guardado.xp.de(it.id) }
        emJogo.resumo(local, encerrada).map { it.cor to it.desfecho } shouldBe
            listOf(Cor.BRANCA to Desfecho.ABANDONO, Cor.PRETA to Desfecho.VITORIA)
    }

    @Test
    fun `deve recusar enquanto o jogador insiste e ceder no numero sorteado`() {
        val inicio = partida(semente = 11L)
        val rebelde = emJogo.nova(ModoDePartida.ContraIa(1, Cor.PRETA), exercito(0))

        // Toca peças até uma recusar (com confiança 0, 70% de chance cada)
        val (recusou, depois) =
            IdPersonagem.TODOS.firstNotNullOf { quem ->
                val reacao = emJogo.tocar(rebelde, inicio, quem.casaInicial(Cor.BRANCA))
                reacao?.takeIf { it.obediencia == Obediencia.RECUSA }?.let { quem to it.personalidade }
            }

        // Outra peça, no mesmo lance, não pode recusar (limite de frustração)
        val outra = IdPersonagem.TODOS.first { it != recusou }
        emJogo.tocar(depois, inicio, outra.casaInicial(Cor.BRANCA))?.obediencia shouldBe Obediencia.RECLAMA
        // Insiste até ceder: de 1 a 3 insistências (balanceamento.json), recusando antes disso
        var atual = depois
        var insistencias = 0
        while (true) {
            val reacao = requireNotNull(emJogo.tocar(atual, inicio, recusou.casaInicial(Cor.BRANCA)))
            atual = reacao.personalidade
            insistencias++
            if (reacao.cedeu) {
                reacao.obediencia shouldBe Obediencia.RECLAMA
                break
            }
            reacao.obediencia shouldBe Obediencia.RECUSA
        }
        (insistencias in 1..3) shouldBe true
        atual.lado(Cor.BRANCA)?.registros shouldBe
            listOf(Registro.Recusa(0, recusou)) + List(insistencias) { Registro.Insistencia(0, recusou) }
        // Cedida, segue cedida no lance, sem contar mais insistências
        val outraVez = requireNotNull(emJogo.tocar(atual, inicio, recusou.casaInicial(Cor.BRANCA)))
        outraVez.cedeu shouldBe true
        outraVez.personalidade shouldBe atual
        // Peça do adversário ou casa vazia: sem reação
        emJogo.tocar(depois, inicio, casa("e7")).shouldBeNull()
        emJogo.tocar(depois, inicio, casa("e4")).shouldBeNull()
    }

    @Test
    fun `com as recusas desligadas, a peca que recusou no lance nao recusa mais`() {
        val inicio = partida(semente = 11L)
        val rebelde = emJogo.nova(ModoDePartida.ContraIa(1, Cor.PRETA), exercito(0))
        val (recusou, depois) =
            IdPersonagem.TODOS.firstNotNullOf { quem ->
                val reacao = emJogo.tocar(rebelde, inicio, quem.casaInicial(Cor.BRANCA))
                reacao?.takeIf { it.obediencia == Obediencia.RECUSA }?.let { quem to it.personalidade }
            }

        // O jogador desliga "Peças podem recusar" e toca de novo a mesma peça, no mesmo lance
        val reacao =
            requireNotNull(emJogo.tocar(depois, inicio, recusou.casaInicial(Cor.BRANCA), recusasLigadas = false))

        (reacao.obediencia == Obediencia.RECUSA) shouldBe false
        // Nem as outras: com confiança zero, todas só reclamam
        IdPersonagem.TODOS.forEach { quem ->
            emJogo.tocar(rebelde, inicio, quem.casaInicial(Cor.BRANCA), recusasLigadas = false)?.obediencia shouldNotBe
                Obediencia.RECUSA
        }
    }

    @Test
    fun `deve sortear sempre o mesmo numero de insistencias para a peca no lance`() {
        val rebelde = emJogo.nova(ModoDePartida.ContraIa(1, Cor.PRETA), exercito(0))
        val numeros =
            (0L until 200L).mapNotNull { semente ->
                val inicio = partida(semente = semente)
                val recusa = emJogo.tocar(rebelde, inicio, casa("e2"))?.takeIf { it.obediencia == Obediencia.RECUSA }
                recusa?.let { insistirAteCeder(it.personalidade, inicio, casa("e2")) }?.also { n ->
                    // De novo, do zero: o mesmo número
                    insistirAteCeder(recusa.personalidade, inicio, casa("e2")) shouldBe n
                }
            }

        numeros.toSet() shouldBe setOf(1, 2, 3)
    }

    @Test
    fun `deve tirar confianca da peca que cedeu e jogou o lance`() {
        val (semente, recusa) =
            (0L until 200L).firstNotNullOf { semente ->
                val rebelde = emJogo.nova(ModoDePartida.ContraIa(1, Cor.PRETA), exercito(20))
                emJogo
                    .tocar(rebelde, partida(semente = semente), casa("e2"))
                    ?.takeIf { it.obediencia == Obediencia.RECUSA }
                    ?.let { semente to it.personalidade }
            }
        val jogou = partida("e2e4", semente = semente)
        val outraJogou = partida("d2d4", semente = semente)

        val peao = id("peao-e2")
        // O peão que cedeu e foi perde 5 (ao_ceder); se outra peça jogou, ele não muda
        emJogo.estado(recusa, Cor.BRANCA, jogou)?.confianca?.de(peao) shouldBe 15
        emJogo.estado(recusa, Cor.BRANCA, outraJogou)?.confianca?.de(peao) shouldBe 20
    }

    private fun insistirAteCeder(
        personalidade: PersonalidadeDaPartida,
        partida: EstadoPartida,
        casa: Casa,
    ): Int {
        var atual = personalidade
        repeat(10) { vez ->
            val reacao = requireNotNull(emJogo.tocar(atual, partida, casa))
            if (reacao.cedeu) return vez + 1
            atual = reacao.personalidade
        }
        error("a peça não cedeu em 10 insistências")
    }

    @Test
    fun `nunca deve recusar a peca obrigada, nem com confianca zero`() {
        // O rei em e1 (na origem) leva xeque da torre em a1 e só ele sai do xeque
        val posicao = (Fen.ler("4k3/8/8/8/8/8/8/r3K3 w - - 0 1") as Resultado.Sucesso).valor
        val rebelde = emJogo.nova(ModoDePartida.ContraIa(1, Cor.PRETA), exercito(0))

        val reacoes =
            (0L until 300L).map { semente ->
                emJogo.tocar(rebelde, EstadoPartida.doHistorico(posicao, semente = semente), casa("e1"))?.obediencia
            }

        // A rebelde obrigada vai, mas sempre reclama
        reacoes.toSet() shouldBe setOf(Obediencia.RECLAMA)
    }

    @Test
    fun `deve ver o resultado do ponto de vista de cada lado`() {
        ResultadoPartida.XequeMate(Cor.BRANCA).desfechoPara(Cor.BRANCA) shouldBe Desfecho.VITORIA
        ResultadoPartida.XequeMate(Cor.BRANCA).desfechoPara(Cor.PRETA) shouldBe Desfecho.DERROTA
        ResultadoPartida.Abandono(Cor.PRETA).desfechoPara(Cor.PRETA) shouldBe Desfecho.ABANDONO
        ResultadoPartida.Abandono(Cor.PRETA).desfechoPara(Cor.BRANCA) shouldBe Desfecho.VITORIA
        ResultadoPartida.TempoEsgotado(Cor.BRANCA).desfechoPara(Cor.BRANCA) shouldBe Desfecho.DERROTA
        ResultadoPartida.Empate(MotivoEmpate.AFOGAMENTO).desfechoPara(Cor.PRETA) shouldBe Desfecho.EMPATE
    }

    @Test
    fun `deve gravar e ler a personalidade em texto sem perder nada`() {
        val estado = partida("e2e4", "e7e5", "g1f3", "b8c6")
        val personalidade =
            comRegistros(estado.lances).registrar(Cor.BRANCA, Registro.DicaAvaliada(2, 15))

        val texto = FormatoDaPersonalidade.escrever(personalidade)

        FormatoDaPersonalidade.ler(texto) shouldBe personalidade
        FormatoDaPersonalidade.ler("{").shouldBeNull()
        FormatoDaPersonalidade.ler(texto.replace("\"v\":1", "\"v\":99")).shouldBeNull()
        FormatoDaPersonalidade.ler(texto.replace("bispo-c1", "bispo-z9")).shouldBeNull()
        FormatoDaPersonalidade.ler(texto.replace("\"brancas\"", "\"azuis\"")).shouldBeNull()
    }
}
