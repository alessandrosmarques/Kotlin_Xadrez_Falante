package io.github.alessandrosmarques.xadrezbruxo.personalidade.balanceamento

/**
 * Todos os números do modelo de personalidade (doc 05), lidos da seção `personalidade` do
 * `balanceamento.json` (passo 36, regra 3 do CLAUDE.md). Cada parte valida as próprias faixas
 * ao ser criada; um valor fora da faixa vira um erro com o caminho do campo no arquivo.
 *
 * Só dados e consultas simples: as regras que usam estes números (moral, recusa, XP) entram nos
 * passos 38 a 41.
 */
data class BalanceamentoDaPersonalidade(
    val confianca: RegrasDeConfianca,
    val sabedoria: EscadaDeSabedoria,
    val xp: TabelaDeXp,
)
