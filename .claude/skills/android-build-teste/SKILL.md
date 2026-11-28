---
name: android-build-teste
description: Comandos PowerShell para compilar, testar, analisar e instalar o XadrezBruxo (Gradle, emulador, adb, Stockfish/NDK) e para diagnosticar o ambiente. Use ao rodar build, testes, lint, instalar no emulador ou quando o build falhar.
---

# Build e teste (Windows, PowerShell)

Pré-requisitos: JDK 21 (`JAVA_HOME` em `C:\Program Files\Android\openjdk\jdk-21.0.8`; o JBR 25 do Android Studio não serve, ver abaixo), `ANDROID_HOME`, NDK 30.0.16248370 e CMake 4.1.2, todos já configurados nesta máquina. Se faltar algo, veja a seção “Preparar o ambiente” do README.

Se o terminal foi aberto antes da configuração, as variáveis não aparecem nele. Reabra o terminal ou recarregue na sessão:
```powershell
$env:JAVA_HOME = [Environment]::GetEnvironmentVariable('JAVA_HOME','User')
$env:ANDROID_HOME = [Environment]::GetEnvironmentVariable('ANDROID_HOME','User')
$env:Path = [Environment]::GetEnvironmentVariable('Path','Machine') + ';' + [Environment]::GetEnvironmentVariable('Path','User')
```

## Diagnóstico do ambiente
```powershell
java -version
echo $env:JAVA_HOME; echo $env:ANDROID_HOME
Get-ChildItem "$env:ANDROID_HOME\ndk" -ErrorAction SilentlyContinue | Select-Object Name
& "$env:ANDROID_HOME\platform-tools\adb.exe" devices
sdkmanager --list_installed
```
Erro “Android Gradle plugin requires Java 17” → `JAVA_HOME` ainda no JDK 11; reabra o terminal após corrigir.
Erro do detekt só com um número de versão (`> 25.0.3`) ou “Invalid value (25) passed to --jvm-target” → o Gradle está no JDK 25. Confira `.\gradlew.bat -v` (linha *Daemon JVM*); se vier de `gradle/gradle-daemon-jvm.properties`, deixe `toolchainVersion=21` nele.
Erro “requires … compile against version 37” → falta `sdkmanager --install "platforms;android-37.2"`.

**Detekt e tipos:** `detektMain` (com análise de tipos, pega `!!`) só existe nos módulos JVM (`:core:regras`, `:core:personalidade`, `:core:dominio`). Nos módulos Android o detekt 1.23 roda sem tipos (`detekt`) porque ainda não suporta o AGP 9. A regra do `!!` ali é conferida na revisão.
**`tasks --all` falha** em módulos com Compose (prévia da variante release sem teste unitário no AGP 9.5). Use o nome da tarefa direto em vez de listar todas.

