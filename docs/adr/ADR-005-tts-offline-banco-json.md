# ADR-005 — Falas por banco JSON e TTS offline

- **Status:** substituído em parte pelo [ADR-007](ADR-007-falas-indexadas-audio-opcional.md) (04/11/2026). O banco JSON continua; o TTS fica para depois da v1.
- **Data:** 27/10/2026

## Contexto
As peças falam com sotaques. O app deve funcionar offline, sem custo de servidor.

## Decisão
Banco de frases JSON por idioma/sotaque/situação com variáveis, lido pelo TextToSpeech do Android. Sotaque transmitido sobretudo pelo texto, reforçado por tom e velocidade.

## Consequências
- Offline, testável, traduzível e editável por roteiristas.
- Qualidade da voz depende do motor TTS do aparelho; fallback só texto.
- Vozes gravadas e LLM ficam para o futuro.
