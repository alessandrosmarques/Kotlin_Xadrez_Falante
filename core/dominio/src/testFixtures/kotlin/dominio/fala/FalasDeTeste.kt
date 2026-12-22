package io.github.alessandrosmarques.xadrezbruxo.dominio.fala

import io.github.alessandrosmarques.xadrezbruxo.personalidade.identidade.IdPersonagem

/**
 * Dublê das falas (passo 48): responde a toda situação que a frequência deixa, com um texto que
 * diz a situação e as variáveis recebidas (`subiu_nivel nivel=2`), e guarda os pedidos.
 */
class FalasDeTeste : Falas {
    /** Os pedidos recebidos, em ordem. */
    val pedidos = mutableListOf<PedidoDeFala>()

    override fun selecionar(
        pedido: PedidoDeFala,
        frequencia: FrequenciaDeFalas,
        memoria: MemoriaDeFalas,
    ): FalaEscolhida? {
        pedidos += pedido
        if (pedido.situacao.prioridade < frequencia.prioridadeMinima) return null
        val variaveis =
            pedido.variaveis.entries.joinToString("") { (nome, valor) ->
                val texto = (valor as? ValorDaVariavel.Texto)?.texto ?: (valor as ValorDaVariavel.NaCasa).casa.nome
                " $nome=$texto"
            }
        val texto = pedido.situacao.codigo + variaveis
        return FalaEscolhida("teste.${pedido.situacao.codigo}.001", pedido.situacao, texto, texto)
    }

    /** As falas de cada peça para gravar (voz do jogador); a peça fora do mapa não tem nenhuma. */
    var paraGravar: Map<IdPersonagem, List<FalaParaGravar>> = emptyMap()

    override fun falasDaPeca(quem: IdPersonagem): List<FalaParaGravar> = paraGravar[quem].orEmpty()
}
