"""Gera a voz das 16 peças com vozes neurais locais, Piper e Kokoro (escolha do responsável, 06/12/2026).

Cada peça diz as falas do sotaque dela que ela pode dizer (as gerais e as do temperamento), no ritmo
do temperamento, e grava `audio/pt-BR/<peça>/<id>.ogg` nos assets do :core:dialogo (ADR-007).
Roda no Python do ambiente preparado por `preparar-vozes-neurais.ps1`; o jeito fácil é
`gerar-vozes-dos-peoes.ps1`, que chama este script.

    python gerar_vozes_neurais.py --base <ambiente> --ffmpeg <ffmpeg.exe> [--somente peao-a2 rei-e1]
"""

import argparse
import json
import subprocess
import tempfile
import wave
from pathlib import Path

import soundfile
from kokoro_onnx import Kokoro
from piper_tts import PiperVoice, SynthesisConfig

RAIZ = Path(__file__).resolve().parents[2]
ASSETS = RAIZ / "core/dialogo/src/main/assets"
IDIOMA = "pt-BR"

# Peça, sotaque e temperamento (elenco.json); motor e voz escolhidos pelo responsável ouvindo as
# amostras; ritmo do temperamento em %, o mesmo das vozes anteriores (o agitado corre, o preguiçoso
# arrasta). O tom não muda: as vozes escolhidas já são diferentes, e mexer no tom as robotiza.
PECAS = [
    # Os nobres falam o português culto e arcaico (sotaque arcaico, 06/12/2026)
    ("rei-e1", "arcaico", "nervoso-cauteloso", "piper", "pt_BR-cadu-medium", 5),
    ("dama-d1", "arcaico", "confiante-mandao", "kokoro", "pf_dora", 0),
    ("torre-a1", "arcaico", "tranquilo-leal", "kokoro", "pm_santa", -10),
    ("torre-h1", "arcaico", "protetor-brincalhao", "kokoro", "pm_santa", 5),
    ("bispo-c1", "arcaico", "sabio-sonolento", "piper", "pt_BR-cadu-medium", -15),
    ("bispo-f1", "arcaico", "educado-ironico", "piper", "pt_BR-cadu-medium", -5),
    ("cavalo-b1", "arcaico", "aventureiro", "piper", "pt_BR-cadu-medium", 15),
    ("cavalo-g1", "arcaico", "orgulhoso-desconfiado", "piper", "pt_BR-cadu-medium", -5),
    ("peao-a2", "caipira", "otimista", "kokoro", "pm_alex", 0),
    ("peao-b2", "carioca", "agitado", "kokoro", "pm_alex", 20),
    ("peao-c2", "italiano", "dramatico", "kokoro", "pf_dora", 5),
    ("peao-d2", "gaucho", "valente", "kokoro", "pm_santa", 0),
    ("peao-e2", "mineiro", "medroso", "kokoro", "pm_santa", 10),
    ("peao-f2", "nordestino", "esperto-piadista", "piper", "pt_BR-cadu-medium", 10),
    ("peao-g2", "ingles", "formal", "piper", "pt_BR-cadu-medium", -10),
    ("peao-h2", "caipira", "preguicoso", "piper", "pt_BR-faber-medium", -20),
]


def falas_da_peca(peca: str, sotaque: str, temperamento: str) -> list[dict]:
    """As falas que a peça pode dizer: as gerais do sotaque e as do temperamento dela."""
    banco = json.loads((ASSETS / f"falas/{IDIOMA}/{sotaque}.json").read_text(encoding="utf-8"))
    falas = [f for f in banco["falas"] if not f.get("temperamentos") or temperamento in f["temperamentos"]]
    # Só o peão promove: a promoção dos outros nunca toca, e o áudio só aumentaria o app
    return falas if peca.startswith("peao-") else [f for f in falas if f["situacao"] != "promocao"]


class Sintetizador:
    """Carrega cada modelo uma vez só (o do Kokoro tem 325 MB)."""

    def __init__(self, base: Path):
        self.base = base
        self.kokoro: Kokoro | None = None
        self.piper: dict[str, PiperVoice] = {}

    def wav(self, motor: str, voz: str, texto: str, velocidade: float, destino: Path) -> None:
        if motor == "kokoro":
            if self.kokoro is None:
                self.kokoro = Kokoro(str(self.base / "kokoro/kokoro-v1.0.onnx"), str(self.base / "kokoro/voices-v1.0.bin"))
            audio, taxa = self.kokoro.create(texto, voice=voz, speed=velocidade, lang="pt-br")
            soundfile.write(destino, audio, taxa)
        else:
            if voz not in self.piper:
                self.piper[voz] = PiperVoice.load(str(self.base / f"piper/{voz}.onnx"))
            with wave.open(str(destino), "wb") as arquivo:
                # No Piper, o ritmo é o inverso da duração de cada fonema
                self.piper[voz].synthesize_wav(texto, arquivo, syn_config=SynthesisConfig(length_scale=1 / velocidade))


def main() -> None:
    argumentos = argparse.ArgumentParser()
    argumentos.add_argument("--base", type=Path, required=True)
    argumentos.add_argument("--ffmpeg", required=True)
    argumentos.add_argument("--somente", nargs="*", default=[])
    opcoes = argumentos.parse_args()

    sintetizador = Sintetizador(opcoes.base)
    with tempfile.TemporaryDirectory(prefix="xadrezbruxo-voz-") as temporario:
        for peca, sotaque, temperamento, motor, voz, ritmo in PECAS:
            if opcoes.somente and peca not in opcoes.somente:
                continue
            destino = ASSETS / f"audio/{IDIOMA}/{peca}"
            destino.mkdir(parents=True, exist_ok=True)
            falas = falas_da_peca(peca, sotaque, temperamento)
            print(f"== {peca} ({sotaque}, {temperamento}): {motor} {voz}, ritmo {ritmo:+d}%", flush=True)
            for fala in falas:
                wav = Path(temporario) / f"{fala['id']}.wav"
                sintetizador.wav(motor, voz, fala.get("textoAudio") or fala["texto"], 1 + ritmo / 100, wav)
                # Vorbis mono a 22 kHz, como antes: toca em qualquer Android 8+ e fica pequeno
                subprocess.run(
                    [opcoes.ffmpeg, "-hide_banner", "-loglevel", "error", "-y", "-i", str(wav),
                     "-ac", "1", "-ar", "22050", "-c:a", "libvorbis", "-q:a", "3", str(destino / f"{fala['id']}.ogg")],
                    check=True,
                )
            print(f"   {len(falas)} falas em {destino}", flush=True)


if __name__ == "__main__":
    main()
