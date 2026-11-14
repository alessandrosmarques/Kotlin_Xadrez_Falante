# 07 — Motor e IA

## 1. Stockfish
- Fonte oficial: `github.com/official-stockfish/Stockfish`. Versão fixada em `third_party/stockfish/VERSION`: **Stockfish 15.1** (tag `sf_15.1`, com o SHA-256 do pacote).
- Licença **GPLv3** → todo o app é GPLv3 (ADR-002).
- **Sem rede NNUE** ([ADR-010](adr/ADR-010-stockfish-15-sem-nnue.md)). A rede da versão 19 tem 98,5 MB e não cabe no RNF-07; a 15.1 é a última versão com avaliação clássica e roda sem rede. O padrão de `Use NNUE` vem `false` no binário (única mudança na fonte, feita pelo `build.ps1`).

## 2. Compilação
- NDK 30.0.16248370 + CMake 4.1.2 (com Ninja), pelo `third_party/stockfish/CMakeLists.txt`, que reproduz as opções do Makefile do Stockfish para o NDK (passo 29). Binários sem símbolos: 0,47 a 0,68 MB por ABI.
- Saídas por ABI: `arm64-v8a` (com `dotprod`/`neon` quando suportado), `armeabi-v7a` (neon), `x86_64` (emulador).
- O binário é renomeado para `libstockfish.so` e colocado em `core/motor/src/main/jniLibs/<abi>/`. Com `packaging.jniLibs.useLegacyPackaging = true` (em `app/` e em `core/motor/`, para o APK de teste) o Android o extrai para `applicationInfo.nativeLibraryDir`, de onde pode ser executado (Android 10+ proíbe executar arquivos da área de dados do app).
- **Segurança:** o motor só é executado do `nativeLibraryDir` (só leitura para o app). Nunca é copiado para uma pasta gravável e executado de lá, porque outro código poderia trocá-lo. `ExecutavelStockfish` (passo 30) localiza e inicia o processo; o cliente UCI é o passo 31.
- **Binários versionados no Git** (decisão do responsável no passo 30): os três `.so` (1,8 MB no total) ficam em `core/motor/src/main/jniLibs/`, e o CI e qualquer clone compilam sem NDK. O `third_party/stockfish/SHA256SUMS` guarda a soma de cada um. A tarefa `:core:motor:verificarStockfish` (`VerificarBinariosNativosTask`, em `build-logic`) roda antes de todo build do módulo e falha se um `.so` não bater, faltar ou sobrar.
- Script reprodutível em `third_party/stockfish/build.ps1` (baixa a tag, confere o SHA-256, aplica a mudança, compila e tira os símbolos; `-Limpar` começa do zero). Saída em `third_party/stockfish/saida/<abi>/stockfish`; `build.ps1 -Instalar` copia para `jniLibs` e regrava o `SHA256SUMS` (passo 30). Detalhes no `LEIA-ME.md` da pasta.

## 3. Cliente UCI (`:core:motor`)
```kotlin
interface Motor {
    suspend fun iniciar()
    suspend fun melhorLance(fen: String, nivel: NivelIa): Lance
    suspend fun analisar(fen: String, params: ParametrosAnalise): Analise // eval, linhas MultiPV
    suspend fun parar()
}
```
- Processo iniciado com `ProcessBuilder(nativeLibraryDir + "/libstockfish.so")`; leitura de `stdout` em coroutine dedicada (`Dispatchers.IO`).
- Handshake: `uci` → `uciok`; `setoption name Threads value <min(2, núcleos/2)>`; `setoption name Hash value 32`; `isready` → `readyok`.
- Cada consulta: `ucinewgame` (nova partida), `position fen … moves …`, `go …`; resposta em `bestmove`.
- Cancelamento: `stop` quando a coroutine é cancelada. Fila serializada por `Mutex`.
- Supervisão: se o processo morrer, reinicia e repete a consulta uma vez (RNF-11).

## 4. Níveis da IA (RF-11)
| Nível | Nome | Configuração UCI | Tempo |
|---|---|---|---|
| 1 | Aprendiz | `Skill Level 0` | `movetime 100` |
| 2 | Iniciado | `Skill Level 3` | `movetime 200` |
| 3 | Adepto | `UCI_LimitStrength true`, `UCI_Elo 1400` | `movetime 400` |
| 4 | Feiticeiro | `UCI_Elo 1700` | `movetime 600` |
| 5 | Mago | `UCI_Elo 2000` | `movetime 800` |
| 6 | Grão-Mago | `UCI_Elo 2400` | `movetime 1200` |
| 7 | Arquimago | força total | `movetime 1800` |

Na 15.1, `UCI_Elo` vai de 1350 a 2850 e `Skill Level` de 0 a 20 (conferido no emulador em 14/11/2026); por isso os níveis mais fracos usam `Skill Level`. A calibração fina fica para o passo 31.

## 5. Análises para a personalidade
- **Dica**: `go depth <d> searchmoves <lances>` conforme o nível de sabedoria (doc [05](05-modelo-personalidade.md) §3.2); nível 5 usa `MultiPV 3`.
- **CPL do lance jogado**: na posição anterior, analisar com profundidade fixa (padrão 10) o melhor lance e o lance jogado (`searchmoves <lance>`); `CPL = max(0, eval_melhor − eval_jogado)` do ponto de vista de quem jogou. Roda em segundo plano enquanto a IA pensa / o adversário joga.
- **Sacrifício à toa**: comparar a avaliação na captura e 2 lances depois.
- Avaliações de mate convertidas em ±10000 cp para os cálculos.
- Orçamento: dica ≤ 1 s (RNF-04); se estourar, usa o melhor resultado parcial (`info … pv`).
