# 09 — Qualidade e CI

## Pirâmide de testes
| Camada | Ferramenta | Foco |
|---|---|---|
| Unitário JVM | JUnit 5, Kotest assertions, Turbine (Flow), `kotlinx-coroutines-test` | `:core:regras` (perft, FEN/PGN/SAN, empates, detector de táticas), `:core:personalidade` (gatilhos, moral, recusa, XP, obediência forçada), casos de uso, ViewModels |
| Tela na JVM | Robolectric + Compose UI Test (JUnit 4, rodado pelo motor Vintage) | telas Compose sem emulador, no CI (ex.: `TelaMenuTest`) |
| Captura de tela | Roborazzi (Apache-2.0) sobre o Robolectric | arte das peças e telas contra referências versionadas em `src/test/screenshots/` (`verifyRoborazziDebug` no CI, 1 % de tolerância); regravar com `recordRoborazziDebug` só depois de aprovar a mudança |
| Contrato | JUnit + binário Stockfish do host | cliente UCI contra um motor real (no CI Linux, Stockfish compilado para x86_64) |
| Instrumentado | AndroidX Test, Compose UI Test | fluxos: nova partida, lance, recusa, fim de partida; Room (migrações); TTS com motor falso |
| Desempenho | Macrobenchmark | inicialização, fps do tabuleiro, tempo de resposta da IA |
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

## Qualidade estática
ktlint, detekt, Android Lint (`warningsAsErrors` para segurança e i18n), Kover (≥ 80% em `:core:regras` e `:core:personalidade`), verificação das regras de dependência entre módulos (doc 04), verificação de licenças das dependências.

## GitHub Actions
| Workflow | Gatilho | Passos |
|---|---|---|
| `ci.yml` | PR, push na `main` e manual | JDK 21, `gradle/actions/setup-gradle` (cache e validação do wrapper), plataforma Android 37.2, `verificarArquitetura ktlintCheck detekt detektMain lint test verifyRoborazziDebug koverVerify assembleDebug`, APK de debug como artefato (14 dias); relatórios como artefato quando falha. Validação das falas entra com o banco de falas (doc 06). |
| `instrumentado.yml` | PR com rótulo `instrumentado` e diário | emulador (`reactivecircus/android-emulator-runner`), `connectedDebugAndroidTest` |
| `stockfish.yml` | mudança em `third_party/stockfish/` | compila as 3 ABIs com o NDK, publica como artefato |
| `release.yml` | tag `v*` | `bundleRelease` assinado com segredos do repositório, anexa AAB e código-fonte à release (GPL) |

Fluxo de trabalho: *trunk-based* com branches curtas, PR obrigatório, CI verde e revisão (skill `revisao-arquitetura`) antes do merge; Conventional Commits em pt-BR (`feat:`, `fix:` …).
