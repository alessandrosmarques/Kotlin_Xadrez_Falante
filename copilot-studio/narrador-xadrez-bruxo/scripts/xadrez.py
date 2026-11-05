"""Regras FIDE de xadrez em Python puro (só biblioteca padrão).

Espelha o papel do módulo :core:regras do app: posição (FEN), lances legais,
xeque, fim de partida, SAN e leitura de PGN. Validado pelo perft (perft.py).

Casas: índice 0..63, a1 = 0, h1 = 7, a8 = 56. Peças brancas em maiúsculas.
"""
from __future__ import annotations

import re
from dataclasses import dataclass

FEN_INICIAL = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"
VALOR = {"P": 1, "N": 3, "B": 3, "R": 5, "Q": 9, "K": 0}
NOME_PECA = {"P": "peão", "N": "cavalo", "B": "bispo", "R": "torre", "Q": "dama", "K": "rei"}

_CAVALO = [(1, 2), (2, 1), (2, -1), (1, -2), (-1, -2), (-2, -1), (-2, 1), (-1, 2)]
_REI = [(1, 0), (1, 1), (0, 1), (-1, 1), (-1, 0), (-1, -1), (0, -1), (1, -1)]
_DIAG = [(1, 1), (1, -1), (-1, 1), (-1, -1)]
_ORTO = [(1, 0), (-1, 0), (0, 1), (0, -1)]


