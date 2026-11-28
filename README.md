# XadrezBruxo

Jogo de xadrez para Android em que as peças são personagens: falam com o jogador (com sotaques), dão dicas, confiam ou desconfiam de quem as comanda — podendo até se recusar a mover — e ficam mais sábias a cada partida. As regras do tabuleiro seguem 100% a FIDE.

**Repositório:** [github.com/alessandrosmarques/xadrezbruxo](https://github.com/alessandrosmarques/xadrezbruxo), privado até a v1.

**Status:** marcos M0 a M5 prontos; o próximo é o M6 (qualidade e lançamento). Os testes com 3 pessoas dos passos 43 e 52 foram feitos em 28/11/2026, sem nada a alterar. Prontos: a fundação (M0); as regras FIDE em `:core:regras` (modelo 0x88, FEN, lances legais, perft, empates, SAN/PGN, táticas); o tabuleiro jogável com o modo 2 jogadores, partidas salvas e histórico em PGN (M1); o Stockfish 15.1 empacotado, o cliente UCI com fila, prazos, cancelamento e reinício (passo 31) os 7 níveis da IA, de Aprendiz a Arquimago, conferidos num mini-torneio (passo 32), o modo contra a IA no menu e na tela, com nível e cor (passo 33), e a avaliação de cada lance do jogador (CPL) em segundo plano, num processo próprio (passo 34). O desempenho do motor foi medido numa partida de 40 lances, e a configuração foi ajustada para 1 thread e 16 MB (passo 35). O `balanceamento.json` tem todos os números do modelo de personalidade, validados (passo 36). Os catálogos de sotaques e temperamentos e o elenco dos 16 personagens estão carregados e validados, e cada peça no tabuleiro sabe quem é, inclusive o peão promovido (passo 37). A confiança e a moral das peças seguem as tabelas do doc 05 (passo 38), e a peça reclama ou recusa conforme a confiança, nunca quando é obrigada a jogar (passo 39). As peças ganham XP pelo que fazem na partida e sobem de nível entre partidas (passo 40). As peças dão dicas pelo botão "Dica" ou sozinhas ao serem tocadas, com o alcance do nível de sabedoria: o aprendiz só vê o próprio lance; o arquimago alerta as táticas do adversário e explica o plano (passo 41). Cada lance já mexe na confiança, na moral e no XP das peças, que ficam guardados entre partidas. A peça pode reclamar ou recusar, e desfazer e refazer voltam exatamente ao mesmo estado (passo 42). Na tela, cada peça mostra o humor no rosto, o painel da peça tocada traz confiança, sabedoria e XP, e a moral do exército aparece no painel do jogador (passo 43). No fim da partida, o cartão de resultado mostra como cada peça saiu: confiança, XP, níveis conquistados e a moral, com uma fala de encerramento (passo 44). Uma simulação de 1.200 partidas calibrou recusas e reclamações: o jogador médio vê de 1 a 3 recusas por partida (passo 45). As falas das peças têm um esquema validado no CI: um JSON com erro quebra o build com a lista do que corrigir (passo 46). O banco tem 287 falas em pt-BR, nos 7 sotaques (passo 47). Cada peça escolhe a fala pelo sotaque e pelo temperamento, sem repetir as últimas, e diz as casas por extenso ("é quatro") (passo 48). As peças falam em balões sobre o tabuleiro, um por vez, e a recusa sempre aparece (passo 49). Cada fala pode ganhar áudio: basta pôr o `.ogg` com o id da fala na pasta de áudio, e ele toca quando o "Áudio das falas" estiver ligado (passo 50). Uma tarefa do build gera o roteiro de gravação das falas em CSV para o Excel e o relatório de quais falas já têm áudio (passo 51). Na primeira partida, as próprias peças se apresentam em balões e explicam a confiança, a recusa e a dica; dá para pular (passo 52). Até 4 perfis no mesmo aparelho, cada um com o seu exército, escolhidos no menu (passo 53). A tela do exército mostra a ficha de cada personagem, com histórico, moral, renomear e reiniciar (passo 54). As configurações (balões, frequência e áudio das falas, recusas, girar o tabuleiro e reduzir animações) ficam gravadas, e os créditos mostram as licenças (passo 55). As peças do exército podem vestir a skin Clássica ou a Bruxaria (estrela no corpo e chapéu de bruxo no peão, nas cores do jogo), uma a uma ou todas de uma vez (passo 56). Acessibilidade (passo 57): o tabuleiro pode ser jogado com o leitor de tela, os textos têm contraste AA e as telas aguentam a fonte do sistema em 200 %. Falta o playtest com 5 pessoas (kit em [docs/playtest/](docs/playtest/README.md)). Depois do primeiro teste com pessoas, a peça que recusa pode ser convencida: tocar nela de novo é insistir, e ela cede depois de 1 a 3 toques, mas perde confiança (a faixa só diz que ela recusou: insistir o jogador descobre sozinho). Os balões de fala podem ser desligados nas configurações. O app tem ícone próprio: o peão bruxo (gerado por `docs/visual/icone/gerar_icone.py`). O release sai com R8 e Baseline Profile; abre em ~0,3 s e tem ~2,7 MB de download por ABI, medido no emulador e num moto g54 (passo 58, doc 09). Andamento em [docs/14-plano-v1.md](docs/14-plano-v1.md#andamento).

- Kotlin + Jetpack Compose, Android 8.0+ (API 26)
- IA offline com Stockfish (níveis por ELO)
- Modos do MVP: contra a IA e 2 jogadores no mesmo aparelho
- Falas em balões a partir de um banco JSON. Cada fala tem um id que aponta para um áudio opcional (liga/desliga no jogo). A v1 sai sem voz.
- Gratuito, sem anúncios, código aberto sob **GPLv3**

## Documentação
Comece por [docs/00-indice.md](docs/00-indice.md). Destaques:
- [Requisitos funcionais](docs/02-requisitos-funcionais.md) e [não funcionais](docs/03-requisitos-nao-funcionais.md)
- [Arquitetura](docs/04-arquitetura.md)
- [Modelo de personalidade](docs/05-modelo-personalidade.md) — confiança, moral, recusa, sabedoria e XP
- [Roadmap](docs/11-roadmap.md), [plano da v1 em 60 passos](docs/14-plano-v1.md) e [equipe](docs/12-equipe.md)
- [Padrões de código](docs/15-padroes-codigo.md)
- [Identidade visual](docs/13-identidade-visual.md) — wireframe aprovado em `docs/visual/wireframe-tabuleiro.jpg` (regerar com `.\docs\visual\renderizar.ps1`)
- [ADRs](docs/adr/) e [riscos](docs/riscos-questoes-abertas.md)

## Preparar o ambiente (Windows, PowerShell)
Ambiente configurado nesta máquina em 03/11/2026:

| Item | Versão / local |
|---|---|
| `JAVA_HOME` (usuário) | **JDK 21** (`C:\Program Files\Android\openjdk\jdk-21.0.8`). Sobrepõe o JDK 11 definido para a máquina. Não use JDK 25: o detekt 1.23 não roda nele. |
| `ANDROID_HOME` (usuário) | `%LOCALAPPDATA%\Android\Sdk` |
| `Path` (usuário) | `platform-tools`, `emulator` e `cmdline-tools\latest\bin` do SDK |
| SDK | plataformas 34, 36 e **37.2** (`compileSdk`); build-tools 35–37; imagem de sistema 36 |
| Command-line tools | `cmdline-tools\latest` (sdkmanager, avdmanager) |
| NDK / CMake | 30.0.16248370 / 4.1.2 |
| Emulador | AVD `Pixel_7` (API 36) |
| GitHub CLI | `gh` 2.103.3 (winget) |

Para reproduzir em outra máquina:
1. **JDK 21** (17 a 24 funcionam; 25 não, por causa do detekt 1.23). O JBR do Android Studio 2026.2 é JDK 25, então use um JDK 21 à parte. No Studio, escolha o mesmo JDK em *Settings › Build Tools › Gradle › Gradle JDK*.
   ```powershell
   [Environment]::SetEnvironmentVariable('JAVA_HOME', 'C:\Program Files\Android\openjdk\jdk-21.0.8', 'User')
   ```
   Se o Studio criar `gradle/gradle-daemon-jvm.properties` (ignorado pelo Git), ele manda no JDK do Gradle: deixe `toolchainVersion=21` ou apague o arquivo.
2. **ANDROID_HOME e Path:**
   ```powershell
   $sdk = "$env:LOCALAPPDATA\Android\Sdk"
   [Environment]::SetEnvironmentVariable('ANDROID_HOME', $sdk, 'User')
   $p = [Environment]::GetEnvironmentVariable('Path', 'User')
   [Environment]::SetEnvironmentVariable('Path', "$p;$sdk\platform-tools;$sdk\emulator;$sdk\cmdline-tools\latest\bin", 'User')
   ```
3. **Command-line tools:** pelo Android Studio (SDK Tools › *Android SDK Command-line Tools*) ou pelo zip oficial em developer.android.com/studio, extraído em `%LOCALAPPDATA%\Android\Sdk\cmdline-tools\latest`.
4. **NDK e CMake:**
   ```powershell
   sdkmanager --install "ndk;30.0.16248370" "cmake;4.1.2"
   ```
5. **GitHub CLI:**
   ```powershell
   winget install --id GitHub.cli
   gh auth login
   ```
6. Reabra o terminal e confira: `java -version` (21), `echo $env:ANDROID_HOME`, `adb version`, `sdkmanager --list_installed`, `gh --version`.

## Compilar e verificar
```powershell
.\gradlew.bat verificarArquitetura ktlintCheck detekt detektMain lint test verifyRoborazziDebug koverVerify assembleDebug
```
É o mesmo comando do CI (`.github/workflows/ci.yml`), que roda em todo PR e push na `main` e publica o APK de debug como artefato. O APK de debug sai em `app\build\outputs\apk\debug\`. Mais comandos na skill [`.claude/skills/android-build-teste`](.claude/skills/android-build-teste/SKILL.md).

Testes: JUnit 5 e Kotest em todos os módulos; telas Compose rodam na JVM com Robolectric (sem emulador, entram no CI). Utilitários compartilhados (semente fixa, posições por FEN, dispatcher de teste) ficam em `:core:testes`; ver [doc 15 §11](docs/15-padroes-codigo.md). O primeiro teste com Robolectric baixa a imagem do Android 16 do Maven Central (só na primeira vez).

## Estrutura
```
docs/                 documentação técnica e ADRs
docs/visual/          wireframe aprovado (JPG), fonte SVG/HTML e script de renderização
docs/exemplos/        arquivo Kotlin de referência do guia de código
config/detekt/        regras do detekt (ktlint em .editorconfig)
.claude/skills/       skills do projeto (domínio, build/teste, revisão, identidade visual, segurança)
.claude/agents/       subagentes por papel (ver docs/12-equipe.md)
copilot-studio/       habilidade equivalente para um agente do Copilot Studio
app/                  aplicativo (Activity única, navegação, injeção de dependências)
feature/              telas: menu, partida, exercito
core/                 ui, dominio, regras, personalidade, motor, dialogo, dados, testes (doc 04)
ferramentas/          scripts de apoio ao desenvolvimento (perft-divide.py: divide pelo oráculo Python)
benchmark/            Macrobenchmark e Baseline Profile no aparelho ou emulador (fora do CI, ver doc 09)
e2e/                  testes de ponta a ponta com UiAutomator (matar o processo e retomar; fora do CI, ver doc 09)
third_party/stockfish/ Stockfish 15.1 sem NNUE: versão fixada, build.ps1 (NDK + CMake), SHA256SUMS dos .so em core/motor/src/main/jniLibs, licença (ADR-010)
build-logic/          plugins de convenção do Gradle
gradle/               catálogo de versões (libs.versions.toml) e wrapper
LICENSE               GPLv3
```

## Dados e privacidade
O app não pede `INTERNET` e não coleta dados. As partidas ficam num banco Room no aparelho; o backup do Android leva só esse banco para a conta Google do próprio jogador, e só com criptografia de ponta a ponta (doc 08). Mudanças no esquema do banco passam por migração testada (`core/dados/.../Migracoes.kt`, `MigracoesTest`).

## Habilidade para o Copilot Studio
`copilot-studio/narrador-xadrez-bruxo/` é uma Agent Skill que faz, num agente do Copilot Studio, o trabalho central do jogo sobre um arquivo enviado: recebe uma partida em **PGN**, valida cada lance pelas regras FIDE e aplica o modelo de personalidade (confiança, moral, sabedoria e XP do [doc 05](docs/05-modelo-personalidade.md)), gerando um relatório narrado pelas peças. Sem o Stockfish, a qualidade do lance é estimada por material (heurística documentada no `SKILL.md`).

- Testar localmente:
  ```powershell
  python copilot-studio\narrador-xadrez-bruxo\scripts\perft.py
  python copilot-studio\narrador-xadrez-bruxo\scripts\narrar.py copilot-studio\narrador-xadrez-bruxo\assets\exemplo.pgn --saida copilot-studio\narrador-xadrez-bruxo\saida
  ```
- Recriar o `.zip` (use o `tar` do Windows, não o do Git Bash):
  ```powershell
  cd copilot-studio
  Remove-Item narrador-xadrez-bruxo.zip -ErrorAction SilentlyContinue
  & "$env:SystemRoot\System32\tar.exe" -a -c -f narrador-xadrez-bruxo.zip -C narrador-xadrez-bruxo SKILL.md scripts assets
  & "$env:SystemRoot\System32\tar.exe" -tf narrador-xadrez-bruxo.zip
  ```
- Substituir no agente: Copilot Studio › agente › *Skills* › remover a versão anterior de `narrador-xadrez-bruxo` › *Adicionar* › carregar o novo `.zip` › publicar o agente.

## Licença
GPLv3 — ver [LICENSE](LICENSE). O Stockfish é distribuído sob a mesma licença.
