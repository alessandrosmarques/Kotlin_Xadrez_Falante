"""Narra partidas PGN pela voz das peças do XadrezBruxo.

Valida cada lance pelas regras FIDE (xadrez.py), aplica o modelo de
personalidade (personalidade.py) e gera:
  - relatorio_narrado.md      narrativa lance a lance e resumo por personagem
  - exercito_brancas.json     estado final do exército (reutilizável com --exercito-brancas)
  - exercito_pretas.json

Uso:
  python narrar.py partida.pgn --saida pasta [--exercito-brancas x.json] [--exercito-pretas y.json] [--semente N]
"""
from __future__ import annotations

import argparse
import json
import random
import sys
import zlib
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from xadrez import FEN_INICIAL, NOME_PECA, VALOR, Posicao, ler_pgn, nome_casa  # noqa: E402
from personalidade import (Exercito, carregar_json, categoria_cpl, decidir_obediencia,  # noqa: E402
                           estimar_cpl, nivel, pendurada, saldo_material)

LADO = {"w": "Brancas", "b": "Pretas"}


class Falas:
    def __init__(self, semente: int):
        self.banco = carregar_json("falas_exemplo.json")
        self.rng = random.Random(semente)
        self.recentes: dict[str, list[str]] = {}

    def dizer(self, pers, situacao: str, **vars_) -> str:
        opcoes = self.banco.get(pers.sotaque, self.banco["carioca"]).get(situacao, [])
        if not opcoes:
            return ""
        recentes = self.recentes.setdefault(pers.id, [])
        livres = [o for o in opcoes if o not in recentes] or opcoes
        frase = self.rng.choice(livres)
        recentes.append(frase)
        del recentes[:-3]  # evita repetir as últimas 3 falas do personagem (doc 06)
        for k, v in vars_.items():
            frase = frase.replace("{" + k + "}", str(v))
        return f'**{pers.nome}** ({pers.sotaque}): “{frase}”'


def rotulo(ex: Exercito, pid: str) -> str:
    p = ex.personagens[pid]
    tipo = NOME_PECA[p.tipo]
    # As peças se chamam pelo tipo (passo 57): o tipo entre parênteses só se o nome for outro
    return p.nome if p.nome.lower() == tipo.lower() else f"{p.nome} ({tipo})"


