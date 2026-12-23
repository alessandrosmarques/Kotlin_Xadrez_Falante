# Xadrez

Jogo de xadrez para Android em que as peças são personagens: falam com o jogador (com sotaques), dão dicas, confiam ou desconfiam de quem as comanda — podendo até se recusar a mover — e ficam mais sábias a cada partida. As regras do tabuleiro seguem 100% a FIDE.

**Repositório:** [github.com/alessandrosmarques/Kotlin_Xadrez_Falante](https://github.com/alessandrosmarques/Kotlin_Xadrez_Falante), público, sob a GPLv3 (desde 23/12/2026; o histórico até o PR #75 está no repositório antigo, privado, `Kotlin_Xadrez`). O jogo se chama **Xadrez** desde 07/12/2026 (antes, XadrezBruxo); o nome antigo ficou só no código (pacotes `io.github.alessandrosmarques.xadrezbruxo`, classes, projeto Gradle e pasta). O *application ID* é `br.app.asmsg.xadrez` (08/12/2026).

**Status:** marcos M0 a M5 prontos e M6 (qualidade e lançamento) em andamento: passos 1 a 59 concluídos (o playtest com 5 pessoas foi em 01/12/2026, [relatório](docs/playtest/relatorio-2026-12-01.md)); falta o passo 60, a publicação da v1.0.0. O que o jogo faz está no [manual do jogador](docs/manual-do-jogador.md); o histórico de cada passo, com as evidências, fica no [Andamento do plano](docs/14-plano-v1.md#andamento).

**O que a v1 tem:**
- Xadrez FIDE completo (`:core:regras`: lances legais validados por perft, empates, SAN/PGN, detector de táticas), contra a IA (Stockfish 15.1 em 7 níveis, de Aprendiz a Arquimago) ou 2 jogadores no mesmo aparelho, com relógio opcional.
- 16 peças, chamadas pelo tipo (Rei, Dama, Torre...), com sotaque e temperamento, confiança, moral, recusa (nunca quando a peça é obrigada), sabedoria que dá dicas cada vez melhores e XP guardados entre partidas; até 4 perfis, cada um com o seu exército.
- 406 falas em pt-BR: os peões nos 7 sotaques regionais e estrangeiros e as outras peças em português culto e arcaico, em balões, inclusive comentários dos lances, com áudio opcional por peça; primeira partida guiada pelas próprias peças.
- Histórico e exportação em PGN, skins Clássica e Bruxaria, ícone do tabuleiro com o peão.
- Acessibilidade: tabuleiro jogável com o leitor de tela, contraste AA e fonte grande.
- Release com R8 e Baseline Profile: abre em ~0,3 s e baixa ~2,7 MB por ABI (medido num moto g54, doc 09).

- Kotlin + Jetpack Compose, Android 8.0+ (API 26)
- IA offline com Stockfish (níveis por ELO)
- Modos do MVP: contra a IA e 2 jogadores no mesmo aparelho
- Falas em balões a partir de um banco JSON. Cada fala tem um id e pode ter áudio por peça (liga/desliga no jogo). As 16 peças têm voz: vozes neurais geradas no computador com Kokoro e Piper, de licença livre, escolhidas peça a peça e no ritmo do temperamento (como gerar no [doc 06](docs/06-dialogos-voz.md)). O jogador também pode gravar as falas de cada peça com a própria voz, como no Waze ([ADR-012](docs/adr/ADR-012-voz-do-jogador.md)).
- Gratuito, sem anúncios, código aberto sob **GPLv3**

## Documentação
Comece por [docs/00-indice.md](docs/00-indice.md). Destaques:
- [Requisitos funcionais](docs/02-requisitos-funcionais.md) e [não funcionais](docs/03-requisitos-nao-funcionais.md)
- [Arquitetura](docs/04-arquitetura.md)
- [Modelo de personalidade](docs/05-modelo-personalidade.md) — confiança, moral, recusa, sabedoria e XP
- [Roadmap](docs/11-roadmap.md), [plano da v1 em 60 passos](docs/14-plano-v1.md) e [equipe](docs/12-equipe.md)
- [Padrões de código](docs/15-padroes-codigo.md)
- [Manual do jogador](docs/manual-do-jogador.md)
- [Livro: Construindo o Xadrez](docs/livro/README.md) — curso do zero, um PDF por etapa (`gerar_livro.py` e `exportar_pdf.ps1`)
- [Tutorial de desenvolvimento](docs/tutorial/README.md) — PDF no padrão ABNT com o passo a passo para reproduzir o projeto no VS Code (`gerar_tutorial.py` e `exportar_pdf.ps1` o regeneram)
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
O app não pede `INTERNET` e não coleta dados. O microfone (`RECORD_AUDIO`) só é pedido quando o jogador grava a própria voz para as falas, e a gravação fica no aparelho, em `filesDir/vozes`, fora do backup (ADR-012). As partidas, o exército e os perfis ficam num banco Room no aparelho, e as configurações no DataStore; o backup do Android leva só esses dois para a conta Google do próprio jogador, e só com criptografia de ponta a ponta (doc 08). Mudanças no esquema do banco passam por migração testada (`core/dados/.../Migracoes.kt`, `MigracoesTest`).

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
