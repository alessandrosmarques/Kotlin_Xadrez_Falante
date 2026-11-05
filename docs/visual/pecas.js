// Desenho compartilhado das peças do XadrezBruxo (estilo do wireframe aprovado).
// Usado por wireframe-tabuleiro.html e wireframe-partida.html.

const TINTA = '#2A2420';
const FONTE = "'Segoe Print','Comic Sans MS',cursive";

// Semente fixa para variar olhares sem mudar a cada render.
let semente = 42;
function rnd() { semente |= 0; semente = semente + 0x6D2B79F5 | 0; let t = Math.imul(semente ^ semente >>> 15, 1 | semente); t = t + Math.imul(t ^ t >>> 7, 61 | t) ^ t; return ((t ^ t >>> 14) >>> 0) / 4294967296; }

const LADO = {
  b: { grad: 'url(#gB)', pal: '#CDB996', crina: '#B9A27D' },
  p: { grad: 'url(#gP)', pal: '#5E564F', crina: '#3F3934' },
};
const tr = `stroke="${TINTA}" stroke-width="3" stroke-linejoin="round" stroke-linecap="round"`;

function rosto(o, lado) {
  const { y, dx = 10, r = 8, olhar = [0, 0], sobr = null, boca = 'sorriso', bocaY = 15, bigode = false, cilios = false, palpebra = false } = o;
  let s = '';
  for (const sx of [-1, 1]) {
    const ex = sx * dx;
    s += `<circle cx="${ex}" cy="${y}" r="${r}" fill="#FBF8F1" stroke="${TINTA}" stroke-width="2.2"/>`;
    s += `<circle cx="${ex + olhar[0] * r * 0.42}" cy="${y + olhar[1] * r * 0.42}" r="${r * 0.43}" fill="${TINTA}"/>`;
    s += `<circle cx="${ex + olhar[0] * r * 0.42 - r * 0.15}" cy="${y + olhar[1] * r * 0.42 - r * 0.17}" r="${r * 0.13}" fill="#fff"/>`;
    if (palpebra) s += `<path d="M${ex - r - 0.5},${y + 1} A${r + 0.5},${r + 0.5} 0 0 1 ${ex + r + 0.5},${y + 1} Z" fill="${LADO[lado].pal}" ${tr} stroke-width="2.2"/>`;
    if (sobr === 'bravo') s += `<path d="M${ex + sx * r * 1.1},${y - r - 8} L${ex - sx * r * 0.7},${y - r - 1}" ${tr} stroke-width="3.2" fill="none"/>`;
    if (sobr === 'preocupado') s += `<path d="M${ex + sx * r * 1.1},${y - r - 2} Q${ex},${y - r - 7} ${ex - sx * r * 0.8},${y - r - 10}" ${tr} stroke-width="2.8" fill="none"/>`;
    if (sobr === 'neutro') s += `<path d="M${ex - r},${y - r - 5} Q${ex},${y - r - 9} ${ex + r},${y - r - 5}" ${tr} stroke-width="2.6" fill="none"/>`;
    if (cilios) s += `<path d="M${ex + sx * r * 0.6},${y - r * 0.8} l${sx * 5},-6 M${ex + sx * r * 0.95},${y - r * 0.3} l${sx * 6},-3" ${tr} stroke-width="2" fill="none"/>`;
  }
  const my = y + bocaY;
  const bocas = {
    sorriso: `<path d="M-8,${my} Q0,${my + 8} 8,${my}" ${tr} stroke-width="2.6" fill="none"/>`,
    reto: `<path d="M-6,${my + 1} L6,${my}" ${tr} stroke-width="2.6" fill="none"/>`,
    o: `<ellipse cx="0" cy="${my + 2}" rx="3.5" ry="4.5" fill="${TINTA}"/>`,
    dentes: `<path d="M-11,${my - 1} Q0,${my + 12} 11,${my - 1} Z" fill="#FBF8F1" ${tr} stroke-width="2.4"/><path d="M-10,${my + 1} L10,${my + 1} M-4,${my - 1} L-4,${my + 6} M3,${my - 1} L3,${my + 6}" ${tr} stroke-width="1.6" fill="none"/>`,
    careta: `<path d="M-9,${my + 2} L-4,${my - 2} L0,${my + 2} L4,${my - 2} L9,${my + 2}" ${tr} stroke-width="2.4" fill="none"/>`,
    torto: `<path d="M-7,${my + 2} Q2,${my + 5} 9,${my - 3}" ${tr} stroke-width="2.6" fill="none"/>`,
    triste: `<path d="M-7,${my + 4} Q0,${my - 3} 7,${my + 4}" ${tr} stroke-width="2.6" fill="none"/>`,
  };
  if (bigode) s += `<path d="M0,${y + 11} C-5,${y + 6} -15,${y + 7} -19,${y + 15} C-13,${y + 12} -6,${y + 15} 0,${y + 13} C6,${y + 15} 13,${y + 12} 19,${y + 15} C15,${y + 7} 5,${y + 6} 0,${y + 11}Z" fill="#F4F0E8" ${tr} stroke-width="2.2"/>`;
  s += bocas[boca];
  return s;
}

