# 07 — Motor e IA

## 1. Stockfish
- Fonte oficial: `github.com/official-stockfish/Stockfish`. Versão fixada em `third_party/stockfish/VERSION`: **Stockfish 15.1** (tag `sf_15.1`, com o SHA-256 do pacote).
- Licença **GPLv3** → todo o app é GPLv3 (ADR-002).
- **Sem rede NNUE** ([ADR-010](adr/ADR-010-stockfish-15-sem-nnue.md)). A rede da versão 19 tem 98,5 MB e não cabe no RNF-07; a 15.1 é a última versão com avaliação clássica e roda sem rede. O padrão de `Use NNUE` vem `false` no binário (única mudança na fonte, feita pelo `build.ps1`).

## 2. Compilação
- NDK 30.0.16248370 + CMake 4.1.2 (com Ninja), pelo `third_party/stockfish/CMakeLists.txt`, que reproduz as opções do Makefile do Stockfish para o NDK (passo 29). Binários sem símbolos: 0,47 a 0,68 MB por ABI.
- Saídas por ABI: `arm64-v8a` (com `dotprod`/`neon` quando suportado), `armeabi-v7a` (neon), `x86_64` (emulador).
- O binário é renomeado para `libstockfish.so` e colocado em `core/motor/src/main/jniLibs/<abi>/`. Com `packaging.jniLibs.useLegacyPackaging = true` (em `app/` e em `core/motor/`, para o APK de teste) o Android o extrai para `applicationInfo.nativeLibraryDir`, de onde pode ser executado (Android 10+ proíbe executar arquivos da área de dados do app).
- **Segurança:** o motor só é executado do `nativeLibraryDir` (só leitura para o app). Nunca é copiado para uma pasta gravável e executado de lá, porque outro código poderia trocá-lo. `ExecutavelStockfish` (passo 30) localiza e inicia o processo e serve de fábrica para o `ClienteUci` (passo 31).
- **Binários versionados no Git** (decisão do responsável no passo 30): os três `.so` (1,8 MB no total) ficam em `core/motor/src/main/jniLibs/`, e o CI e qualquer clone compilam sem NDK. O `third_party/stockfish/SHA256SUMS` guarda a soma de cada um. A tarefa `:core:motor:verificarStockfish` (`VerificarBinariosNativosTask`, em `build-logic`) roda antes de todo build do módulo e falha se um `.so` não bater, faltar ou sobrar.
- Script reprodutível em `third_party/stockfish/build.ps1` (baixa a tag, confere o SHA-256, aplica a mudança, compila e tira os símbolos; `-Limpar` começa do zero). Saída em `third_party/stockfish/saida/<abi>/stockfish`; `build.ps1 -Instalar` copia para `jniLibs` e regrava o `SHA256SUMS` (passo 30). Detalhes no `LEIA-ME.md` da pasta.

