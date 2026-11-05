---
name: android-build-teste
description: Comandos PowerShell para compilar, testar, analisar e instalar o XadrezBruxo (Gradle, emulador, adb, Stockfish/NDK) e para diagnosticar o ambiente. Use ao rodar build, testes, lint, instalar no emulador ou quando o build falhar.
---

# Build e teste (Windows, PowerShell)

Pré-requisitos: JDK 17+ (`JAVA_HOME` no JBR do Android Studio, hoje JDK 21), `ANDROID_HOME`, NDK 30.0.16248370 e CMake 4.1.2, todos já configurados nesta máquina. Se faltar algo, veja a seção “Preparar o ambiente” do README.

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

## Gradle (a partir do M0)
```powershell
.\gradlew.bat assembleDebug                      # build
.\gradlew.bat test                               # unitários JVM (todos os módulos)
.\gradlew.bat :core:regras:test --tests "*Perft*" # só perft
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
.\third_party\stockfish\build.ps1   # compila as ABIs e copia para core\motor\src\main\jniLibs
```
Conferir que `libstockfish.so` existe em cada ABI e que `packaging.jniLibs.useLegacyPackaging = true`.

## Regras
- Rode `test` e `ktlintCheck detekt lint` antes de dizer que algo está pronto; relate falhas com a saída.
- Não use `--no-verify` nem desligue verificações para passar no CI.
