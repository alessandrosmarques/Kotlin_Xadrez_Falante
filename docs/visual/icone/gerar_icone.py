"""Gera o ícone do XadrezBruxo (o peão bruxo, opção A aprovada em 28/11/2026).

Um só desenho vira o ícone adaptável do Android (fundo, frente e monocromático, em VectorDrawable)
e o SVG de 512 px da ficha da Play. As formas são as do peão de `docs/visual/pecas.js` e o chapéu
é o da skin Bruxaria (`DesenhoPeca.chapeu`, `:core:ui`); mudou lá, mude aqui e rode de novo:

    python docs/visual/icone/gerar_icone.py

Só biblioteca padrão. Escreve em `app/src/main/res/drawable/` e em `docs/visual/icone/`.
"""

from pathlib import Path

RAIZ = Path(__file__).resolve().parents[3]
DRAWABLE = RAIZ / "app/src/main/res/drawable"
SAIDA_DOCS = Path(__file__).resolve().parent

TINTA = "#2A2420"
CLARO = "#FBF8F1"
BRANCA = ("#E3D3B8", "#C8B391")  # cel shading 60/40 das peças brancas (doc 13)
OURO = "#D4A63A"
CASA_CLARA = "#F5F2EB"
CASA_ESCURA = "#A8A49E"

# O ícone adaptável tem 108 unidades; o launcher mostra só o miolo de 72 e recorta (círculo,
# gota...). O rosto fica no centro e o chapéu dentro do círculo (topo em y = 28, com folga, porque alguns launchers recortam além do miolo); a base
# sobra para baixo e some no recorte redondo, que é o que menos importa para reconhecer o peão.
POSICAO = (56.0, 92.0)
ESCALA = 0.44


def oval(cx, cy, rx, ry):
    """Elipse como caminho, porque o VectorDrawable só desenha `pathData`."""
    return f"M{cx - rx},{cy} a{rx},{ry} 0 1,0 {2 * rx},0 a{rx},{ry} 0 1,0 {-2 * rx},0Z"


def formas():
    """As formas do peão bruxo, de trás para a frente: (caminho, preenchimento, traço, espessura).

    Preenchimento `("corpo", x0, x1)` é o sombreado 60/40 da peça na largura [x0, x1].
    """
    f = []
    corpo = lambda x0, x1: ("corpo", x0, x1)  # noqa: E731
    # Base (`base(34)` no pecas.js)
    f.append(("M-34,0 Q-36,-14 -24,-18 L24,-18 Q36,-14 34,0 Q0,9 -34,0Z", corpo(-35, 35), TINTA, 3))
    f.append(("M-28,-9 Q0,-3 28,-9", None, TINTA, 2))
    # Corpo
    f.append(("M-20,-18 Q-14,-42 -11,-54 L11,-54 Q14,-42 20,-18Z", corpo(-20, 20), TINTA, 3))
    # Braços para cima (pose "acima": comemorando)
    for sx in (-1, 1):
        f.append((f"M{sx * 16},-40 Q{sx * 28},-38 {sx * 34},-56", None, TINTA, 2.6))
        f.append((oval(sx * 34, -56, 5, 5), CLARO, TINTA, 2.2))
    # Gola e cabeça
    f.append((oval(0, -56, 17, 5), corpo(-17, 17), TINTA, 3))
    f.append((oval(0, -79, 24, 24), corpo(-24, 24), TINTA, 3))
    # Rosto simpático, olhando para cima e para a direita (olhar 0.3, -0.2)
    for sx in (-1, 1):
        ex, y, r = sx * 9, -82, 7.5
        px, py = ex + 0.3 * r * 0.42, y - 0.2 * r * 0.42
        f.append((oval(ex, y, r, r), CLARO, TINTA, 2.2))
        f.append((oval(px, py, r * 0.43, r * 0.43), TINTA, None, 0))
        f.append((oval(px - r * 0.15, py - r * 0.17, r * 0.13, r * 0.13), "#FFFFFF", None, 0))
    f.append(("M-8,-69 Q0,-61 8,-69", None, TINTA, 2.6))
    # Chapéu de bruxo da skin Bruxaria: aba, cone com a ponta caída e faixa dourada
    f.append((oval(0, -103, 29, 5), corpo(-29, 29), TINTA, 2.6))
    f.append(
        (
            "M-15,-105 Q-8,-122 2,-136 Q9,-145 19,-137 Q10,-132 10,-118 L15,-105 Q0,-101 -15,-105Z",
            corpo(-15, 19),
            TINTA,
            2.6,
        )
    )
    f.append(("M-14,-108 Q0,-104 14,-108 L13,-113 Q0,-110 -13,-113Z", OURO, TINTA, 1.8))
    return f


def num(v):
    return f"{v:g}"


def vetor(corpo_xml):
    return (
        '<?xml version="1.0" encoding="utf-8"?>\n'
        "<!-- Gerado por docs/visual/icone/gerar_icone.py; não edite à mão. -->\n"
        '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
        '    android:width="108dp"\n    android:height="108dp"\n'
        '    android:viewportWidth="108"\n    android:viewportHeight="108">\n'
        f"{corpo_xml}</vector>\n"
    )


