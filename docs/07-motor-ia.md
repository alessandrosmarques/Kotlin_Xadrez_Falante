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
```kotlin
class ClienteUci(fabrica: FabricaProcessoUci, dispatcherIo: CoroutineDispatcher, configuracao: ConfiguracaoUci = ConfiguracaoUci()) {
    suspend fun iniciar(): Resultado<Unit, ErroMotor>
    suspend fun novaPartida(): Resultado<Unit, ErroMotor>            // ucinewgame
    suspend fun buscar(consulta: ConsultaUci, aoInformar: (InfoUci) -> Unit = {}): Resultado<ResultadoBusca, ErroMotor>
    suspend fun encerrar()                                           // quit
}
```
- **Processo:** `ExecutavelStockfish` é a `FabricaProcessoUci` do aparelho (`ProcessBuilder(nativeLibraryDir + "/libstockfish.so")`, embrulhado em `ProcessoDoSistema`). Uma coroutine no dispatcher de E/S injetado lê a saída sem parar e a põe num canal; as esperas leem o canal com prazo. Motor travado vira prazo esgotado; motor morto, canal fechado.
- **Aperto de mãos:** `uci` → `uciok`; `setoption name Threads value <min(2, núcleos/2)>`; `setoption name Hash value 32`; `isready` → `readyok`. O processo abre na primeira operação (ou em `iniciar()`).
- **Consulta (`ConsultaUci`):** FEN, lances em UCI, limite (`TempoFixo` → `go movetime`, `Profundidade` → `go depth`, `Infinita` → `go infinite`), prazo opcional, opções UCI e `searchmoves`. Antes de cada busca: `setoption` só das opções que mudaram, `isready` (descarta sobras e confirma que o motor está vivo), `position fen … moves …`, `go …`. **As opções ficam valendo no processo:** a consulta traz todas as de que depende. Os campos são validados (sem quebra de linha, lances no formato UCI, nome de opção sem `value`), porque viram texto na entrada do processo.
- **Resposta (`ResultadoBusca`):** `bestmove` e `ponder` (`(none)` vira `null`), a última análise exata de cada `multipv` (`InfoUci`, avaliação em `cp` ou `mate`; `lowerbound`/`upperbound` são ignorados) e se foi interrompida. `aoInformar` recebe cada análise assim que chega.
- **Prazos (`ConfiguracaoUci`):** `uciok`/`readyok` em 5 s; busca até o prazo da consulta, ou `movetime` + 2 s, ou 30 s (profundidade ou infinita sem prazo). Vencido o prazo, o cliente manda `stop` e devolve o resultado parcial (`interrompida = true`). Sem `bestmove` 1 s depois do `stop`, o motor está travado.
- **Cancelamento:** cancelar a coroutine da busca manda `stop` e espera o `bestmove` (em `NonCancellable`), para o processo seguir em sincronia e atender a próxima consulta sem reiniciar. Se nem o `stop` responder, a sessão fica marcada e é trocada na próxima operação.
- **Fila:** toda operação passa por um `Mutex`; quem chega depois espera a vez.
- **Supervisão (RNF-11):** processo morto (saída fechada, entrada quebrada) ou travado é destruído, um novo é aberto e a operação é repetida uma vez. Falhou de novo: `ErroMotor.Caiu` ou `ErroMotor.NaoResponde`; binário que não executa: `ErroMotor.NaoIniciou`. Erro esperado é resultado, não exceção (doc 15 §6).
- **Primeira consulta:** no APK de teste (depurável), a primeira busca levou ~0,5 s a mais no `Pixel_7` (carga e interpretação das classes do caminho); o processo respondeu ao `stop` em ~10 ms. O efeito no APK de release e o aquecimento do motor ao abrir a partida ficam para o passo 35.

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

Na 15.1, `UCI_Elo` vai de 1350 a 2850 e `Skill Level` de 0 a 20 (conferido no emulador em 14/11/2026); por isso os níveis mais fracos usam `Skill Level`. A calibração fina fica para o passo 32.

## 5. Análises para a personalidade
- **Dica**: `go depth <d> searchmoves <lances>` conforme o nível de sabedoria (doc [05](05-modelo-personalidade.md) §3.2); nível 5 usa `MultiPV 3`.
- **CPL do lance jogado**: na posição anterior, analisar com profundidade fixa (padrão 10) o melhor lance e o lance jogado (`searchmoves <lance>`); `CPL = max(0, eval_melhor − eval_jogado)` do ponto de vista de quem jogou. Roda em segundo plano enquanto a IA pensa / o adversário joga.
- **Sacrifício à toa**: comparar a avaliação na captura e 2 lances depois.
- Avaliações de mate convertidas em ±10000 cp para os cálculos.
- Orçamento: dica ≤ 1 s (RNF-04); se estourar, usa o melhor resultado parcial (`info … pv`).
