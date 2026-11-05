# 07 — Motor e IA

## 1. Stockfish
- Fonte oficial: `github.com/official-stockfish/Stockfish`, versão estável fixada (tag) e registrada em `third_party/stockfish/VERSION`.
- Licença **GPLv3** → todo o app é GPLv3 (ADR-002).
- Rede NNUE: embutida no binário (padrão do Stockfish) ou carregada de `assets` — decidir no M2 com base no tamanho (RNF-07).

## 2. Compilação
- NDK (instalar pelo SDK Manager) + CMake ou o `Makefile` do Stockfish com o *toolchain* do NDK.
- Saídas por ABI: `arm64-v8a` (com `dotprod`/`neon` quando suportado), `armeabi-v7a` (neon), `x86_64` (emulador).
- O binário é renomeado para `libstockfish.so` e colocado em `core/motor/src/main/jniLibs/<abi>/`. Com `packaging.jniLibs.useLegacyPackaging = true` o Android o extrai para `applicationInfo.nativeLibraryDir`, de onde pode ser executado (Android 10+ proíbe executar arquivos da área de dados do app).
- Script reprodutível em `third_party/stockfish/build.ps1` e job no CI.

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

O `UCI_Elo` mínimo aceito depende da versão do Stockfish (≈1320); por isso os níveis mais fracos usam `Skill Level`. Validar os valores ao fixar a versão.

## 5. Análises para a personalidade
- **Dica**: `go depth <d> searchmoves <lances>` conforme o nível de sabedoria (doc [05](05-modelo-personalidade.md) §3.2); nível 5 usa `MultiPV 3`.
- **CPL do lance jogado**: na posição anterior, analisar com profundidade fixa (padrão 10) o melhor lance e o lance jogado (`searchmoves <lance>`); `CPL = max(0, eval_melhor − eval_jogado)` do ponto de vista de quem jogou. Roda em segundo plano enquanto a IA pensa / o adversário joga.
- **Sacrifício à toa**: comparar a avaliação na captura e 2 lances depois.
- Avaliações de mate convertidas em ±10000 cp para os cálculos.
- Orçamento: dica ≤ 1 s (RNF-04); se estourar, usa o melhor resultado parcial (`info … pv`).
