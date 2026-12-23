# 14 — Plano da v1 em 60 passos

Versão 0.1 — 04/11/2026. Detalha o [roadmap](11-roadmap.md) em passos pequenos e verificáveis.

**Princípios de todos os passos**
- **Código limpo:** funções curtas, nomes de domínio em pt-BR, imutabilidade no domínio, sem lógica de regra na UI.
- **Comentários:** KDoc em toda API pública. Comentário explica o *porquê* (regra FIDE, regra de personalidade, contorno), nunca repete o código.
- **Jogabilidade primeiro:** cada etapa termina com algo jogável no emulador e uma checagem de "isto é divertido e claro?".
- **Testes:** cada passo de domínio traz os seus testes; o CI fica verde ao fim de cada passo.
- **Documentação:** mudou comportamento, atualize o doc correspondente (regra do `CLAUDE.md`).
- **Sem voz na v1:** falas indexadas com áudio opcional, conforme o [ADR-007](adr/ADR-007-falas-indexadas-audio-opcional.md).

## Andamento
Atualize esta seção ao concluir cada passo (data, passo, evidência).

| Situação | Passo |
|---|---|
| Último concluído | **59. Revisão final de código e documentação** (29/11/2026); **57. Acessibilidade e playtest** fechado em 01/12/2026 |

