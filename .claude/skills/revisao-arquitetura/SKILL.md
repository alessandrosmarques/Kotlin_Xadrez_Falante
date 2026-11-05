---
name: revisao-arquitetura
description: Checklist para revisar mudanças e PRs do XadrezBruxo contra os ADRs, a separação de módulos, as regras invioláveis, licença GPLv3, i18n e testes. Use ao revisar um diff, antes de aprovar um merge ou ao dar parecer técnico.
---

# Revisão de arquitetura

Leia o diff completo e responda cada item com ✅, ❌ (com arquivo:linha e correção sugerida) ou N/A.

## Módulos (docs/04-arquitetura.md)
- [ ] Nenhuma `:feature:*` depende de outra `:feature:*`.
- [ ] `:core:regras` e `:core:personalidade` sem imports `android.*`/`androidx.*`.
- [ ] Domínio depende de interfaces; implementações ficam em `:core:motor`, `:core:dialogo`, `:core:dados`.
- [ ] ViewModel expõe `StateFlow` imutável; UI não chama motor/dados diretamente.

## Regras invioláveis (CLAUDE.md, ADR-003/004)
- [ ] Nada altera a legalidade dos lances.
- [ ] Recusa respeita obediência forçada e limite de frustração.
- [ ] Sorteios são determinísticos com semente.
- [ ] Números de balanceamento em `balanceamento.json`.

## Código limpo e jogabilidade (docs/15-padroes-codigo.md)
- [ ] Nomes de domínio em pt-BR sem acento; KDoc em toda API pública; comentários explicam o porquê (FIDE, doc 05, ADR).
- [ ] Sem `!!`, sem número mágico de jogo, sem `TODO` fora do formato `TODO(passo-NN)`, sem código comentado.
- [ ] Erro esperado é resultado tipado; exceção só para bug.
- [ ] Checklist de jogabilidade (§13) atendido nas telas e mecânicas tocadas.
- [ ] `ktlintCheck` e `detekt` sem avisos e sem `@Suppress` sem justificativa.

## Concorrência e desempenho
- [ ] Nada bloqueante na thread principal; motor acessado por fila/Mutex; análises canceláveis.
- [ ] Coroutines com escopo correto (`viewModelScope`, sem `GlobalScope`).

## Dados
- [ ] Mudança de esquema Room com migração e teste.
- [ ] Gravação de lance + eventos + personagens na mesma transação.

## Texto, privacidade, licença
- [ ] Sem texto fixo (UI em `strings.xml`, falas no banco JSON validado).
- [ ] Sem permissão `INTERNET`, sem SDK de coleta.
- [ ] Dependência nova compatível com GPLv3 e justificada.
- [ ] Sem segredos no código.

## Testes e docs
- [ ] Testes novos cobrem o comportamento (semente fixa para personalidade; perft se mexeu em regras).
- [ ] Documentação, README e CLAUDE.md atualizados se o comportamento mudou.
- [ ] Mudou uma decisão? Novo ADR em `docs/adr/`.

Termine com um veredito: **aprovar**, **aprovar com ressalvas** ou **pedir mudanças**, listando os ❌ em ordem de gravidade.