## Gradle
Gradle 9.8.2 (wrapper), AGP 9.5, Kotlin 2.4; `compileSdk` 37.2 (`platforms;android-37.2`), `targetSdk` 36, `minSdk` 26. Versões em `gradle/libs.versions.toml`; configuração comum nos plugins de convenção de `build-logic/convention` (`xadrezbruxo.android.application`, `.android.library`, `.android.compose`, `.android.hilt`, `.jvm.library`).
```powershell
.\gradlew.bat verificarArquitetura ktlintCheck detekt detektMain lint test verifyRoborazziDebug koverVerify assembleDebug   # verificação completa (= CI)
.\gradlew.bat ktlintFormat                    # corrige a formatação
.\gradlew.bat assembleDebug                      # build
.\gradlew.bat test                               # unitários JVM (todos os módulos, inclusive telas com Robolectric)
.\gradlew.bat :feature:menu:testDebugUnitTest --rerun   # repetir um teste de tela mesmo sem mudança
.\gradlew.bat verificarArquitetura               # regras de dependência entre módulos (doc 04)
.\gradlew.bat :core:regras:test --tests "*Perft*" # só perft (~10 s)
python ferramentas\perft-divide.py "<FEN>" 3       # divide do oráculo, para comparar quando o perft falhar
.\gradlew.bat :core:regras:desempenho             # microbenchmark das regras (fora do CI; números no doc 09)
.\gradlew.bat verifyRoborazziDebug                # compara as capturas de tela com as referências
.\gradlew.bat :core:ui:recordRoborazziDebug       # regrava as referências (só depois de aprovar a arte)
.\gradlew.bat :benchmark:connectedBenchmarkReleaseAndroidTest  # quadros e abertura a frio (emulador ligado; desinstala o app no fim; doc 09)
.\gradlew.bat :app:generateBaselineProfile     # gera o Baseline Profile (emulador ligado; versionado em app/src/release/generated)
.\gradlew.bat :e2e:connectedDebugAndroidTest           # matar o processo e retomar (emulador ligado; confira o XML em e2e/build/outputs)
.\gradlew.bat :feature:menu:connectedDebugAndroidTest :feature:partida:connectedDebugAndroidTest :feature:exercito:connectedDebugAndroidTest  # checagens do Accessibility Scanner (ATF) nas telas; rode também com a fonte em 2.0 (doc 09)
.\gradlew.bat ktlintCheck detekt lint            # qualidade estática
.\gradlew.bat koverVerify                        # cobertura mínima
.\gradlew.bat connectedDebugAndroidTest          # instrumentados (emulador ligado)
.\gradlew.bat installDebug                       # instalar no aparelho/emulador
```

## Emulador
```powershell
& "$env:ANDROID_HOME\emulator\emulator.exe" -list-avds
& "$env:ANDROID_HOME\emulator\emulator.exe" -avd <nome> -no-snapshot-load
& "$env:ANDROID_HOME\platform-tools\adb.exe" logcat -s XadrezBruxo Motor Dialogo
```

## Stockfish
```powershell
.\third_party\stockfish\build.ps1          # Stockfish 15.1 sem NNUE para as três ABIs (saida\<abi>\stockfish)
.\third_party\stockfish\build.ps1 -Limpar  # do zero: baixa a tag, confere o SHA-256 e compila
.\third_party\stockfish\build.ps1 -Instalar # copia para core\motor\src\main\jniLibs\<abi>\libstockfish.so e regrava o SHA256SUMS
.\gradlew.bat :core:motor:verificarStockfish  # confere os .so versionados (roda sozinho antes do build)
.\gradlew.bat :core:motor:connectedDebugAndroidTest # o motor no emulador: uciok, bestmove, quit, o ClienteUci e o tempo de cada nível da IA
# mini-torneio dos níveis (~25 min, doc 09): acrescente "-Pandroid.testInstrumentationRunnerArguments.class=io.github.alessandrosmarques.xadrezbruxo.motor.ia.TorneioDeNiveisTest" "-Pandroid.testInstrumentationRunnerArguments.torneio=true"
# simulação de balanceamento da personalidade (~2 min, JVM, doc 05 §2.6): relatório em core/dominio/build/simulacao/
.\gradlew.bat :core:dominio:simularBalanceamento
# roteiro de gravação (CSV para o Excel) e cobertura de áudio das falas (doc 06): em core/dialogo/build/roteiro/
.\gradlew.bat :core:dialogo:gerarRoteiroDeAudio
```
Detalhes, mudança na fonte e teste no emulador: `third_party/stockfish/LEIA-ME.md` (ADR-010). Os `.so` são versionados; `packaging.jniLibs.useLegacyPackaging = true` no `app` e no `core/motor`. Falha no `verificarStockfish`? Alguém trocou um binário sem o `-Instalar`.

## Regras
- Rode `test` e `ktlintCheck detekt lint` antes de dizer que algo está pronto; relate falhas com a saída.
- Não use `--no-verify` nem desligue verificações para passar no CI.