## 3. Cliente UCI (`:core:motor`, pacote `motor.uci`, passo 31)
O app tem **dois** clientes, cada um com seu processo e sua fila: um para o jogo e outro para a análise dos lances (passo 34, [ADR-011](adr/ADR-011-processo-de-analise.md)). O que segue vale para cada um.
```kotlin
class ClienteUci(fabrica: FabricaProcessoUci, dispatcherIo: CoroutineDispatcher, configuracao: ConfiguracaoUci = ConfiguracaoUci()) {
    suspend fun iniciar(): Resultado<Unit, ErroMotor>
    suspend fun novaPartida(): Resultado<Unit, ErroMotor>            // ucinewgame
    suspend fun buscar(consulta: ConsultaUci, aoInformar: (InfoUci) -> Unit = {}): Resultado<ResultadoBusca, ErroMotor>
    suspend fun encerrar()                                           // quit
}
```
- **Processo:** `ExecutavelStockfish` é a `FabricaProcessoUci` do aparelho (`ProcessBuilder(nativeLibraryDir + "/libstockfish.so")`, embrulhado em `ProcessoDoSistema`). Uma coroutine no dispatcher de E/S injetado lê a saída sem parar e a põe num canal; as esperas leem o canal com prazo. Motor travado vira prazo esgotado; motor morto, canal fechado.
- **Aperto de mãos:** `uci` → `uciok`; `setoption name Threads value 1`; `setoption name Hash value 16` (escolha do passo 35, §6); `isready` → `readyok`. O processo abre na primeira operação (ou em `iniciar()`).
- **Consulta (`ConsultaUci`):** FEN, lances em UCI, limite (`TempoFixo` → `go movetime`, `Profundidade` → `go depth`, `Infinita` → `go infinite`), prazo opcional, opções UCI e `searchmoves`. Antes de cada busca: `setoption` só das opções que mudaram, `isready` (descarta sobras e confirma que o motor está vivo), `position fen … moves …`, `go …`. **As opções ficam valendo no processo:** a consulta traz todas as de que depende. Os campos são validados (sem quebra de linha, lances no formato UCI, nome de opção sem `value`), porque viram texto na entrada do processo.
- **Resposta (`ResultadoBusca`):** `bestmove` e `ponder` (`(none)` vira `null`), a última análise exata de cada `multipv` (`InfoUci`, avaliação em `cp` ou `mate`; `lowerbound`/`upperbound` são ignorados) e se foi interrompida. `aoInformar` recebe cada análise assim que chega.
- **Prazos (`ConfiguracaoUci`):** `uciok`/`readyok` em 5 s; busca até o prazo da consulta, ou `movetime` + 2 s, ou 30 s (profundidade ou infinita sem prazo). Vencido o prazo, o cliente manda `stop` e devolve o resultado parcial (`interrompida = true`). Sem `bestmove` 1 s depois do `stop`, o motor está travado.
- **Cancelamento:** cancelar a coroutine da busca manda `stop` e espera o `bestmove` (em `NonCancellable`), para o processo seguir em sincronia e atender a próxima consulta sem reiniciar. Se nem o `stop` responder, a sessão fica marcada e é trocada na próxima operação.
- **Fila:** toda operação passa por um `Mutex`; quem chega depois espera a vez.
- **Supervisão (RNF-11):** processo morto (saída fechada, entrada quebrada) ou travado é destruído, um novo é aberto e a operação é repetida uma vez. Falhou de novo: `ErroMotor.Caiu` ou `ErroMotor.NaoResponde`; binário que não executa: `ErroMotor.NaoIniciou`. Erro esperado é resultado, não exceção (doc 15 §6).
- **Primeira consulta:** no APK de teste (depurável), a primeira busca levou ~0,5 s a mais no `Pixel_7` (carga e interpretação das classes do caminho); o processo respondeu ao `stop` em ~10 ms. O efeito no APK de release e o aquecimento do motor ao abrir a partida ficam para o passo 35.

## 4. Níveis da IA (RF-11, passo 32)
Configurados em `core/dominio/src/main/resources/balanceamento.json` (`niveis_ia`), lidos e validados pelo `CarregadorDeBalanceamento` (`:core:dominio`) e traduzidos em `ConsultaUci` por `consultaDoNivel` (`:core:motor`, pacote `motor.ia`). Escada decidida pelo responsável em 16/11/2026:

| Nível | Id | Configuração UCI | Tempo | Teto medido (RNF-04) |
|---|---|---|---|---|
| 1 | `aprendiz` | `Skill Level 0` | `movetime 100` | 500 ms |
| 2 | `iniciado` | `UCI_LimitStrength true`, `UCI_Elo 1500` | `movetime 200` | 500 ms |
| 3 | `adepto` | `UCI_Elo 1700` | `movetime 400` | 500 ms |
| 4 | `feiticeiro` | `UCI_Elo 2000` | `movetime 600` | 1000 ms |
| 5 | `mago` | `UCI_Elo 2300` | `movetime 800` | 1200 ms |
| 6 | `grao-mago` | `UCI_Elo 2600` | `movetime 1200` | 1600 ms |
| 7 | `arquimago` | força total | `movetime 1800` | 2000 ms |