def caminho_xml(d, preenchimento, traco, espessura, monocromatico=False):
    attrs = [f'android:pathData="{d}"']
    if monocromatico:
        # Ícone temático (Android 13+): o sistema pinta tudo de uma cor. Só o traço e as pupilas,
        # que é o que lê como "peão com rosto"; preencher as formas apagaria o rosto.
        if traco:
            return path_xml(d, traco="#FFFFFFFF", espessura=espessura)
        if preenchimento == TINTA:
            return path_xml(d, preenchimento="#FFFFFFFF")
        return ""
    if isinstance(preenchimento, tuple):
        _, x0, x1 = preenchimento
        corte = x0 + (x1 - x0) * 0.6
        # Sombreado 60/40 com corte seco: a cor clara inteira e a sombra num grupo recortado à
        # direita do corte. Não é gradiente porque, com o preenchimento em <aapt:attr>, o
        # launcher deixou de desenhar o traço (visto no emulador).
        return (
            path_xml(d, preenchimento=BRANCA[0])
            + f'        <group>\n            <clip-path android:pathData="M{num(corte)},-300h300v600h-300z" />\n'
            + path_xml(d, preenchimento=BRANCA[1], recuo=12)
            + "        </group>\n"
            + path_xml(d, traco=traco, espessura=espessura)
        )
    return path_xml(d, preenchimento=preenchimento, traco=traco, espessura=espessura)


def path_xml(d, preenchimento=None, traco=None, espessura=0, recuo=8):
    attrs = [f'android:pathData="{d}"']
    if preenchimento:
        attrs.append(f'android:fillColor="{preenchimento}"')
    if traco:
        attrs += [
            f'android:strokeColor="{traco}"',
            f'android:strokeWidth="{num(espessura)}"',
            'android:strokeLineCap="round"',
            'android:strokeLineJoin="round"',
        ]
    espaco = " " * recuo
    return espaco + "<path\n" + "".join(f"{espaco}    {a}\n" for a in attrs).rstrip("\n") + " />\n"


def frente(monocromatico=False):
    x, y = POSICAO
    corpo = "".join(caminho_xml(*forma, monocromatico=monocromatico) for forma in formas())
    grupo = (
        f'    <group android:translateX="{num(x)}" android:translateY="{num(y)}"'
        f' android:scaleX="{num(ESCALA)}" android:scaleY="{num(ESCALA)}">\n{corpo}    </group>\n'
    )
    return vetor(grupo)


def fundo():
    # Um canto de tabuleiro 2×2, com as casas do wireframe
    return vetor(
        f'    <path android:pathData="M0,0h108v108h-108z" android:fillColor="{CASA_CLARA}" />\n'
        f'    <path android:pathData="M0,0h54v54h-54z M54,54h54v54h-54z" android:fillColor="{CASA_ESCURA}" />\n'
    )


def svg_play():
    """O ícone de 512 px da ficha da Play: o quadro inteiro, sem recorte (a Play arredonda)."""
    defs, corpo = [], []
    for i, (d, preenchimento, traco, espessura) in enumerate(formas()):
        if isinstance(preenchimento, tuple):
            _, x0, x1 = preenchimento
            defs.append(
                f'<linearGradient id="g{i}" gradientUnits="userSpaceOnUse" x1="{x0}" x2="{x1}" y1="0" y2="0">'
                f'<stop offset="0" stop-color="{BRANCA[0]}"/><stop offset=".6" stop-color="{BRANCA[0]}"/>'
                f'<stop offset=".6" stop-color="{BRANCA[1]}"/><stop offset="1" stop-color="{BRANCA[1]}"/>'
                "</linearGradient>"
            )
            fill = f"url(#g{i})"
        else:
            fill = preenchimento or "none"
        traco_attr = (
            f' stroke="{traco}" stroke-width="{espessura}" stroke-linecap="round" stroke-linejoin="round"'
            if traco
            else ""
        )
        corpo.append(f'<path d="{d}" fill="{fill}"{traco_attr}/>')
    x, y = POSICAO
    # Na Play o ícone aparece inteiro: o miolo de 72 do quadro de 108 vira o quadro todo
    return (
        '<svg xmlns="http://www.w3.org/2000/svg" width="512" height="512" viewBox="18 18 72 72">'
        f"<defs>{''.join(defs)}</defs>"
        f'<rect width="108" height="108" fill="{CASA_CLARA}"/>'
        f'<path d="M0,0h54v54h-54z M54,54h54v54h-54z" fill="{CASA_ESCURA}"/>'
        f'<g transform="translate({x},{y}) scale({ESCALA})">{"".join(corpo)}</g></svg>\n'
    )


def main():
    DRAWABLE.mkdir(parents=True, exist_ok=True)
    arquivos = {
        DRAWABLE / "ic_launcher_fundo.xml": fundo(),
        DRAWABLE / "ic_launcher_frente.xml": frente(),
        DRAWABLE / "ic_launcher_monocromatico.xml": frente(monocromatico=True),
        SAIDA_DOCS / "icone-play.svg": svg_play(),
    }
    for caminho, texto in arquivos.items():
        caminho.write_text(texto, encoding="utf-8", newline="\n")
        print(caminho.relative_to(RAIZ))


if __name__ == "__main__":
    main()
