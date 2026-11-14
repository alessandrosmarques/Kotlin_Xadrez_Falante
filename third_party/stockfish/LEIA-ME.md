# Stockfish no XadrezBruxo

Motor de xadrez da IA, das dicas e do CPL (doc 07). É um programa à parte, executado como processo e controlado por UCI (ADR-002).

- **Versão:** Stockfish 15.1, fixada em [`VERSION`](VERSION) (tag, URL e SHA-256 do pacote de fonte).
- **Sem rede NNUE:** compilado com a avaliação clássica, para caber no limite de download (ADR-010).
- **Licença:** GPLv3, a mesma do XadrezBruxo. O texto e os autores do Stockfish estão em [`licenca/`](licenca/): `Copying.txt` e `AUTHORS`, copiados da tag.
- **Fonte original:** <https://github.com/official-stockfish/Stockfish/tree/sf_15.1>

## Mudança na fonte (GPLv3 §5a)
O `build.ps1` faz uma única alteração no código do Stockfish antes de compilar, em 14/11/2026:

- `src/ucioption.cpp`: o padrão da opção `Use NNUE` passa de `true` para `false`. Sem isso, o binário compilado sem a rede (`NNUE_EMBEDDING_OFF`) sairia no primeiro `go` procurando o arquivo da rede.

O resto da fonte é o da tag, sem mudança.

## Compilar
Requisitos: Windows com `ANDROID_HOME` apontando para o SDK, com o NDK 30.0.16248370 e o CMake 4.1.2 (o CMake traz o Ninja). Não precisa de make, Python nem Visual Studio.

```powershell
.\third_party\stockfish\build.ps1            # as três ABIs
.\third_party\stockfish\build.ps1 -Limpar    # do zero: apaga fonte, construção e saída
.\third_party\stockfish\build.ps1 -Abis x86_64
.\third_party\stockfish\build.ps1 -Instalar   # compila e instala no app (jniLibs + SHA256SUMS)
```

O script:
1. baixa o pacote da tag e confere o SHA-256;
2. aplica a mudança acima;
3. compila com [`CMakeLists.txt`](CMakeLists.txt), com as mesmas opções do Makefile do Stockfish para o NDK (`-O3`, LTO, `c++_static`, popcnt, NEON no ARM, SSE4.1 no x86_64);
4. tira os símbolos com `llvm-strip`.

Saída em `saida\<abi>\stockfish`, fora do Git, junto com `fonte\` e `construcao\`.

## Instalar no app (passo 30)
Com `-Instalar`, o script copia cada binário para `core\motor\src\main\jniLibs\<abi>\libstockfish.so` e regrava o [`SHA256SUMS`](SHA256SUMS). Os `.so` e o arquivo de somas são **versionados no Git**: o CI e qualquer clone compilam o app sem o NDK. O build confere as somas (`:core:motor:verificarStockfish`) e falha se um binário mudar sem o `-Instalar`. Ao trocar de versão, rode `build.ps1 -Limpar -Instalar` e versione os `.so` e o `SHA256SUMS` juntos.

No aparelho, o Android extrai o binário para o `nativeLibraryDir` e o app o executa de lá (`ExecutavelStockfish`, doc 07). Teste no emulador ligado: `.\gradlew.bat :core:motor:connectedDebugAndroidTest`.

| ABI | Arquitetura | Tamanho (14/11/2026) |
|---|---|---|
| `arm64-v8a` | ARMv8, NEON | 643.552 bytes |
| `armeabi-v7a` | ARMv7, Thumb, NEON | 468.264 bytes |
| `x86_64` | SSE4.1, POPCNT (emulador) | 680.176 bytes |

## Conferir no emulador
```powershell
$adb = "$env:ANDROID_HOME\platform-tools\adb.exe"
& $adb push third_party\stockfish\saida\x86_64\stockfish /data/local/tmp/sf
& $adb shell chmod 755 /data/local/tmp/sf
& $adb shell "printf 'uci\nisready\nposition startpos\ngo depth 14\n' | (cat; sleep 5) | /data/local/tmp/sf"
```
Deve responder `id name Stockfish 15.1`, `Use NNUE ... default false`, `readyok`, `info string classical evaluation enabled` e um `bestmove`.