def nome_casa(c: int) -> str:
    return "abcdefgh"[c % 8] + str(c // 8 + 1)


def casa(nome: str) -> int:
    return "abcdefgh".index(nome[0]) + (int(nome[1]) - 1) * 8


def cor(p: str) -> str:
    return "w" if p.isupper() else "b"


def _destino(c: int, df: int, dr: int) -> int | None:
    f, r = c % 8 + df, c // 8 + dr
    return r * 8 + f if 0 <= f < 8 and 0 <= r < 8 else None


@dataclass(frozen=True)
class Lance:
    origem: int
    destino: int
    promocao: str | None = None  # 'Q', 'R', 'B', 'N' (sempre maiúscula)

    def uci(self) -> str:
        return nome_casa(self.origem) + nome_casa(self.destino) + (self.promocao or "").lower()


class Posicao:
    __slots__ = ("tab", "vez", "roque", "ep", "meio", "numero")

    def __init__(self, fen: str = FEN_INICIAL):
        partes = fen.split()
        self.tab = ["."] * 64
        for i, linha in enumerate(partes[0].split("/")):
            f = 0
            for ch in linha:
                if ch.isdigit():
                    f += int(ch)
                else:
                    self.tab[(7 - i) * 8 + f] = ch
                    f += 1
        self.vez = partes[1]
        self.roque = "" if partes[2] == "-" else partes[2]
        self.ep = None if partes[3] == "-" else casa(partes[3])
        self.meio = int(partes[4]) if len(partes) > 4 else 0
        self.numero = int(partes[5]) if len(partes) > 5 else 1

    def copia(self) -> "Posicao":
        p = Posicao.__new__(Posicao)
        p.tab, p.vez, p.roque, p.ep = self.tab[:], self.vez, self.roque, self.ep
        p.meio, p.numero = self.meio, self.numero
        return p

    def fen(self) -> str:
        linhas = []
        for r in range(7, -1, -1):
            s, vazio = "", 0
            for f in range(8):
                p = self.tab[r * 8 + f]
                if p == ".":
                    vazio += 1
                else:
                    s += (str(vazio) if vazio else "") + p
                    vazio = 0
            linhas.append(s + (str(vazio) if vazio else ""))
        ep = nome_casa(self.ep) if self.ep is not None else "-"
        return f"{'/'.join(linhas)} {self.vez} {self.roque or '-'} {ep} {self.meio} {self.numero}"

    # ---------- ataques ----------
    def atacantes(self, alvo: int, por: str) -> list[int]:
        """Casas das peças da cor `por` que atacam `alvo`."""
        res = []
        peao = "P" if por == "w" else "p"
        dr = -1 if por == "w" else 1  # o peão atacante fica uma fileira atrás do alvo
        for df in (-1, 1):
            c = _destino(alvo, df, dr)
            if c is not None and self.tab[c] == peao:
                res.append(c)
        for passos, tipos in ((_CAVALO, "N"), (_REI, "K")):
            for df, dr2 in passos:
                c = _destino(alvo, df, dr2)
                if c is not None and self.tab[c].upper() == tipos and cor(self.tab[c]) == por:
                    res.append(c)
        for direcoes, tipos in ((_DIAG, "BQ"), (_ORTO, "RQ")):
            for df, dr2 in direcoes:
                c = _destino(alvo, df, dr2)
                while c is not None:
                    p = self.tab[c]
                    if p != ".":
                        if cor(p) == por and p.upper() in tipos:
                            res.append(c)
                        break
                    c = _destino(c, df, dr2)
        return res

    def atacada(self, alvo: int, por: str) -> bool:
        return bool(self.atacantes(alvo, por))

    def casa_rei(self, lado: str) -> int:
        return self.tab.index("K" if lado == "w" else "k")

    def em_xeque(self, lado: str | None = None) -> bool:
        lado = lado or self.vez
        return self.atacada(self.casa_rei(lado), "b" if lado == "w" else "w")

    # ---------- geração ----------
    def pseudo_lances(self) -> list[Lance]:
        res: list[Lance] = []
        eu = self.vez
        inimigo = "b" if eu == "w" else "w"
        for c, p in enumerate(self.tab):
            if p == "." or cor(p) != eu:
                continue
            t = p.upper()
            if t == "P":
                frente = 1 if eu == "w" else -1
                inicio, ultima = (1, 7) if eu == "w" else (6, 0)
                um = _destino(c, 0, frente)
                if um is not None and self.tab[um] == ".":
                    self._add_peao(res, c, um, ultima)
                    dois = _destino(c, 0, 2 * frente)
                    if c // 8 == inicio and self.tab[dois] == ".":
                        res.append(Lance(c, dois))
                for df in (-1, 1):
                    d = _destino(c, df, frente)
                    if d is None:
                        continue
                    if (self.tab[d] != "." and cor(self.tab[d]) == inimigo) or d == self.ep:
                        self._add_peao(res, c, d, ultima)
            elif t in "NK":
                for df, dr in (_CAVALO if t == "N" else _REI):
                    d = _destino(c, df, dr)
                    if d is not None and (self.tab[d] == "." or cor(self.tab[d]) == inimigo):
                        res.append(Lance(c, d))
                if t == "K":
                    self._add_roques(res, c)
            else:
                direcoes = {"B": _DIAG, "R": _ORTO, "Q": _DIAG + _ORTO}[t]
                for df, dr in direcoes:
                    d = _destino(c, df, dr)
                    while d is not None:
                        if self.tab[d] == ".":
                            res.append(Lance(c, d))
                        else:
                            if cor(self.tab[d]) == inimigo:
                                res.append(Lance(c, d))
                            break
                        d = _destino(d, df, dr)
        return res

    @staticmethod
    def _add_peao(res: list[Lance], o: int, d: int, ultima: int) -> None:
        if d // 8 == ultima:
            res.extend(Lance(o, d, pr) for pr in "QRBN")
        else:
            res.append(Lance(o, d))

    def _add_roques(self, res: list[Lance], c: int) -> None:
        eu = self.vez
        inimigo = "b" if eu == "w" else "w"
        base = 0 if eu == "w" else 56
        if c != base + 4 or self.atacada(c, inimigo):
            return
        curto, longo = ("K", "Q") if eu == "w" else ("k", "q")
        torre = "R" if eu == "w" else "r"
        if (curto in self.roque and self.tab[base + 7] == torre
                and self.tab[base + 5] == self.tab[base + 6] == "."
                and not self.atacada(base + 5, inimigo) and not self.atacada(base + 6, inimigo)):
            res.append(Lance(c, base + 6))
        if (longo in self.roque and self.tab[base] == torre
                and self.tab[base + 1] == self.tab[base + 2] == self.tab[base + 3] == "."
                and not self.atacada(base + 3, inimigo) and not self.atacada(base + 2, inimigo)):
            res.append(Lance(c, base + 2))

    def jogar(self, l: Lance) -> "Posicao":
        """Nova posição após o lance (não verifica legalidade)."""
        p = self.copia()
        peca = p.tab[l.origem]
        alvo = p.tab[l.destino]
        t = peca.upper()
        p.tab[l.origem] = "."
        if t == "P" and l.destino == self.ep:
            p.tab[l.destino + (-8 if self.vez == "w" else 8)] = "."
        p.tab[l.destino] = (l.promocao if self.vez == "w" else l.promocao.lower()) if l.promocao else peca
        if t == "K" and abs(l.destino - l.origem) == 2:
            if l.destino % 8 == 6:
                p.tab[l.destino - 1], p.tab[l.destino + 1] = p.tab[l.destino + 1], "."
            else:
                p.tab[l.destino + 1], p.tab[l.destino - 2] = p.tab[l.destino - 2], "."
        perde = {0: "Q", 7: "K", 56: "q", 63: "k", 4: "KQ", 60: "kq"}
        for c in (l.origem, l.destino):
            for ch in perde.get(c, ""):
                p.roque = p.roque.replace(ch, "")
        p.ep = (l.origem + l.destino) // 2 if t == "P" and abs(l.destino - l.origem) == 16 else None
        p.meio = 0 if t == "P" or alvo != "." else self.meio + 1
        if self.vez == "b":
            p.numero += 1
        p.vez = "b" if self.vez == "w" else "w"
        return p

    def lances_legais(self) -> list[Lance]:
        eu = self.vez
        return [l for l in self.pseudo_lances() if not self.jogar(l).em_xeque(eu)]

    # ---------- fim de partida ----------
    def material_insuficiente(self) -> bool:
        pecas = [(p, c) for c, p in enumerate(self.tab) if p not in ".Kk"]
        if not pecas:
            return True
        if len(pecas) == 1 and pecas[0][0].upper() in "NB":
            return True
        if all(p.upper() == "B" for p, _ in pecas):
            return len({(c % 8 + c // 8) % 2 for _, c in pecas}) == 1
        return False

    # ---------- SAN ----------
    def san(self, l: Lance, legais: list[Lance] | None = None) -> str:
        legais = legais if legais is not None else self.lances_legais()
        peca = self.tab[l.origem]
        t = peca.upper()
        captura = self.tab[l.destino] != "." or (t == "P" and l.destino == self.ep)
        if t == "K" and abs(l.destino - l.origem) == 2:
            s = "O-O" if l.destino % 8 == 6 else "O-O-O"
        elif t == "P":
            s = (nome_casa(l.origem)[0] + "x" if captura else "") + nome_casa(l.destino)
            if l.promocao:
                s += "=" + l.promocao
        else:
            rivais = [o for o in legais if o.destino == l.destino and o.origem != l.origem
                      and self.tab[o.origem] == peca]
            desamb = ""
            if rivais:
                mesma_coluna = any(o.origem % 8 == l.origem % 8 for o in rivais)
                mesma_fileira = any(o.origem // 8 == l.origem // 8 for o in rivais)
                if not mesma_coluna:
                    desamb = nome_casa(l.origem)[0]
                elif not mesma_fileira:
                    desamb = nome_casa(l.origem)[1]
                else:
                    desamb = nome_casa(l.origem)
            s = t + desamb + ("x" if captura else "") + nome_casa(l.destino)
        depois = self.jogar(l)
        if depois.em_xeque():
            s += "#" if not depois.lances_legais() else "+"
        return s

    def lance_por_san(self, texto: str) -> Lance:
        alvo = _normaliza_san(texto)
        legais = self.lances_legais()
        for l in legais:
            if _normaliza_san(self.san(l, legais)) == alvo:
                return l
        raise ValueError(f"Lance ilegal ou ambíguo: {texto!r} na posição {self.fen()}")


def _normaliza_san(s: str) -> str:
    s = s.replace("0", "O").rstrip("+#!?")
    return s.replace("=", "")


def ler_pgn(texto: str) -> list[dict]:
    """Divide um PGN em partidas: [{'cabecalhos': {...}, 'lances': ['e4', ...]}]."""
    partidas, atual, corpo = [], None, []

    def fecha():
        if atual is not None:
            atual["lances"] = _lances_do_corpo(" ".join(corpo))
            partidas.append(atual)

    for linha in texto.splitlines():
        m = re.match(r'^\s*\[(\w+)\s+"(.*)"\]\s*$', linha)
        if m:
            if atual is None or corpo:
                fecha()
                atual, corpo = {"cabecalhos": {}}, []
            atual["cabecalhos"][m.group(1)] = m.group(2)
        elif linha.strip():
            if atual is None:
                atual = {"cabecalhos": {}}
            corpo.append(linha)
    fecha()
    return [p for p in partidas if p["lances"] or p["cabecalhos"]]


def _lances_do_corpo(corpo: str) -> list[str]:
    corpo = re.sub(r"\{[^}]*\}", " ", corpo)
    corpo = re.sub(r";[^\n]*", " ", corpo)
    while "(" in corpo:  # variações podem ser aninhadas
        novo = re.sub(r"\([^()]*\)", " ", corpo)
        if novo == corpo:
            break
        corpo = novo
    corpo = re.sub(r"\$\d+", " ", corpo)
    lances = []
    for tok in corpo.split():
        tok = re.sub(r"^\d+\.+", "", tok)
        if not tok or tok in ("1-0", "0-1", "1/2-1/2", "*"):
            continue
        lances.append(tok)
    return lances