def narrar_partida(partida: dict, exercitos: dict, bal: dict, semente_cli: int | None) -> tuple[list[str], dict]:
    cab = partida["cabecalhos"]
    fen = cab.get("FEN", FEN_INICIAL) if cab.get("SetUp", "1" if "FEN" in cab else "0") == "1" else FEN_INICIAL
    pos = Posicao(fen)
    ex = {lado: Exercito.novo(lado, pos, bal, exercitos.get(lado)) for lado in "wb"}
    semente = semente_cli if semente_cli is not None else zlib.crc32(" ".join(partida["lances"]).encode())
    falas = Falas(semente)
    cfg, xp = bal["confianca"], bal["xp"]
    linhas: list[str] = []
    contagem = {lado: {"reclamações": 0, "recusas": 0} for lado in "wb"}
    lances_desde_recusa = {"w": 99, "b": 99}
    sacrificios = []  # (ply_avaliar, lado_vitima, casa, saldo_antes)

    for lado in "wb":
        for pid in ex[lado].personagens:
            ex[lado].ganhar_xp(pid, xp["participar"])

    for ply, san_txt in enumerate(partida["lances"]):
        lado, outro = pos.vez, "b" if pos.vez == "w" else "w"
        eu, ele = ex[lado], ex[outro]
        try:
            lance = pos.lance_por_san(san_txt)
        except ValueError as erro:
            linhas.append(f"\n> ⚠️ Lance {ply // 2 + 1}{'.' if lado == 'w' else '...'} `{san_txt}` é ilegal "
                          f"nesta posição — narração interrompida. ({erro})")
            return linhas, {"ex": ex, "contagem": contagem, "resultado": "*", "interrompida": True}
        legais = pos.lances_legais()
        san = pos.san(lance, legais)
        pid = eu.mapa[lance.origem]
        numero = f"{pos.numero}{'.' if lado == 'w' else '...'}"
        linhas.append(f"\n#### {numero} {san} — {LADO[lado]}, {rotulo(eu, pid)}")

        # 1. Obediência (avaliada antes do lance, como no app)
        decisao = decidir_obediencia(eu, pid, lance.origem, legais, ply, semente, lances_desde_recusa[lado])
        lances_desde_recusa[lado] += 1
        destino_txt = nome_casa(lance.destino)
        if decisao == "recusa":
            contagem[lado]["recusas"] += 1
            lances_desde_recusa[lado] = 0
            linhas.append("- 🚫 " + falas.dizer(eu.personagens[pid], "recusa", destino=destino_txt))
            # Na partida real a peça jogou: no app, é o jogador que insistiu até ela ceder (doc 05 §2.5)
            eu.ajustar(pid, cfg["recusa"]["ao_ceder"])
            linhas.append("  - _O jogador insistiu e a peça cedeu, contrariada: perde confiança "
                          f"({cfg['recusa']['ao_ceder']})._")
        elif decisao == "reclama":
            contagem[lado]["reclamações"] += 1
            linhas.append("- 😒 " + falas.dizer(eu.personagens[pid], "reclamacao", destino=destino_txt))

        # 2. Executa o lance e atualiza quem está em cada casa
        depois = pos.jogar(lance)
        casa_capturada = lance.destino
        if pos.tab[lance.origem].upper() == "P" and lance.destino == pos.ep:
            casa_capturada = lance.destino + (-8 if lado == "w" else 8)
        vitima = ele.mapa.pop(casa_capturada, None)
        eu.mapa[lance.destino] = eu.mapa.pop(lance.origem)
        if pos.tab[lance.origem].upper() == "K" and abs(lance.destino - lance.origem) == 2:
            torre_de, torre_para = ((lance.destino + 1, lance.destino - 1) if lance.destino % 8 == 6
                                    else (lance.destino - 2, lance.destino + 1))
            eu.mapa[torre_para] = eu.mapa.pop(torre_de)

        # 3. Qualidade do lance → confiança da peça movida
        cpl = estimar_cpl(pos, lance, depois)
        cat = categoria_cpl(cpl, bal)
        eu.ajustar(pid, cat["delta"])
        if "delta_demais" in cat:
            eu.ajustar_todas(cat["delta_demais"], exceto=pid)
        if cat["rotulo"] in ("erro", "capivarada"):
            linhas.append("- 😬 " + falas.dizer(eu.personagens[pid], "erro"))
        elif cat["rotulo"] == "excelente":
            linhas.append("- ✨ " + falas.dizer(eu.personagens[pid], "excelente"))
        linhas.append(f"  - Qualidade estimada: **{cat['rotulo']}** (CPL ≈ {cpl}); "
                      f"confiança de {eu.personagens[pid].nome} {cat['delta']:+d}.")

        # 4. XP e falas de eventos
        subidas = []
        ganho = xp["lance"]
        if vitima:
            ganho += xp["captura_por_valor"] * VALOR[ele.personagens[vitima].tipo]
            linhas.append("- ⚔️ " + falas.dizer(eu.personagens[pid], "captura_feita", alvo=rotulo(ele, vitima)))
            ele.personagens[vitima].viva = False
            linhas.append("- 💀 " + falas.dizer(ele.personagens[vitima], "capturado"))
            subidas.append((ele, vitima, ele.ganhar_xp(vitima, xp["capturada"])))
            sacrificios.append((ply + 2, outro, casa_capturada, saldo_material(pos, outro), vitima))
        if lance.promocao:
            eu.personagens[pid].tipo = lance.promocao
            ganho += xp["promocao"]
            linhas.append("- 👑 " + falas.dizer(eu.personagens[pid], "promocao", nova_peca=NOME_PECA[lance.promocao]))
        mate = depois.em_xeque() and not depois.lances_legais()
        if depois.em_xeque():
            ganho += xp["xeque_mate"] if mate else xp["xeque"]
            linhas.append("- ❗ " + falas.dizer(eu.personagens[pid], "xeque"))
        subidas.append((eu, pid, eu.ganhar_xp(pid, ganho)))

        # 5. Sacrifícios avaliados 2 lances depois da captura (doc 05 §2.3)
        pos = depois
        for item in [s for s in sacrificios if s[0] == ply]:
            sacrificios.remove(item)
            avaliar_sacrificio(ex, item, pos, cfg, linhas)

        # 6. Alertas e táticas pelas peças sábias do lado que vai jogar
        if pos.lances_legais():  # partida acabou: ninguém mais alerta
            alertar(ex, pos, lance.destino, falas, bal, linhas)

        for exer, alvo_id, subiu in subidas:
            if subiu:
                linhas.append("- 🎓 " + falas.dizer(exer.personagens[alvo_id], "subiu_nivel", nivel=subiu[1]))

    for item in sacrificios:  # capturas no fim da partida: avalia com a posição final
        avaliar_sacrificio(ex, item, pos, cfg, linhas)

    resultado = cab.get("Result", "*")
    if resultado == "*" and not pos.lances_legais():
        resultado = ("0-1" if pos.vez == "w" else "1-0") if pos.em_xeque() else "1/2-1/2"
    aplicar_resultado(ex, pos, resultado, bal, linhas)
    return linhas, {"ex": ex, "contagem": contagem, "resultado": resultado, "interrompida": False}


