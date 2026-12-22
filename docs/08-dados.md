# 08 — Dados e persistência

Tudo fica no aparelho (RNF-08/09). Room para dados estruturados, DataStore (Preferences) para configurações.

## Entidades (Room)

```
Perfil(id PK, nome, criadoEm, skinPadrao)
Personagem(id PK, perfilId FK, idPeca, nome, sotaque, skin, confianca, xp, criadoEm)
    UNIQUE(perfilId, idPeca)
Partida(id PK, modo, perfilBrancasId?, perfilPretasId?, nivelIa?, semente, fenInicial,
        lancesUci, resultado?, motivoFim?, iniciadaEm, encerradaEm?, emAndamento)
EventoPersonagem(id PK, partidaId FK, personagemId FK, ply, tipo, deltaConfianca, deltaXp)
```

- Modelo planejado no passo 1. `EventoPersonagem` **não foi criado** (passo 42): a auditoria de cada mudança de confiança/XP sai dos registros da partida, gravados na coluna `personalidade` (ver abaixo).
- `Personagem.confianca/xp` são o valor consolidado; ao fim de cada lance a transação grava a partida, os eventos e os novos valores juntos (RNF-10).
- Partida em andamento: no máximo uma por perfil/modo (`emAndamento = 1`).

### Implementado (passo 27)
Banco `xadrezbruxo.db` (`BancoXadrezBruxo`, versão 3 desde o passo 33) com a tabela `partida` (`PartidaEntidade`): as colunas acima, mais `controleTempo` (código estável do `ControleDeTempo`, no formato `TimeControl` do PGN: `-`, `300+3`, `600+5`, `900+10`), `girarTabuleiro`, `tempoBrancasMs` e `tempoPretasMs` (relógio, passo 25). Os lances ficam em UCI separados por espaço; `resultado` é o placar do PGN e `motivoFim` o código estável do `ResultadoPartida` (`mate:PRETA`, `abandono:BRANCA`, `tempo:BRANCA`, `empate:AFOGAMENTO`). As colunas de perfil já existem, vazias. Contra a IA (passo 33): `modo = IA`, `nivelIa` (1 a 7) e `corIa` (`brancas` ou `pretas`, a cor do computador); uma linha `IA` sem nível ou cor válidos abre como partida de 2 jogadores. O `PartidaDao.iniciar` interrompe a partida em andamento e grava a nova na mesma `@Transaction`; o `atualizar` grava lances, tempo e fim numa única instrução. A ligação com o domínio é o `RepositorioDePartidasRoom`, injetado pelo Hilt (`ModuloBanco`, `ModuloRepositorios`). Esquema exportado em `core/dados/schemas/`. Testes: `RepositorioDePartidasRoomTest` (Room em memória com Robolectric, no CI) e `FluxosDaPartidaTest` do `:e2e` (no emulador, ver doc 09). Histórico (passo 28): `PartidaDao.listar()` (Flow, da mais recente para a mais antiga) vira `ResumoDePartida` no domínio; partida sem resultado e fora de andamento aparece como interrompida.

### Implementado (passo 42)
- **Versão 4 do banco:**
  - na `partida`, a coluna `personalidade`, com o texto do `FormatoDaPersonalidade`: JSON versionado (`"v": 1`), com cor (`brancas`/`pretas`), personagem pelo código do elenco e tipo de registro por nome fixo;
  - a tabela `personagem` (`perfilId`, `idPeca`, `confianca`, `xp`), com chave (`perfilId`, `idPeca`) e o perfil 1 até os perfis (passo 53). Nome, sotaque e temperamento vêm dos catálogos; renomear e skin entram no passo 54.
- **Gravação:**
  - `PartidaDao.salvarComExercito` grava a partida e os personagens na mesma `@Transaction` (RNF-10).
  - `RepositorioDePartidas.salvar(partida, exercito)` e `exercito()`. Exército incompleto ou com personagem desconhecido volta `null`, e o jogo começa um novo.
  - Texto de personalidade corrompido ou de outra versão também volta `null`, e a partida abre com uma personalidade nova.
- **Migração 3 → 4:** `ALTER TABLE partida ADD COLUMN personalidade TEXT` e o `CREATE TABLE` do `personagem`.
- **Sem a tabela `EventoPersonagem`:** a auditoria de cada mudança sai dos registros da partida, refeitos pelo histórico. O resumo da partida (passo 44) os lê dali.

## Configurações (DataStore)
`vozAtiva`, `volumeVoz`, `frequenciaFalas`, `recusasAtivas`, `desfazerPermitido`, `temaTabuleiro`, `girarTabuleiro`, `idioma`, `perfilAtivo`, `vozEstrangeiraOpcional`.