function bracos(y, w, pose = 'baixo') {
  let s = '';
  for (const sx of [-1, 1]) {
    const fim = pose === 'acima' ? [sx * (w + 18), y - 16] : pose === 'cintura' ? [sx * (w + 3), y + 16] : [sx * (w + 15), y + 20];
    const ctrl = pose === 'cintura' ? [sx * (w + 20), y + 4] : [sx * (w + 12), y + 2];
    s += `<path d="M${sx * w},${y} Q${ctrl[0]},${ctrl[1]} ${fim[0]},${fim[1]}" ${tr} stroke-width="2.6" fill="none"/>`;
    s += `<circle cx="${fim[0]}" cy="${fim[1]}" r="5" fill="#FBF8F1" ${tr} stroke-width="2.2"/>`;
  }
  return s;
}

const base = w => `<path d="M${-w},0 Q${-w - 2},-14 ${-w + 10},-18 L${w - 10},-18 Q${w + 2},-14 ${w},0 Q0,9 ${-w},0Z" fill="FILL" ${tr}/><path d="M${-w + 6},-9 Q0,-3 ${w - 6},-9" ${tr} stroke-width="2" fill="none"/>`;

function peca(tipo, lado, o) {
  const fill = LADO[lado].grad;
  let s = '';
  if (tipo === 'P') {
    s += base(34);
    s += `<path d="M-20,-18 Q-14,-42 -11,-54 L11,-54 Q14,-42 20,-18Z" fill="FILL" ${tr}/>`;
    s += bracos(-40, 16, o.pose);
    s += `<ellipse cx="0" cy="-56" rx="17" ry="5" fill="FILL" ${tr}/>`;
    s += `<circle cx="0" cy="-79" r="24" fill="FILL" ${tr}/>`;
    s += rosto({ y: -82, dx: 9, r: 7.5, bocaY: 13, ...o }, lado);
    if (o.suor) s += `<path d="M22,-96 Q18,-88 22,-85 Q26,-88 22,-96Z" fill="#CFE6F2" ${tr} stroke-width="1.8"/>`;
  } else if (tipo === 'T') {
    s += base(38);
    s += `<path d="M-24,-18 L-20,-84 L20,-84 L24,-18Z" fill="FILL" ${tr}/>`;
    s += `<path d="M-14,-32 L-5,-32 M6,-26 L15,-26 M-8,-42 L2,-42" ${tr} stroke-width="1.6" fill="none"/>`;
    s += bracos(-44, 21, o.pose);
    s += `<path d="M-28,-84 L-28,-114 L-17,-114 L-17,-104 L-6,-104 L-6,-114 L6,-114 L6,-104 L17,-104 L17,-114 L28,-114 L28,-84Z" fill="FILL" ${tr}/>`;
    s += rosto({ y: -66, dx: 10, r: 8, bocaY: 15, ...o }, lado);
  } else if (tipo === 'B') {
    s += base(36);
    s += `<path d="M-21,-18 Q-14,-50 -10,-66 L10,-66 Q14,-50 21,-18Z" fill="FILL" ${tr}/>`;
    s += bracos(-42, 15, o.pose);
    s += `<ellipse cx="0" cy="-68" rx="16" ry="5" fill="FILL" ${tr}/>`;
    s += `<path d="M0,-134 C26,-114 28,-88 17,-72 L-17,-72 C-28,-88 -26,-114 0,-134Z" fill="FILL" ${tr}/>`;
    s += `<path d="M10,-120 L-1,-104" ${tr} stroke-width="2.6" fill="none"/>`;
    s += `<circle cx="0" cy="-139" r="5" fill="FILL" ${tr} stroke-width="2.4"/>`;
    s += rosto({ y: -94, dx: 8, r: 7, bocaY: 12, ...o }, lado);
  } else if (tipo === 'C') {
    s += base(36);
    s += `<path d="M-24,-18 C-26,-50 -30,-70 -14,-96 C-4,-110 10,-118 22,-112 C30,-106 40,-90 46,-78 C50,-70 44,-63 36,-65 C28,-67 22,-70 16,-66 C10,-58 18,-40 26,-18Z" fill="FILL" ${tr}/>`;
    s += `<path d="M-14,-96 L-26,-92 L-19,-86 L-30,-78 L-22,-74 L-32,-62 L-24,-58 L-31,-44 L-25,-36" fill="${LADO[lado].crina}" ${tr} stroke-width="2.4"/>`;
    s += `<path d="M-4,-106 L1,-128 L11,-111" fill="FILL" ${tr} stroke-width="2.6"/>`;
    s += `<circle cx="16" cy="-95" r="8" fill="#FBF8F1" stroke="${TINTA}" stroke-width="2.2"/>`;
    s += `<circle cx="${18 + (o.olhar?.[0] || 0) * 3}" cy="${-95 + (o.olhar?.[1] || 0) * 3}" r="3.6" fill="${TINTA}"/>`;
    if (o.palpebra) s += `<path d="M7.5,-94 A8.5,8.5 0 0 1 24.5,-94 Z" fill="${LADO[lado].pal}" ${tr} stroke-width="2.2"/>`;
    s += `<path d="M6,${o.sobr === 'bravo' ? -110 : -106} L27,${o.sobr === 'bravo' ? -103 : -108}" ${tr} stroke-width="3" fill="none"/>`;
    s += `<ellipse cx="40" cy="-75" rx="2" ry="3" fill="${TINTA}"/>`;
    s += `<path d="M28,-67 Q35,-62 43,-67" ${tr} stroke-width="2.4" fill="none"/>`;
  } else if (tipo === 'D') {
    s += base(40);
    s += `<path d="M-24,-18 C-18,-60 -14,-88 -12,-98 L12,-98 C14,-88 18,-60 24,-18Z" fill="FILL" ${tr}/>`;
    s += bracos(-60, 16, o.pose);
    s += `<ellipse cx="0" cy="-100" rx="18" ry="5" fill="FILL" ${tr}/>`;
    s += `<circle cx="0" cy="-121" r="22" fill="FILL" ${tr}/>`;
    s += `<path d="M-20,-136 L-26,-162 L-13,-149 L-7,-168 L0,-152 L7,-168 L13,-149 L26,-162 L20,-136Z" fill="FILL" ${tr}/>`;
    for (const [x, y] of [[-26, -162], [-7, -168], [7, -168], [26, -162]]) s += `<circle cx="${x}" cy="${y - 3}" r="4" fill="FILL" ${tr} stroke-width="2.2"/>`;
    s += rosto({ y: -123, dx: 9, r: 8, bocaY: 13, cilios: true, ...o }, lado);
  } else if (tipo === 'R') {
    s += base(42);
    s += `<path d="M-26,-18 C-20,-62 -15,-92 -13,-104 L13,-104 C15,-92 20,-62 26,-18Z" fill="FILL" ${tr}/>`;
    s += bracos(-66, 17, o.pose);
    s += `<ellipse cx="0" cy="-106" rx="19" ry="5" fill="FILL" ${tr}/>`;
    s += `<circle cx="0" cy="-128" r="23" fill="FILL" ${tr}/>`;
    s += `<path d="M-19,-122 Q-22,-96 0,-90 Q22,-96 19,-122 Q0,-112 -19,-122Z" fill="#F4F0E8" ${tr} stroke-width="2.4"/>`;
    s += `<path d="M-22,-144 L-25,-168 L-12,-157 L0,-172 L12,-157 L25,-168 L22,-144Z" fill="FILL" ${tr}/>`;
    s += `<path d="M0,-172 L0,-189 M-7,-182 L7,-182" ${tr} stroke-width="3.2" fill="none"/>`;
    s += rosto({ y: -133, dx: 9, r: 8, bocaY: 17, bigode: true, ...o }, lado);
  }
  return s.replaceAll('FILL', fill);
}

