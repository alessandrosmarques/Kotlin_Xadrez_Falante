# ADR-009 — Tabuleiro interno em *mailbox* 0x88

- **Status:** aceito
- **Data:** 08/11/2026

## Contexto
`:core:regras` precisa de uma representação do tabuleiro para gerar lances legais, detectar xeque, alimentar SAN/PGN e o detector de táticas (doc 04). O Stockfish cuida da força de jogo; aqui o que importa é código claro, testável e rápido o bastante para a UI (meta do passo 18: lances legais em menos de 1 ms no meio-jogo, na JVM).

Alternativas:
- **Vetor 8×8 (64 casas):** o mais simples, mas cada deslocamento precisa testar coluna e fileira para não "dar a volta" na borda.
- **Mailbox 10×12:** bordas de sentinela; também simples, porém os índices não mapeiam direto para coluna/fileira.
- **Bitboards:** os mais rápidos, mas difíceis de ler e de depurar, sem ganho perceptível num app que não faz busca.
- **0x88:** vetor de 128 posições (8 fileiras × 16); a metade direita de cada fileira é fantasma.

## Decisão
Usar **0x88**. A casa é `Casa(indice)`, com `indice = fileira * 16 + coluna`. Um deslocamento (`+16` uma fileira acima, `+1` uma coluna à direita, `+33` um salto de cavalo) que sai do tabuleiro sempre liga o bit `0x08` ou `0x80`, então `indice and 0x88 != 0` detecta a saída em uma operação. Coluna e fileira saem de `indice and 7` e `indice / 16`.

`Posicao` guarda as peças num `Array<Peca?>` de 128 posições, privado e nunca exposto, para que a posição seja imutável. Aplicar um lance cria outra posição (passo 11).

## Consequências
- O código de geração de lances fica legível: listas de deslocamentos por peça e um único teste de borda.
- A diferença entre duas casas identifica a direção (base de ataques e cravadas nos passos 12 e 17).
- Copiar 128 referências por lance é barato; se o passo 18 mostrar o contrário, a otimização fica dentro de `Posicao`, sem mudar a API.
- `Casa` é `value class`: não aloca objeto e não se confunde com outro `Int` do domínio.