| Data | Passo | Evidência |
|---|---|---|
| 04/11/2026 | 1. Decisões bloqueantes | Q1, Q3, Q5 e Q9 em `riscos-questoes-abertas.md`; elenco e catálogos no doc 05 §1.1–1.2; ADR-008; *application ID* `io.github.alessandrosmarques.xadrezbruxo` |
| 04/11/2026 | 2. Guia de código | `docs/15-padroes-codigo.md`, `.editorconfig`, `.gitattributes`, `config/detekt/detekt.yml`, `docs/exemplos/ExemploPadrao.kt`; ktlint 1.8.0 e detekt 1.23.8 sem erros no exemplo; teste negativo pegou KDoc, wildcard, FIXME, número mágico e nome de pacote (a regra de `!!` precisa de análise com tipos e será conferida no passo 4) |
| 04/11/2026 | 3. Repositório | `github.com/alessandrosmarques/Kotlin_Xadrez` (privado), branch `main`, commit `fb0ef3c` com e-mail noreply, modelo de PR em `.github/`. Proteção da `main` adiada para quando o repositório ficar público (passo 60). |
| 04/11/2026 | 4. Gradle multi-módulo | Wrapper Gradle 9.8.2 (SHA-256 conferido), `libs.versions.toml`, 5 plugins de convenção em `build-logic/`, 11 módulos; `ktlintCheck detekt detektMain assembleDebug test` → BUILD SUCCESSFUL, APK debug 11 MB. `compileSdk` 37.2 instalado. Regra do `!!` confirmada no `detektMain` (módulos JVM); nos módulos Android o detekt 1.23 não analisa tipos com o AGP 9 (limitação registrada). |
| 05/11/2026 | 5. App mínimo | `MainActivity` + `@HiltAndroidApp`, navegação tipada Menu → Partida, tema em `:core:ui` (cores do doc 13, Kalam + Shantell Sans OFL, formas, medidas, `BotaoXadrezBruxo`), janela com fundo de papel; verificação completa verde; app aberto e navegado no emulador `Pixel_7` (Android 16), capturas em `docs/visual/capturas/passo05-*.png`, sem erros no logcat |
| 05/11/2026 | 6. Integração contínua | `.github/workflows/ci.yml` (JDK 21, plataforma Android 37.2 instalada no runner); [PR #1](https://github.com/alessandrosmarques/Kotlin_Xadrez/pull/1): `ktlintCheck detekt detektMain lint test koverVerify assembleDebug` verde em 5 min 20 s (execução 42139515497), artefato `xadrezbruxo-debug-apk` publicado |
| 08/11/2026 | 7. Teste de arquitetura | Tarefa `verificarArquitetura` em `build-logic/convention/src/main/kotlin/Arquitetura.kt` (Gradle puro, sem dependência nova), em todo módulo e no CI. Teste negativo: `:feature:partida → :feature:menu`, `:core:regras → androidx.core:core-ktx` e `:core:personalidade → :core:ui`, adicionadas de propósito, quebraram o build com as três violações listadas; desfeitas em seguida. Verificação completa verde. |
| 08/11/2026 | 8. Base de testes | Módulo `:core:testes` (JVM, só em testes; regra nova na `verificarArquitetura`, conferida com teste negativo): `Sementes`, `posicao { }` → FEN, `PosicoesConhecidas` (inicial e perft 2–6), `ExtensaoDispatcherPrincipal`. Plugins de convenção dão JUnit 5 + Kotest a todo módulo e Turbine + coroutines-test aos Android. Robolectric 4.17 (MIT) para telas na JVM, escolhido pelo responsável. Exemplos verdes: JVM puro (`ConstrutorPosicaoTest`, `SementesTest`, 7 testes), ViewModel (`ExemploViewModelTest`, Turbine) e Compose UI (`TelaMenuTest`, Robolectric). Verificação completa verde; APK de debug sem atividade de teste. Fecha a Etapa 0. |
| 08/11/2026 | 9. Modelo do domínio | `regras/modelo/`: `Cor`, `TipoPeca`, `Peca`, `Casa` (`value class` no índice 0x88), `Lance` (promoção, captura e `LanceEspecial`, com UCI), `DireitosRoque`, `Posicao` imutável (vetor 0x88 privado). ADR-009 (mailbox 0x88). KDoc em tudo que é público; 33 testes, cobertura de linhas 100% no `:core:regras`. |
| 08/11/2026 | 10. FEN | `regras/notacao/Fen.kt` (`ler`/`escrever`), `ErroFen` com 13 erros tipados e mensagem, `Resultado<T, E>`. Valida estrutura, um rei por cor, peão fora da 1ª/8ª, exércitos ≤ 16 peças/8 peões, roque com rei e torre na origem e en passant de avanço duplo real; aceita FEN de 4 campos. Ida e volta em 20 posições de referência (conferidas também no oráculo `xadrez.py`: 20 de 20) e 24 FEN inválidos, um por erro; cobertura 99,4%. Pendente para o passo 12: recusar o lado que não joga em xeque (`TODO(passo-12)`). |
| 08/11/2026 | 11. Pseudo-legais | `regras/geracao/GeradorPseudoLegal.kt` (`lances` de quem joga, `lancesDa` de qualquer casa) e `Direcoes.kt` (deslocamentos 0x88). Peão com avanço simples, duplo, captura e as quatro promoções (adiantadas do passo 13, porque o avanço à última fileira não existe sem elas); cavalo, bispo, torre, dama e rei. Ordem dos lances estável. 24 testes em posições isoladas (centro, canto, bloqueio, captura, borda), 20 lances na posição inicial; cobertura 99,5%. Roque e en passant ficam para o passo 13 (`TODO(passo-13)`). |
| 08/11/2026 | 12. Legalidade | `Posicao.aplicar(lance)` (captura, promoção, en passant, roque, direitos, contadores), `geracao/Ataques.kt` (casa atacada e xeque, buscando da casa para fora) e `geracao/GeradorLegal.kt` (aplica cada pseudo-legal e descarta o que deixa o rei em xeque). O FEN agora recusa o lado que não joga em xeque (`ErroFen.LadoQueNaoJogaEmXeque`). Testes de cravada (coluna, diagonal, peão que só captura quem crava), xeque simples e duplo, xeque descoberto (no próprio rei e no adversário), rei sem casa atacada, sem encostar no rei adversário, sem capturar peça defendida e sem fugir na linha do xeque, mate do pastor sem lances. Perft 1 sem roque/en passant bate com o oráculo `xadrez.py` nas 6 posições de referência. 139 testes, cobertura 99,5%. |
| 09/11/2026 | 13. Lances especiais | `geracao/Roque.kt` (direito, torre na origem, casas vazias, rei fora de xeque, sem atravessar nem terminar em casa atacada; b1/b8 só precisa estar vazia) e en passant em `GeradorPseudoLegal` (só para quem tem a vez). `LancesEspeciaisTest`, um caso por condição: roque nos dois lados e cores, sem direito, peça no caminho, rei em xeque, casa atravessada ou final atacada (por torre, cavalo e peão), b1 atacada e torre atacada liberam; en passant na hora, sem casa marcada, dois peões vizinhos, pretas, cravada horizontal (o caso da CPW), cravada diagonal, captura que tira o xeque e expiração depois de um lance; promoção aos quatro tipos, bloqueada e só quando tira o xeque. Perft 1 completo nas posições de referência e conferência avulsa até profundidade 3 igual à CPW nas 6 posições. 163 testes, cobertura 99,6%. |
| 09/11/2026 | 14. Perft | `geracao/Perft.kt` (`contar` com contagem direta no último nível e `dividir`) e `PerftTest` com 33 casos, todos iguais à CPW: inicial 1–5 (4.865.609), Kiwipete 1–4 (4.085.603), posição 3 1–5 (674.624), posição 4 1–4 (422.333) e espelhada, posição 5 1–4 (2.103.487), posição 6 1–4 (3.894.594). Suíte em ~10 s na JVM, dentro do `test` comum. Falha mostra o divide; `ferramentas/perft-divide.py` dá o divide do oráculo `xadrez.py` para comparar. Nenhuma divergência encontrada. |
| 09/11/2026 | 15. Fim e empates | `regras/fim/`: `Zobrist` (tabela de semente fixa; en passant só entra quando há captura en passant legal, FIDE 9.2.3), `FimDePartida` (mate, afogamento, material insuficiente, 75 lances, quíntupla repetição), `Reivindicacao` (50 lances, tripla repetição), `Situacao` e `Arbitro.avaliar(historico)`, com o mate valendo acima dos 75 lances (FIDE 9.6.2). Testes de cada condição: mate, afogamento, material insuficiente (reis, bispo ou cavalo sozinho, bispos da mesma cor) e os casos que não são (bispos de cores diferentes, dois cavalos, cavalo contra cavalo, peão, torre, dama), 50 e 75 lances, mate no 75º, tripla e quíntupla, e a repetição com direitos de roque diferentes, que não conta como a mesma posição. Zobrist: transposição, vez, roques, en passant com e sem captura, contadores. 215 testes, cobertura 99,6%. |
| 09/11/2026 | 16. Notação e PGN | `notacao/San.kt` (escrita com desambiguação mínima, `x`, `=`, `+`, `#`; leitura tolerante a `0-0`, promoção sem `=`, `e.p.`, anotações e desambiguação a mais), `IdiomaNotacao` (português R D T B C para a tela; inglês K Q R B N, que o PGN exige para abrir em outros programas), `ErroSan`; `Pgn.kt` (leitura de várias partidas, com comentários `{}` e `;`, variantes aninhadas, NAGs e cabeçalho FEN; escrita com os sete cabeçalhos em ordem, SetUp/FEN e linhas de até 80 colunas), `PartidaPgn`, `ErroPgn`. 10 partidas famosas em `src/test/resources/pgn/` (Ópera, Imortal, Sempre-Viva, pastor, louco, Legall, Partida do Século, Réti–Tartakower, Lasker–Thomas, Armadilha de Lasker): importadas até o FEN final calculado pelo oráculo `xadrez.py`, exportadas e importadas de novo com as mesmas posições lance a lance; as nove que terminam em mate dão mate no `Arbitro`. 238 testes, cobertura 99,7%. |
| 10/11/2026 | 17. Detector de táticas | `regras/taticas/`: `Tatica` (`Garfo`, `Cravada` absoluta ou relativa, `PecaPendurada`, `AmeacaDeMate`, `AtaqueDescoberto`) e `DetectorDeTaticas.detectar(posicao, cor)`, sempre a favor de uma cor (para os riscos do próprio exército, pergunta-se pela adversária). Alvo "vale a pena" quando é o rei, vale mais que o atacante (1, 3, 3, 5, 9, convenção do xadrez, não balanceamento) ou está sem defesa. Exemplo e falso positivo para cada tática: garfo de cavalo e de peão × peças defendidas e baratas e alvo único; cravada absoluta e relativa × espeto e peça própria atrás; pendurada × defendida, sem ataque e rei; mate do corredor na vez de cada lado × rei com escape e adversário em xeque; descoberto × peça da frente adversária (vira cravada), alvo barato defendido e peça que só anda na linha. Posição inicial sem táticas. 261 testes, cobertura 99,8%. |
| 10/11/2026 | 18. Desempenho | `DesempenhoTest` (tag `desempenho`, fora do `test` e do CI; tarefa `:core:regras:desempenho`), medição própria com aquecimento e mediana, sem JMH. Lances legais da posição inteira em 0,025 ms (Kiwipete) e 0,022 ms (posição 6), de uma peça em 0,004 ms, aplicar 72 ns, aplicar + desfazer 80 ns, árbitro 0,025 ms, táticas 0,070 ms, gerador a 1,35 milhão de nós/s (i5-11400H, JDK 21). Meta de 1 ms cumprida com folga de ~40×, sem otimização. Números no doc 09. Fecha a Etapa 1. |
| 11/11/2026 | 19. Peças em Compose | `core/ui/.../ui/pecas/`: porte de `pecas.js` com os mesmos caminhos SVG (`montarDesenho`, `DrawScope.desenharPeca`, `PecaXadrezBruxo`), cel shading 60/40, `Expressao` (olhar, sobrancelha, boca, pose, pálpebra, suor) e `Expressao.doWireframe`, traço tremido equivalente ao filtro do wireframe (`Tremido.kt`). Roborazzi 1.78.0 (Apache-2.0, só testes): referências `galeria-de-pecas.png` e `expressoes-extremas.png` em `core/ui/src/test/screenshots/`, `verifyRoborazziDebug` no CI com 1 % de tolerância; teste negativo (escala 0,75 → 0,72) falhou as duas. **Captura aprovada pelo responsável em 11/11/2026.** [PR #15](https://github.com/alessandrosmarques/Kotlin_Xadrez/pull/15). |
| 11/11/2026 | 20. Tabuleiro | `core/ui/.../ui/tabuleiro/`: `Tabuleiro(pecas, girado)`, `GeometriaTabuleiro` (casa de 118 px e origem em x = 68 numa largura de 1080, como o wireframe; `casaEm` para o toque), `PecaNaCasa`, `posicaoInicialDoWireframe()` (mulberry32 de `pecas.js` portado; olhares conferidos contra o Node). Peças de trás para a frente, cavalos virados para o centro, contorno e borda tremidos, coordenadas em Kalam. Capturas: wireframe 1080×1350 (bate com `wireframe-tabuleiro.jpg`: geometria, expressões e humores dos peões), celular de 5", tablet de 7" e girado. Testes de geometria (medidas do wireframe, giro, toque) e do elenco. |
| 11/11/2026 | 21. Interação | `:core:ui`: `DestaquesTabuleiro` (seleção, destinos, capturas, último lance com as cores do wireframe da partida), `CasaTabuleiro`, gestos de toque e arrasto no `Tabuleiro` (gesto próprio que guarda a casa do toque inicial; a peça segue o dedo) e semântica de seleção/destinos. `:feature:partida`: `SelecaoDeLance` (máquina de seleção sobre `GeradorLegal`; toque inválido não faz nada; promoção vira dama até o passo 23), `TabuleiroDaPartida` (vibração `Confirm` ao mover), `TelaPartida` jogável dos dois lados (estado em FEN no `rememberSaveable` até o ViewModel do passo 24). Testes: 8 da seleção, UI "selecionar, ver destinos, mover" com toque e com arrasto e toque inválido (Robolectric, lendo a semântica), captura `tabuleiro-destaques.png` igual ao estado do wireframe da partida. |
| 11/11/2026 | 22. Animações | Deslize de 220 ms, roque com a torre, queda da capturada com `Expressao.SUSTO`, pulinho de 180 ms na seleção, `animacoesReduzidas` (configuração no passo 55). `MovimentoTabuleiro`/`Deslocamento` no `:core:ui`, `movimentoDe` no `:feature:partida`. Desempenho: camadas na GPU (`CamadasDoTabuleiro`) para casas, moldura e cada desenho de peça, regravadas só quando mudam, e sustos preparados de antemão. Módulo `:benchmark` (Macrobenchmark 1.5.0, UiAutomator 2.4.1, Apache-2.0, escolhido pelo responsável), tipo de build `benchmark` no app. No emulador `Pixel_7`: CPU P50 3,7 ms, P99 6,7 ms, máximo 13,3 ms; 6 de 1.588 quadros (0,4 %) até 1,1 ms além do prazo (antes: P50 já atrasado, P99 +28 ms). Testes: funções de animação, `movimentoDe` (lance, captura, en passant, roques, arrasto), captura `tabuleiro-lance-no-meio.png`. |
| 11/11/2026 | 23. Promoção | `:core:ui`: `SeletorPromocao` (balão com as 4 peças na cor de quem promove, nomes acessíveis em `strings.xml`) e `PromocaoPendente`; o `Tabuleiro` posiciona o balão sobre a casa, com rabicho. `:feature:partida`: `SelecaoDeLance.promocaoPendente` e `escolherPromocao` (resolve o `TODO(passo-23)`; tocar fora fecha sem jogar). Testes de domínio: promoção pendente, cada uma das 4 peças (parametrizado), por arrasto, cancelamento, rei recusado. Teste de UI (Robolectric): promove a dama, torre, bispo e cavalo tocando no balão pelo nome acessível, e fecha o balão tocando fora. Captura `tabuleiro-promocao.png`. |
| 11/11/2026 | 24. Estado e ViewModel | `:core:dominio`: `EstadoPartida` imutável (posições derivadas do histórico), `ResultadoPartida`, `MotivoEmpate`, `ErroPartida` e os casos de uso `JogarLance`, `DesfazerLance` (recalcula do histórico) e `EncerrarPartida`; 13 testes (jogar, lance ilegal, mate, afogamento, desfazer e refazer igual, desfazer mate e abandono, abandono, acordo, empate pedido só quando vale). `:feature:partida`: `PartidaUiState`, `PartidaIntent`, `PartidaViewModel` (UDF, sem regra de xadrez; `SavedStateHandle` com lances em UCI até o passo 27), `TelaPartida` ligada ao ViewModel com botão Desfazer. `PartidaViewModelTest` com Turbine: 8 testes (estado inicial, lance, ilegal sem efeito, desfazer, mate, abandono e nova partida, tripla repetição, restauração). |
| 12/11/2026 | 25. Modo 2 jogadores | Menu com relógio (sem, 5+3, 10+5, 15+10; Q9) e “girar o tabuleiro a cada lance”; painéis das brancas e das pretas com “sua vez”/“xeque!” e relógio (amarelo enquanto corre); faixa com o fim da partida; tabuleiro trava depois do fim; botão Nova partida. Domínio: `ControleDeTempo`, `Relogio` (8 testes), `Encerramento.TempoEsgotado` e `Arbitro.podeDarMate` (FIDE 6.9). ViewModel: relógio pausa fora de vista, restauração do tempo, 5 testes novos com tempo virtual. `TelaPartidaTest` (Robolectric) joga o mate do louco tocando na tela com o tabuleiro girando. No emulador `Pixel_7`, a mesma partida até o mate pelo `adb`: capturas `docs/visual/capturas/passo25-menu.png`, `passo25-girado.png`, `passo25-mate.png`. |
| 12/11/2026 | 26. Fim de partida | Ações Desfazer, Empate e Desistir (fileira do wireframe) e ícone de menu em nanquim. Desistir pergunta o lado (modo local: qualquer um desiste) com "Continuar jogando" em destaque; Empate: quem tem a vez oferece e o outro aceita no aparelho, e o pedido por 50 lances ou repetição aparece quando a regra permite. Cartão de resultado (`CartaoDeResultado`): os dois reis reagem (vitória, derrota, empate), título do tipo de fim, motivo, placar do PGN e lances; "Ver tabuleiro" deixa a posição final à vista e "Resultado" reabre o cartão. `DialogoXadrezBruxo` e `CartaoXadrezBruxo` em `:core:ui`. `CartaoDeResultadoTest` percorre os 12 fins possíveis (mate de cada lado, desistência, tempo, 8 motivos de empate) e captura `resultado-mate.png` e `resultado-empate.png`; `TelaPartidaTest` cobre mate, desistência, empate combinado e pedido por repetição pela tela. No emulador: `docs/visual/capturas/passo26-resultado.png`, `passo26-empate.png`, `passo26-desistencia.png`. |
| 12/11/2026 | 27. Salvar e retomar | Domínio: `RepositorioDePartidas`, `PartidaSalva`, `RetomarPartida` (refaz o estado pelos lances gravados), `ResultadoPartida.codigo`, `RelogioMonotonico`. `:core:dados`: Room 2.8.5 (`BancoXadrezBruxo` v1, tabela `partida`, esquema em `core/dados/schemas/`), `PartidaDao` com `@Transaction` ao começar partida, `RepositorioDePartidasRoom` e módulos Hilt. `PartidaViewModel` com Hilt: carrega (id guardado, "Continuar" ou nova) e grava a cada lance, fim e pausa, em ordem. Menu com "Continuar partida" (`MenuViewModel` observa o Room). Faixa de lances do wireframe (`1. e4 e5 2. Cf3`). Testes: `RetomarPartidaTest` do domínio (4), `RepositorioDePartidasRoomTest` (Room em memória, 4), `PartidaViewModelTest` +4, `TelaMenuTest` +1. **Critério:** novo módulo `:e2e` (UiAutomator), `RetomarPartidaTest` (hoje `FluxosDaPartidaTest`) com processo morto por `am kill` em segundo plano e com `am force-stop` + "Continuar partida", 2 de 2 no emulador `Pixel_7`, duas rodadas seguidas. Capturas `docs/visual/capturas/passo27-menu.png` e `passo27-retomada.png`. |
| 13/11/2026 | 28. Histórico e PGN | Domínio: `ExportarPgn` (cabeçalhos dos sete + `TimeControl` e `Termination`, SAN inglês, nomes vindos do `strings.xml`), `ResumoDePartida`, `RepositorioDePartidas.listar()`; repositório em memória virou test fixture do `:core:dominio`. `:core:dados`: `PartidaDao.listar()`. `:feature:menu`: botão "Partidas jogadas", `TelaHistorico` (data, como terminou, lances, ritmo) com "Compartilhar PGN" e "Compartilhar todas", Sharesheet com arquivo `.pgn` (`application/x-chess-pgn`) por `FileProvider` no cache. **Bug achado no emulador:** regex do `Pgn.kt` com `}` sem escape, aceito pela JVM e recusado pelo ICU do Android, fechava o app ao exportar; corrigido e coberto por teste no `:e2e`. Testes: `ExportarPgnTest` (4), `RepositorioDePartidasRoomTest` +1, `HistoricoViewModelTest` (3), `TelaHistoricoTest` (3; o do `FileProvider` só roda no CI, Linux), `FluxosDaPartidaTest` 3 de 3 no emulador. **Critério:** PGN do app e exemplos lidos e aplicados lance a lance pelo gerador independente em Python (doc 09). Capturas `passo28-historico.png`, `passo28-sharesheet.png`; arquivo `passo28-exportado.pgn`. |
| 14/11/2026 | 29. Compilar o Stockfish | Decisão do responsável ([ADR-010](adr/ADR-010-stockfish-15-sem-nnue.md)): **Stockfish 15.1 sem NNUE**. A rede da 19 tem 98,5 MB (78,9 MB compactada) e estoura o RNF-07. `third_party/stockfish/`: `VERSION` (tag `sf_15.1` + SHA-256 do pacote), `build.ps1` (baixa, confere, troca o padrão de `Use NNUE` para `false`, compila com NDK 30 + CMake 4.1.2 + Ninja, tira os símbolos; `-Limpar` começa do zero), `CMakeLists.txt` (opções do Makefile do Stockfish para o NDK), `LEIA-ME.md` (mudança na fonte, GPLv3 §5a) e `licenca/` (`Copying.txt`, `AUTHORS`). `build.ps1 -Limpar`: `arm64-v8a` 643.552 B, `armeabi-v7a` 468.264 B, `x86_64` 680.176 B, todos ELF PIE da arquitetura certa. No emulador `Pixel_7`, o `x86_64` e o `arm64-v8a` (este pela tradução de ARM do emulador) responderam `uci`, `isready`, `eval` (avaliação clássica) e `go depth 14` → `bestmove g1f3` nos dois, 0,45 s no `x86_64`. `UCI_Elo` 1350–2850. O `armeabi-v7a` não roda no emulador; fica para um aparelho real (passo 30). |
| 14/11/2026 | 29.1. Base para evoluir: migrações, códigos estáveis e backup | Passo extra, pedido pelo responsável depois de uma revisão de evolução e segurança do código. `ControleDeTempo.codigo` (`TimeControl` do PGN: `-`, `300+3`, `600+5`, `900+10`) grava no banco e na rota no lugar do nome da constante; `doNome` virou `doCodigo`; `ControleDeTempoTest` trava a lista. Banco na versão 2 (`VERSAO_DO_BANCO`) com `MIGRACAO_1_2` (nome → código, SQL com os valores escritos) em `Migracoes.kt`, ligada no `ModuloBanco`, sem migração destrutiva; esquema `2.json` exportado. `MigracoesTest` (3 testes, Robolectric, `MigrationTestHelper` com `room-testing` 2.8.5, só nos testes): converte os quatro nomes e um desconhecido, abre no app uma partida da v1, e a cadeia 1 → atual valida contra o esquema. Backup explícito: `regras_de_extracao.xml` (Android 12+, só o banco, nuvem só com criptografia de ponta a ponta) e `regras_de_backup.xml` (Android 8 a 11, `clientSideEncryption`). Doc 08. |
| 14/11/2026 | 30. Empacotar e executar no aparelho | Decisão do responsável: **binários versionados no Git**. `build.ps1 -Instalar` copia os três binários para `core/motor/src/main/jniLibs/<abi>/libstockfish.so` (643.552, 468.264 e 680.176 B) e grava `third_party/stockfish/SHA256SUMS`; `:core:motor:verificarStockfish` (`VerificarBinariosNativosTask` no `build-logic`) roda antes do build e falha com `.so` alterado, faltando ou sobrando (testado: um byte a mais e um `.so` extra quebraram o build). `useLegacyPackaging = true` no `app` e no `core/motor`. `ExecutavelStockfish` localiza o binário no `nativeLibraryDir` e inicia o processo (nunca copia para pasta gravável). Emulador `Pixel_7` (x86_64): `ExecutavelStockfishTest` 4/4 (no `nativeLibraryDir` e executável, `uciok` com `Use NNUE` falso, `go depth 10` → `bestmove`, `quit` com código 0); no APK do app instalado, o binário extraído em `.../lib/x86_64/` respondeu `uciok`, `readyok` e `bestmove e2e4`. APK de debug com as três ABIs: 14,7 MB. O `armeabi-v7a` segue sem teste em aparelho real. |
| 16/11/2026 | 31. Cliente UCI | `:core:motor`, pacote `motor.uci`: `ClienteUci` (um processo, `Mutex`, API em coroutines com `Resultado<…, ErroMotor>`), `SessaoUci` (saída lida em coroutine de E/S para um canal; esperas com prazo), `ConsultaUci` validada (sem quebra de linha, lances UCI, opções), `InfoUci`/`Avaliacao` (cp; mate → ±10000), `ResultadoBusca`, `ConfiguracaoUci` (threads `min(2, núcleos/2)`, hash 32, prazos), `ProcessoUci`/`FabricaProcessoUci`/`ProcessoDoSistema`; `ExecutavelStockfish` virou a fábrica. Prazo vencido → `stop` e resultado parcial; cancelamento → `stop` e o mesmo processo segue; processo morto ou travado → destruído, reaberto e a consulta repetida uma vez. JVM (CI): `ClienteUciTest` 16 com o dublê `StockfishFalso` (aperto de mãos, comandos, MultiPV, `(none)`, opções só quando mudam, prazo, cancelamento, morte durante a análise, morte dupla, trava sem resposta ao `stop`, trava dupla, cancelamento sem resposta, binário ausente, fila, `quit`, `ucinewgame`), `InfoUciTest` 8, `ConsultaUciTest` 6. **Critério:** `ClienteUciStockfishTest` no emulador `Pixel_7` com o Stockfish real, 6/6 em duas rodadas: processo morto com `destroy` no meio da análise → reaberto e consulta repetida; cancelamento → `stop` em menos de 1 s e o mesmo processo atende a seguinte; mais lance, mate em 1, `MultiPV 3` e prazo de 500 ms (parcial em menos de 700 ms com aquecimento; sem ele, ~1,1 s na primeira busca do APK depurável, a ver no passo 35). Achado: o JUnit 5 ignorava 15 dos 16 testes porque o `runBlocking` não devolvia `Unit` (regra nova no doc 15 §11). |
| 17/11/2026 | 32. Níveis da IA | **Decisão do responsável:** escada com Elo crescente. A tabela original do doc 07 punha o Iniciado (`Skill Level 3` ≈ Elo 1690 pela fórmula do `search.cpp` do Stockfish 15.1) acima do Adepto (`UCI_Elo 1400`); ficou Aprendiz `Skill Level 0` (piso do motor), Iniciado 1500, Adepto 1700, Feiticeiro 2000, Mago 2300, Grão-Mago 2600 e Arquimago força total, com os tempos do doc 07. `balanceamento.json` em `core/dominio/src/main/resources/` (seção `niveis_ia`, com `tempo_maximo_ms` do RNF-04), `NivelIa`/`ForcaIa` (com `habilidadeEquivalente`, a conversão do Stockfish) e `CarregadorDeBalanceamento` (kotlinx.serialization, que já estava no projeto; erros `ErroBalanceamento`; recusa campo desconhecido, faixas, numeração, ids, força ou tempo que diminuem; a escada antiga é recusada). `consultaDoNivel` (`:core:motor`, `motor.ia`) manda sempre `MultiPV`, `Skill Level`, `UCI_LimitStrength` e `UCI_Elo`. Testes JVM: `CarregadorDeBalanceamentoTest` 9, `ConsultaDoNivelTest` 4. **Critério:** no emulador `Pixel_7`, `NiveisIaStockfishTest`: cada nível dá lance legal em 4 posições com o `movetime` + 2 a 10 ms (Aprendiz 102–110 ms, Arquimago ≤ 1804 ms), dentro do teto. `TorneioDeNiveisTest` (só com `torneio=true`): 8 partidas por par vizinho, o nível de cima venceu todos: 8/8, 5/8, 8/8, 7,5/8, 7,5/8, 8/8 (doc 07 §4). O emulador desligou duas vezes depois de 16 a 20 min de torneio (desligamento pedido, causa não achada); o argumento `pares` permitiu terminar o último par numa rodada de 10 min. |
| 17/11/2026 | 33. Modo contra a IA | Domínio: `AdversarioIa` (`escolherLance` devolve lance legal ou `FalhaDoAdversario`; `liberar`), `ModoDePartida` (`DoisJogadores`, `ContraIa(nivel, corDaIa)`), `EscolhaDeCor` (brancas, pretas, sorteio pela semente), `PartidaSalva.modo`; dublê `AdversarioFalso` nos test fixtures. Motor: `AdversarioStockfish` (FEN reescrito por `Fen.escrever`, `bestmove` conferido contra os lances legais) e `ModuloMotor` (Hilt, um `ClienteUci` para o app); a `ConsultaUci` passou a exigir FEN de 6 campos e nome de opção sem espaços soltos (itens 4 e 5 da auditoria de 17/11/2026). Banco v3 com `corIa` (`MIGRACAO_2_3`, esquema `3.json`), `modo IA`/`nivelIa` gravados. Tela: o computador pensa numa coroutine com o painel "Pretas · Mago — pensando…" e o tabuleiro travado; sair de vista cancela; desfazer tira o par (RF-04); falha do motor mostra "Tentar de novo"; só o jogador desiste e não há empate combinado; menu com adversário, nível (do `balanceamento.json`, nomes no `strings.xml` do `:core:ui`) e cor. Testes: `PartidaViewModelContraIaTest` 12, `TelaPartidaContraIaTest` 5, `AdversarioStockfishTest` 7, `ConsultaUciTest` +2, `MigracoesTest` +1, `RepositorioDePartidasRoomTest` +2, `TelaMenuTest` +2, `RotaPartidaTest` com os argumentos novos. **Critério:** `PartidaContraIaTest` no `:e2e` (o teste joga as brancas tocando no tabuleiro, com lances legais sorteados) no emulador `Pixel_7`: uma partida completa contra cada nível, todas até o mate, sem diálogo nem registro de ANR — Aprendiz 24 meios-lances/23 s, Iniciado 42/33 s, Adepto 38/33 s, Feiticeiro 50/54 s, Mago 31/33 s, Grão-Mago 27/35 s, Arquimago 28/40 s (em duas rodadas, níveis 1–3 e 4–7). `FluxosDaPartidaTest` 3/3 com o `AppNaTela` compartilhado; `:core:motor:connectedDebugAndroidTest` 12 (torneio pulado). Capturas `passo33-menu.png`, `passo33-pensando.png`, `passo33-resposta.png`. |
| 17/11/2026 | 34. CPL em segundo plano | **Decisão do responsável ([ADR-011](adr/ADR-011-processo-de-analise.md)):** um segundo processo do Stockfish só para a análise, para o CPL do lance do jogador sair enquanto a IA pensa. Domínio: `AnalisadorDeLances` (interface), `AvaliacaoDeLance` (`cpl = max(0, melhor − jogado)`, mate ±10000), `ProfundidadeAdaptativa` (média das 3 últimas análises contra o tempo-alvo) e `ConfiguracaoCpl` na seção `cpl` do `balanceamento.json` (10/6/14, alvo de 600 ms, validada no carregador); `FalhaDoAdversario` virou `FalhaDoMotor` (`RespostaInvalida`), usada pelo adversário e pela análise; dublê `AnalisadorFalso`. Motor: `AnalisadorStockfish` (busca em força total e, se o lance jogado não foi o melhor, outra com `searchmoves`), num `ClienteUci` próprio (Threads 1, hash de 16 MB) no `ModuloMotor`. Partida: fila de análise no `PartidaViewModel` (os dois lados com 2 jogadores, só o jogador contra a IA), em paralelo com a IA; para fora de vista e recomeça ao voltar; desfazer cancela e descarta; resultado em `cplPorLance`. Testes: `CplTest` 11, `CarregadorDeBalanceamentoTest` +2, `AnalisadorStockfishTest` 5 (JVM, dublê com resposta por comando), `PartidaViewModelCplTest` 7. **Critério:** `CplStockfishTest` no emulador `Pixel_7`, com os dois processos do app e 30 lances do jogador contra o Arquimago: análise com média de 436 ms (máximo 1366 ms) e Arquimago com média de 1545 ms e máximo de 1883 ms (teto de 2 s). Também no emulador: `:core:motor:connectedDebugAndroidTest` 13 (torneio pulado) e `PartidaContraIaTest` nos níveis 1, 4 e 7 com a análise ligada, todas as partidas até o mate, sem ANR. |
| 18/11/2026 | 35. Desempenho e estabilidade do motor | `ConfiguracoesDoMotorTest` (sob pedido) compara Threads e Hash no tempo do Arquimago. A segunda thread dava 1 a 2 lances de meio a mais, por 2,4 vezes a CPU, e só ao Arquimago (os outros níveis escolhem pelo `Skill Level`/`UCI_Elo`). Hash de 32 MB não mudava a profundidade. **Escolha: 1 thread e 16 MB nos dois processos** (padrão do `ConfiguracaoUci`), a mesma do mini-torneio do passo 32, que segue calibrado. `MedicaoDaPartidaTest` (sob pedido, `:e2e`) joga 40 lances contra o Arquimago com o app inteiro e mede pelo shell. Antes → depois: CPU do motor de jogo 119,5 s → 59,2 s; CPU total 152 s → 91,6 s em 106 s (143% → 87% de um núcleo); pico do motor de jogo 79 → 42 MB; motor de análise 41 MB; PSS do app 106 MB. **Critério (RNF-04):** níveis baixos 101–403 ms (< 0,5 s); Arquimago 1801–1805 ms, e no máximo 1808 ms com a análise em paralelo (< 2 s); CPL com média de 210 ms e máximo de 443 ms (< 1 s). Números no doc 07 §6. Bateria: o `batterystats` do emulador dá 0,004 mAh porque o perfil de consumo não tem a CPU; o número não serve, e a referência fica sendo a CPU até a medição num aparelho real (passo 58). O jogador automático do `:e2e` virou `JogadorNaTela`, compartilhado com o `PartidaContraIaTest`. `:core:motor:connectedDebugAndroidTest` 14 (2 sob pedido, pulados). |
| 18/11/2026 | 36. `balanceamento.json` | Seção `personalidade` no `balanceamento.json` com todos os números do doc 05: `confianca` (inicial e escala, regressão entre partidas, pesos de liderança, peso da moral, faixas, chance de reclamar, recusa com base, fator, expoente e lances entre recusas, variações por CPL, dica, sacrifício e fim da partida), `sabedoria` (5 níveis com XP mínimo e escopo, profundidade e MultiPV da dica) e `xp`. Tipos em `:core:personalidade` (`BalanceamentoDaPersonalidade`, `RegrasDeConfianca`, `EscadaDeSabedoria`, `TabelaDeXp` e afins), que validam as faixas ao serem criados, com a mensagem começando pelo caminho do campo. Consultas simples: `faixaDoCpl`, `nivelPara(xp)`, `porCaptura`. O `:core:personalidade` passa a depender do `:core:regras` (doc 04). O carregador do `:core:dominio` lê a seção (DTOs em `PersonalidadeJson`) e devolve `ErroBalanceamento.ForaDaFaixa("personalidade", …)`. **Critério:** `BalanceamentoDaPersonalidadeTest` com 35 casos de valor fora da faixa, um por regra, cada um com o campo no início da mensagem, mais 5 de consulta; `CarregadorDeBalanceamentoTest` +3 (números do arquivo iguais aos do doc 05; valor fora da faixa no arquivo com o caminho na mensagem; peça e escopo desconhecidos). Cobertura do `:core:personalidade` acima da meta de 80%. |
| 18/11/2026 | 37. Catálogos e personagens | `core/personalidade/src/main/resources/catalogo/`: `sotaques.json` (7, com a voz do doc 06 §2), `temperamentos.json` (16, com a expressão base nos códigos do desenho e as tags de estilo de fala) e `elenco.json` (os 16 personagens aprovados), por id (ADR-008). `CarregadorDeCatalogos` (kotlinx.serialization no `:core:personalidade`): ids em kebab-case sem repetir, códigos conhecidos, os 16 personagens exatos com nomes únicos e, no fim, as referências do elenco (`ErroCatalogo.ReferenciaInexistente` para sotaque ou temperamento inexistente ou inativo). Identidade: `IdPersonagem` (tipo + casa de origem; de pretas, espelhada) e `Identidades` (refeitas do histórico: a identidade anda com a peça, sai na captura e no en passant, a torre a leva no roque, e o peão promovido continua o mesmo personagem). **Critério:** `IdentidadesTest` 9 (posição inicial com o exército espelhado, lance, captura, en passant, roques das duas cores, **promoção mantendo a identidade, inclusive depois de a dama andar**, desfazer e refazer, posição montada, ids) e `CarregadorDeCatalogosTest` 9 (elenco do doc 05, distribuição de sotaques, voz, **sotaque e temperamento inexistentes quebram a carga com o personagem na mensagem**, sotaque aposentado, personagem faltando, repetido ou desconhecido, códigos fora do formato, campo desconhecido). |\n
| 18/11/2026 | 38. Confiança e moral | `ModeloDeConfianca` (`personalidade.confianca`), puro e sem sorteio, com os números das `RegrasDeConfianca`: `EventoDeConfianca` (lance avaliado pelo CPL, dica seguida ou ignorada, sacrifício à toa ou com propósito, fim da partida) devolve um `ConfiancaDoExercito` novo, preso a 0–100; `moral` ponderada pela liderança do tipo atual das vivas (o peão promovido pesa como a nova peça), `efetiva` (`0,7 × c + 0,3 × M`), `faixa` (leal, neutra, desconfiada, rebelde), `entrePartidas` (regressão de 20% a 60) e `classificarSacrificio`. As regras do doc 05 usadas nos testes passaram para `RegrasDoDoc05.kt` (test). **Critério:** `ModeloDeConfiancaTest` 42 (cada linha das tabelas de gatilho por CPL, dica e fim da partida, sacrifício à toa com vizinhas e com propósito, classificação do sacrifício, limites, regressão, moral, promoção na moral, **contágio nos dois sentidos e capivarada derrubando a faixa de quem não jogou**, tabela de faixas, e quatro históricos sorteados com semente dando sempre o mesmo exército). |
| 18/11/2026 | 39. Obediência e recusa | `DecisorDeObediencia` (`personalidade.obediencia`): obedece, reclama ou recusa pela faixa da confiança efetiva, com `Random(semente xor hash(código do personagem) xor ply)` (RF-25); `chanceDeRecusa` com a fórmula do doc 05 §2.5; `obrigacao` (único lance, única saída do xeque, única peça) impede a recusa; `ContextoDoToque` traz o limite de 1 recusa a cada 3 lances do jogador (nunca 2 no mesmo lance) e a opção "Recusas desligadas" (Q3). **Critério:** `DecisorDeObedienciaTest` 14 (**um teste por caso forçado**, com posições reais, e o caso de duas peças que salvam o rei; **a peça obrigada nunca recusa** em 2.000 sorteios por caso com confiança zero; proporção de recusa e de reclamação; fórmula; determinismo por peça e por lance; limite de frustração, inclusive numa partida inteira com semente; recusas desligadas). |
| 18/11/2026 | 40. XP e sabedoria | `ModeloDeXp` (`personalidade.sabedoria`): `EventoDeXp` para cada linha do doc 05 §3.3 (RF-27); `eventosDaPartida` lê do histórico, com a identidade das peças, participação, lances (no roque só o rei), capturas (inclusive en passant), xeque, mate, promoção, capturadas, dicas seguidas, sobreviventes e bônus; `encerrar` soma o XP (nunca diminui) e devolve as `SubidaDeNivel`, só entre partidas e podendo pular níveis. As tabelas de XP e sabedoria dos testes foram para `RegrasDoDoc05.kt`. **Critério:** `ModeloDeXpTest` 39 (tabela de XP e de níveis linha a linha, mate pastor dos dois lados, peão promovido dando xeque, en passant, roque e dica, bônus de empate e derrota, subida de nível pulando níveis e sem cruzar o mínimo, **curvas de XP de quatro perfis** fixadas no doc 05 §3.4, XP nunca diminuindo com semente). |
| 19/11/2026 | 41. Dicas filtradas pela sabedoria | **Decisões do responsável (19/11/2026):** dica espontânea com 30% na peça leal, 10% na neutra e nunca na desconfiada ou rebelde (`confianca.dica_espontanea`); sem peça selecionada, o botão "Dica" pede à peça mais sábia, desempatando pela confiança. **Balanceamento:** `dica_alcance` em cada nível de sabedoria (próprio lance, ameaças a si, ameaças a todas, táticas, plano). **Personalidade:** `Conselheiro` monta o pedido ao motor (os níveis 1 e 2 só com os lances da própria peça) e a `Dica` (lance, alertas do detector de táticas, plano e alternativas). **Domínio e motor:** `PedirDica` com a interface `MotorDeDicas`, implementada pelo `DicasStockfish` no processo da análise (`@ProcessoDaAnalise`), com prazo de 1 s. **Tela:** botão "Dica" destacado, dica espontânea ao tocar, texto na faixa sob o tabuleiro (`strings.xml`), e texto do botão compacto que encolhe para caber. **Pendente do passo 42:** XP e confiança ainda não salvos (todas as peças no nível 1). **Critério:** `ConselheiroTest` 11 (**nível 1 só sugere o próprio movimento** mesmo com a melhor linha de outra peça; **nível 5 alerta o garfo do adversário** e mostra o plano), `PedirDicaTest` 7, `DicasStockfishTest` 3, `PartidaViewModelDicaTest` 4; no emulador, com o Stockfish real (`DicasStockfishRealTest`), nível 1 em 24 ms e nível 5 com o garfo alertado em 117 ms. |
| 19/11/2026 | 42. Integração no fluxo do lance | **Decisão do responsável (19/11/2026):** no modo local, os dois lados têm personalidade, do zero e sem guardar, até os perfis (passo 53). **Personalidade:** `ModeloDaPartida` refaz confiança e XP de um exército pelo histórico e pelos `Registro` (análise do lance, dica mostrada, dica avaliada, recusa): dica seguida ou ignorada, CPL, sacrifício à toa ou com propósito (comparando com a melhor avaliação de antes do lance que entregou a peça) e fim; `paraAProxima` com a regressão. **Domínio:** `PersonalidadeDaPartida` (lados e registros; desfazer guarda os registros, e refazer o mesmo lance os devolve), `PersonalidadeEmJogo` (quem tem personalidade, toque com obediência e recusa repetida, exército a guardar), `FormatoDaPersonalidade` (texto versionado) e `desfechoPara`. **Dados:** banco v4 com a coluna `personalidade` e a tabela `personagem`, migração 3 → 4, partida e exército na mesma transação. **Tela:** `PersonalidadeDaTela` no `PartidaViewModel`; a análise, a dica e a recusa viram registros; na recusa o tabuleiro solta a peça, e a faixa avisa a recusa ou a reclamação. **Critério:** `PersonalidadeDaPartidaTest` (**desfazer e refazer volta exatamente ao mesmo estado**, nos dois lados) e `PartidaViewModelPersonalidadeTest` (**desfazer e refazer contra a IA volta à mesma personalidade e ao mesmo exército gravados, sem analisar de novo**); também `ModeloDaPartidaTest` 9, a migração 3 → 4 e a gravação no Room. |
| 20/11/2026 | 43. Personalidade visível na tela | `Humor` (confiante, neutro, desconfiado, bravo, com medo) pela faixa da confiança efetiva, com o medo na peça atacada e sem defesa; `Humor.modular` aplica o humor à expressão base do temperamento. `PersonalidadeDaTela.naTela` (com cache, porque a tela é montada a cada décimo de segundo) dá a moral, o rosto de cada peça e o painel da última peça tocada. Tela: rostos no tabuleiro, moral no painel do jogador, `PainelDaPecaTela` (retrato, nome, identidade, sotaque, confiança com rótulo e cor, estrelas, XP), avatar do computador, aviso de recusa na faixa e espaço mais curto para tudo caber sem rolar; o tabuleiro não pula mais quando a faixa ou o painel aparecem (alinhamento pelo topo e espaço reservado para a faixa). **Critério:** a tela no `Pixel_7` bate com o `wireframe-partida.jpg` (captura de referência `painel-da-peca.png`; sem o balão de fala, que é do passo 46, e sem o botão de voz, fora da v1). **Teste com 3 pessoas concluído pelo responsável em 28/11/2026** (entender sem ler números por que a peça recusou), sem ajustes além dos de 24/11 e 28/11. Testes: `HumorTest` 4, `PainelDaPecaTelaTest` 2, conversão do rosto 2 e o painel no `PartidaViewModelPersonalidadeTest`. |
| 20/11/2026 | 44. Resumo da partida | `ModeloDaPartida.resumo` (`ResumoDoExercito`, `ResumoDaPeca`, `FalaDeEncerramento`) refaz o exército do começo e do fim com os mesmos lances e registros do estado gravado: confiança antes e depois (sem a regressão entre partidas), XP ganho, nível antes e depois, sobrevivência e moral; primeiro quem subiu de nível, depois quem ganhou mais XP. `PersonalidadeEmJogo.resumo` dá um por lado com personalidade, só com a partida encerrada. Tela: `ResumoDaPartidaTela` no cartão de resultado (fala de encerramento, moral, subidas em ouro, lista das peças com rolagem e frase para o leitor de tela). A fala de encerramento usa 4 frases provisórias no `strings.xml` até o passo 48 (decisão tomada no modo autônomo). Testes: `ResumoDaPartidaTest` (5), `PersonalidadeDaPartidaTest` +1, `PartidaViewModelPersonalidadeTest` +1 (o XP do resumo bate com o exército gravado), `ResumoDaPartidaTelaTest` (3, captura `resumo-da-partida.png`). **No emulador `Pixel_7`:** desistência no lance 0 com o exército em confiança 12 → "12 → 4 +20 XP" em cada peça (abandono −8; participar 5 + sobreviver 15) e moral 12% → 4%, como nas tabelas do doc 05; o cartão cabe na tela com os botões à vista. |
| 20/11/2026 | 45. Simulação de balanceamento | Tarefa `:core:dominio:simularBalanceamento` (testes do `:core:dominio`, pacote `simulacao`): `JogadorSimulado` (busca de 2 meios-lances por material, sorteio por temperatura, sem motor), `Simulacao` (carreiras com o exército guardado, pelo mesmo caminho do app: toque, recusa e outra peça, análise, fim e regressão) e `RelatorioDeBalanceamento` (Markdown em `core/dominio/build/simulacao/`). 1.200 partidas por rodada, cerca de 2 min. **Antes:** médio 0,8 recusa e 14,5 reclamações por partida; fraco 5. **Ajuste** (decidido no modo autônomo, doc 05 §2.6): rebelde < 30, `ce = 0,8c + 0,2M`, recusa base 0,2, 1 recusa a cada 6 lances, reclamar 35%, capivarada −1 nas outras. **Depois:** médio **1,7** recusa por partida (faixa 1–3), 12 reclamações a cada 40 lances; fraco 5,3, limitado pelo intervalo; forte 0. XP inalterado. Testes ajustados aos números novos (fixture do doc 05, decisor, confiança, carregador, painel); teste curto da simulação no CI (mesma semente dá a mesma partida, e o limite de recusas vale). Habilidade do Copilot Studio sincronizada (`assets/balanceamento.json`, `SKILL.md`, `.zip` recriado, narrador rodado). ADR-004 e R1 atualizados. |
| 20/11/2026 | 46. Esquema das falas | `:core:dialogo`, pacote `dialogo.banco`: `SituacaoDaFala` (13 situações com prioridade), `VariaveisDaFala`, `Fala`, `FalasDoSotaque` e o `LeitorDeFalas`, que valida esquema, arquivo, id, situações (≥ 3 cada), variáveis, `textoAudio`, temperamentos e tamanho (≤ 80 caracteres, decisão do modo autônomo, doc 06). O `BancoDeFalasTest` valida `src/main/assets/falas/` no CI. Os testes agora mostram a falha completa no log (convenção `Testes.kt`), e a pasta de falas é entrada do teste. **Critério:** com um `pt-BR/gaucho.json` quebrado de propósito, o build falhou com "Banco de falas com 16 problema(s)", uma linha por problema (variável `{casa}` desconhecida, `textoAudio` faltando, situações sem 3 frases, id repetido); o arquivo foi apagado em seguida. Testes: `LeitorDeFalasTest` (9). |
| 20/11/2026 | 47. Banco de falas pt-BR | `core/dialogo/src/main/assets/falas/pt-BR/`: 7 sotaques × 13 situações × 3 frases, mais uma dica e uma recusa de temperamento por sotaque (287 falas, 41 por arquivo); variáveis sempre com `textoAudio`; `{tatica}` sem artigo, por causa do gênero. Revisão de estereótipos (R6): troquei "porrrta" (caipira), "sacanagem" (carioca) e "foi pro saco" (nordestino). O `BancoDeFalasTest` passou de primeira e agora exige um arquivo por sotaque ativo. **Revisão do responsável (28/11/2026):** amostra de 6 falas por sotaque (recusa, reclamação, dica, xeque, vitória e derrota) aprovada sem mudanças. |
| 20/11/2026 | 48. Seleção da fala | Interface `Falas` e tipos da fala no `:core:dominio` (`dominio.fala`). Os tipos da fala saíram do `:core:dialogo` para a feature não depender dele. O `SeletorDeFalas` aplica, em ordem: frequência pela prioridade, peso 3 para o temperamento, reserva nas falas gerais, sem repetir as 3 últimas, sorteio determinístico e preenchimento com as casas por extenso (`assets/leitura/pt-BR.json`). O `ModuloDialogo` (Hilt) lê e valida o banco dos assets. O resumo da partida usa o banco, e as frases provisórias do `strings.xml` saíram. Testes: `SeletorDeFalasTest` (8, com o banco real: prioridade, frequência, temperamento, anti-repetição, determinismo, preenchimento e falta de variável); dublê `FalasDeTeste`. **No emulador:** desistência, e Dom Tibúrcio (mineiro) disse "Perdemos, mas o pão de queijo continua bom." no resumo. |
| 20/11/2026 | 49. Balões na tela | `FilaDeBaloes` (um balão por vez; o mais importante interrompe; uma vaga de espera; leitura de 1,2 s + 55 ms/caractere, entre 2,5 e 7 s) e `BaloesDaPartida`, que dispara a fala no toque (recusa, reclamação), na dica (dica, tática, ameaça) e no lance (promoção, captura, xeque, capturado e peça que ficou ameaçada). No `:core:ui`, `BalaoSobreACasa` (posicionamento extraído do balão da promoção) e `BalaoDeFala`, mais o parâmetro `fala` no `Tabuleiro`, que nunca mostra a fala junto da promoção. Intent `FecharBalao`. Testes: `FilaDeBaloesTest` (5, inclusive 2.000 sequências sorteadas em que a recusa aparece na hora e só há um balão), `BalaoNaTelaTest` (3, captura `balao-de-fala.png`) e balão da recusa no `PartidaViewModelPersonalidadeTest`. **No emulador:** Galopante resmungou "Vou de má vontade, que fique registrado." num balão sobre o g1, e a recusa do Bastião apareceu. |
| 20/11/2026 | 50. Reprodutor de fala com áudio opcional | `ReprodutorDeFala` e `ReprodutorSomenteTexto` no domínio; no `:core:dialogo`, `ReprodutorAudioIndexado` (`audio/<idioma>/<id>.ogg`), `FonteDeAudioNosAssets` e `TocadorAndroid` (`MediaPlayer`, `USAGE_GAME`, foco passageiro, nada no silencioso; `IOException`, `IllegalArgumentException` e `IllegalStateException` viram "só o balão"). Os balões tocam o áudio ao entrar na tela e mostram o `textoAudio` enquanto ele toca. O áudio fica desligado até a configuração do passo 55. Testes: `ReprodutorAudioIndexadoTest` (7, Robolectric, com 2 áudios de exemplo em `src/test/assets/audio/pt-BR/`: presente/ausente × ligado/desligado, tocador que falha e o tocador de verdade sem arquivo e com arquivo sem som, sem crash) e `FilaDeBaloesTest` +1 (texto do áudio). **No emulador:** o app sobe com o reprodutor injetado e os balões seguem funcionando, sem erro no logcat. **Não testado:** um `.ogg` de verdade tocando no aparelho (ainda não há áudio gravado, e não há codificador Ogg na máquina). |
| 20/11/2026 | 51. Ferramentas de roteiro de áudio | Tarefa `:core:dialogo:gerarRoteiroDeAudio` (`GerarRoteiroDeAudioTask` no `build-logic`, JSON lido com o `JsonSlurper` do Gradle, sem dependência nova). Gera `falas-roteiro.csv` (UTF-8 com BOM, `;`, CRLF, todos os campos entre aspas) e `cobertura-audio.md`. Conferido: 288 linhas (cabeçalho + 287 falas, **100 %**), 7 colunas em todas, BOM e acentos certos lidos de volta em UTF-8; cobertura de 0 % (ainda sem áudio). O `tasks.registering` obsoleto virou `tasks.register` (aqui e no `simularBalanceamento`). **Conferido pelo responsável (28/11/2026):** o CSV abriu no Excel com as colunas separadas, os acentos certos e as 288 linhas. |
| 21/11/2026 | 52. Menu, nova partida e primeira partida guiada | O menu já tinha modo, cor e nível (passo 33). Novo: a **primeira partida guiada**. `GuiaNaTela` e `roteiroDoGuia`: 5 passos, com o rei, o cavalo g1, o peão e2, a dama e o rei, no lado do jogador. Tocar no balão avança (`AvancarGuia`), o botão "Pular apresentação (n de 5)" pula (`PularGuia`), e o tabuleiro espera durante o guia. Ver ou pular grava `guiaVisto` no DataStore (`RepositorioDeConfiguracoes`, primeira configuração do doc 08, também no backup). O balão passou a ter até 4 linhas. Testes: `PartidaViewModelGuiaTest` (4) e `RepositorioDeConfiguracoesDataStoreTest`. **No emulador:** os 5 passos apareceram inteiros sobre as peças certas; depois de ver, uma partida nova, inclusive com o app reaberto, não mostrou o guia. **Teste com 3 pessoas concluído pelo responsável em 28/11/2026:** jogadores novos entenderam a recusa sem ajuda; nada a alterar. |
| 21/11/2026 | 53. Perfis | Até 4 perfis, cada um com o seu exército (RF-13). Domínio: `Perfil`, `RepositorioDePerfis` e `perfilAtivo` nas configurações; `PartidaSalva.perfilId` e `exercito(perfilId)`. Room v5: tabela `perfil`, migração 4 → 5 com o perfil 1 e `CriarPerfilPadrao` no banco novo; o perfil do jogador fica na coluna da cor dele. Menu: "Jogando: X" abre a escolha, com troca e perfil novo (nome opcional; vazio vira "Jogador N"). Compartilhados entre perfis (decisão do modo autônomo): partida em andamento, histórico e guia. **Critério:** `RepositorioDePartidasRoomTest` (exército do perfil 2 não mexe no 1, e vice-versa), `PartidaViewModelPerfilTest` (2), `RepositorioDePerfisRoomTest`, `MigracoesTest` +1, `EscolhaDoPerfilTest` (3; o conteúdo do diálogo testado fora do `Dialog`, porque com campo de texto o Compose não fica ocioso no Robolectric). **No emulador:** o banco real migrou de 4 para 5 sem erro; o perfil novo abriu com moral de 60 %, e o perfil 1 voltou com os 18 % dele. O nome digitado pelo `adb` não entrou no campo (ficou "Jogador 2"); a digitação está coberta pelo teste de tela. |
| 21/11/2026 | 54. Tela do exército | `:feature:exercito` (antes vazio): `ExercitoViewModel` (perfil ativo, exército guardado ou novo, apelidos e histórico) e `TelaExercito`, com as 16 fichas, renomear, reiniciar com confirmação e "Seu exército" no menu. Domínio `RepositorioDoExercito`; Room v6 com a tabela `apelido`, migração 5 → 6 e `RepositorioDoExercitoRoom`. O apelido vale na partida contra a IA. O rosto por código (`rostoPorCodigo`) e a barra (`BarraXadrezBruxo`) foram para o `:core:ui`, para as duas telas usarem os mesmos. Testes: `ExercitoViewModelTest` (3), `TelaExercitoTest` (3, captura `tela-do-exercito.png`), `RepositorioDoExercitoRoomTest` (3), `MigracoesTest` +1 e apelido no painel (`PartidaViewModelPerfilTest` +1). **No emulador:** o banco migrou de 5 para 6; a tela mostrou o histórico, a moral e as fichas; "Manter o exército" não mudou nada, e "Reiniciar" zerou o XP do perfil 2. Renomear pelo emulador não deu, porque o teclado abriu o tutorial da caneta e não digitou; está coberto pelos testes de tela e de dados. |
| 21/11/2026 | 55. Configurações e créditos | `Configuracoes` passou a ter frequência das falas, áudio das falas, recusas, girar o tabuleiro e reduzir animações, todas no DataStore com chave estável (doc 08). A partida usa as cinco: a frequência e o áudio nos balões, as recusas no toque (antes um `TODO`) e as animações no tabuleiro. "Girar o tabuleiro" do menu grava a mesma configuração. Nova tela "Configurações e créditos" (`TelaConfiguracoes` no `:feature:menu`), com os créditos: jogo e Stockfish em GPLv3, fontes em OFL, bibliotecas em Apache 2.0 e o endereço do código. O tema fica para o passo 56, junto com os temas (decisão do modo autônomo). **Critério:** o `RepositorioDeConfiguracoesDataStoreTest` grava tudo e lê com outro DataStore no mesmo arquivo, igual. **No emulador:** mudei a frequência para "Muito", desliguei as recusas e liguei "Reduzir animações", fechei o app à força, reabri e as três estavam como deixei; depois voltei ao padrão. Testes: `TelaConfiguracoesTest` (3) e `PartidaViewModelConfiguracoesTest` (3: recusas desligadas só reclamam, pouca fala cala a reclamação, áudio só com a configuração ligada e animações reduzidas). |
| 21/11/2026 | 56. Skins e temas de tabuleiro | **Q2 decidida pelo responsável:** a arte é desenhada em código pelo projeto e fica em GPLv3, como o resto; skins Clássica e Bruxaria. **Cores:** a primeira versão trazia a Bruxaria em lavanda e violeta e um tema de tabuleiro Noite; o responsável pediu as cores padrão do jogo nas peças e no tabuleiro, e escolheu ficar só com o tema Papel (RF-43 é desejável). **Skins:** `SkinPeca` no `:core:ui` e `montarDesenho(figura, lado, expressão, skin)`; a Bruxaria põe uma estrela dourada no corpo de cada peça (na torre, no lugar dos tijolos) e um chapéu de bruxo na cor da peça no peão, sobre as mesmas formas, expressões e cores. **Dados:** `SkinDaPeca` no domínio, `RepositorioDoExercito.skins`/`trocarSkin` (uma peça ou o exército inteiro), Room v7 com a tabela `skin` e a migração 6 → 7 (sem linha = Clássica; reiniciar o exército mantém as skins). **Telas:** na tela do exército, "Visual de todo o exército" e a escolha em cada ficha, com o retrato na skin; nos créditos, a licença da arte. Na partida contra a IA, só o exército do perfil veste as skins (tabuleiro, peça capturada, painel e resumo); a IA e o modo 2 jogadores ficam na Clássica. **Capturas:** `galeria-bruxaria.png` e `tabuleiro-bruxaria.png` (`:core:ui`) e `tela-do-exercito.png` regravada; as da Clássica não mudaram; aprovadas pelo responsável em 21/11/2026. **No emulador** (com a primeira versão das cores): vesti o exército de Bruxaria pelo botão do exército inteiro, voltei só o rei à Clássica e abri uma partida contra a IA: as 15 peças de Bruxaria e o rei clássico; depois voltei tudo ao padrão (a primeira partida guiada volta a aparecer). Testes: `RepositorioDoExercitoRoomTest`, `MigracoesTest` (6 → 7), `ExercitoViewModelTest`, `TelaExercitoTest`, `TelaConfiguracoesTest`, `PartidaViewModelPerfilTest` e `ConversaoTabuleiroTest`. |
| 23/11/2026 | 57. Acessibilidade e playtest (**parte 1: acessibilidade**; falta o playtest) | **Leitor de tela:** as 64 casas do tabuleiro viraram itens (`CasasParaOLeitor`, `:core:ui`) com a coordenada, a peça, o nome do personagem e o estado ("e2, Cabrito, peão branco, selecionada"), e a ação de tocar na casa: dá para jogar com o TalkBack. **Contraste:** o ouro, o verde e o vermelho usados como texto passaram para `OuroTexto`, `VerdeTexto` e `VermelhoTexto`, com ≥ 4,5:1 (antes 2,1, 3,1 e 4,0); o `ContrasteTest` confere. **Fonte grande:** botões quebram a linha em vez de cortar; a linha do nível no exército desce o XP para baixo; na tela da partida (que não rola) a fileira de ações e o painel seguem a fonte até 130 % (`FonteLimitada`); rótulos do painel não quebram no meio. **Checagens do Accessibility Scanner (ATF)** em testes instrumentados do menu, configurações, perfis, histórico, partida e exército (dependência nova só de teste, `ui-test-junit4-accessibility`, Apache-2.0, aprovada pelo responsável): no Robolectric elas não rodam, por isso ficam no emulador, fora do CI. **Resultado no `Pixel_7`:** 8 telas sem problema com a fonte em 100 % e em 200 %, com uma exceção aceita: as casas do tabuleiro têm ~40 dp (oito de 48 dp não cabem na largura do celular). **E2E:** os testes de ponta a ponta voltaram a passar (quebravam desde os passos 49 e 52: a apresentação travava o tabuleiro e os balões engoliam toques). **Playtest:** kit em `docs/playtest/` (roteiro, ficha por pessoa, modelo do relatório, critérios de ajuste). **Falta:** o playtest com 5 pessoas, o relatório com os ajustes e a conferência do responsável com o app Accessibility Scanner. Testes: `TabuleiroParaOLeitorTest`, `ContrasteTest`, capturas a 200 % (`painel-da-peca-fonte-200.png`, `tela-do-exercito-fonte-200.png`), `AcessibilidadeDoMenuTest`, `AcessibilidadeDaPartidaTest`, `AcessibilidadeDoExercitoTest`. |
| 24/11/2026 | 43. Teste com pessoas (1ª pessoa) e ajuste: **insistir na recusa** | **O que se viu:** com o exército em confiança 20 (preparado para forçar recusas), a pessoa desanimou quando a peça não quis ir; recusas seguidas na mesma partida levaram a um mate. **Decisão do responsável:** a peça que recusou pode ser tocada de novo para **insistir**; ela cede depois de 1 a 3 insistências (sorteio determinístico por peça e por lance) e, se jogar, perde 5 de confiança (`recusa.insistencias` e `recusa.ao_ceder` no `balanceamento.json`); a recusa em xeque, quando outra peça também salva o rei, foi mantida. Código: `Registro.Insistencia` (gravado no formato da personalidade), `DecisorDeObediencia.insistenciasParaCeder`, `ReacaoAoToque.cedeu`, `EventoDeConfianca.CedeuAInsistencia`; faixa "X recusou. Insista ou escolha outra peça." e "X cedeu, mas perde confiança se for."; doc 05 §2.5, RF-25 e ADR-004 atualizados; narrador do Copilot Studio aplica a perda ao ceder. **Critério:** testes da insistência no `DecisorDeObedienciaTest`, `PersonalidadeDaPartidaTest` (recusa até ceder, número sempre igual, −5 só para a peça que cedeu e jogou) e `PartidaViewModelPersonalidadeTest`. Teste repetido com as 3 pessoas em 28/11/2026, com a versão dos ajustes de 28/11: nada a alterar. |
| 28/11/2026 | Ajustes depois do teste no celular (moto g54) | **Decisões do responsável:** (1) nova opção **"Balões de fala"** nas configurações (`Configuracoes.baloesDeFala`, chave `baloesDeFala` no DataStore, ligada por padrão); desligada, `BaloesDaPartida` não mostra fala nenhuma, e a recusa e a dica continuam na faixa sob o tabuleiro; o guia da primeira partida continua. (2) A recusa não ensina mais a insistir: a faixa diz só "X recusou." e o guia diz "Sem confiança, a peça recusa."; insistir fica para o jogador descobrir. **Critério:** `TelaConfiguracoesTest` (desligar os balões), `PartidaViewModelConfiguracoesTest` (sem balões a recusa avisa na faixa e não há balão) e `RepositorioDeConfiguracoesDataStoreTest` (grava e lê a chave nova). |
| 28/11/2026 | Ícone do app (M6, roadmap) | O app usava o ícone genérico do Android. **Decisão do responsável:** opção A de três propostas, o peão bruxo (peão branco sorridente com o chapéu da skin Bruxaria sobre um canto de tabuleiro). Ícone adaptável em vetor (`mipmap-anydpi-v26/ic_launcher.xml`, com fundo, frente e monocromático) gerado por `docs/visual/icone/gerar_icone.py`, mais o `icone-play.svg` de 512 px para a ficha (doc 13, "Ícone do app"). **No emulador** (`Pixel_7`, launcher do Pixel): o ícone aparece na gaveta com o recorte redondo, o chapéu inteiro e o contorno de nanquim (`capturas/icone-launcher.png`); o sombreado com gradiente apagava o contorno e foi trocado por duas camadas. O ícone temático (monocromático) não foi conferido no aparelho. |
| 28/11/2026 | 58. Desempenho e estabilidade | **Dependências novas** (Apache-2.0, aprovadas pelo responsável): `profileinstaller` 1.4.1 e o plugin `androidx.baselineprofile` 1.5.0; LeakCanary 2.14 só no debug; bundletool 1.18.3 como ferramenta, fora do repositório. **R8** no release (`app/proguard-rules.pro`); o tipo `benchmark` do passo 22 deu lugar ao `benchmarkRelease` do plugin. **Baseline Profile** gerado pelo `GeradorDeBaselineProfile` e versionado em `app/src/release/generated/`. **StrictMode** no debug achou ~300 ms na thread principal na abertura (o `getResource` do balanceamento e dos catálogos varria o APK); o app passou a ler esses arquivos dos assets, e a abertura e a partida ficaram sem violação. **Benchmarks:** o de animações passou a desligar balões e recusas e a pular a apresentação (a contagem de quadros variava de 79 a 220; voltou a 317–319). **Números no emulador** (doc 09): abertura a frio 422 ms com o perfil e 450 ms sem (meta ≤ 1,5 s); download de 2,7 MB por ABI (meta ≤ 30 MB); quadros com CPU P90 de 18,8 ms e ~10 % acima do prazo, que no emulador vem da GPU lenta. **Estabilidade:** testes de ponta a ponta (fluxos e partida contra a IA nos níveis 1, 4 e 7) sem ANR e sem vazamento do LeakCanary. **No moto g54** (aparelho intermediário, medido à mão pelo `adb` para não apagar os dados do responsável; doc 09): abertura a frio de 311 ms com tudo compilado e 376 ms sem compilação; nas animações, compilado, P95 de 16 ms e 2,7 % de quadros com atraso (sem compilação, 5,5 %). Metas do doc 03 atingidas: RNF-06, RNF-07 e RNF-03 (95 % dos quadros em 60 fps); os ~3 % de quadros com atraso ficam como ponto de melhoria. Verificação completa verde. |
| 29/11/2026 | 59. Revisão final de código e documentação | **Revisão** (subagente `arquiteto`, checklist da skill `revisao-arquitetura`): nenhum bloqueante; módulos puros sem Android, sorteios com semente, sem `!!`/`GlobalScope`/`TODO`, KDoc em todo público, INTERNET ausente nos manifestos mesclados, licenças compatíveis. **Corrigidos os 4 importantes:** (1) o "Áudio das falas" nunca tocava, porque o `ModuloDialogo` passava `audioLigado = { false }` ao reprodutor; a configuração fica só com a partida, que já a aplicava; (2) o R8 tirava do release o texto da licença OFL das fontes; `core/ui/src/main/res/raw/keep.xml` os mantém (conferido no APK); (3) os docs 09 e 15 prometiam `warningsAsErrors`, verificação de licenças e os workflows `instrumentado.yml` e `release.yml`, que não existem: texto ajustado (`release.yml` fica para o passo 60); (4) o texto de backup dizia "só o banco de partidas", mas as regras também levam o DataStore: manifesto, `regras_de_extracao.xml`, README e doc 08 corrigidos. **Sugestões feitas:** comentários e docs velhos (`EventoPersonagem`, TTS no doc 04, dispatchers no doc 15, `TextoDoResultado`), string `partida_titulo` e entradas do catálogo de versões sem uso, `balanceamento.json` e catálogos só como assets no APK. **Sugestões para depois** (sem efeito para o jogador): `EstiloBalao` sem uso e o doc 13 dizendo Kalam nos balões (o app usa Shantell); APIs públicas que podiam ser internas; mais de uma classe pública por arquivo em `:core:dados`; tarefa que falhe o build se a permissão INTERNET aparecer. **Regressão de QA no emulador:** `:core:motor` (16, 2 só no aparelho), `:feature:menu` (4), `:feature:partida` (3), `:feature:exercito` (1) e `:e2e` (5, o de medição só sob pedido) passando. O `:e2e` falhava ao acaso: um balão de fala sobre o tabuleiro engole o toque seguinte, e com muitas peças subindo de nível o botão "Ver tabuleiro" saía da área visível do cartão de resultado; os testes passaram a desligar os balões e a reconhecer o cartão pelo título, e a falha agora lista os textos da tela (doc 09). Versão otimizada (`benchmarkRelease`) conferida no emulador. **Manual do jogador** em `docs/manual-do-jogador.md` (sem contar que dá para insistir na recusa: o jogador descobre); README com status curto e a lista do que a v1 tem. Verificação completa verde. |
| 01/12/2026 | 57. Acessibilidade e playtest (**parte 2: playtest**) | **Playtest** com 5 pessoas, conduzido pelo responsável no moto g54 (versão otimizada, dados limpos entre as sessões): [relatório](playtest/relatorio-2026-12-01.md). **Única observação:** as peças não precisam de nome próprio; chamam-se pelo tipo. **Ajuste:** o `nome` do `elenco.json` virou o tipo (Rei, Dama, Torre, Bispo, Cavalo, Peão), o carregador aceita nomes repetidos, a apresentação ganhou o artigo de quem fala, e o leitor de tela não repete o tipo (só lê o apelido, que continua opcional na tela do exército, decisão do responsável); ADR-008 e doc 05 §1.2 atualizados; habilidade do Copilot Studio com o exército padrão e o rótulo do narrador ajustados e `.zip` recriado. Capturas regravadas: `tela-do-exercito`, `painel-da-peca` e `resumo-da-partida` (normal e fonte 200 %). Nenhum critério de ajuste do roteiro foi acionado. **Accessibility Scanner** no moto g54 (rodado pelo `adb`, a pedido do responsável), em menu, perfil, configurações, histórico, exército, partida (aberta, com peça tocada e com dica), desistência e resultado: além do aviso da raiz do Compose em toda tela (falso positivo) e das 64 casas abaixo de 48 dp (exceção aceita), apontou a faixa de lances vazia sem rótulo, o painel da peça lendo frase diferente do texto visível e descrições repetidas no exército e no resultado. **Corrigidos:** a faixa vazia diz "Nenhum lance ainda"; o painel e as linhas do resumo leem os mesmos textos que mostram, e cada linha leva a casa de origem ("Torre (torre-a1): 60 → 52 +20 XP"); fala e autor do encerramento viram um item só; no exército, cada ficha é um item para o leitor e os botões de visual dizem a quem se aplicam ("Clássica para Dama (dama-d1)"). Testes: `FaixaDeLancesTest`, `PainelDaPecaTelaTest`, `ResumoDaPartidaTelaTest` e `TelaExercitoTest`. A reanálise com o Scanner depois das correções não foi feita (o celular estava em uso). |
| 01/12/2026 | Tela do exército com carrossel (pedido do responsável depois do passo 57) | Para tirar a poluição visual das 16 fichas empilhadas, a tela mostra as peças num carrossel e uma ficha só, a da peça escolhida. **Wireframe** `docs/visual/wireframe-exercito.jpg` aprovado pelo responsável antes da mudança. `CarrosselDoExercito` (`HorizontalPager` do Compose, sem dependência nova): a escolhida no centro com o contorno dourado, as vizinhas menores e mais apagadas, setas ‹ › de 48 dp com rótulo e pontinhos de posição; o leitor de tela diz o nome, a casa e a posição ("8 de 16") e anuncia a troca da ficha. **Testes:** `TelaExercitoTest` (o carrossel troca a ficha pelo toque e pela seta; vestir a peça escolhida), capturas `tela-do-exercito` (normal e fonte 200 %) regravadas, `AcessibilidadeDoExercitoTest` (ATF) passando no emulador. **No emulador:** deslizar levou do Rei à Dama, e a seta › à Torre, com a ficha acompanhando. Verificação completa verde. |
| 02/12/2026 | Voz do Peão de a2, comentário do lance e recusas desligadas (pedidos do responsável) | **Áudio por peça** (`audio/<idioma>/<peça>/<id>.ogg`; ADR-007 atualizado): `ReprodutorDeFala.tocar(id, quem)`, o balão guarda quem fala e o relatório de cobertura (passo 51) lista as peças com áudio. **Voz do Peão de a2:** as 42 falas caipiras dele, com a voz Microsoft Daniel do Windows, por `ferramentas/voz/gerar-voz.ps1` (ffmpeg). **Efeitos sonoros** de mover e de captura chegaram a ser feitos e foram tirados no teste do responsável no celular: a peça tem vida só pela fala. **Comentário do lance:** situação nova `lance` (prioridade da reclamação: Normal e Muito), 3 falas por sotaque (o banco foi a 308), dita numa parte dos lances calmos pela `chance_de_comentar_o_lance` (0,35) da seção nova `falas` do `balanceamento.json`, com sorteio pela semente e pelo lance. **Recusas desligadas:** a peça que recusou num lance e era tocada de novo contava como insistência e recusava mesmo com "Peças podem recusar" desligado (partida salva com a recusa e retomada); a insistência agora só existe com as recusas ligadas. **Testes:** `ReprodutorAudioIndexadoTest`, `BaloesDaPartidaTest` (chance 1 comenta, 0 cala), `PersonalidadeDaPartidaTest` (recusas desligadas), `CarregadorDeBalanceamentoTest` (seção `falas`), `LeitorDeFalasTest` e `SeletorDeFalasTest`. **Pendente:** o responsável ouvir no celular e conferir que as recusas não aparecem mais; conferir a licença da voz do Windows antes do passo 60. Verificação completa verde. |
| 03/12/2026 | Balões e áudio independentes (pedido do responsável) | "Balões de fala" e "Áudio das falas" funcionam juntos, separados ou ambos desligados: com os balões desligados e o áudio ligado, a peça com voz fala sem balão na tela (a fila anda e o tempo conta, mas `BaloesDaPartida.atual` fica `null`), e a fala sem áudio nem entra na fila (`ReprodutorDeFala.temAudio`). Textos das duas opções nas configurações atualizados. **Testes:** `BaloesDaPartidaTest`, as quatro combinações. Verificação completa verde. |
| 03/12/2026 | Voz dos outros 7 peões (pedido do responsável) | Todos com a voz Microsoft Daniel do Windows e tom e ritmo do temperamento (SSML `<prosody>`, escolha do responsável), pela tabela de `ferramentas/voz/gerar-vozes-dos-peoes.ps1` (doc 06). 344 arquivos de voz dos 8 peões, ~5,5 MB; o AAB foi de 6,1 para 11,4 MB. Cobertura de áudio: 302 das 308 falas têm voz em algum peão. O ritmo foi conferido pela duração (a mesma frase: 3,27 s normal, 2,64 s a +30 %, 4,56 s a −25 %); o tom, só ouvindo. `ReprodutorAudioIndexadoTest` usa a Torre de a1 como peça caipira sem voz. Verificação completa verde. |
| 05/12/2026 | Ícone novo: tabuleiro com peão (pedido do responsável) | Quatro propostas com tabuleiro (4×4 puro, 4×4 com peão, losango, 8×8); o responsável escolheu a **B**: canto de tabuleiro 4×4 de cima, com a borda da frente, e um peão sorridente numa casa, sobre o papel. `docs/visual/icone/gerar_icone.py` reescrito (o monocromático mostra só o tabuleiro) e `icone-play.svg` regerado; o tabuleiro tem os cantos a menos de 30 unidades do centro, por causa do recorte do launcher. **No emulador:** o ícone aparece inteiro no recorte redondo (`capturas/icone-launcher.png`). Doc 13, README e `CLAUDE.md` atualizados. |
| 06/12/2026 | Tela sempre acesa (pedido do responsável) | Com o jogo aberto, a tela do celular não apaga nem bloqueia por falta de toque: `FLAG_KEEP_SCREEN_ON` na `MainActivity`, que vale só com o app visível (em segundo plano, o aparelho volta a apagar a tela normalmente). Sem opção nas configurações (decisão do responsável: "sempre"). Sem permissão nova (a flag não exige `WAKE_LOCK`). **No moto g54:** o `dumpsys window` mostra a janela do jogo com `KEEP_SCREEN_ON` e como `mHoldScreenWindow`; o responsável deixou o celular parado com o jogo aberto além do tempo de bloqueio, e a tela não apagou (06/12/2026). |
| 06/12/2026 | Vozes neurais nos peões (pedido do responsável) | A Microsoft Daniel soava robótica. Procurei skills de TTS no `skills.sh` e nenhuma valia instalar (sem licença declarada, serviço pago ou só um invólucro do motor); o que muda a naturalidade é o motor. Gerei amostras da mesma fala de cada peão em Piper (4 vozes pt-BR) e Kokoro (3), e o responsável escolheu uma por peão: a2 e b2 Kokoro `pm_alex`, c2 Kokoro `pf_dora`, d2 e e2 Kokoro `pm_santa`, f2 e g2 Piper `cadu`, h2 Piper `faber`. Ferramentas novas: `preparar-vozes-neurais.ps1` (Python isolado em `%LOCALAPPDATA%­rezbruxo-voz`, versões fixas, modelos com SHA-256) e `gerar_vozes_neurais.py` (tabela por peão, ritmo do temperamento, sem mudar o tom). As 344 falas foram regeradas, ~6 MB. Licenças livres (Kokoro Apache 2.0, Piper MIT, vozes com dados CC0), citadas nos créditos: resolve a pendência da licença da voz do Windows. Doc 06, ADR-007, README e `CLAUDE.md` atualizados. **Falta:** o responsável ouvir no celular. |
| 06/12/2026 | Nobres em português culto e arcaico (pedido do responsável) | As falas do Rei, da Dama, das Torres, dos Bispos e dos Cavalos passaram a ser sem gírias e em português culto e arcaico: sotaque novo `arcaico` no `sotaques.json` (item de catálogo, sem código, ADR-008) e as 8 peças com `sotaque_id` `arcaico` no `elenco.json`; os sotaques regionais e estrangeiros ficaram com os peões. `arcaico.json` tem 98 falas: 3 gerais por situação e uma por temperamento dos nobres em dica, recusa, reclamação, captura, capturado (o alerta, no Rei, que nunca é capturado), xeque e lance; o banco foi a 406. Testes ajustados ao elenco novo (`CarregadorDeCatalogosTest`, `SeletorDeFalasTest`, `ExercitoViewModelTest`, `PartidaViewModelPersonalidadeTest`). Amostras das falas novas nas 7 vozes candidatas geradas para o responsável escolher a voz de cada nobre. Doc 05 §1.1–1.2, README e `CLAUDE.md` atualizados. |
| 06/12/2026 | Voz dos nobres (pedido do responsável) | Escolha ouvindo as amostras das falas arcaicas: Rei, Bispos e Cavalos com Piper `cadu`; Torres com Kokoro `pm_santa`; Dama com Kokoro `pf_dora`; ritmo do temperamento (de −15 % no Bispo sonolento a +15 % no Cavalo aventureiro). `gerar_vozes_neurais.py` passou a ter a tabela das 16 peças (`PECAS`) e não gera a promoção de quem não é peão. 368 arquivos novos (46 por nobre); áudio total 712 arquivos, ~14 MB. Corrigido no doc 06 o bloco de comandos das vozes, que tinha saído com caracteres de controle. Habilidade do Copilot Studio sincronizada: elenco com o arcaico e falas arcaicas no banco do narrador (conferido com o `exemplo.pgn`); `.zip` recriado. **Falta:** o responsável ouvir no celular. |
| 07/12/2026 | Nome do jogo e do repositório (pedido do responsável) | O jogo passa a se chamar **Xadrez** (`app_name`, título do menu, créditos, `Site` do PGN exportado, documentação e narrador do Copilot Studio). O repositório no GitHub virou `alessandrosmarques/Kotlin_Xadrez` (o GitHub redireciona o endereço antigo). Ficam como estavam, para o app atualizar por cima do instalado sem perder o exército e as partidas: o `applicationId` e os pacotes `io.github.alessandrosmarques.xadrezbruxo`, os nomes de classes (`XadrezBruxoApp`, `CoresXadrezBruxo`…), o `rootProject.name`, a pasta local e os ids das skills (`regras-xadrez-bruxo`, `narrador-xadrez-bruxo`). |
| 08/12/2026 | 60. Release v1.0.0 — etapa 1: *application ID* | Definitivo: `br.app.asmsg.xadrez` (escolha do responsável; Q6). Muda só o `applicationId` do `:app` e o pacote-alvo do `:benchmark` e do `:e2e`; o `namespace` e os pacotes do código seguem `io.github.alessandrosmarques.xadrezbruxo`. No aparelho é outro app: o antigo fica ao lado e deve ser desinstalado (o exército de teste não passa). O passo 60 segue uma etapa por vez, com a confirmação do responsável. |
| 08/12/2026 | 60. Release v1.0.0 — etapa 2: título na Play | “Xadrez Peças falantes” (escolha do responsável; doc 10, “Nome e marca”). Só no Play Console: o código não muda e o nome no ícone segue “Xadrez”. Disponibilidade na Play e consulta ao INPI ficam com o responsável. |
| 08/12/2026 | Voz do jogador (pedido do responsável; passo 60 pausado na etapa 3) | O jogador grava as falas de cada peça com a própria voz, como no Waze ([ADR-012](adr/ADR-012-voz-do-jogador.md); decisões do responsável no plano: peça por peça, lista completa em qualquer ordem, fala sem gravação com a voz padrão, do perfil, só no celular). **Tela:** "Gravar minha voz para…" na ficha do exército abre a `TelaVozDaPeca` (rota `RotaVozDaPeca`): falas por situação com o progresso; ouvir a original, gravar e parar (limite de 8 s, `falas.limite_da_voz_do_jogador_ms` no `balanceamento.json`), ouvir, salvar, regravar ou cancelar; apagar uma ou todas, com confirmação; microfone pedido só ao gravar, com explicação antes e atalho para os ajustes se negado. **Domínio:** `Falas.falasDaPeca`, `GravacoesDoJogador`, `GravadorDeVoz`, `EstadoDaGravacao`, `ReprodutorDeFala.tocarOriginal`. **`:core:dialogo`:** `GravadorAndroid` (`AudioRecord`, 16 kHz mono), `AjusteDeAudio` (corte do silêncio, pico em −1 dBFS) e `EscritorWav` em Kotlin puro, `VozesEmArquivos` (`filesDir/vozes/<perfil>/<peça>/<id>.wav`, fora do backup), e o `ReprodutorAudioIndexado` toca a gravação do perfil antes da voz padrão (`OrigemDoAudio`). "Reiniciar exército" não apaga a voz. Sem dependência nova (o `activity-compose` do `:app` passou também ao `:feature:exercito`). **Testes:** `AjusteDeAudioTest`, `VozesEmArquivosTest`, `ReprodutorAudioIndexadoTest`, `SeletorDeFalasTest` (falas para gravar = `.ogg` de cada peça), `CarregadorDeBalanceamentoTest`, `VozDaPecaViewModelTest`, `TelaVozDaPecaTest` (captura `tela-da-voz.png`; as capturas do exército foram regravadas com o botão novo) e `AcessibilidadeDaVozTest` (ATF), que passou no moto g54. Docs: ADR-012, ADR-007, docs 04, 06, 08 e 10 (o microfone na política de privacidade), manual, README e CLAUDE.md; o `balanceamento.json` da habilidade do Copilot Studio ganhou o campo novo (o narrador não toca áudio). Corrigido também o caminho do ambiente das vozes no doc 06, que estava corrompido. **Pendente:** o responsável gravar e ouvir no celular. |
| 23/12/2026 | 60. Release v1.0.0 — etapa 3: repositório público | Voz do jogador concluída (gravada e ouvida no celular pelo responsável; PR #75). Antes de abrir, a auditoria achou o e-mail pessoal em 74 commits de merge feitos pelo GitHub: o histórico foi reescrito (e-mail trocado pelo noreply, árvores idênticas; backup em bundle e mapa dos commits fora do repositório). Como o GitHub guarda os commits antigos nas referências dos PRs, o responsável escolheu um repositório novo e público, `Kotlin_Xadrez_Falante`, só com a `main` reescrita; o `Kotlin_Xadrez` ficou privado, com os PRs #1–#75. Créditos, manual, README e CLAUDE.md com o endereço novo; `main` protegida (exige o CI). Merges feitos localmente (`git merge --no-ff`) até a conta esconder o e-mail. |
---

Cada passo indica **Pronto quando** (critério de aceite). Quem executa é o agente principal; a coluna "Apoio" indica quando vale delegar a um subagente ([doc 12](12-equipe.md)).

---

## Etapa 0 — Decisões e fundação (marco M0)

**1. Fechar as decisões que bloqueiam a v1.**
Responder às questões abertas que afetam o código desde o início:
- Q1: os 16 personagens, com nome e sotaque fixos por peça;
- Q3: opção de desligar as recusas;
- Q5: números ou só indicadores visuais;
- Q9: relógio na v1;
- *application ID* provisório.

Registrar as respostas em [riscos-questoes-abertas.md](riscos-questoes-abertas.md) e, quando forem decisões de arquitetura, em ADRs.
*Pronto quando:* as cinco respostas estão escritas e aprovadas pelo responsável.

**2. Guia de código e padrões.**
Criar `docs/15-padroes-codigo.md` com:
- nomes;
- organização de pacotes;
- estilo de KDoc e comentários;
- tratamento de erros (`Result`/sealed classes);
- coroutines;
- testes (nome `deve_<comportamento>_quando_<condição>`).

Junto, configurar `.editorconfig`, ktlint e detekt.
*Pronto quando:* o guia foi revisado e ktlint e detekt rodam sem erros num arquivo de exemplo. Apoio: `arquiteto`.

**3. Repositório Git e GitHub.**
- Branch `main`, `.gitignore` Android, template de PR com o checklist da skill `revisao-arquitetura` e proteção da `main`.
- Criar o repositório público (GPLv3) com `gh`, com a aprovação do responsável.

*Pronto quando:* o primeiro commit (documentação atual) está no GitHub.

**4. Projeto Gradle multi-módulo.**
- `settings.gradle.kts` com todos os módulos do [doc 04](04-arquitetura.md), vazios.
- `gradle/libs.versions.toml` com versões estáveis fixadas.
- Plugins de convenção em `build-logic/` (android-app, android-lib, jvm-lib, compose, hilt).

*Pronto quando:* `.\gradlew.bat assembleDebug test` passa.

**5. App mínimo com tema e navegação.**
- Activity única e Hilt.
- Tema Compose com a paleta do [doc 13](13-identidade-visual.md) e fonte manuscrita OFL embutida.
- Navigation Compose com as telas vazias Menu → Partida.

*Pronto quando:* o app abre no emulador `Pixel_7` e navega entre as duas telas.

**6. Integração contínua.**
- `.github/workflows/ci.yml` com JDK 17, cache do Gradle, `ktlintCheck detekt lint test koverVerify` e `assembleDebug`.
- Gerar o APK de debug como artefato.

*Pronto quando:* o CI fica verde num PR de teste.

**7. Teste de arquitetura.**
Verificação automática das regras de dependência entre módulos, no CI:
- `:feature:*` não depende de outra `feature`;
- `:core:regras` e `:core:personalidade` não dependem de Android.

*Pronto quando:* uma dependência proibida, adicionada de propósito, quebra o build.

**8. Base de testes e utilitários.**
- JUnit 5, kotest-assertions (ou assertk) e Turbine para Flow.
- Gerador de semente fixa para testes.
- Builder de posições por FEN para os testes.

*Pronto quando:* existe um teste de exemplo em cada camada (JVM puro, ViewModel, Compose UI).

## Etapa 1 — Regras FIDE (marco M1)

**9. Modelo do domínio de regras.**
`Cor`, `TipoPeca`, `Peca`, `Casa` (a1..h8), `Lance` (origem, destino, promoção, flags) e `Posicao` imutável (tabuleiro, vez, direitos de roque, casa de en passant, contadores).
Representação interna: *mailbox* 0x88. Fica clara para ler e é rápida o bastante para o app; a decisão vai em comentário e em ADR curto.
*Pronto quando:* os tipos estão documentados com KDoc e testados.

**10. FEN.**
Leitura e escrita de FEN, com validação e mensagens de erro claras.
*Pronto quando:* ida e volta (FEN → Posicao → FEN) funciona em 20 posições de referência, e FEN inválido gera um erro tipado.

**11. Gerador de lances pseudo-legais.**
Peão (avanço simples e duplo, captura), cavalo, bispo, torre, dama e rei.
*Pronto quando:* passam os testes unitários de cada peça em posições isoladas.

**12. Legalidade.**
Filtrar os lances que deixam o próprio rei em xeque: cravadas, xeque duplo e rei atacado.
*Pronto quando:* passam os testes de cravada, de xeque descoberto e de "rei não anda para casa atacada".

**13. Lances especiais.**
- Roque, com todas as condições FIDE: o rei não pode estar em xeque, passar por casa atacada nem ter perdido o direito.
- En passant, incluindo o caso de cravada horizontal.
- Promoção a D, T, B ou C.

*Pronto quando:* existe um teste para cada condição de borda.

**14. Perft.**
Suíte perft: posição inicial até profundidade 5 (4.865.609 nós), *Kiwipete* e as demais posições da Chess Programming Wiki até profundidade 4. Divergências são comparadas com o oráculo `copilot-studio/narrador-xadrez-bruxo/scripts/xadrez.py`.
*Pronto quando:* toda a suíte passa no CI. Apoio: `qa`.

**15. Fim de partida e empates.**
Xeque-mate, afogamento, material insuficiente, regras dos 50 e dos 75 lances, e repetição tripla e quíntupla, com hash Zobrist.
*Pronto quando:* há testes para cada condição, inclusive a repetição com direitos de roque diferentes, que não conta como a mesma posição.

**16. Notação e PGN.**
- SAN em português (R, D, T, B, C), com desambiguação, xeque (+) e mate (#).
- PGN: exportar e importar.

*Pronto quando:* exportar e importar 10 partidas famosas reproduz as mesmas posições.

**17. Detector de táticas.**
Garfo, cravada, peça pendurada (atacada e sem defesa), ameaça de mate em 1 e ataque descoberto. Ele alimenta dicas e falas.
*Pronto quando:* passam os testes com uma posição de exemplo por tática e com posições "falso positivo".

**18. Desempenho das regras.**
Microbenchmark das operações mais usadas: lances legais de uma peça e aplicar e desfazer um lance.
*Pronto quando:* calcular os lances legais leva menos de 1 ms em posição de meio-jogo na JVM, com o resultado documentado.

## Etapa 2 — Tabuleiro jogável e modo 2 jogadores (marco M1)

**19. Peças em Compose.**
Portar o desenho de `docs/visual/pecas.js` para `:core:ui`: `Path` e `DrawScope`, rostos parametrizados por expressão (sobrancelha, boca, olhar), cel shading e traço.
Testes de *screenshot* com Roborazzi ou Paparazzi; a dependência é justificada porque protege a arte de regressões.
*Pronto quando:* as 12 peças renderizam iguais ao wireframe, com captura aprovada. Apoio: `ilustrador`, `dev-android`.

**20. Componente Tabuleiro.**
Vista de cima e neutra: casas, borda frontal, coordenadas, peças em pé desenhadas de trás para a frente, opção de girar e tamanho adaptável à largura.
*Pronto quando:* a captura bate com `wireframe-tabuleiro.jpg` em 1080×1350 e funciona em telas de 5" a 7".

**21. Interação no tabuleiro.**
- Mover tocando na origem e depois no destino, ou arrastando.
- Destaques: seleção (amarelo), lances legais (bolinhas), captura (contorno vermelho), último lance (azul).
- Vibração leve ao mover.
- Toque inválido não faz nada nem mostra erro.

*Pronto quando:* passa o teste de UI "selecionar, ver destinos, mover", com e sem arrastar.

**22. Animações e efeitos.**
- Peça desliza ao mover.
- Peça capturada "cai" com expressão de susto.
- Roque move as duas peças.
- Pequeno salto da peça selecionada.

Duração curta (≤ 250 ms) para não atrasar o jogo, e opção de reduzir animações.
*Pronto quando:* não há queda de quadros no Macrobenchmark simples.

**23. Promoção.**
Seletor com as 4 peças desenhadas, em balão sobre a casa de promoção.
*Pronto quando:* passam o teste de UI e o teste de domínio da promoção para cada peça.

**24. Estado e ViewModel da partida.**
- `EstadoPartida` imutável.
- `PartidaViewModel` em UDF, recebendo `Intent` e expondo `StateFlow<UiState>`.
- Casos de uso `JogarLance`, `DesfazerLance` (recalcula a partir do histórico) e `EncerrarPartida`.

*Pronto quando:* o ViewModel está testado com Turbine e não contém regra de xadrez.

**25. Modo 2 jogadores local.**
- Partida no mesmo aparelho e indicação de quem joga.
- Girar o tabuleiro a cada vez (opcional).
- Relógio, se a Q9 decidir incluir: 5, 10 ou 15 min, com incremento.

*Pronto quando:* uma partida completa até o mate é jogável no emulador.

**26. Fim de partida.**
Abandonar, oferecer empate (modo local), detectar mate e empates automáticos, e mostrar a tela de resultado no estilo do wireframe.
*Pronto quando:* cada tipo de resultado mostra a tela certa.

**27. Salvar e retomar.**
- Room (`:core:dados`): a partida é gravada a cada lance numa transação.
- Ao reabrir o app, a partida volta exatamente onde parou (RF-07).

*Pronto quando:* passa o teste instrumentado "matar o processo no meio da partida e retomar". Apoio: `dev-dados`.

**28. Histórico e PGN.**
Lista de partidas jogadas e exportação PGN pelo Sharesheet do Android.
*Pronto quando:* o PGN exportado abre em outro programa de xadrez.

## Etapa 3 — Motor e IA (marco M2)

**29. Compilar o Stockfish.**
`third_party/stockfish` com a versão fixada e o script `build.ps1` (NDK 30, CMake 4.1.2) para arm64-v8a, armeabi-v7a e x86_64. O aviso de licença vai junto.
*Pronto quando:* existe um binário por ABI e o script roda do zero numa máquina limpa. Apoio: `dev-motor`.

**29.1. Base para evoluir: migrações, códigos estáveis e backup.** *(passo extra, 14/11/2026)*
Migração do banco com teste antes da primeira mudança de esquema; código estável para o `ControleDeTempo` gravado; regras de backup explícitas.
*Pronto quando:* uma partida gravada na versão 1 do banco abre na versão atual, com teste no CI, e o backup leva só o banco, criptografado.

**30. Empacotar e executar no aparelho.**
`libstockfish.so` em `jniLibs`, com `useLegacyPackaging = true`, executado a partir do `nativeLibraryDir`.
*Pronto quando:* o binário responde `uciok` no emulador `x86_64`.

**31. Cliente UCI.**
- Processo único com fila de comandos e `Mutex`.
- Timeouts, `stop` para cancelar e reinício automático se o motor cair.
- API em coroutines.

*Pronto quando:* passam os testes de falha (matar o processo durante a análise) e de cancelamento.

**32. Níveis da IA.**
7 níveis, de *Aprendiz* a *Arquimago*, com ELO, tempo e profundidade definidos no [doc 07](07-motor-ia.md) e configurados em `balanceamento.json`.
*Pronto quando:* cada nível joga dentro do tempo-alvo e a força relativa se confirma num mini-torneio entre os níveis.

**33. Modo contra a IA.**
Escolher a cor e o nível. A IA pensa em segundo plano com um indicador "pensando…", e a UI nunca trava.
*Pronto quando:* uma partida completa contra cada nível roda sem ANR.

**34. CPL em segundo plano.**
Avaliação de cada lance do jogador (perda em relação ao melhor lance), cancelável e com profundidade adaptativa ao aparelho. Ela alimenta a personalidade.
*Pronto quando:* o CPL é calculado em menos de 1 s, em média, no emulador, sem atrasar a resposta da IA.

**35. Desempenho e estabilidade do motor.**
Medir CPU, bateria e memória numa partida de 40 lances e ajustar `Threads` e `Hash`.
*Pronto quando:* os números estão registrados no doc 07 e dentro do RNF-04.

## Etapa 4 — Personalidade e jogabilidade (marco M3)

**36. `balanceamento.json`.**
Arquivo único com todos os números do [doc 05](05-modelo-personalidade.md), carregador tipado (kotlinx.serialization) e validação de faixas.
*Pronto quando:* um valor fora da faixa gera um erro claro no teste.

**37. Catálogos e personagens.**
- Catálogos independentes `sotaques.json` e `temperamentos.json`, e `elenco.json` com os 16 personagens, que referenciam os catálogos por id ([ADR-008](adr/ADR-008-catalogos-sotaque-temperamento.md)). Carregador tipado e validação de referências.
- 16 por exército, identificados pela casa de origem, com nome, sotaque e temperamento (doc 05 §1.1 e §1.2).
- O peão promovido mantém a identidade (RF-29).

*Pronto quando:* passam os testes de identidade, inclusive o de promoção, e um id de sotaque ou temperamento inexistente quebra o teste.

**38. Confiança e moral.**
Eventos que mudam a confiança (CPL, conselho seguido ou ignorado, sacrifício, resultado), a moral do exército e a confiança efetiva.
*Pronto quando:* os testes determinísticos com semente reproduzem as tabelas do doc 05.

**39. Obediência e recusa.**
- Reclamar ou recusar conforme a confiança efetiva, de forma determinística por peça e por lance (RF-25).
- Obediência forçada: único lance, única peça com lances ou única peça que tira o rei do xeque.
- No máximo 1 recusa a cada 3 lances (6 desde o passo 45), e opção de desligar as recusas (passo 1).

*Pronto quando:* há um teste para cada caso forçado e a recusa nunca acontece quando a peça é obrigada. Apoio: `qa`.

**40. XP e sabedoria.**
Ganho de XP por evento (RF-27), níveis 1–5 e subida de nível entre partidas.
*Pronto quando:* passam os testes das curvas de XP.

**41. Dicas filtradas pela sabedoria.**
O motor e o detector de táticas geram a dica, e o nível da peça define o alcance (RF-26, RF-31). Há o botão "Dica" e a dica espontânea ao tocar na peça.
*Pronto quando:* em posições de teste, nível 1 só sugere o próprio movimento e nível 5 alerta táticas do adversário.

**42. Integração no fluxo do lance.**
`JogarLance` aplica os eventos de personalidade. O desfazer recalcula pelo histórico, e o estado da personalidade é salvo na mesma transação do lance.
*Pronto quando:* desfazer e refazer resulta exatamente no mesmo estado.

**43. Personalidade visível na tela.**
- Painel da peça (confiança, sabedoria, XP) e barra de moral.
- **Expressão do rosto** = expressão base do temperamento modulada pelo humor (confiante, neutra, desconfiada, brava, com medo).
- Aviso de recusa.

*Pronto quando:* a tela bate com `wireframe-partida.jpg` e o jogador entende sem ler números por que a peça recusou (teste com 3 pessoas).

**44. Resumo da partida.**
Variação de confiança, moral e XP por peça, e níveis conquistados (RF-28), com uma fala de encerramento.
*Pronto quando:* o resumo bate com os eventos da partida no teste.

**45. Simulação de balanceamento.**
Ferramenta JVM que joga centenas de partidas IA × IA com a personalidade ligada e mede a frequência de recusas, o XP por partida e o tempo até cada nível.
Ajustar o `balanceamento.json` e sincronizar a habilidade do Copilot Studio (`scripts/personalidade.py` e `assets/balanceamento.json`).
*Pronto quando:* as recusas ficam numa faixa acordada (ex.: 1 a 3 por partida para um jogador médio), com o relatório no doc 05. Apoio: `designer-jogo`.

## Etapa 5 — Falas indexadas, sem voz (marco M4)

**46. Esquema das falas.**
JSON por sotaque com `id` estável (`<sotaque>.<situacao>.<nnn>`), `situacao`, `texto`, `textoAudio` opcional, `temperamentos` opcional e variáveis permitidas ([ADR-007](adr/ADR-007-falas-indexadas-audio-opcional.md), [doc 06](06-dialogos-voz.md)).
O validador roda no CI e verifica:
- ids únicos e coerentes com o arquivo;
- ≥ 3 frases por situação;
- só variáveis conhecidas;
- `textoAudio` obrigatório quando a fala tem variável.

*Pronto quando:* um JSON com erro quebra o CI com uma mensagem clara.

**47. Banco de falas pt-BR.**
7 sotaques × 13 situações, com tom satírico e frases curtas que caibam num balão de duas linhas.
Revisão de estereótipos: tom carinhoso, nunca ofensivo (risco R6).
*Pronto quando:* o validador passa e o responsável revisou uma amostra de cada sotaque. Apoio: `roteirista`.

**48. Seleção da fala.**
Situação, prioridade, preferência pelas falas do temperamento do personagem (reserva: falas gerais do sotaque), frequência (pouca, normal ou muita), sorteio determinístico sem repetir as últimas 3 e preenchimento de variáveis (casas por extenso: "é quatro").
*Pronto quando:* os testes cobrem a prioridade, a anti-repetição e o preenchimento.

**49. Balões na tela.**
Balão ligado à peça, com fila de prioridade (a fala mais importante interrompe a anterior), tempo de leitura proporcional ao texto e toque para fechar.
*Pronto quando:* em nenhum momento dois balões se sobrepõem, e a recusa sempre aparece.

**50. Reprodutor de fala com áudio opcional.**
- Interface `ReprodutorDeFala`, com `ReprodutorSomenteTexto` e `ReprodutorAudioIndexado`.
- O áudio indexado usa `SoundPool`/`MediaPlayer`, foco de áudio e modo silencioso, e procura o arquivo `audio/<idioma>/<id>.ogg`.
- Configuração "Áudio das falas", desligada por padrão.
- Regra: com o áudio ligado e o arquivo existente, toca e mostra o balão; senão, só o balão.

*Pronto quando:* passam os testes com 2 áudios de exemplo (presente/ausente × ligado/desligado) e não há crash sem os arquivos.

**51. Ferramentas de roteiro de áudio.**
Tarefa Gradle (ou script) que gera:
- `falas-roteiro.csv`, com id, sotaque, situação, texto e textoAudio, para gravação ou TTS futura;
- relatório de cobertura, com as falas que têm e não têm áudio.

*Pronto quando:* o CSV abre no Excel com acentuação correta e o relatório lista 100 % das falas.

## Etapa 6 — Menu, perfis e exército (marco M5)

**52. Menu, nova partida e primeira partida guiada.**
- Menu inicial e configuração da partida (modo, cor, nível).
- **Primeira partida guiada**: as próprias peças explicam, em balões, que têm opinião, que podem recusar e como pedir dica. Pode ser pulada.

*Pronto quando:* um jogador novo entende a recusa sem ajuda (teste com 3 pessoas).

**53. Perfis.**
Até 4 perfis locais, cada um com o próprio exército (RF-13).
*Pronto quando:* passam os testes de isolamento: o XP de um perfil não afeta o outro.

**54. Tela do exército.**
- Ficha de cada personagem: rosto, nome, sotaque, nível, XP, confiança e histórico resumido.
- Renomear.
- Reiniciar o exército, com confirmação (RF-40, RF-42, RF-45).

*Pronto quando:* a tela segue o estilo do doc 13 e passam os testes de UI.

**55. Configurações e créditos.**
- Configurações: frequência de falas, áudio das falas, recusas, girar o tabuleiro, reduzir animações e tema.
- Créditos e licenças: Stockfish, GPLv3, fonte e link do código (RF-46).

*Pronto quando:* toda configuração persiste após reiniciar o app.

**56. Skins e temas de tabuleiro.**
2 skins de peças e 2 temas de tabuleiro, todos no estilo cartum, com a licença da arte definida (Q2).
*Pronto quando:* dá para trocar a skin por peça ou pelo exército inteiro, com captura aprovada. Apoio: `ilustrador`.

## Etapa 7 — Qualidade e lançamento (marco M6)

**57. Acessibilidade e playtest.**
- `contentDescription` nas casas e peças, alvos de toque ≥ 48 dp, contraste e fonte escalável.
- Playtest com 5 pessoas: medir frustração com as recusas, clareza das dicas e ritmo, e ajustar.

*Pronto quando:* não há problema bloqueante no Accessibility Scanner e há um relatório de playtest com os ajustes feitos.

**58. Desempenho e estabilidade.**
Macrobenchmark (abertura do app e partida), Baseline Profile, R8, e checagem de ANR, vazamentos (LeakCanary em debug) e tamanho do AAB.
*Pronto quando:* as metas do [doc 03](03-requisitos-nao-funcionais.md) são atingidas e os números estão registrados.

**59. Revisão final de código e documentação.**
- Revisão completa com o checklist de arquitetura, conferindo KDoc, comentários do porquê, código morto e TODOs.
- Regressão completa de QA.
- Manual do jogador e README atualizados.

*Pronto quando:* não há achados bloqueantes, a cobertura está na meta do kover e os docs batem com o app. Apoio: `arquiteto`, `qa`.

**60. Release v1.0.0.**
Tornar público o repositório (hoje privado) e ativar a proteção da `main` (indisponível em repositório privado no plano gratuito), assinatura (keystore fora do repositório), AAB por ABI, política de privacidade (sem coleta de dados), ficha da Play, teste fechado e release no GitHub com o código-fonte (GPL).
*Pronto quando:* a v1.0.0 está publicada no teste fechado, com a aprovação do responsável.

---

## Mapa passos × marcos
| Marco | Passos | Estimativa (1 dev) |
|---|---|---|
| M0 Fundação | 1–8 | 1–1,5 sem. |
| M1 Regras e 2 jogadores | 9–28 | 4 sem. |
| M2 Motor e IA | 29–35 | 2 sem. |
| M3 Personalidade | 36–45 | 3 sem. |
| M4 Falas indexadas | 46–51 | 1,5 sem. |
| M5 Menu, perfis e exército | 52–56 | 2 sem. |
| M6 Qualidade e lançamento | 57–60 | 2 sem. |
| **Total** | **60** | **~16 semanas** |

## Análise de suficiência

**Cobertura:** os 60 passos cobrem todos os requisitos M (obrigatórios) do [doc 02](02-requisitos-funcionais.md), menos o RF-32 (voz TTS) e o RF-35 (aviso de voz ausente), que saem da v1 por decisão do responsável e são substituídos pelo ADR-007. Os desejáveis RF-04, RF-08, RF-42 e RF-43 também estão no plano; o RF-06 (relógio) depende da Q9.

**Lacunas tratadas ao revisar o plano** (sem elas o projeto não fecharia bem):
- Explicar a mecânica ao jogador: incluída a primeira partida guiada (passo 52).
- Expressões ligadas ao humor: sem elas a personalidade fica só em números (passo 43).
- Testes de *screenshot* para proteger a arte (passo 19).
- Ferramentas para gravar áudio no futuro (passo 51).
- Sincronizar a habilidade do Copilot Studio quando o balanceamento mudar (passo 45).

**Dependências externas que o plano não resolve sozinho:**
- decisões do responsável (passo 1, Q2, Q6, Q7, Q8);
- conta de desenvolvedor da Play Store;
- pessoas para os playtests (passos 43, 52 e 57);
- revisão dos sotaques por pessoas das regiões (passo 47).

**Maiores riscos de prazo:**
- execução do Stockfish em aparelhos reais (passo 30, R3);
- balanceamento das recusas (passo 45, R1/R7);
- portar a arte para o Compose mantendo o traço (passo 19).

**Conclusão:** os passos são suficientes para uma v1 completa e publicável, desde que as dependências externas sejam resolvidas a tempo. Novidades de escopo (online, puzzles, voz) ficam para depois da v1 e não entram nestes 60 passos.
