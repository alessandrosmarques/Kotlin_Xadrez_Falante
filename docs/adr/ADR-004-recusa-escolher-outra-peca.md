# ADR-004 — Recusa obriga a escolher outra peça

- **Status:** aceito
- **Data:** 27/10/2026

## Contexto
Peças com confiança muito baixa podem recusar o lance. Perder a vez violaria a FIDE (não existe passe no xadrez).

## Decisão
Na recusa, o jogador continua na vez e escolhe outra peça. A peça é obrigada a obedecer quando tem o único lance legal, quando é a única peça com lances ou quando só ela tira o rei do xeque. Máximo de 1 recusa a cada N lances (`lances_entre_recusas` no `balanceamento.json`: 3 na decisão, 6 desde a simulação do passo 45, doc 05 §2.6). Decisão determinística por semente.

### Atualização de 24/11/2026: insistir
No teste do passo 43, a recusa sem saída desanimou o jogador. Agora ele também pode **insistir**: tocar de novo a peça que recusou. Ela cede depois de 1 a 3 insistências (sorteio determinístico por peça e por lance) e, se jogar, perde confiança (`insistencias` e `ao_ceder` no `balanceamento.json`, doc 05 §2.5). Continua sem passe: insistir ou escolher outra peça, o lance é sempre do jogador e sempre legal. A recusa em xeque, quando outra peça também tira o rei do xeque, foi mantida (decisão do responsável).

## Consequências
- Sequência de lances continua 100% legal.
- Risco de frustração tratado com limites, a insistência e a opção "Recusas desligadas".
