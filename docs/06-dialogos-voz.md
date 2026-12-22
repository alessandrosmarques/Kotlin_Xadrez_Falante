# 06 — Diálogos e voz

> **v1 sem voz (04/11/2026):** as falas aparecem só em balões. Cada fala tem um **id** que aponta para um áudio opcional. O TTS (seção 3) fica para depois da v1. Ver o [ADR-007](adr/ADR-007-falas-indexadas-audio-opcional.md).

## 1. Banco de frases
Arquivos JSON em `core/dialogo/src/main/assets/falas/<idioma>/<sotaque>.json`, um por sotaque. Personagens herdam as falas do seu sotaque e podem ter falas exclusivas.

```json
{
  "sotaque": "nordestino",
  "idioma": "pt-BR",
  "versao": 1,
  "falas": [
    { "id": "nordestino.dica.001", "situacao": "dica",
      "texto": "Ô, meu rei, me bota em {destino} que é arretado!",
      "textoAudio": "Ô, meu rei, me bota lá que é arretado!" },
    { "id": "nordestino.recusa.001", "situacao": "recusa",
      "texto": "Eita, de jeito nenhum! Da última vez tu me largou sozinho." },
    { "id": "nordestino.xeque.001", "situacao": "xeque", "texto": "Xeque, cabra!" }
  ]
}
```

### Ids e áudio
- **`id`** é estável e único: `<sotaque>.<situacao>.<nnn>`. Nunca é reaproveitado; frase com sentido novo ganha id novo. Corrigir a grafia mantém o id.
- **Áudio por convenção, por peça** (desde 02/12/2026): `core/dialogo/src/main/assets/audio/<idioma>/<peça>/<id>.ogg` (ex.: `audio/pt-BR/peao-a2/caipira.recusa.001.ogg`). Se o arquivo existir para a peça que fala e o "Áudio das falas" estiver ligado, a peça toca o áudio e mostra o balão. Senão, só o balão. A mesma fala do sotaque pode ter voz numa peça e não em outra. Arquivo ausente nunca é erro.
- **`textoAudio`** (obrigatório quando o `texto` tem variável): a versão sem variável que é gravada. Com o áudio ligado, o balão mostra o `textoAudio`, para que o texto e a voz coincidam.
- **Roteiro (passo 51):** `.\gradlew.bat :core:dialogo:gerarRoteiroDeAudio` (tarefa `GerarRoteiroDeAudioTask` do `build-logic`) gera em `core/dialogo/build/roteiro/` dois arquivos:
  - `falas-roteiro.csv`: id, sotaque, situação, texto, textoAudio, o que gravar (o `textoAudio` ou o texto) e o arquivo esperado. Vai em UTF-8 com BOM, `;` e CRLF, para o Excel em português abrir com a acentuação certa.
  - `cobertura-audio.md`: o total e o total por sotaque das falas com áudio, os áudios que não pertencem a nenhuma fala e a lista de todas as falas, com e sem áudio.
- **Fala de encerramento (passos 44 e 48):** o resumo da partida mostra uma fala de `subiu_nivel`, `vitoria`, `derrota` ou `empate`. Ela sai do banco, pelo sotaque e pelo temperamento de quem fala, mesmo com a frequência baixa, porque o resumo não é balão. As frases provisórias do `strings.xml` saíram no passo 48.
- **Tom e velocidade** por sotaque (bloco `voz`) voltam quando o TTS entrar.

### Sotaque e temperamento
O arquivo de falas é por **sotaque** (id do catálogo `sotaques.json`, [ADR-008](adr/ADR-008-catalogos-sotaque-temperamento.md)). Uma fala pode ter `"temperamentos": ["medroso", "dramatico"]`. A seleção prefere as falas do sotaque que combinam com o temperamento do personagem e usa as falas gerais do sotaque como reserva. Um sotaque novo exige uma entrada no catálogo e um arquivo de falas próprio.

Situações: `dica`, `recusa`, `reclamacao`, `captura_feita`, `capturado`, `alerta_ameaca`, `tatica`, `xeque`, `promocao`, `subiu_nivel`, `vitoria`, `derrota`, `empate`.

