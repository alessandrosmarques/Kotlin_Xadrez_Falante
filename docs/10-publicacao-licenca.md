# 10 — Publicação e licença

## Licença: GPLv3
O Stockfish é GPLv3; distribuí-lo dentro do app faz do app inteiro uma obra derivada. Obrigações:
- Todo o código do Xadrez sob GPLv3 (`LICENSE` na raiz, cabeçalho SPDX `GPL-3.0-or-later` nos fontes).
- Repositório público no GitHub com o código-fonte correspondente a **cada** versão publicada (tag + release com o código).
- Tela de créditos (RF-46) com: aviso de licença, link do código-fonte, créditos e licença do Stockfish e das demais dependências.
- Dependências precisam ser compatíveis com GPLv3 (Apache-2.0, MIT, BSD servem). A Play Store aceita apps GPLv3.
- **Fontes:** Kalam e Shantell Sans, sob a SIL Open Font License 1.1 (compatível com a GPLv3 para embutir no app). Os textos das licenças estão em `core/ui/src/main/res/raw/` e devem aparecer na tela de créditos (RF-46).
- **Arte, sons e textos** (skins, falas) podem ter licença própria (ex.: CC BY-SA 4.0); definir antes de receber arte de terceiros.

## Google Play
- Conta de desenvolvedor (taxa única) — responsabilidade do dono do produto.
- Formato **AAB**, *Play App Signing* ativado; chave de upload guardada fora do repositório (segredos do GitHub para o `release.yml`).
- `targetSdk` conforme a exigência anual da Play.
- **Política de privacidade** obrigatória mesmo sem coleta: página simples (GitHub Pages do repositório) dizendo que nada é coletado. Desde 08/12/2026 ela precisa citar o microfone ([ADR-012](adr/ADR-012-voz-do-jogador.md)): usado só quando o jogador grava a própria voz para as falas das peças; a gravação fica no aparelho, fora do backup, e nunca é enviada.
- **Data Safety**: “nenhum dado coletado nem compartilhado”. Pela definição da Play, dado que não sai do aparelho não é coletado; a permissão `RECORD_AUDIO` aparece na ficha e a política explica o uso.
- **Classificação indicativa** (questionário IARC): sem violência gráfica, sem compras, sem interação online — esperado “Livre”. Atenção ao tom das falas (gírias/ofensas leves podem mudar a classificação).
- Público-alvo: se incluir menores de 13 anos, aplicam-se as regras do programa *Families* — revisar no M6.
- Ficha da loja: nome, descrição curta/longa em pt-BR, ícone 512 px, imagem de destaque 1024×500, ≥ 2 capturas de tela.
- Faixas: teste interno → teste fechado (exigido para contas pessoais novas: grupo de testadores por um período mínimo) → produção.

## Nome e marca
**Título na Play:** “Xadrez Peças falantes” (21 caracteres; escolha do responsável em 08/12/2026, passo 60, etapa 2). Fica no Play Console e pode mudar depois da publicação; o nome embaixo do ícone segue “Xadrez” (`app_name`). “Xadrez” sozinho é palavra comum e não seria registrável como marca no INPI; o título com o diferencial pode ser, se o responsável quiser registrar. *Application ID*: `br.app.asmsg.xadrez` (decidido em 08/12/2026, passo 60; **imutável depois da publicação**). Os pacotes do código seguem `io.github.alessandrosmarques.xadrezbruxo`: o `namespace` e o `applicationId` são independentes.