- **Por que mudou:** a tabela original punha o Iniciado em `Skill Level 3` e o Adepto em `UCI_Elo 1400`. No Stockfish 15.1 (`search.cpp`, `struct Skill`) o `UCI_Elo` vira um `Skill Level` fracionário: `((Elo − 1346,6) / 143,4)^(1/0,806)`, ajustado em partidas de 60 s + 0,6 s. `Skill Level 3` ≈ Elo 1690, então o Iniciado jogava mais forte que o Adepto. O `Skill Level 0` (≈ Elo 1347) é o piso: nenhuma opção UCI enfraquece mais. O `UCI_Elo` máximo (2850) equivale a `Skill Level` ≈ 18,5, abaixo da força total.
- **Elo:** é a escala do Stockfish (CCRL, 60 s + 0,6 s), não o Elo de um jogador humano; com `movetime` curto o motor joga mais fraco que isso. A calibração contra pessoas fica para o playtest (passo 57).
- **Profundidade:** não limita. Com `Skill Level` o Stockfish escolhe o lance na profundidade `1 + nível` (`MultiPV` 4 por dentro) e continua buscando só para a avaliação; o tempo é o `movetime`.
- **Opções sempre completas:** cada consulta de nível manda `MultiPV 1`, `Skill Level`, `UCI_LimitStrength` e `UCI_Elo`, porque o processo guarda as opções da consulta anterior (doc 07 §3).
- **Validação do arquivo:** níveis numerados 1, 2, 3…, ids em kebab-case sem repetir, `skill_level` (0 a 19) ou `uci_elo` (1350 a 2850), nunca os dois, força total só no último, força equivalente e `movetime_ms` que nunca diminuem e `tempo_maximo_ms` ≥ `movetime_ms`. A escada original do doc 07 é recusada com a mensagem "o nível 3 (adepto, Skill Level ≈ 0.29) não é mais forte que o 2 (iniciado, ≈ 3.00)".
- **Tempo no emulador `Pixel_7`** (`NiveisIaStockfishTest`, 4 posições por nível, Threads 2 na época; com Threads 1, ver §6): o lance leva o `movetime` + 2 a 10 ms em todos os níveis (Aprendiz 102–110 ms, Arquimago 1802–1804 ms).
- **Mini-torneio** (`TorneioDeNiveisTest`, 16/11/2026): cada par de níveis vizinhos jogou 8 partidas (4 aberturas, com as duas cores), Threads 1 e Hash 16 por motor, 2 partidas ao mesmo tempo. Desistência quando os dois motores veem ±700 cp por 6 meios-lances; no limite de 200 meios-lances, decide a avaliação média (±200 cp). O nível de cima venceu todos os pares:

  | Par | Pontos do nível de cima |
  |---|---|
  | Iniciado × Aprendiz | 8/8 |
  | Adepto × Iniciado | 5/8 (+5 −3) |
  | Feiticeiro × Adepto | 8/8 |
  | Mago × Feiticeiro | 7,5/8 |
  | Grão-Mago × Mago | 7,5/8 |
  | Arquimago × Grão-Mago | 8/8 |

  O par mais apertado é Adepto × Iniciado (Elo 1700 com 400 ms contra 1500 com 200 ms). Com 2 partidas simultâneas, o lance mais lento do Arquimago chegou a 2026 ms; sozinho no aparelho (teste de tempo), 1804 ms. O emulador desligou duas vezes depois de 16 a 20 min de torneio (desligamento pedido, sem erro do app nem do motor; causa não achada), então os pares 1 a 5 vieram de uma rodada e o 6 de outra (`pares=6`).

## 4.1 Jogo contra a IA (RF-10, passo 33)
- **Interface no domínio:** `AdversarioIa.escolherLance(estado, nivel)` devolve um `Lance` legal ou uma `FalhaDoMotor` (`Indisponivel`, `NaoRespondeu`, `RespostaInvalida`); `liberar()` encerra o processo. O modo da partida é `ModoDePartida.DoisJogadores` ou `ModoDePartida.ContraIa(nivel, corDaIa)`; a cor do jogador vem de `EscolhaDeCor` (brancas, pretas ou sorteio com a semente da partida).
- **Implementação:** `AdversarioStockfish` (`motor.ia`) manda ao `ClienteUci` o FEN inicial **reescrito** por `Fen.escrever` e os lances em UCI, com as opções do nível (`consultaDoNivel`). Só aceita o `bestmove` se ele for um lance legal da posição. `ModuloMotor` (Hilt) cria um `ClienteUci` único para o app (`Dispatchers.IO`) e o adversário.
- **Auditoria de 17/11/2026:** fechados os itens 4 e 5. A `ConsultaUci` exige FEN de exatamente 6 campos (um ` moves …` escondido é recusado), e o nome de opção é `[A-Za-z0-9_]+( [A-Za-z0-9_]+)*`.
- **Na tela:** o `PartidaViewModel` pede o lance numa coroutine quando é a vez do computador, com a partida carregada, visível e sem falha pendente. Enquanto isso, o painel do computador mostra "pensando…" e o nível ("Pretas · Mago"), e o tabuleiro fica travado (`tabuleiroLiberado`). A UI nunca espera o motor.
  - **Fora de vista:** sair de vista cancela o pensamento (`stop`), e ao voltar ele pensa de novo.
  - **Desfazer** tira o par de lances até a vez do jogador (RF-04) e cancela o pensamento; a resposta atrasada é descartada.
  - **Falha do motor:** a partida segue com o aviso "O adversário não respondeu" e "Tentar de novo".
  - **Desistência e empate:** só o jogador desiste; o computador não aceita empate combinado (só valem os da regra).
  - **Ao sair:** quando a tela sai, `onCleared` libera o processo.