**Implementado (passo 52).**
- **Domínio:** a interface `RepositorioDeConfiguracoes` (`dominio.config`), com `configuracoes: Flow<Configuracoes>` e `atualizar`.
- **`:core:dados`:** o `RepositorioDeConfiguracoesDataStore` (DataStore Preferences, arquivo `files/datastore/configuracoes.preferences_pb`).
- **Chave gravada por enquanto:** `guiaVisto`, a primeira partida guiada. As outras chegam com as configurações (passo 55). Cada chave tem nome estável, e o que falta no arquivo fica no padrão.
- **Backup:** o DataStore entrou nas regras de backup e de transferência (`regras_de_backup.xml`, `regras_de_extracao.xml`), ao lado do banco.
- **Testes:** dublê `ConfiguracoesEmMemoria` nos test fixtures do domínio; `RepositorioDeConfiguracoesDataStoreTest`.

**Perfis (passo 53, RF-13).**
- **Domínio:** `Perfil` (id e nome; nome vazio aparece como "Jogador N"), `RepositorioDePerfis`, até 4 perfis (`MAXIMO_DE_PERFIS`), nome com até 20 caracteres e `PERFIL_PADRAO = 1`.
- **Room, versão 5:** tabela `perfil` (`PerfilEntidade`, `PerfilDao`, `RepositorioDePerfisRoom`), com contagem e inserção na mesma transação.
  - A migração 4 → 5 cria o perfil 1, sem nome, e o banco novo também o cria (`CriarPerfilPadrao`).
  - O exército de antes dos perfis já estava no perfil 1.
- **Perfil ativo:** fica nas configurações (`perfilAtivo`, DataStore).
- **Partida contra a IA:** grava o perfil do jogador na coluna da cor dele (`perfilBrancasId` ou `perfilPretasId`). Partida antiga ou do modo local é lida como do perfil 1.
- **O que é de cada perfil e o que é compartilhado:**
  - **de cada perfil:** o exército, guardado e lido pelo perfil da partida (`exercito(perfilId)`);
  - **compartilhados:** a partida em andamento (continua havendo no máximo uma no aparelho, e "Continuar" abre com o perfil dela), o histórico e a primeira partida guiada;
  - **modo local:** segue sem exército guardado (decisão de 19/11/2026).

**Exército fora da partida (passo 54, RF-40, RF-42 e RF-45).**
- **Domínio:** `RepositorioDoExercito` (`dominio.exercito`), com quatro operações:
  - `apelidos`;
  - `renomear` (vazio volta ao nome do elenco, até 20 caracteres);
  - `reiniciar`, que apaga a confiança e o XP do perfil e mantém os apelidos;
  - `historico`: vitórias, empates e derrotas do perfil contra a IA, pelo lado do jogador; o abandono conta como derrota.
- **Room, versão 6:** tabela `apelido` (`perfilId`, `idPeca`, `nome`) e `RepositorioDoExercitoRoom`.
- **Na partida:** o apelido aparece no painel, nos avisos, no guia e no resumo da partida contra a IA.
- **Testes:** dublê `ExercitoEmMemoria`.

**Configurações do jogador (passo 55).** As chaves gravadas no DataStore, cada uma com nome estável:

| Chave | Configuração | Padrão |
|---|---|---|
| `baloesDeFala` | balões de fala das peças (desligado, elas não falam; recusa e dica seguem na faixa) | ligado |
| `frequenciaFalas` | frequência das falas: `pouca`, `normal` ou `muita` | `normal` |
| `audioDasFalas` | áudio das falas | desligado |
| `recusasAtivas` | as peças podem recusar | ligado |
| `girarTabuleiro` | girar o tabuleiro a cada lance (2 jogadores; o menu usa e grava a mesma chave) | desligado |
| `reduzirAnimacoes` | reduzir animações | desligado |

Também ficam no DataStore `guiaVisto` e `perfilAtivo`.

- **Na partida:** valem a partir da partida aberta depois da mudança, pelo `PartidaViewModel`. Os balões ligados, a frequência e o áudio vão para os balões, as recusas para o toque na peça e as animações para o tabuleiro.
- **Tela:** "Configurações e créditos" no menu. Os créditos citam a GPLv3 do jogo, o Stockfish 15.1 (GPLv3), as fontes Kalam e Shantell Sans (OFL 1.1), as bibliotecas (Apache 2.0) e o endereço do código.
- **Tema:** sem escolha de tema na v1; o tabuleiro fica nas cores padrão (decisão do passo 56).
- **Teste de persistência:** `RepositorioDeConfiguracoesDataStoreTest` reabre o arquivo com outro DataStore, como faz o app reiniciado.