### Variáveis
`{peca}`, `{origem}`, `{destino}`, `{alvo}`, `{atacante}`, `{tatica}`, `{nova_peca}`, `{nivel}`, `{jogador}`. Casas são faladas por extenso (“é quatro”) via função de leitura, não como “e4”.

### Situações e prioridade (fila de fala)
`recusa` (5) > `alerta_ameaca`/`tatica` (4) > `dica` (3) > `reclamacao` (2) > comentários: captura, xeque, promoção etc. (1). Fala de prioridade maior interrompe a atual.

### Seleção
- Sorteio determinístico (semente da partida) entre as frases da situação, evitando repetir as últimas 3 do personagem.
- Frequência configurável (RF-34): pouca = só prioridade ≥ 4; normal = ≥ 2; muita = todas.
- Validação no CI: todo JSON segue o esquema, ids únicos e coerentes com o sotaque e a situação, toda situação tem ≥ 3 frases, só variáveis conhecidas, e `textoAudio` existe quando há variável.

### Balões (passo 49)
- **Um balão por vez** (`FilaDeBaloes`, no `:feature:partida`). A fala mais importante interrompe a da tela, que some. A igual ou menos importante espera numa vaga só, e a mais nova fica com a vaga se for tão importante quanto a que esperava. A recusa (5) sempre aparece na hora.
- **Tempo de leitura:** 1,2 s + 55 ms por caractere, entre 2,5 s e 7 s. Tocar no balão fecha e chama o próximo.
- **Quem fala o quê** (`BaloesDaPartida`), só as peças com personalidade:
  - **ao tocar na peça:** a recusa ou a reclamação;
  - **ao dar dica:** a dica (com `{destino}`), a tática do adversário ou a peça ameaçada, conforme o que a dica viu;
  - **no lance de quem tem personalidade:** a promoção, a captura ou o xeque, nessa ordem;
  - **na captura:** a peça capturada se despede;
  - **no lance do adversário:** a peça que acabou de ficar atacada e sem defesa avisa (alerta, prioridade 4).
- **Frequência padrão:** "normal", até as configurações (passo 55). Nela os comentários de prioridade 1 (captura, xeque, promoção) ficam calados.
- **Tela:** o balão fica sobre o tabuleiro (`Tabuleiro(fala = …)` do `:core:ui`), acima da cabeça da peça, ou abaixo dela na metade de cima da tela. O rabicho aponta a casa, e a largura máxima é de 5,2 casas. Ele usa o mesmo posicionamento do balão da promoção (`BalaoSobreACasa`) e nunca aparece junto com ele. O leitor de tela anuncia a fala. A faixa sob o tabuleiro continua com a recusa, a reclamação e a dica completa.
- **Desfazer e nova partida** limpam a fila.

### Seleção (passo 48)
- **Onde fica.** Os tipos e a interface `Falas` ficam no `:core:dominio` (`dominio.fala`):
  - `SituacaoDaFala` e `Prioridade`;
  - `FrequenciaDeFalas`;
  - `PedidoDeFala` e `ValorDaVariavel`;
  - `FalaEscolhida` e `MemoriaDeFalas`.

  O `:core:dialogo` implementa a interface com o `SeletorDeFalas`. O `ModuloDialogo` (Hilt) lê o banco dos assets e o valida uma vez. As telas só conhecem a interface (doc 04). Nos testes, o dublê `FalasDeTeste` dos test fixtures do domínio.
- **Regra**, nesta ordem:
  1. **Frequência:** pouca deixa só prioridade ≥ 4; normal, ≥ 2; muita, todas.
  2. **Candidatas:** as falas da situação no sotaque de quem fala. As do temperamento dele pesam 3; as gerais pesam 1; as de outro temperamento ficam fora.
  3. **Sem repetir:** saem as 3 últimas do personagem. Se não sobrar nenhuma, só a última sai.
  4. **Sorteio determinístico:** usa a semente da partida, o lance, quem fala e a situação.
  5. **Variáveis:** cada uma é preenchida. Com uma variável sem valor, a fala usa o `textoAudio`.