// Gradientes das peças e filtros de traço tremido e papel.
const DEFS = `<defs>
  <linearGradient id="gB" x1="0" x2="1"><stop offset="0" stop-color="#E3D3B8"/><stop offset=".6" stop-color="#E3D3B8"/><stop offset=".6" stop-color="#C8B391"/><stop offset="1" stop-color="#C8B391"/></linearGradient>
  <linearGradient id="gP" x1="0" x2="1"><stop offset="0" stop-color="#7A7068"/><stop offset=".6" stop-color="#7A7068"/><stop offset=".6" stop-color="#5C544D"/><stop offset="1" stop-color="#5C544D"/></linearGradient>
  <filter id="tremido" x="-10%" y="-10%" width="120%" height="120%"><feTurbulence type="fractalNoise" baseFrequency="0.035" numOctaves="2" seed="7" result="n"/><feDisplacementMap in="SourceGraphic" in2="n" scale="3.5" xChannelSelector="R" yChannelSelector="G"/></filter>
  <filter id="papel" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency="0.85" numOctaves="3" seed="3"/><feColorMatrix type="matrix" values="0 0 0 0 0.35  0 0 0 0 0.3  0 0 0 0 0.25  0.22 0 0 0 0"/></filter>
  <filter id="manchas" x="0" y="0" width="100%" height="100%"><feTurbulence type="fractalNoise" baseFrequency="0.006" numOctaves="3" seed="11"/><feColorMatrix type="matrix" values="0 0 0 0 0.55  0 0 0 0 0.5  0 0 0 0 0.4  0.16 0 0 0 0"/></filter>
</defs>`;
