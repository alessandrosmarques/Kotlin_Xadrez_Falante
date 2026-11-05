# ADR-002 — Stockfish como motor e licença GPLv3

- **Status:** aceito
- **Data:** 27/10/2026

## Contexto
A IA precisa jogar offline com vários níveis e o modelo de personalidade precisa de avaliações confiáveis (CPL, dicas).

## Decisão
Usar o Stockfish compilado com o NDK, executado como processo separado via UCI. O app inteiro é licenciado como GPLv3 e o código fica público no GitHub.

## Consequências
- Motor de altíssima qualidade sem custo de desenvolvimento.
- Obrigação de publicar o código-fonte de cada versão distribuída.
- Binário nativo aumenta o tamanho (mitigado com AAB por ABI).

## Nota (04/11/2026)
O repositório fica **privado durante o desenvolvimento** e se torna público antes da primeira publicação do app (passo 60). A GPLv3 exige o código-fonte junto com a distribuição, não durante o desenvolvimento.
