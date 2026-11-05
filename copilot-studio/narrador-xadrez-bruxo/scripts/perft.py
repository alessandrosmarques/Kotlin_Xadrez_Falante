"""Valida o gerador de lances de xadrez.py contra contagens perft de referência.

Uso: python perft.py            (rápido, alguns segundos)
     python perft.py --completo  (mais profundo, alguns minutos)
"""
import sys
import time
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from xadrez import FEN_INICIAL, Posicao  # noqa: E402

# Contagens da wiki Chess Programming (Perft Results).
CASOS = [
    ("inicial", FEN_INICIAL, [20, 400, 8902, 197281]),
    ("kiwipete", "r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 0 1", [48, 2039, 97862]),
    ("posicao3", "8/2p5/3p4/KP5r/1R3p1k/8/4P1P1/8 w - - 0 1", [14, 191, 2812, 43238]),
    ("posicao4", "r3k2r/Pppp1ppp/1b3nbN/nP6/BBP1P3/q4N2/Pp1P2PP/R2Q1RK1 w kq - 0 1", [6, 264, 9467]),
    ("posicao5", "rnbq1k1r/pp1Pbppp/2p5/8/2B5/8/PPP1NnPP/RNBQK2R w KQ - 1 8", [44, 1486, 62379]),
]
PROFUNDIDADE_RAPIDA = 2


def perft(pos: Posicao, prof: int) -> int:
    if prof == 0:
        return 1
    lances = pos.lances_legais()
    if prof == 1:
        return len(lances)
    return sum(perft(pos.jogar(l), prof - 1) for l in lances)


def main() -> int:
    completo = "--completo" in sys.argv
    falhas = 0
    for nome, fen, esperados in CASOS:
        limite = len(esperados) if completo else min(len(esperados), PROFUNDIDADE_RAPIDA + (nome == "inicial"))
        for prof in range(1, limite + 1):
            t0 = time.perf_counter()
            obtido = perft(Posicao(fen), prof)
            ok = obtido == esperados[prof - 1]
            falhas += not ok
            print(f"{'OK  ' if ok else 'ERRO'} {nome:9} prof {prof}: {obtido:>7} "
                  f"(esperado {esperados[prof - 1]}) {time.perf_counter() - t0:5.1f}s")
    print("Todos os casos passaram." if not falhas else f"{falhas} caso(s) falharam.")
    return 1 if falhas else 0


if __name__ == "__main__":
    sys.exit(main())
