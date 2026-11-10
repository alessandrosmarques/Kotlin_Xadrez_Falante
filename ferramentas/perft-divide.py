"""Divide do perft pelo oráculo Python, para achar onde o gerador Kotlin diverge (passo 14).

Uso (PowerShell, na raiz do repositório):
    python ferramentas\\perft-divide.py "<FEN>" <profundidade>

Imprime "lance: nós" por lance da raiz, em ordem alfabética, e o total. Compare com o divide
que o PerftTest mostra quando falha; o lance com número diferente é o caminho do erro. Aplique
esse lance (troque o FEN pelo da posição seguinte) e repita com uma profundidade a menos.

O oráculo é o gerador validado da habilidade do Copilot Studio
(copilot-studio/narrador-xadrez-bruxo/scripts/xadrez.py); só a biblioteca padrão.
"""
import sys
from pathlib import Path

RAIZ = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(RAIZ / "copilot-studio" / "narrador-xadrez-bruxo" / "scripts"))
from xadrez import Posicao  # noqa: E402


def perft(pos: Posicao, prof: int) -> int:
    if prof == 0:
        return 1
    lances = pos.lances_legais()
    if prof == 1:
        return len(lances)
    return sum(perft(pos.jogar(lance), prof - 1) for lance in lances)


def main() -> int:
    if len(sys.argv) != 3 or not sys.argv[2].isdigit() or int(sys.argv[2]) < 1:
        print(__doc__)
        return 2
    pos = Posicao(sys.argv[1])
    prof = int(sys.argv[2])
    divide = {lance.uci(): perft(pos.jogar(lance), prof - 1) for lance in pos.lances_legais()}
    for uci in sorted(divide):
        print(f"{uci}: {divide[uci]}")
    print(f"total: {sum(divide.values())} ({len(divide)} lances)")
    return 0


if __name__ == "__main__":
    sys.exit(main())
