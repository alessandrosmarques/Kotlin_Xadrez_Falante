# 09 — Qualidade e CI

## Pirâmide de testes
| Camada | Ferramenta | Foco |
|---|---|---|
| Unitário JVM | JUnit 5, Kotest assertions, Turbine (Flow), `kotlinx-coroutines-test` | `:core:regras` (perft, FEN/PGN/SAN, empates, detector de táticas), `:core:personalidade` (gatilhos, moral, recusa, XP, obediência forçada), casos de uso, ViewModels |
| Tela na JVM | Robolectric + Compose UI Test (JUnit 4, rodado pelo motor Vintage) | telas Compose sem emulador, no CI (ex.: `TelaMenuTest`) |
| Captura de tela | Roborazzi (Apache-2.0) sobre o Robolectric | arte das peças e telas contra referências versionadas em `src/test/screenshots/` (`verifyRoborazziDebug` no CI, 1 % de tolerância); regravar com `recordRoborazziDebug` só depois de aprovar a mudança |
| Contrato | JUnit 5 + dublê `StockfishFalso` (JVM, no CI); AndroidX Test + Stockfish empacotado (emulador, fora do CI) | cliente UCI: na JVM, fila, prazos, `stop`, queda e trava com o dublê; no aparelho, os mesmos casos com o motor real (passo 31) |
| Instrumentado | AndroidX Test, Compose UI Test | fluxos: nova partida, lance, recusa, fim de partida; Room (migrações); TTS com motor falso |
| Ponta a ponta | UiAutomator (módulo `:e2e`, fora do CI) | matar o processo no meio da partida e retomar (passo 27) |
| Desempenho | Macrobenchmark (módulo `:benchmark`, fora do CI) | quadros das animações do tabuleiro (passo 22); depois inicialização e resposta da IA |
| Conteúdo | script de validação | JSON das falas contra o esquema (doc 06) |

### Casos obrigatórios
- Perft: posição inicial (1–5), Kiwipete (1–4), posições 3–6 da wiki Chess Programming (3 até 5; 4 também espelhada). Em `PerftTest`, um caso por profundidade; roda no `test` comum (cerca de 10 s na JVM). Se um total divergir, a falha mostra o divide; compare com `python ferramentas\perft-divide.py "<FEN>" <profundidade>` (oráculo `xadrez.py`), siga o lance com número diferente e repita uma profundidade abaixo.
- Personalidade com semente fixa: mesma partida ⇒ mesmos eventos, recusas e XP.
- Obediência forçada: em todas as posições de teste com lance único, a recusa nunca ocorre.
- Limite de frustração: nunca mais de 1 recusa em 3 lances.
- Promoção mantém identidade.

## Desempenho das regras (passo 18)
Microbenchmark em `core/regras/src/test/kotlin/regras/desempenho/DesempenhoTest.kt`, com a tag `desempenho`: fica **fora do `test` e do CI**, porque tempo depende da máquina e viraria teste instável. A tarefa também é excluída do Kover (`disabledForTestTasks`), senão o `koverVerify` a executaria (corrigido no passo 20). Rode com:
```powershell
.\gradlew.bat :core:regras:desempenho
```
Medição simples, sem JMH: 5 rodadas de aquecimento do JIT, 7 medidas, mediana. Meta: lances legais em **menos de 1 ms** numa posição de meio-jogo na JVM.

Resultado em 10/11/2026 (Intel Core i5-11400H, JDK 21.0.8, Windows 11):

| Operação | Tempo |
|---|---|
| Lances legais da posição inteira, Kiwipete (48 lances) | 0,025 ms |
| Lances legais da posição inteira, posição 6 da CPW (46 lances) | 0,022 ms |
| Lances legais de uma peça (dama da Kiwipete, o pior caso de um toque) | 0,004 ms |
| Aplicar um lance | 72 ns |
| Aplicar + desfazer (a posição é imutável: desfazer é voltar no histórico) | 80 ns |
| Árbitro (fim de partida) com 1 posição | 0,025 ms |
| Detector de táticas, uma cor | 0,070 ms |
| Velocidade do gerador (perft 4 da Kiwipete) | 1,35 milhão de nós/s |

