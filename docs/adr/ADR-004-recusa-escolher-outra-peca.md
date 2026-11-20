# ADR-004 — Recusa obriga a escolher outra peça

- **Status:** aceito
- **Data:** 27/10/2026

## Contexto
Peças com confiança muito baixa podem recusar o lance. Perder a vez violaria a FIDE (não existe passe no xadrez).

## Decisão
Na recusa, o jogador continua na vez e escolhe outra peça. A peça é obrigada a obedecer quando tem o único lance legal, quando é a única peça com lances ou quando só ela tira o rei do xeque. Máximo de 1 recusa a cada N lances (`lances_entre_recusas` no `balanceamento.json`: 3 na decisão, 6 desde a simulação do passo 45, doc 05 §2.6). Decisão determinística por semente.

## Consequências
- Sequência de lances continua 100% legal.
- Risco de frustração tratado com limites e a opção "Recusas desligadas".
