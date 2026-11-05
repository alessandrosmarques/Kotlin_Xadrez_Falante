"""Modelo de personalidade do XadrezBruxo (docs/05-modelo-personalidade.md).

Confiança, moral, reclamação/recusa, sabedoria e XP. Os números vêm de
assets/balanceamento.json para que o ajuste não exija mudar código.
"""
from __future__ import annotations

import json
import random
import zlib
from dataclasses import dataclass, field
from pathlib import Path

from xadrez import VALOR, Lance, Posicao

ASSETS = Path(__file__).resolve().parent.parent / "assets"

# Id do personagem pela casa de origem do lado das brancas (a8 das pretas ↔ a1).
_TIPO_ID = {"R": "torre", "N": "cavalo", "B": "bispo", "Q": "dama", "K": "rei", "P": "peao"}


def carregar_json(nome: str) -> dict:
    return json.loads((ASSETS / nome).read_text(encoding="utf-8"))


@dataclass
class Personagem:
    id: str
    nome: str
    sotaque: str
    confianca: float
    xp: int
    tipo: str = ""          # tipo atual na partida (muda na promoção)
    viva: bool = True
    confianca_inicial: float = 0.0
    xp_inicial: int = 0


@dataclass
class Exercito:
    lado: str                                   # 'w' ou 'b'
    personagens: dict[str, Personagem]
    bal: dict
    mapa: dict[int, str] = field(default_factory=dict)  # casa -> id

    # ---------- montagem ----------
    @classmethod
    def novo(cls, lado: str, pos: Posicao, bal: dict, salvo: dict | None = None) -> "Exercito":
        padrao = carregar_json("exercito_padrao.json")["personagens"]
        cfg = bal["confianca"]
        ex = cls(lado, {}, bal)
        for c, p in enumerate(pos.tab):
            if p == "." or ("w" if p.isupper() else "b") != lado:
                continue
            c_brancas = c if lado == "w" else (7 - c // 8) * 8 + c % 8
            pid = f"{_TIPO_ID[p.upper()]}-{'abcdefgh'[c_brancas % 8]}{c_brancas // 8 + 1}"
            base = padrao.get(pid, {"nome": pid, "sotaque": "carioca"})
            antigo = (salvo or {}).get(pid)
            if antigo:
                # Entre partidas a confiança regride em direção ao valor inicial (doc 05 §2.1).
                conf = antigo["confianca"] + cfg["regressao_entre_partidas"] * (cfg["inicial"] - antigo["confianca"])
                pers = Personagem(pid, antigo["nome"], antigo["sotaque"], conf, antigo["xp"])
            else:
                pers = Personagem(pid, base["nome"], base["sotaque"], cfg["inicial"], 0)
            pers.tipo = p.upper()
            pers.confianca_inicial, pers.xp_inicial = pers.confianca, pers.xp
            ex.personagens[pid] = pers
            ex.mapa[c] = pid
        return ex

    def exportar(self) -> dict:
        return {p.id: {"nome": p.nome, "sotaque": p.sotaque, "confianca": round(p.confianca, 1), "xp": p.xp}
                for p in self.personagens.values()}

    # ---------- confiança ----------
    def moral(self) -> float:
        pesos = self.bal["confianca"]["peso_lideranca"]
        vivas = [p for p in self.personagens.values() if p.viva]
        total = sum(pesos[p.tipo] for p in vivas)
        return sum(p.confianca * pesos[p.tipo] for p in vivas) / total if total else 0.0

    def confianca_efetiva(self, pid: str) -> float:
        m = self.bal["confianca"]["mistura_moral"]
        return (1 - m) * self.personagens[pid].confianca + m * self.moral()

    def ajustar(self, pid: str, delta: float) -> None:
        p = self.personagens[pid]
        p.confianca = max(0.0, min(100.0, p.confianca + delta))

    def ajustar_todas(self, delta: float, exceto: str | None = None) -> None:
        for pid in self.personagens:
            if pid != exceto:
                self.ajustar(pid, delta)

    # ---------- XP ----------
    def ganhar_xp(self, pid: str, xp: int) -> tuple[int, str] | None:
        """Soma XP; devolve (nível, nome) se a peça subiu de nível."""
        p = self.personagens[pid]
        antes = nivel(p.xp, self.bal)
        p.xp += xp
        depois = nivel(p.xp, self.bal)
        return depois if depois[0] > antes[0] else None


def nivel(xp: int, bal: dict) -> tuple[int, str]:
    atual = (1, "Aprendiz")
    for n in bal["sabedoria"]["niveis"]:
        if xp >= n["xp"]:
            atual = (n["nivel"], n["nome"])
    return atual


def faixa(ce: float, bal: dict) -> str:
    f = bal["confianca"]["faixas"]
    if ce >= f["leal"]:
        return "leal"
    if ce >= f["neutra"]:
        return "neutra"
    if ce >= f["desconfiada"]:
        return "desconfiada"
    return "rebelde"


def sorteador(semente: int, pid: str, ply: int) -> random.Random:
    # Determinístico por peça e por lance (RF-25): tocar de novo não muda o resultado.
    return random.Random(semente ^ zlib.crc32(pid.encode()) ^ ply)


def decidir_obediencia(ex: Exercito, pid: str, origem: int, legais: list[Lance], ply: int,
                       semente: int, lances_desde_recusa: int) -> str:
    """'obedece', 'reclama' ou 'recusa' (doc 05 §2.4 e §2.5)."""
    cfg = ex.bal["confianca"]
    ce = ex.confianca_efetiva(pid)
    rng = sorteador(semente, pid, ply)
    f = faixa(ce, ex.bal)
    if f == "rebelde":
        # Obediência forçada: se só esta peça pode se mexer, ela nunca recusa.
        forcada = {l.origem for l in legais} == {origem}
        limite = cfg["faixas"]["desconfiada"]
        p = cfg["recusa"]["fator"] * ((limite - ce) / limite) ** 2 + cfg["recusa"]["base"]
        if not forcada and lances_desde_recusa >= cfg["recusa"]["intervalo_minimo_lances"] and rng.random() < p:
            return "recusa"
        return "reclama"
    if f == "desconfiada" and rng.random() < cfg["chance_reclamar_desconfiada"]:
        return "reclama"
    return "obedece"


# ---------- qualidade do lance sem motor ----------
def pendurada(pos: Posicao, c: int) -> bool:
    """Peça em `c` pode ser ganha: atacada e indefesa, ou atacada por peça de menor valor."""
    p = pos.tab[c]
    if p == "." or p.upper() == "K":
        return False
    dono = "w" if p.isupper() else "b"
    inimigo = "b" if dono == "w" else "w"
    atac = pos.atacantes(c, inimigo)
    if not atac:
        return False
    if not pos.atacantes(c, dono):
        return True
    return min(VALOR[pos.tab[a].upper()] or 100 for a in atac) < VALOR[p.upper()]


def estimar_cpl(antes: Posicao, lance: Lance, depois: Posicao) -> int:
    """Heurística material que substitui o Stockfish fora do app (ver SKILL.md).

    Mate = 0; captura que ganha material = 0; peça movida deixada pendurada
    custa seu valor menos o que capturou; demais lances = 40 (lance 'bom').
    """
    if depois.em_xeque() and not depois.lances_legais():
        return 0
    alvo = antes.tab[lance.destino]
    ganho = VALOR[alvo.upper()] if alvo != "." else (1 if antes.tab[lance.origem].upper() == "P"
                                                       and lance.destino == antes.ep else 0)
    risco = VALOR[depois.tab[lance.destino].upper()] if pendurada(depois, lance.destino) else 0
    if risco > ganho:
        return (risco - ganho) * 100
    return 0 if ganho > 0 else 40


def categoria_cpl(cpl: int, bal: dict) -> dict:
    for faixa_cpl in bal["confianca"]["cpl"]:
        if faixa_cpl["ate"] is None or cpl <= faixa_cpl["ate"]:
            return faixa_cpl
    return bal["confianca"]["cpl"][-1]


def saldo_material(pos: Posicao, lado: str) -> int:
    s = 0
    for p in pos.tab:
        if p != ".":
            s += VALOR[p.upper()] * (1 if (p.isupper()) == (lado == "w") else -1)
    return s