- **Gravação:** o modo vai para o banco (`modo = IA`, `nivelIa`, `corIa`; doc 08). "Continuar partida" volta com o mesmo adversário, e "Nova partida" mantém o adversário (o sorteio de cor se repete).

## 5. Análises para a personalidade
- **Dica**: `go depth <d> searchmoves <lances>` conforme o nível de sabedoria (doc [05](05-modelo-personalidade.md) §3.2); nível 5 usa `MultiPV 3`.
  - **Implementação (passo 41):** o `DicasStockfish` (`motor.ia`) implementa a interface `MotorDeDicas` do domínio no **mesmo processo da análise** (`@ProcessoDaAnalise` no `ModuloMotor`), que fica livre enquanto o jogador pensa; a fila do cliente põe a dica depois de uma análise em curso.
  - **A consulta:** força total, com o `MultiPV` do nível por cima, e prazo de 1 s, depois do qual vale o resultado parcial. As linhas voltam como lances legais: a variante é cortada no primeiro lance ilegal.
  - **Nos testes:** `MotorDeDicasFalso` e `pedirDicaDeTeste()` nos test fixtures do `:core:dominio`.
  - **Medido no `Pixel_7`** (`DicasStockfishRealTest`, com o processo já aberto): 24 ms no nível 1 e 117 ms no nível 5 (profundidade 16, 3 linhas). Abrir o processo leva cerca de 1,7 s, mas no app a análise dos lances já o deixou aberto.
- **CPL do lance jogado (passo 34)**: na posição anterior, uma busca em força total dá a avaliação do melhor lance; se o jogador não jogou o melhor, uma segunda busca só com o lance jogado (`searchmoves <lance>`) dá a dele. `CPL = max(0, eval_melhor − eval_jogado)`, do ponto de vista de quem jogou (o UCI avalia pelo lado que tem a vez).
  - **Implementação:** `AnalisadorStockfish` (`motor.ia`) num processo só da análise ([ADR-011](adr/ADR-011-processo-de-analise.md)), com a mesma configuração do jogo (Threads 1, hash de 16 MB, §6). Interface `AnalisadorDeLances` no domínio; `AvaliacaoDeLance.cpl` aplica a regra.
  - **Profundidade adaptativa** (`ProfundidadeAdaptativa`, no domínio): começa em `profundidade_inicial` e se ajusta pela média das 3 últimas análises. Acima de `tempo_alvo_ms`, baixa um nível; abaixo da metade dele, sobe um; fica sempre entre a mínima e a máxima. Os números ficam na seção `cpl` do `balanceamento.json`: 10 inicial, 6 mínima, 14 máxima e alvo de 600 ms.
  - **Na partida:** cada lance do jogador entra numa fila no `PartidaViewModel`. Com 2 jogadores entram os dois lados; contra a IA, só o jogador. A análise roda em paralelo com o pensamento da IA. Sair de vista para a análise; ela recomeça ao voltar. Desfazer cancela e descarta os lances desfeitos. O resultado fica em `PartidaUiState.cplPorLance` (índice do lance → CPL), ainda sem aparecer na tela; a personalidade o usa no passo 42. Falha do motor deixa o lance sem CPL, e a partida segue.
  - **Medido no `Pixel_7`** (`CplStockfishTest`, 30 lances do jogador contra o Arquimago, análise e resposta ao mesmo tempo): análise com média de 436 ms (máximo 1366 ms; numa rodada anterior de 9 lances, a profundidade variou entre 10 e 13); Arquimago com média de 1545 ms e máximo de 1883 ms, dentro do teto de 2 s.
