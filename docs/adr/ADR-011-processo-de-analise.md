# ADR-011 — Segundo processo do Stockfish para a análise dos lances

- **Status:** aceito
- **Data:** 17/11/2026

## Contexto
O passo 34 calcula o CPL de cada lance do jogador (doc 07 §5). O critério pede menos de 1 s por análise, em média, **sem atrasar a resposta da IA**. O doc 07 §5 também diz que a análise "roda enquanto a IA pensa", para a personalidade reagir ao lance logo depois dele (passo 42).

Até aqui, os docs 04 e 07 §3 previam **um único processo** do motor, com fila (`Mutex`) no `ClienteUci`. Um processo UCI faz uma busca por vez. Na fila, a análise do lance do jogador e o lance da IA disputam o mesmo processo: um espera o outro.

Opções avaliadas:
1. **Segundo processo só para a análise**, em paralelo ao do jogo.
2. **Um processo com prioridade para a IA**: a análise roda depois do lance da IA, enquanto o jogador pensa, e para com `stop` (~10 ms, medido no passo 31) se a IA precisar do motor. Gasta menos memória, mas o CPL do lance do jogador só sai depois da resposta da IA.

## Decisão
**Opção 1**, escolhida pelo responsável em 17/11/2026. O app tem dois `ClienteUci`, cada um com um processo do mesmo binário (`ModuloMotor`):
- **jogo:** `AdversarioStockfish`;
- **análise:** `AnalisadorStockfish`, em força total.

No início, o processo de jogo usava Threads `min(2, núcleos/2)` e hash de 32 MB. Desde o passo 35, os dois usam Threads 1 e hash de 16 MB (doc 07 §6).

Cada processo segue com a própria fila. Nenhum dos dois espera o outro.

## Consequências
- O lance do jogador é analisado enquanto a IA pensa. No `Pixel_7`, a análise teve média de 436 ms em 30 lances, e o Arquimago ficou dentro do teto de 2 s (máximo de 1883 ms) com a análise em paralelo (`CplStockfishTest`).
- Custa cerca de 20 MB de memória e um núcleo a mais enquanto os dois pensam. Os dois processos só existem com a partida na tela: o `PartidaViewModel` libera os dois ao sair (`onCleared`). A análise para quando o app sai de vista.
- A "fila única" do doc 04 vale para cada processo. A ordem entre as consultas de jogo continua garantida, e a ordem entre as análises também.
- No passo 35, a partida de 40 lances contra o Arquimago com os dois processos usou 92 s de CPU em 106 s, com picos de RSS de 42 MB e 41 MB (doc 07 §6). Se o custo pesar em aparelhos fracos, o caminho é baixar o teto de profundidade da análise no `balanceamento.json`, não voltar a um processo só.
