# ADR-012 — Voz do jogador nas falas das peças

- **Status:** aceito
- **Data:** 08/12/2026
- **Complementa:** [ADR-007](ADR-007-falas-indexadas-audio-opcional.md) (falas indexadas e áudio por peça).

## Contexto
O responsável quer que o jogador possa gravar as falas das peças com a própria voz, como o Waze deixa o usuário gravar a voz da navegação. A função entra antes da v1, e o passo 60 (publicação) fica pausado na etapa 3 até ela ficar pronta.

O app não tem internet, não coleta dados e já dá voz às 16 peças com vozes neurais (ADR-007). A voz de uma pessoa é dado pessoal.

## Decisão
1. **Peça por peça, lista completa.** O jogador escolhe a peça na tela do exército ("Gravar minha voz para…") e vê todas as falas que ela diz, agrupadas por situação e com o progresso ("12 de 46 gravadas"). A lista tem as falas gerais do sotaque mais as do temperamento da peça; a promoção entra só para os peões. É a mesma regra que gera a voz padrão (`Falas.falasDaPeca`, `gerar_vozes_neurais.py`). O jogador grava as falas que quiser, em qualquer ordem.
2. **O que se grava é o `textoAudio`.** A fala com variável é gravada pela versão sem variável, como a voz padrão (ADR-007, item 3).
3. **Ordem na partida:** primeiro a gravação do jogador no perfil que joga; sem ela, a voz padrão da peça; sem as duas, só o balão. Uma gravação que não abre cai na voz padrão. A configuração "Áudio das falas" vale para as duas vozes.
4. **Como se grava:**
   - toca para começar e toca para parar, com limite de 8 s (`falas.limite_da_voz_do_jogador_ms` no `balanceamento.json`);
   - antes de gravar, dá para ouvir a original;
   - depois de gravar, dá para ouvir, salvar, regravar ou cancelar;
   - a fala salva pode ser apagada, uma a uma ou todas da peça, voltando à voz padrão.
5. **Ajuste automático e nenhum efeito.** O `AjusteDeAudio` corta o silêncio do começo e do fim (limiar de RMS e margem de 100 ms) e leva o pico a −1 dBFS, com ganho de no máximo 8×. Só silêncio não vira gravação.
6. **Formato e lugar.** Os arquivos são WAV PCM 16 bit mono a 16 kHz, com cerca de 100 KB por fala e 4,5 MB por peça completa. Ficam em `filesDir/vozes/<perfil>/<peça>/<id>.wav` (`VozesEmArquivos`); o rascunho fica em `cacheDir` até o jogador salvar. O WAV toca em qualquer Android, e a conversão para Vorbis ou AAC exigiria um codificador no aparelho, sem ganho que valha nesse tamanho.
7. **Do perfil.** Cada perfil tem as suas gravações. "Reiniciar exército" não as apaga, porque gravar dá trabalho; não existe exclusão de perfil na v1.
8. **Só no aparelho.** As gravações ficam fora do backup do Android: `regras_de_extracao.xml` e `regras_de_backup.xml` só incluem o banco e o DataStore. Não há exportação. O app continua sem `INTERNET`.
9. **Microfone.** A permissão `RECORD_AUDIO` é declarada no `:core:dialogo` e pedida só na hora de gravar, com uma explicação antes do pedido do Android. Se o jogador negar, a tela explica e oferece abrir os ajustes do app. A gravação para quando a tela sai de vista.
10. **Arquitetura.** O domínio ganha `GravacoesDoJogador`, `GravadorDeVoz`, `EstadoDaGravacao`, `FalaParaGravar`, `Falas.falasDaPeca` e `ReprodutorDeFala.tocarOriginal`. As implementações ficam no `:core:dialogo`: `VozesEmArquivos`, `GravadorAndroid` (`AudioRecord`), `AjusteDeAudio` e `EscritorWav` (Kotlin puro) e o `ReprodutorAudioIndexado` com a origem do áudio (`OrigemDoAudio.NoApk` ou `NoArquivo`). A tela fica no `:feature:exercito` (`TelaVozDaPeca`, `VozDaPecaViewModel`), com a rota `RotaVozDaPeca` no `:app`. Nenhuma dependência nova: o `activity-compose` já era do `:app`.

## Consequências
- A ficha de segurança dos dados da Play e a política de privacidade (passo 60) precisam declarar o microfone, deixando claro que o áudio não sai do aparelho (doc 10).
- O tamanho do app não muda: as gravações ocupam o armazenamento do aparelho, até ~72 MB se o jogador gravar as 16 peças inteiras.
- Trocar de celular perde as gravações, o preço de não as tirar do aparelho.
- Os dublês `GravacoesEmMemoria` e `GravadorFalso` ficam nos test fixtures do `:core:dominio`.
