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

- `EventoPersonagem` é o registro de auditoria de cada mudança de confiança/XP; permite o resumo da partida (RF-28), o histórico do personagem (RF-40) e depuração do balanceamento.
- `Personagem.confianca/xp` são o valor consolidado; ao fim de cada lance a transação grava a partida, os eventos e os novos valores juntos (RNF-10).
- Partida em andamento: no máximo uma por perfil/modo (`emAndamento = 1`).

### Implementado (passo 27)
Banco `xadrezbruxo.db` (`BancoXadrezBruxo`, versão 1) com a tabela `partida` (`PartidaEntidade`): as colunas acima, mais `controleTempo`, `girarTabuleiro`, `tempoBrancasMs` e `tempoPretasMs` (relógio, passo 25). Os lances ficam em UCI separados por espaço; `resultado` é o placar do PGN e `motivoFim` o código estável do `ResultadoPartida` (`mate:PRETA`, `abandono:BRANCA`, `tempo:BRANCA`, `empate:AFOGAMENTO`). As colunas de perfil e de nível da IA já existem, vazias no modo local. O `PartidaDao.iniciar` interrompe a partida em andamento e grava a nova na mesma `@Transaction`; o `atualizar` grava lances, tempo e fim numa única instrução. A ligação com o domínio é o `RepositorioDePartidasRoom`, injetado pelo Hilt (`ModuloBanco`, `ModuloRepositorios`). Esquema exportado em `core/dados/schemas/`. Testes: `RepositorioDePartidasRoomTest` (Room em memória com Robolectric, no CI) e `FluxosDaPartidaTest` do `:e2e` (no emulador, ver doc 09). Histórico (passo 28): `PartidaDao.listar()` (Flow, da mais recente para a mais antiga) vira `ResumoDePartida` no domínio; partida sem resultado e fora de andamento aparece como interrompida.

## Configurações (DataStore)
`vozAtiva`, `volumeVoz`, `frequenciaFalas`, `recusasAtivas`, `desfazerPermitido`, `temaTabuleiro`, `girarTabuleiro`, `idioma`, `perfilAtivo`, `vozEstrangeiraOpcional`.

## Migrações
- `exportSchema = true`, esquemas versionados em `core/dados/schemas/`, `AutoMigration` quando possível e teste de migração (`MigrationTestHelper`) para cada versão.

## Backup
- `android:allowBackup="true"` com `dataExtractionRules` incluindo o banco e o DataStore (backup na conta Google do próprio usuário, sem servidor nosso).
- Futuro: exportar/importar exército em arquivo JSON.