- **Casas por extenso.** "e4" vira "é quatro", pela tabela `assets/leitura/pt-BR.json` (colunas "á"…"agá", fileiras "um"…"oito").

### Comentário do lance (02/12/2026)
- **O que é:** a situação `lance`: depois de um lance calmo (sem captura, promoção nem xeque), a peça que andou pode comentar ("Lá vou eu, sô, devagar e sempre!"). Pedido do responsável para a peça ter vida no jogo pela fala.
- **Quando:** numa parte dos lances, pela `chance_de_comentar_o_lance` da seção `falas` do `balanceamento.json` (0,35), sorteada com a semente da partida e o número do lance (o mesmo ao desfazer e refazer). Comentar todo lance encheria a tela de balões.
- **Frequência:** tem a prioridade da reclamação: aparece em "Normal" e "Muito", não em "Pouco".

### Banco pt-BR (passo 47)
- **Tamanho.** Um arquivo por sotaque do catálogo (`carioca`, `nordestino`, `gaucho`, `mineiro`, `caipira`, `italiano`, `ingles`), com 44 falas cada, 308 no total (eram 41 e 287 até 02/12/2026, quando entraram as 3 falas de `lance` por sotaque). São 3 por situação e mais 2 do temperamento de algum personagem daquele sotaque: uma dica e uma recusa. O teste do banco exige um arquivo por sotaque ativo. **Desde 06/12/2026, o `arcaico.json`** (português culto e arcaico, sem gírias, de Rei, Dama, Torres, Bispos e Cavalos) tem 98 falas: 3 gerais por situação e, para cada um dos 8 temperamentos dos nobres, uma fala própria em dica, recusa, reclamação, captura, capturado (alerta, no Rei), xeque e lance. Banco total: 406. A promoção do arcaico existe só porque toda situação precisa de 3 falas: nobre não promove.
- **Tom.** Satírico e carinhoso:
  - o sotaque aparece no vocabulário ("bah", "uai", "oxente", "mermão", "cumpadi", "mamma mia", "my dear");
  - não há palavrão, nem disfarçado;
  - nenhuma piada ridiculariza a origem, a classe ou o jeito de falar (R6).

  O "r" puxado do caipira ficou fora da grafia, porque "porrrta" lia como palavrão.
- **Variáveis.**
  - Dica, captura, ameaça, tática, promoção e subida de nível usam variáveis, sempre com `textoAudio`.
  - A `{tatica}` vem sem artigo na frente ("olha aí: {tatica}!"), porque o nome da tática pode ser masculino ou feminino.
  - O `{jogador}` ainda não é usado; ele entra com os perfis (passo 53).
- **Revisão.** O responsável revisa uma amostra de cada sotaque, o critério do passo 47. Corrigir a grafia mantém o id; uma frase com outro sentido ganha id novo.

### Validador (passo 46)
- **Onde fica.** O esquema está em `:core:dialogo`, pacote `dialogo.banco`:
  - `SituacaoDaFala`: as 14 situações, com código e prioridade (a 14ª, `lance`, desde 02/12/2026);
  - `VariaveisDaFala`;
  - `Fala` e `FalasDoSotaque`.

  O `LeitorDeFalas` lê os arquivos e devolve as falas ou a lista de problemas.
- **Quando roda.** O `BancoDeFalasTest` valida todos os arquivos de `core/dialogo/src/main/assets/falas/` contra os catálogos de sotaques e temperamentos. Ele roda no `test` do CI. Um JSON com erro quebra o build, e o log mostra uma linha por problema, com o arquivo, a fala e o que corrigir. Exemplo:
  ```
  Banco de falas com 2 problema(s):
  - pt-BR/gaucho.json, gaucho.dica.001: variável {casa} desconhecida; as permitidas são {peca}, {origem}, ...
  - id 'gaucho.dica.001' repetido no banco: cada fala tem um id só seu
  ```
