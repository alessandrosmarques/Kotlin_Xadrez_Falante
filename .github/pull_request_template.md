## Passo do plano
<!-- Ex.: Passo 14 — Perft (docs/14-plano-v1.md) -->
Passo NN —

## O que muda
-

## Como testei
<!-- Comandos rodados e resultado (cole a saída relevante). -->
- [ ] `.\gradlew.bat verificarArquitetura ktlintCheck detekt detektMain lint test verifyRoborazziDebug koverVerify assembleDebug`
- [ ] No emulador (se mexe em tela ou mecânica): captura anexada

## Checklist (skill `revisao-arquitetura`, docs/15-padroes-codigo.md)
- [ ] Regras FIDE intocadas; personalidade só fala, dica e recusa (ADR-003/004)
- [ ] `:core:regras` e `:core:personalidade` sem Android e determinísticos com semente
- [ ] Números de jogo em `balanceamento.json`; textos em `strings.xml` ou no banco de falas; ids válidos (ADR-007/008)
- [ ] KDoc no que é público; comentários explicam o porquê; sem `!!`, sem `TODO` fora de `TODO(passo-NN)`
- [ ] Checklist de jogabilidade (doc 15 §13) nas telas e mecânicas tocadas
- [ ] Docs, README e `CLAUDE.md` atualizados se mudou comportamento, configuração ou comando
- [ ] Seção "Andamento" do plano atualizada (se concluiu um passo)
- [ ] Dependência nova compatível com GPLv3 e justificada