A meta fica cerca de 40 vezes acima do medido, então não houve otimização. Num aparelho Android intermediário a JVM costuma ser de 5 a 10 vezes mais lenta, o que ainda deixa os lances legais abaixo de 0,3 ms. O passo 22 (animações) e o 35 (motor) medem no aparelho.

## Quadros das animações (passo 22)
Módulo `:benchmark` (`com.android.test`, Macrobenchmark 1.5.0 e UiAutomator 2.4.1, Apache-2.0), fora do CI porque precisa de aparelho ou emulador. O teste `AnimacaoTabuleiroBenchmark` abre a partida e joga 1.e4 e5 2.Cf3 Cc6 3.Bc4 Cf6 4.Cg5 d5 5.exd5 Cxd5 6.O-O tocando nas casas: passa por seleção (pulinho), deslize, duas capturas (queda com susto) e roque. Mede com `FrameTimingMetric` o app no tipo de build `benchmark` (como o release, com a chave de debug e `profileable` só nesse tipo).
```powershell
# com o emulador Pixel_7 (ou um aparelho) ligado
.\gradlew.bat :benchmark:connectedBenchmarkAndroidTest
```
O resultado fica em `benchmark/build/outputs/connected_android_test_additional_output/`.

## Testes de ponta a ponta (passos 27 e 28)
Módulo `:e2e` (`com.android.test` que se instrumenta sozinho, UiAutomator 2.4.1 e `androidx.test:runner` 1.7.0, Apache-2.0), fora do CI porque precisa de emulador. Roda num processo separado do app, por isso consegue matá-lo e abri-lo de novo. `FluxosDaPartidaTest`:
- **processo morto em segundo plano:** joga 1.e4 e5 2.Cf3, vai para a tela inicial, mata o processo com `am kill` (como o sistema faz por falta de memória), abre o app de novo e confere a faixa de lances e o próximo lance;
- **app fechado de vez:** `am force-stop`, abre o app, toca em "Continuar partida" e confere o mesmo;
- **exportar PGN (passo 28):** do histórico, "Compartilhar PGN" abre o Sharesheet com o arquivo `.pgn`, o app continua vivo e o arquivo tem os lances. Esse teste pegou um regex do `Pgn.kt` que a JVM aceita e o Android (ICU) recusa: o app fechava ao exportar.

- **partida contra a IA (passo 33, critério "partida completa contra cada nível sem ANR"):** `PartidaContraIaTest` escolhe "Contra a IA" e o nível no menu e joga as brancas tocando no tabuleiro, com lances legais sorteados (semente fixa por nível). O teste lê a posição da faixa de lances com `San.ler` (por isso o `:e2e` depende do `:core:regras`). O computador responde até o fim da partida; a cada leitura o teste confere que o diálogo de ANR não apareceu, e no fim procura `ANR in` do app no logcat. Para rodar só alguns níveis: `-Pandroid.testInstrumentationRunnerArguments.niveis=1-2-3`. A navegação na tela fica em `AppNaTela`, compartilhada com o `FluxosDaPartidaTest`.

- **medição da partida (passo 35):** `MedicaoDaPartidaTest`, só com `medicao=true`, joga 40 lances contra o Arquimago com o `JogadorNaTela` (o mesmo jogador automático do `PartidaContraIaTest`). Mede pelo shell a CPU (`/proc/<pid>/stat`) do app e dos dois motores, o maior PSS do app, o pico de RSS dos motores e a estimativa do `batterystats` (com `dumpsys battery unplug`, devolvida no fim). Números no doc 07 §6.
  ```powershell
  .\gradlew.bat :e2e:connectedDebugAndroidTest `
    "-Pandroid.testInstrumentationRunnerArguments.class=io.github.alessandrosmarques.xadrezbruxo.e2e.MedicaoDaPartidaTest" `
    "-Pandroid.testInstrumentationRunnerArguments.medicao=true"
  ```