def avaliar_sacrificio(ex, item, pos, cfg, linhas):
    _, lado, casa_c, saldo_antes, vitima = item
    queda = (saldo_antes - saldo_material(pos, lado)) * 100
    exer = ex[lado]
    sac = cfg["sacrificio_a_toa"]
    if queda >= sac["queda_cp"]:
        for pid, pers in exer.personagens.items():
            if pid == vitima:
                continue
            casa_p = next((c for c, i in exer.mapa.items() if i == pid), None)
            perto = casa_p is not None and max(abs(casa_p % 8 - casa_c % 8), abs(casa_p // 8 - casa_c // 8)) <= sac["raio"]
            exer.ajustar(pid, sac["delta_vizinhas"] if perto else sac["delta_demais"])
        linhas.append(f"  - 💔 {LADO[lado]}: {exer.personagens[vitima].nome} foi sacrificado(a) à toa "
                      f"(−{queda // 100} de material). O exército ficou magoado.")
    else:
        exer.ajustar_todas(cfg["sacrificio_com_proposito"])


def alertar(ex, pos, casa_movida, falas, bal, linhas):
    lado = pos.vez
    exer = ex[lado]
    vivos = [(nivel(p.xp, bal)[0], p.id) for p in exer.personagens.values() if p.viva]
    sabios = sorted(vivos, reverse=True)
    # Nível 4+: nomeia o garfo feito pela peça que acabou de mover.
    atacadas = [c for c in range(64) if pos.tab[c] != "." and (pos.tab[c].isupper()) == (lado == "w")
                and casa_movida in pos.atacantes(c, "b" if lado == "w" else "w")
                and (pos.tab[c].upper() == "K" or VALOR[pos.tab[c].upper()] >= 3)]
    if len(atacadas) >= 2 and sabios and sabios[0][0] >= 4:
        linhas.append("- 🔮 " + falas.dizer(exer.personagens[sabios[0][1]], "tatica", tatica="garfo"))
        return
    for c, pid in exer.mapa.items():
        if not pendurada(pos, c):
            continue
        atacante = pos.atacantes(c, "b" if lado == "w" else "w")[0]
        alvo = rotulo(exer, pid)
        nome_atacante = NOME_PECA[pos.tab[atacante].upper()]
        if nivel(exer.personagens[pid].xp, bal)[0] >= 2:  # nível 2: percebe ameaça a si mesma
            linhas.append("- 👀 " + falas.dizer(exer.personagens[pid], "alerta_ameaca", atacante=nome_atacante, alvo=alvo))
            return
        if sabios and sabios[0][0] >= 3:  # nível 3: percebe ameaças às outras peças
            linhas.append("- 👀 " + falas.dizer(exer.personagens[sabios[0][1]], "alerta_ameaca",
                                               atacante=nome_atacante, alvo=alvo))
            return


def aplicar_resultado(ex, pos, resultado, bal, linhas):
    cfg, xp = bal["confianca"]["resultado"], bal["xp"]
    if resultado not in ("1-0", "0-1", "1/2-1/2"):
        linhas.append("\n_Partida sem resultado: confiança e XP de fim de partida não aplicados._")
        return
    mate = pos.em_xeque() and not pos.lances_legais()
    for lado in "wb":
        exer = ex[lado]
        venceu = resultado == ("1-0" if lado == "w" else "0-1")
        if resultado == "1/2-1/2":
            delta, bonus, situacao = cfg["empate"], xp["empate"], "empate"
        elif venceu:
            delta, bonus, situacao = cfg["vitoria"], xp["vitoria"], "vitória"
        else:
            # Derrota sem mate no tabuleiro = abandono (doc 05 §2.3).
            delta, situacao, bonus = (cfg["derrota"] if mate else cfg["abandono"]), "derrota", 0
        exer.ajustar_todas(delta)
        for pid, p in exer.personagens.items():
            exer.ganhar_xp(pid, bonus + (xp["sobreviver"] if p.viva else 0))
        linhas.append(f"- {LADO[lado]}: {situacao}{' por abandono' if situacao == 'derrota' and not mate else ''}, "
                      f"confiança de todas {delta:+d}.")


def resumo(estado, bal) -> list[str]:
    out = []
    for lado in "wb":
        exer, cont = estado["ex"][lado], estado["contagem"][lado]
        out.append(f"\n### {LADO[lado]} — moral final {exer.moral():.0f} · "
                   f"reclamações {cont['reclamações']} · recusas {cont['recusas']}")
        out.append("\n| Personagem | Peça | Sotaque | Confiança | XP | Nível | Situação |")
        out.append("|---|---|---|---|---|---|---|")
        for p in sorted(exer.personagens.values(), key=lambda p: -p.xp):
            n0, n1 = nivel(p.xp_inicial, bal), nivel(p.xp, bal)
            nv = n1[1] + (" ⬆️" if n1[0] > n0[0] else "")
            out.append(f"| {p.nome} | {NOME_PECA[p.tipo]} | {p.sotaque} | {p.confianca_inicial:.0f} → {p.confianca:.0f} "
                       f"| {p.xp_inicial} → {p.xp} | {nv} | {'viva' if p.viva else 'capturada'} |")
    return out


def main() -> int:
    ap = argparse.ArgumentParser(description="Narra partidas PGN com as peças do XadrezBruxo.")
    ap.add_argument("pgn", type=Path)
    ap.add_argument("--saida", type=Path, default=Path("."))
    ap.add_argument("--exercito-brancas", type=Path)
    ap.add_argument("--exercito-pretas", type=Path)
    ap.add_argument("--semente", type=int)
    args = ap.parse_args()

    bal = carregar_json("balanceamento.json")
    texto = args.pgn.read_text(encoding="utf-8-sig", errors="replace")
    partidas = ler_pgn(texto)
    if not partidas:
        print("Nenhuma partida encontrada no PGN.", file=sys.stderr)
        return 1
    exercitos = {}
    for lado, arq in (("w", args.exercito_brancas), ("b", args.exercito_pretas)):
        if arq:
            exercitos[lado] = json.loads(arq.read_text(encoding="utf-8"))

    rel = ["# XadrezBruxo — relatório narrado", "",
           "_Qualidade dos lances estimada por material (sem motor); no app ela vem do Stockfish._"]
    for i, partida in enumerate(partidas, 1):
        cab = partida["cabecalhos"]
        rel.append(f"\n## Partida {i}: {cab.get('White', 'Brancas')} × {cab.get('Black', 'Pretas')} "
                   f"({cab.get('Date', 's/ data')}) — {cab.get('Result', '*')}")
        linhas, estado = narrar_partida(partida, exercitos, bal, args.semente)
        rel.append("\n### Lance a lance")
        rel.extend(linhas)
        rel.extend(resumo(estado, bal))
        # O exército segue para a próxima partida do arquivo, como no app.
        exercitos = {lado: estado["ex"][lado].exportar() for lado in "wb"}

    args.saida.mkdir(parents=True, exist_ok=True)
    (args.saida / "relatorio_narrado.md").write_text("\n".join(rel) + "\n", encoding="utf-8")
    for lado, nome in (("w", "exercito_brancas.json"), ("b", "exercito_pretas.json")):
        (args.saida / nome).write_text(json.dumps(exercitos[lado], ensure_ascii=False, indent=2), encoding="utf-8")
    print(f"{len(partidas)} partida(s) narrada(s). Arquivos em: {args.saida.resolve()}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