- **Regras.**
  - **Esquema:** campo a mais ou a menos é erro, para pegar erros de digitação. O `_sobre` é aceito.
  - **Arquivo:** fica em `<idioma>/<sotaque>.json`, coerente com o conteúdo, e o sotaque existe no catálogo.
  - **Id:** no formato `<sotaque>.<situacao>.<nnn>`, coerente com o arquivo e com a situação, e único no banco.
  - **Situações:** as 13, com pelo menos 3 frases cada.
  - **Variáveis:** só as conhecidas, com as chaves em par.
  - **`textoAudio`:** obrigatório quando o texto tem variável, e ele mesmo sem variável.
  - **Temperamentos:** existem no catálogo.
  - **Texto:** não é vazio nem repetido no sotaque e tem no máximo **80 caracteres**, para caber num balão de duas linhas. Cada variável conta como 12, o tamanho de um nome ou de uma casa por extenso. O limite será conferido na tela no passo 49.

## 2. Sotaques do MVP
Esta tabela é o conteúdo inicial do catálogo `sotaques.json`; o catálogo é a fonte da verdade.
| Id | Descrição | Base de voz |
|---|---|---|
| `carioca` | gírias do Rio | pt-BR |
| `nordestino` | expressões nordestinas | pt-BR, tom ↑, velocidade ↑ |
| `gaucho` | “bah, tchê” | pt-BR, velocidade ↓ |
| `mineiro` | “uai, sô” | pt-BR, velocidade ↓ |
| `caipira` | interior paulista | pt-BR, tom ↓ |
| `italiano` | estrangeiro falando português | pt-BR (sotaque no texto); `it-IT` opcional se instalado |
| `ingles` | estrangeiro falando português | idem com `en-GB` |

O sotaque é transmitido principalmente pelo **texto** (vocabulário e grafia), reforçado por tom e velocidade. Usar voz de outro idioma lendo português soa caricato e às vezes ininteligível — fica opcional e desligado por padrão.

## 3. Reprodução
Na v1, a interface `ReprodutorDeFala` tem duas implementações:
- `ReprodutorSomenteTexto`: só o balão;
- `ReprodutorAudioIndexado`: balão mais o áudio do id, com `SoundPool`/`MediaPlayer`, foco de áudio (`USAGE_GAME`) e respeito ao modo silencioso.

A escolha segue a configuração "Áudio das falas" (DataStore, desligada por padrão).

**Implementado (passo 50).**
- **No domínio** (`dominio.fala`): a interface `ReprodutorDeFala`, com `tocar(id, quem)` e `parar()`, e o `ReprodutorSomenteTexto`.
- **No `:core:dialogo`** (`dialogo.audio`):
  - `ReprodutorAudioIndexado`: toca `audio/<idioma>/<peça>/<id>.ogg` quando o áudio está ligado e o arquivo existe;
  - `FonteDeAudioNosAssets`: lê a lista de cada pasta uma vez, e arquivo ausente nunca é erro;
  - `TocadorAndroid`: `MediaPlayer` com `USAGE_GAME` e `CONTENT_TYPE_SPEECH`, foco de áudio passageiro (outro app só abaixa o som) e nada no silencioso ou no vibrar. O arquivo que não abre não derruba o app.