Cada teste começa com `pm clear` (sem partida gravada).
```powershell
# com o emulador Pixel_7 ligado
.\gradlew.bat :e2e:connectedDebugAndroidTest
```
Desde o passo 57, os testes pulam a primeira partida guiada (passo 52) quando ela aparece. Na partida contra a IA, o jogador automático tenta outro lance quando o toque não entra, porque o toque pode cair num balão de fala (passo 49) ou a peça pode recusar (passo 42). Antes disso, os testes de ponta a ponta quebravam num app recém-instalado. O resultado fica em `e2e/build/outputs/androidTest-results/connected/debug/`. Confira o XML: se a instrumentação nem começa (por exemplo, falta do executor), o Gradle pode terminar com "BUILD SUCCESSFUL" e um único caso `testRunFailed`.

## Acessibilidade (passo 57)
- **No emulador, fora do CI:** as checagens do Accessibility Scanner (Accessibility Test Framework, pela `androidx.compose.ui:ui-test-junit4-accessibility`, Apache-2.0, só nos testes instrumentados). Elas cobrem alvo de toque, rótulo legível e texto cortado. Rodam nas telas sem estado do menu, das configurações, dos perfis, do histórico, da partida (começo, painel com balão, fim com resumo) e do exército:
  ```powershell
  .\gradlew.bat :feature:menu:connectedDebugAndroidTest :feature:partida:connectedDebugAndroidTest :feature:exercito:connectedDebugAndroidTest
  ```
  Rode também com a fonte do sistema em 200 %:
  ```powershell
  & "$env:ANDROID_HOME\platform-tools\adb.exe" shell settings put system font_scale 2.0
  ```
  Depois volte com `1.0`. No Robolectric essas checagens não acontecem (um teste com problema de propósito passou), por isso ficam no aparelho. Elas também não medem o contraste do texto do Compose.
- **Na JVM, no CI:**
  - `ContrasteTest` (contraste AA da paleta de texto);
  - `TabuleiroParaOLeitorTest` (descrição e ação de cada casa);
  - capturas com a fonte em 200 % (`fontScale = 2f` no `@Config`).
- **Exceção:** o alvo de toque das casas do tabuleiro (doc 13) é suprimido só para as casas, reconhecidas pela descrição.
- **Resultado em 23/11/2026, no emulador `Pixel_7`:** 8 telas sem nenhum problema, com a fonte em 100 % e em 200 %.
- **Pendente:** o responsável confirma com o app Accessibility Scanner. A imagem do emulador tem a Play Store, então dá para instalar nele.

## Stockfish no aparelho (passos 30 e 31)
`core/motor/src/androidTest/.../ExecutavelStockfishTest` roda o binário empacotado no emulador: confere que está no `nativeLibraryDir` e é executável, que responde `uciok` com `Use NNUE` falso por padrão, que joga um lance da posição inicial (`go depth 10` → `bestmove`) e que sai com `quit` (código 0).

`ClienteUciStockfishTest` (passo 31) usa o `ClienteUci` com o motor real: lance da posição inicial, mate em 1 (`h5f7`, `mate 1`), 3 linhas com `MultiPV 3`, **processo morto com `destroy` durante a análise** (o cliente abre outro e repete a consulta), **cancelamento** (o `stop` encerra a busca em menos de 1 s e o mesmo processo atende a consulta seguinte) e prazo de 500 ms numa busca infinita (resultado parcial em menos de 700 ms, depois de uma busca de aquecimento). Os mesmos casos, mais a trava sem resposta ao `stop`, rodam na JVM e no CI contra o dublê `StockfishFalso` (`ClienteUciTest`).

`CplStockfishTest` (passo 34) reproduz os dois processos do app: o jogador, com lances sorteados, enfrenta o Arquimago, e cada lance dele é analisado enquanto o computador pensa. O teste confere a média da análise abaixo de 1 s e o lance do Arquimago dentro do teto do nível.

`ConfiguracoesDoMotorTest` (passo 35, só com `-Pandroid.testInstrumentationRunnerArguments.medicao=true`) compara Threads e Hash no tempo do Arquimago: profundidade, nós, CPU por lance e pico de memória do processo (doc 07 §6).

`NiveisIaStockfishTest` (passo 32) joga um lance de cada nível da IA em 4 posições e confere que o lance é legal e que o tempo fica abaixo do `tempo_maximo_ms` do `balanceamento.json` (RNF-04).

Fora do CI, como o `:e2e`:
```powershell
.\gradlew.bat :core:motor:connectedDebugAndroidTest
```