- **Sacrifício à toa**: comparar a avaliação na captura e 2 lances depois.
- Avaliações de mate convertidas em ±10000 cp para os cálculos.
- Orçamento: dica ≤ 1 s (RNF-04); se estourar, usa o melhor resultado parcial (`info … pv`).

## 6. Desempenho e recursos (passo 35)
Medido em 18/11/2026 no emulador `Pixel_7`: `x86_64`, 4 núcleos, 2 GB de RAM, imagem `user`.

**Threads e Hash** (`ConfiguracoesDoMotorTest`). Seis posições (abertura, meio-jogo tático e posicional, finais), em força total e no tempo do Arquimago (1,8 s):

| Threads / Hash | Profundidade (meio-jogo) | Nós por lance | CPU por lance | Pico de RSS |
|---|---|---|---|---|
| 1 / 16 MB | 18–21 | 3,0 milhões | 1,47 s | 42 MB |
| 1 / 32 MB | 19–21 | 2,8 milhões | 1,50 s | 57 MB |
| 2 / 16 MB | 17–21 | 6,7 milhões | 2,85 s | 62 MB |
| 2 / 32 MB (até o passo 34) | 20–22 | 7,7 milhões | 3,47 s | 79 MB |
| 2 / 64 MB | 21–22 | 8,6 milhões | 3,54 s | 111 MB |

**Escolha: 1 thread e 16 MB nos dois processos** (padrão do `ConfiguracaoUci`).
- Os níveis 1 a 6 escolhem o lance pelo `Skill Level`/`UCI_Elo` (profundidade `1 + nível`) e usam o `movetime` inteiro de qualquer jeito: a segunda thread só gastava CPU.
- No Arquimago, a segunda thread dava 1 a 2 lances de meio a mais, por 2,4 vezes a CPU.
- Hash de 32 MB não muda a profundidade em 1,8 s e aumenta o pico em 15 MB.
- O mini-torneio do passo 32 já usou 1 thread e 16 MB, então a escada de níveis continua calibrada.

**Partida de 40 lances contra o Arquimago** (`MedicaoDaPartidaTest`, app inteiro, com o jogador automático e a análise ligada; 106 s em 3 ou 4 partidas):

| Medida | 2 threads / 32 MB | 1 thread / 16 MB (atual) |
|---|---|---|
| CPU do processo de jogo | 119,5 s | **59,2 s** |
| CPU do processo de análise | 8,2 s | 8,9 s |
| CPU do app (tela e ViewModel) | 24,5 s | 23,5 s |
| CPU total | 152 s (143% de um núcleo) | **91,6 s (87% de um núcleo)** |
| Pico de RSS do motor de jogo | 79 MB | **42 MB** |
| Pico de RSS do motor de análise | 42 MB | 41 MB |
| Maior PSS do app | 103 MB | 106 MB |
| Resposta do Arquimago vista na tela | média 1470 ms, máximo 1962 ms | média 1458 ms, máximo 2093 ms |

A resposta vista na tela soma a leitura do teste (100 ms entre leituras, mais o tempo de cada leitura do UiAutomator). O RNF-04 é medido no motor, abaixo.

**RNF-04, com a configuração atual:**
- Níveis baixos (`NiveisIaStockfishTest`): Aprendiz 101–103 ms, Iniciado 203–208 ms, Adepto 401–403 ms, todos abaixo de 0,5 s.
- Arquimago: 1801–1805 ms. Com a análise em paralelo (`CplStockfishTest`, 30 lances): média de 1634 ms e máximo de 1808 ms, abaixo de 2 s.
- Análise de cada lance (CPL), no lugar da dica, que só chega no passo 41: média de 210 ms e máximo de 443 ms, abaixo de 1 s.

**Bateria.** O `batterystats` do emulador estimou 0,004 mAh para a partida inteira: o perfil de consumo do emulador não tem a potência da CPU, então o número não serve. Até medir num aparelho real (passo 58), a referência é o tempo de CPU: com a configuração atual, a partida de 40 lances contra o nível mais pesado usa 92 s de CPU em 106 s, menos de um núcleo, contra 152 s antes.
