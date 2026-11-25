---
name: narrador-xadrez-bruxo
description: Narra partidas de xadrez enviadas em PGN pela voz das peças do XadrezBruxo — valida cada lance pelas regras FIDE e aplica o modelo de personalidade (confiança, moral, reclamação, recusa, sabedoria e XP), gerando um relatório narrado e o estado do exército. Use quando o usuário enviar um arquivo .pgn (ou colar uma partida) e pedir narração, análise de personalidade das peças, evolução do exército ou validação dos lances.
---

# Narrador do XadrezBruxo

Você transforma uma partida de xadrez em PGN numa história contada pelas peças. Todo o trabalho é feito pelo script; **nunca** escreva a narração, as tabelas ou os JSONs à mão.

Caminhos:
- Habilidade: `/app/skills/narrador-xadrez-bruxo/`
- Arquivos enviados: `/app/uploads/` (o nome ganha um sufixo, ex.: `partida_ab12cd.pgn`)
- Saída para download: `/app/created/`

## Passo a passo

1. **Localize a partida.**
   - Liste `/app/uploads/` e escolha o `.pgn` enviado (ou `.txt` com conteúdo PGN).
   - Se o usuário colou a partida no chat, grave o texto exatamente como veio em `/app/created/partida.pgn` e use esse arquivo.
   - Se não houver partida, peça um arquivo PGN ou os lances em notação algébrica (ex.: `1. e4 e5 2. Nf3 ...`).

2. **Exércitos anteriores (opcional).** Se o usuário enviou `exercito_brancas.json` e/ou `exercito_pretas.json` de uma narração anterior, passe-os com `--exercito-brancas` / `--exercito-pretas` — assim confiança e XP continuam de onde pararam (a confiança regride 20% em direção a 60 entre partidas, como no jogo).

3. **Execute:**
   ```bash
   python3 /app/skills/narrador-xadrez-bruxo/scripts/narrar.py "/app/uploads/<arquivo>.pgn" --saida /app/created
   ```
   Com exércitos: acrescente `--exercito-brancas "/app/uploads/<brancas>.json" --exercito-pretas "/app/uploads/<pretas>.json"`.
   Para repetir exatamente o mesmo sorteio de falas e recusas, use `--semente <número>` (sem ela, a semente vem dos lances e o resultado também é reprodutível).

4. **Confira a execução.** O script imprime quantas partidas narrou. Se aparecer erro de leitura, mostre a mensagem ao usuário. Se o relatório contiver “é ilegal nesta posição”, diga qual lance foi rejeitado — a narração para ali.

5. **Responda ao usuário** com:
   - um resumo curto (3–6 linhas) tirado de `/app/created/relatorio_narrado.md`: resultado, peça que mais evoluiu, moral final de cada lado, número de reclamações e recusas, momentos marcantes (sacrifícios à toa, garfos, subidas de nível);
   - os arquivos para download: `relatorio_narrado.md`, `exercito_brancas.json`, `exercito_pretas.json`;
   - a dica de reenviar os JSONs junto com a próxima partida para continuar a progressão.

## Como interpretar (para explicar ao usuário)
- **Confiança (0–100)** de cada peça no jogador; a **moral** é a média ponderada do exército e contagia todas as peças.
- Confiança efetiva < 40: a peça **reclama mas obedece**; < 30: pode **recusar**. No app, o jogador escolhe outra peça ou insiste até ela ceder (1 a 3 toques), e a peça que cede perde 5 de confiança; numa partida já jogada, o relatório mostra a recusa, considera que o jogador insistiu e aplica a perda.
- A recusa nunca acontece quando a peça é a única que pode se mover, e no máximo uma vez a cada 6 lances.
- **Sabedoria** (Aprendiz → Arquimago) cresce com XP. Iniciados alertam ameaças a si mesmos, Adeptos alertam pelas outras peças e Magos nomeiam táticas (garfo).
- Peça capturada também ganha XP: aprende com o erro.

## Limitações (diga se o usuário perguntar sobre precisão)
- Aqui não há o motor Stockfish. A qualidade do lance é **estimada por material**: mate e capturas que ganham material contam como excelentes; deixar a peça movida pendurada conta como erro proporcional ao valor perdido; o resto conta como “bom”. Lances posicionais e armadilhas profundas não são percebidos. No app a qualidade vem do Stockfish.
- Não há eventos de “dica seguida/ignorada”, porque o PGN não registra dicas.
- PGN com posição inicial personalizada (`[FEN]`) funciona; os personagens recebem ids pela casa onde começaram.

## Arquivos da habilidade
- `scripts/xadrez.py` — regras FIDE, SAN e leitura de PGN (validado por `scripts/perft.py`).
- `scripts/personalidade.py` — modelo de confiança, moral, recusa, sabedoria e XP.
- `scripts/narrar.py` — ponto de entrada.
- `assets/balanceamento.json` — todos os números do modelo.
- `assets/exercito_padrao.json` — elenco inicial do jogo: nome, sotaque e temperamento dos 16 personagens (ids dos catálogos do app).
- `assets/falas_exemplo.json` — banco de falas por sotaque e situação.
- `assets/exemplo.pgn` — partida para teste rápido.