### Mini-torneio dos níveis (passo 32)
`TorneioDeNiveisTest` joga 8 partidas por par de níveis vizinhos e falha se o nível de cima não fizer mais da metade dos pontos (resultado no doc 07 §4). Leva cerca de 25 min, por isso só roda quando pedido; `pares` escolhe os pares pelo número do nível de baixo (ex.: `pares=1-2`):
```powershell
.\gradlew.bat :core:motor:connectedDebugAndroidTest `
  "-Pandroid.testInstrumentationRunnerArguments.class=io.github.alessandrosmarques.xadrezbruxo.motor.ia.TorneioDeNiveisTest" `
  "-Pandroid.testInstrumentationRunnerArguments.torneio=true"
```
O placar sai no logcat com a etiqueta `Torneio`. Grave-o no computador durante a rodada (`adb logcat -s Torneio:I > torneio.txt`): se o emulador cair, o Gradle não guarda o logcat.
O resultado fica em `core/motor/build/outputs/androidTest-results/connected/debug/`. O `armeabi-v7a` só roda em aparelho ARM de 32 bits, não no emulador.

## PGN em outro programa (passo 28)
O PGN exportado é conferido por um leitor independente do nosso: o gerador de lances em Python da habilidade do Copilot (`copilot-studio/narrador-xadrez-bruxo/scripts/xadrez.py`, validado por perft), que aplica cada SAN num tabuleiro próprio. O `ExportarPgnTest` grava exemplos em `core/dominio/build/pgn-exportado/` (en passant, promoção, os dois roques, várias partidas num arquivo), e o arquivo que o app gravou no emulador está em `docs/visual/capturas/passo28-exportado.pgn`. Os três passaram, com os lances legais e o resultado certo. Para conferir num programa comum, abra o arquivo no Lichess (Ferramentas → Importar partida) ou no SCID.

Resultado em 11/11/2026, emulador `Pixel_7` (Android 16, x86_64, GPU do host), 5 repetições, 1.588 quadros:

| Métrica | P50 | P90 | P95 | P99 | Máximo |
|---|---|---|---|---|---|
| Duração do quadro na CPU (ms) | 3,7 | 5,0 | 5,6 | 6,7 | 13,3 |
| Atraso além do prazo (ms; negativo = folga) | −9,2 | −2,8 | −2,2 | −1,2 | 1,1 |

Nenhum quadro passou de 16,7 ms de CPU; 6 de 1.588 (0,4 %) terminaram até 1,1 ms além do prazo. Antes da otimização (peças redesenhadas forma a forma a cada quadro) a mediana já atrasava 2,9 ms e o P99 28 ms; a correção foi gravar casas, moldura e cada desenho de peça em camadas na GPU (`CamadasDoTabuleiro`), regravadas só quando mudam. Medir de novo num aparelho real nos passos 35 e 57.

## Qualidade estática
ktlint, detekt, Android Lint (`warningsAsErrors` para segurança e i18n), Kover (≥ 80% em `:core:regras` e `:core:personalidade`), verificação das regras de dependência entre módulos (doc 04), verificação de licenças das dependências.

## GitHub Actions
| Workflow | Gatilho | Passos |
|---|---|---|
| `ci.yml` | PR, push na `main` e manual | JDK 21, `gradle/actions/setup-gradle` (cache e validação do wrapper), plataforma Android 37.2, `verificarArquitetura ktlintCheck detekt detektMain lint test verifyRoborazziDebug koverVerify assembleDebug`, APK de debug como artefato (14 dias); relatórios como artefato quando falha. Validação das falas entra com o banco de falas (doc 06). |
| `instrumentado.yml` | PR com rótulo `instrumentado` e diário | emulador (`reactivecircus/android-emulator-runner`), `connectedDebugAndroidTest` |
| `stockfish.yml` | — | **não será criado** (passo 30): os binários são versionados, e o `ci.yml` confere as somas pelo `verificarStockfish`, que roda em todo build |
| `release.yml` | tag `v*` | `bundleRelease` assinado com segredos do repositório, anexa AAB e código-fonte à release (GPL) |

Fluxo de trabalho: *trunk-based* com branches curtas, PR obrigatório, CI verde e revisão (skill `revisao-arquitetura`) antes do merge; Conventional Commits em pt-BR (`feat:`, `fix:` …).