- **Nos balões:** quando o áudio toca, o balão mostra o `textoAudio` (ADR-007) e o tempo de leitura conta sobre ele. A fala interrompida para o áudio.
- **Configuração "Balões de fala"** (28/11/2026): ligada por padrão; desligada, nenhuma peça fala (`BaloesDaPartida.ligados`). O guia da primeira partida continua aparecendo, e a recusa e a dica seguem na faixa sob o tabuleiro. **Desde 03/12/2026 os balões e o áudio são independentes:** balão e voz, só o balão, só a voz (a fala com áudio da peça toca e a fila anda, mas nada aparece na tela; a fala sem áudio nem entra na fila) ou nada, conforme as duas opções.
- **Configuração (passo 55):** "Áudio das falas", desligado por padrão, nas configurações do jogador. Os balões só pedem o áudio quando ela está ligada. A frequência das falas (pouca, normal ou muita) também fica nas configurações.
- **Para ganhar voz:** basta pôr os `.ogg` em `core/dialogo/src/main/assets/audio/pt-BR/<peça>/`, com o id da fala no nome. O `.ogg` não é comprimido no APK, por isso o `openFd` funciona.
- **Vozes dos peões (pedidos do responsável):** o Peão de a2 em 02/12/2026 e os outros 7 em 03/12/2026. A vida deles no jogo vem só da fala (sem efeitos sonoros: os de mover e de captura foram tirados a pedido do responsável). As outras peças seguem só com o balão.
  - **Voz (06/12/2026, escolha do responsável ouvindo amostras):** vozes neurais locais, mais naturais que a Microsoft Daniel do Windows, usada de 02 a 06/12/2026 e achada robótica. Cada peão tem a sua, no ritmo do temperamento (o tom não muda: as vozes já são diferentes, e mexer no tom as robotiza):

    | Peão | Sotaque | Temperamento | Motor e voz | Ritmo |
    |---|---|---|---|---|
    | a2 | caipira | otimista | Kokoro `pm_alex` | +0 % |
    | b2 | carioca | agitado | Kokoro `pm_alex` | +20 % |
    | c2 | italiano | dramático | Kokoro `pf_dora` | +5 % |
    | d2 | gaúcho | valente | Kokoro `pm_santa` | +0 % |
    | e2 | mineiro | medroso | Kokoro `pm_santa` | +10 % |
    | f2 | nordestino | esperto e piadista | Piper `cadu` | +10 % |
    | g2 | inglês | formal | Piper `cadu` | −10 % |
    | h2 | caipira | preguiçoso | Piper `faber` | −20 % |

  - **Vozes dos nobres (06/12/2026):** com o sotaque `arcaico`, as outras 8 peças também ganharam voz, escolhida pelo responsável ouvindo amostras das falas arcaicas:

    | Peça | Temperamento | Motor e voz | Ritmo |
    |---|---|---|---|
    | Rei e1 | nervoso e cauteloso | Piper `cadu` | +5 % |
    | Dama d1 | confiante e mandona | Kokoro `pf_dora` | +0 % |
    | Torre a1 | tranquila e leal | Kokoro `pm_santa` | −10 % |
    | Torre h1 | protetora e brincalhona | Kokoro `pm_santa` | +5 % |
    | Bispo c1 | sábio e sonolento | Piper `cadu` | −15 % |
    | Bispo f1 | educado e irônico | Piper `cadu` | −5 % |
    | Cavalo b1 | aventureiro | Piper `cadu` | +15 % |
    | Cavalo g1 | orgulhoso e desconfiado | Piper `cadu` | −5 % |

    Cada nobre tem 46 falas com voz: as do arcaico que ele pode dizer, menos a promoção, que só peão faz.

  - **Licenças:** Kokoro v1.0 (modelo e vozes, Apache 2.0); Piper (MIT) com as vozes `cadu` e `faber`, treinadas com dados CC0. O espeak-ng (GPLv3), que os dois usam para a pronúncia, só roda no computador. Só os `.ogg` gerados vão para o app; os créditos citam as vozes. Descartada nas amostras: a `edresson` do Piper, que perde a nasal ("não" sai sem o "ão").
  - **Arquivos:** cada peão tem as falas que pode dizer (as gerais do sotaque e as do temperamento dele, de 42 a 44), em Vorbis mono a 22 kHz: 344 arquivos; com os 368 dos nobres, 712 arquivos, cerca de 14 MB. Os trechos em inglês e italiano das falas saem com a pronúncia brasileira.
  - **Como gerar de novo** (Python 3.11 e ffmpeg, `winget install Gyan.FFmpeg`; o ambiente fica em `%LOCALAPPDATA%­rezbruxo-voz`, ~600 MB, fora do repositório, com versões fixas e os modelos conferidos por SHA-256):
    ```powershell
    .\ferramentas\voz\preparar-vozes-neurais.ps1                     # uma vez: Python isolado, Piper, Kokoro e modelos
    .\ferramentas\voz\gerar-vozes-dos-peoes.ps1                      # as 16, pela tabela de gerar_vozes_neurais.py
    .\ferramentas\voz\gerar-vozes-dos-peoes.ps1 -Somente peao-b2,rei-e1   # só algumas
    ```
    Trocar a voz de uma peça é mudar a linha dela em `PECAS` (`gerar_vozes_neurais.py`) e gerar de novo. A voz do Windows ainda pode ser usada peça a peça por `gerar-voz.ps1`.
  - **Conferido no emulador:** com o áudio ligado, o tocador do app abriu e pediu o foco de áudio (logcat); ouvir fica com o responsável.

