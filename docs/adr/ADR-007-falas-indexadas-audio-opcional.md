# ADR-007 — Falas indexadas com áudio opcional (voz fora da v1)

- **Status:** aceito
- **Data:** 04/11/2026
- **Substitui em parte:** [ADR-005](ADR-005-tts-offline-banco-json.md). O banco JSON continua; o TTS sai da v1.

## Contexto
Na v1 o responsável não quer trabalhar com vozes, mas quer que cada texto falado pelas peças possa, no futuro:
- ser trocado ou atualizado sem mexer no código;
- receber um áudio próprio, gravado ou gerado.

O jogador deve poder ligar ou desligar o áudio no jogo. Com o áudio ligado, a peça toca o áudio; com o áudio desligado, aparece só o texto.

## Decisão
1. **Toda fala tem um `id` estável e único**, no formato `<sotaque>.<situacao>.<nnn>` (ex.: `gaucho.recusa.003`). O id nunca é reaproveitado: se a frase mudar de sentido, ela ganha um id novo.
2. **O áudio é encontrado pelo id**, por convenção: `audio/<idioma>/<id>.ogg` (ex.: `audio/pt-BR/gaucho.recusa.003.ogg`). Não existe tabela separada de áudios para manter em dia.
3. **Fala com variável** (`{destino}`, `{alvo}`…) não pode ser gravada inteira. Para esses casos, o campo opcional `textoAudio` traz a versão sem variável, que é a que se grava (ex.: texto "Me bota em {destino}, tchê!", textoAudio "Me bota lá, tchê!"). Com o áudio ligado, o balão mostra o `textoAudio`, para que o que se lê seja igual ao que se ouve.
4. **A reprodução fica atrás de uma interface `ReprodutorDeFala`**, com duas implementações na v1:
   - `ReprodutorSomenteTexto`: só mostra o balão;
   - `ReprodutorAudioIndexado`: mostra o balão e toca o arquivo do id, se ele existir.

   Um TTS (`ReprodutorTts`) pode entrar depois sem mudar quem chama.
5. **Regra de escolha**, a cada fala:
   - com o áudio ligado e o arquivo existente, toca o áudio e mostra o balão;
   - em qualquer outro caso, só o balão.

   Arquivo ausente nunca é erro, e o texto sempre aparece (acessibilidade e jogo no silencioso).
6. **Configuração "Áudio das falas"** (liga/desliga) no DataStore, desligada por padrão enquanto não houver áudios.

## Consequências
- A v1 sai sem voz, mas com toda a infraestrutura pronta: para ganhar voz, basta colocar os `.ogg` na pasta, sem mexer em código.
- Um relatório de cobertura (falas com e sem áudio) e um CSV de roteiro (id, texto, textoAudio) facilitam gravar ou gerar os áudios depois.
- A validação no CI garante ids únicos, no formato certo e ligados ao sotaque e à situação do arquivo.
- O tamanho do app vai crescer quando os áudios entrarem. Formato `.ogg` (Opus/Vorbis) mono, de baixa taxa.

## Atualização (02/12/2026): áudio por peça
Decisão do responsável: dar voz **só ao Peão de a2**. Como as falas são por sotaque, e o caipira é também o da Torre de a1 e o do Peão de h2, o áudio passou a ser procurado **pela peça que fala**: `audio/<idioma>/<peça>/<id>.ogg` (ex.: `audio/pt-BR/peao-a2/caipira.recusa.001.ogg`). Sem o arquivo da peça, só o balão, como antes. Efeitos sonoros (ao mover, ao ser capturada) chegaram a ser feitos e foram tirados a pedido do responsável: a peça ganha vida só pela fala, que passou a incluir o comentário do lance calmo (situação `lance`). O relatório de cobertura (passo 51) passou a listar, por fala, as peças que têm o áudio. A voz do Peão de a2 é a Microsoft Daniel do Windows; a licença dela para distribuir no app ainda precisa ser conferida antes da publicação (doc 06).

Em 03/12/2026 os outros 7 peões ganharam voz, a mesma Daniel com tom e ritmo do temperamento de cada um (doc 06).

Em 06/12/2026 a Daniel, achada robótica, foi trocada por vozes neurais locais com licença livre, escolhidas pelo responsável ouvindo amostras: Kokoro (Apache 2.0) e Piper (MIT, vozes com dados CC0). Resolve a pendência da licença da voz do Windows (doc 06).

## Atualização (08/12/2026): voz do jogador
O jogador pode gravar as falas de cada peça com a própria voz ([ADR-012](ADR-012-voz-do-jogador.md)). A gravação do perfil que joga vem antes da voz padrão; sem ela, vale a regra acima. O `Tocador` passou a receber a origem do áudio (`OrigemDoAudio.NoApk` ou `NoArquivo`), e o `ReprodutorDeFala` ganhou `tocarOriginal`, que toca só a voz padrão.