**Skins (passo 56, RF-41).**
- **Room, versão 7:** tabela `skin` (`perfilId`, `idPeca`, `skin`), com o código estável da `SkinDaPeca` (`classica`, `bruxaria`). Sem linha, vale a Clássica: escolher a Clássica apaga a linha. Código desconhecido é lido como Clássica.
- **Domínio:** `RepositorioDoExercito.skins(perfilId)` e `trocarSkin(perfilId, ids, skin)`, para uma peça ou as 16 numa transação. Reiniciar o exército mantém as skins, como os apelidos.

## Migrações
- `exportSchema = true`, esquemas versionados em `core/dados/schemas/`, `AutoMigration` quando possível e teste de migração (`MigrationTestHelper`) para cada versão.
- Implementado (passo 29.1): `VERSAO_DO_BANCO` em `BancoXadrezBruxo.kt` e a lista `MIGRACOES` em `core/dados/.../Migracoes.kt`, ligada no `ModuloBanco`. **Sem `fallbackToDestructiveMigration`**: faltando migração, o app falha em vez de apagar as partidas sem avisar.
  - 1 → 2: `controleTempo` troca o nome da constante (`DEZ_MAIS_CINCO`) pelo código (`600+5`); nome desconhecido vira `-`. Os valores ficam escritos no SQL, sem usar o enum, para a migração não mudar quando o código mudar.
  - 2 → 3 (passo 33): `ALTER TABLE partida ADD COLUMN corIa TEXT`; as partidas antigas (todas do modo local) ficam com `NULL`.
  - 3 → 4 (passo 42): a personalidade da partida e a tabela `personagem`.
  - 4 → 5 (passo 53): a tabela `perfil`, com o perfil 1 sem nome.
  - 5 → 6 (passo 54): a tabela `apelido`.
  - 6 → 7 (passo 56): a tabela `skin`.
  - Nada gravado usa o nome de uma constante Kotlin: cada enum gravado tem um código fixo (`ControleDeTempo.codigo`, `ResultadoPartida.codigo`), com teste que trava a lista.
- Como subir de versão: mude a entidade, suba `VERSAO_DO_BANCO`, rode o build (gera `schemas/.../N.json`, versionado), crie a `Migration` (ou `AutoMigration`), inclua em `MIGRACOES` e escreva o teste no `MigracoesTest`. O teste `deve haver migracao da versao 1 ate a atual` falha se faltar um elo da cadeia.
- `MigracoesTest` (Robolectric, no CI): `MigrationTestHelper` com os esquemas como assets só dos testes. Usa o `AndroidSQLiteDriver`, porque o driver de compatibilidade do Room recusa o caminho do Windows (compara com `/`); por isso as migrações implementam as duas APIs do Room (`MigracaoSql`), com o mesmo SQL.

## Voz do jogador (08/12/2026)
As falas gravadas pelo jogador ficam em arquivos, não no Room: `filesDir/vozes/<perfil>/<peça>/<id>.wav` (WAV mono a 16 kHz, `VozesEmArquivos` no `:core:dialogo`, [ADR-012](adr/ADR-012-voz-do-jogador.md)). Cada perfil tem as suas; "Reiniciar exército" não as apaga. O esquema do banco não mudou.

## Backup
- `android:allowBackup="true"` com `dataExtractionRules` incluindo o banco e o DataStore (backup na conta Google do próprio usuário, sem servidor nosso).
- Implementado (passo 29.1), decisão do responsável de manter o backup para o histórico sobreviver à troca de aparelho:
  - Android 12+: `app/src/main/res/xml/regras_de_extracao.xml`. O domínio `database` (o banco: partidas, exército e perfis) e a pasta `datastore/` do domínio `file` (as configurações, desde o passo 52) vão para a nuvem e para a transferência entre aparelhos. A nuvem tem `disableIfNoEncryptionKeySet="true"`: sem bloqueio de tela não há criptografia de ponta a ponta, e nada é enviado.
  - Android 8 a 11: `regras_de_backup.xml` (`fullBackupContent`), o mesmo banco e o DataStore com `requireFlags="clientSideEncryption"` (Android 9+).
  - Cache (PGN exportado) e os outros arquivos ficam fora.
  - A voz do jogador (`filesDir/vozes/<perfil>/<peça>/<id>.wav`, [ADR-012](adr/ADR-012-voz-do-jogador.md)) fica fora de propósito: é dado pessoal e nunca sai do aparelho. Trocar de celular perde as gravações.
  - Um backup antigo restaurado num app novo passa pelas migrações acima.
- Futuro: exportar/importar exército em arquivo JSON.