### Voz do jogador (08/12/2026, [ADR-012](adr/ADR-012-voz-do-jogador.md))
O jogador grava as falas de cada peça com a própria voz, como no Waze. Na partida, a gravação do perfil que joga vem antes da voz padrão; a fala sem gravação segue com a voz padrão, e a configuração "Áudio das falas" vale para as duas.

- **Onde:** na tela do exército, o botão "Gravar minha voz para…" na ficha da peça abre a tela da voz (`TelaVozDaPeca`, `VozDaPecaViewModel`, rota `RotaVozDaPeca`).
- **O que se grava:** a lista completa da peça (`Falas.falasDaPeca`): as gerais do sotaque e as do temperamento, e a promoção só nos peões. São as mesmas falas que têm voz padrão, de 42 a 46 por peça. O texto lido é o `textoAudio`. A lista vem agrupada por situação, com o progresso ("12 de 46 gravadas").
- **Cada fala:**
  - antes de gravar: ouvir a original (`ReprodutorDeFala.tocarOriginal`) e gravar;
  - gravando: tocar de novo para parar, com o limite de 8 s (`falas.limite_da_voz_do_jogador_ms` no `balanceamento.json`, de 1 a 30 s);
  - com o rascunho: ouvir, salvar, regravar ou cancelar;
  - já salva: gravar de novo, ouvir a minha e apagar.
  - "Apagar todas", com confirmação, volta a peça inteira à voz padrão.
- **Ajuste automático** (`AjusteDeAudio`, Kotlin puro): corta o silêncio do começo e do fim e leva o pico a −1 dBFS, sem efeito na voz. Só silêncio não vira gravação, e a tela pede para falar mais perto.
- **Arquivos:** WAV PCM 16 bit mono a 16 kHz (`EscritorWav`) em `filesDir/vozes/<perfil>/<peça>/<id>.wav` (`VozesEmArquivos`), cerca de 100 KB por fala. O rascunho fica em `cacheDir` até salvar. Tudo fica fora do backup e não sai do aparelho (doc 08).
- **Microfone:** `RECORD_AUDIO` (manifesto do `:core:dialogo`), pedido só ao gravar, com a explicação antes do pedido do Android; negado, a tela oferece abrir os ajustes do app. O `GravadorAndroid` usa o `AudioRecord` e para quando a tela sai de vista.
- **Testes:** `AjusteDeAudioTest`, `VozesEmArquivosTest`, `ReprodutorAudioIndexadoTest` (a voz do jogador vem antes; a estragada cai na padrão; a original ignora a gravação), `SeletorDeFalasTest` (as falas para gravar batem com os `.ogg` de cada peça), `VozDaPecaViewModelTest`, `TelaVozDaPecaTest` (com a captura `tela-da-voz.png`) e `AcessibilidadeDaVozTest` (ATF, no aparelho).

### TTS (Android `TextToSpeech`) — depois da v1
Entra como uma terceira implementação (`ReprodutorTts`), sem mudar quem chama.
- Inicializar uma vez no `Application` (lazy), com `OnInitListener`; checar `isLanguageAvailable(Locale)`.
- Por fala: `setPitch(tom)`, `setSpeechRate(velocidade)`, `speak(texto, QUEUE_FLUSH | QUEUE_ADD, params, idUtterance)` conforme prioridade.
- Escolher voz offline: entre `voices`, preferir `!isNetworkConnectionRequired` e maior `quality`.
- Sem voz do idioma: aviso único + botão para `TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA`; segue só com texto (RF-35).
- Respeitar o modo silencioso e o foco de áudio (`AudioFocusRequest`, uso `USAGE_GAME`).

## 4. i18n
- Textos de UI em `strings.xml`. Falas em `falas/<idioma>/`. No MVP só `pt-BR`; para en/es cada sotaque é recriado no idioma (sotaques são culturais, não traduzidos literalmente).
