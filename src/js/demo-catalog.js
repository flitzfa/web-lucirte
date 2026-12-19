// ============================================================
// demo-catalog.js — Catálogo de ejemplo para modo demostración
// Lucirte · Perfumes & Maquillaje
//
// Se activa automáticamente cuando no hay credenciales de Firebase
// configuradas en .env (hasFirebaseConfig === false).
// ============================================================

function svgDataUri(inner, bg = '#F7ECEA') {
  const svg =
    `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 600 600" width="600" height="600">` +
    `<rect width="600" height="600" fill="${bg}"/>` +
    inner +
    `</svg>`;
  return `data:image/svg+xml;charset=utf-8,${encodeURIComponent(svg)}`;
}

// 1. Lattafa Yara Eau de Parfum 100 ml — frasco rosado satinado
const yaraSvg = svgDataUri(
  '<defs>' +
    '<linearGradient id="yr-body" x1="0" y1="0" x2="1" y2="1">' +
      '<stop offset="0%" stop-color="#E7BAC2"/>' +
      '<stop offset="55%" stop-color="#D495A2"/>' +
      '<stop offset="100%" stop-color="#A84A5E"/>' +
    '</linearGradient>' +
    '<linearGradient id="yr-gold" x1="0" y1="0" x2="1" y2="0">' +
      '<stop offset="0%" stop-color="#B8926A"/>' +
      '<stop offset="50%" stop-color="#E3C7A3"/>' +
      '<stop offset="100%" stop-color="#9A7652"/>' +
    '</linearGradient>' +
  '</defs>' +
  '<ellipse cx="300" cy="498" rx="108" ry="18" fill="#1C1518" opacity="0.08"/>' +
  '<rect x="248" y="108" width="104" height="72" rx="10" fill="url(#yr-gold)"/>' +
  '<rect x="260" y="180" width="80" height="24" fill="#B8926A"/>' +
  '<rect x="200" y="204" width="200" height="284" rx="46" fill="url(#yr-body)"/>' +
  '<rect x="200" y="274" width="200" height="10" fill="url(#yr-gold)" opacity="0.9"/>' +
  '<rect x="200" y="422" width="200" height="10" fill="url(#yr-gold)" opacity="0.9"/>' +
  '<rect x="234" y="308" width="132" height="86" rx="10" fill="#FDF9F8" opacity="0.94"/>' +
  '<text x="300" y="346" text-anchor="middle" font-family="Georgia, serif" font-size="22" font-weight="600" letter-spacing="4" fill="#1C1518">YARA</text>' +
  '<text x="300" y="372" text-anchor="middle" font-family="sans-serif" font-size="11" letter-spacing="2" fill="#62535A">EAU DE PARFUM</text>' +
  '<rect x="220" y="220" width="18" height="238" rx="9" fill="#FFFFFF" opacity="0.28"/>',
  '#F7ECEA'
);

const yaraDetailSvg = svgDataUri(
  '<circle cx="300" cy="300" r="190" fill="#FDF9F8"/>' +
  '<circle cx="300" cy="300" r="142" fill="none" stroke="#B8926A" stroke-width="1.5" opacity="0.65"/>' +
  '<text x="300" y="252" text-anchor="middle" font-family="sans-serif" font-size="13" letter-spacing="3" fill="#A84A5E">NOTAS OLFATIVAS</text>' +
  '<text x="300" y="298" text-anchor="middle" font-family="Georgia, serif" font-size="28" fill="#1C1518">Vainilla · Orquídea</text>' +
  '<text x="300" y="336" text-anchor="middle" font-family="Georgia, serif" font-size="24" fill="#62535A">Heliotropo · Almizcle</text>' +
  '<text x="300" y="388" text-anchor="middle" font-family="sans-serif" font-size="12" letter-spacing="2" fill="#B8926A">100 ML · LARGA DURACIÓN</text>',
  '#F7ECEA'
);

// 2. Afnan 9PM Eau de Parfum 100 ml — frasco oscuro elegante
const afnanSvg = svgDataUri(
  '<defs>' +
    '<linearGradient id="af-body" x1="0" y1="0" x2="1" y2="1">' +
      '<stop offset="0%" stop-color="#35282E"/>' +
      '<stop offset="55%" stop-color="#1C1518"/>' +
      '<stop offset="100%" stop-color="#120D0F"/>' +
    '</linearGradient>' +
    '<linearGradient id="af-cap" x1="0" y1="0" x2="1" y2="0">' +
      '<stop offset="0%" stop-color="#8A6D4E"/>' +
      '<stop offset="50%" stop-color="#D4B590"/>' +
      '<stop offset="100%" stop-color="#765B3F"/>' +
    '</linearGradient>' +
  '</defs>' +
  '<ellipse cx="300" cy="498" rx="116" ry="18" fill="#1C1518" opacity="0.14"/>' +
  '<rect x="262" y="106" width="76" height="84" rx="12" fill="url(#af-cap)"/>' +
  '<rect x="272" y="190" width="56" height="18" fill="#1C1518"/>' +
  '<rect x="190" y="208" width="220" height="280" rx="28" fill="url(#af-body)"/>' +
  '<rect x="206" y="224" width="188" height="248" rx="20" fill="none" stroke="#B8926A" stroke-width="1.5" opacity="0.5"/>' +
  '<text x="300" y="346" text-anchor="middle" font-family="Georgia, serif" font-size="60" font-weight="600" letter-spacing="3" fill="#FDF9F8">9PM</text>' +
  '<line x1="256" y1="366" x2="344" y2="366" stroke="#B8926A" stroke-width="1.5"/>' +
  '<text x="300" y="394" text-anchor="middle" font-family="sans-serif" font-size="12" letter-spacing="3" fill="#E3C7A3">AFNAN · 100 ML</text>' +
  '<rect x="210" y="236" width="14" height="222" rx="7" fill="#FFFFFF" opacity="0.1"/>',
  '#EFE4E1'
);

// 3. Meryam Eau de Parfum 100 ml — frasco crema y borravino
const meryamSvg = svgDataUri(
  '<defs>' +
    '<linearGradient id="mr-body" x1="0" y1="0" x2="0" y2="1">' +
      '<stop offset="0%" stop-color="#C86D7E"/>' +
      '<stop offset="100%" stop-color="#7F2E41"/>' +
    '</linearGradient>' +
  '</defs>' +
  '<ellipse cx="300" cy="498" rx="102" ry="16" fill="#1C1518" opacity="0.09"/>' +
  '<circle cx="300" cy="140" r="36" fill="#B8926A"/>' +
  '<circle cx="288" cy="128" r="10" fill="#F0DFCA" opacity="0.55"/>' +
  '<rect x="274" y="172" width="52" height="32" fill="#1C1518"/>' +
  '<path d="M210 204 L390 204 L408 456 Q408 486 378 486 L222 486 Q192 486 192 456 Z" fill="url(#mr-body)"/>' +
  '<rect x="234" y="294" width="132" height="106" rx="8" fill="#FDF9F8"/>' +
  '<rect x="242" y="302" width="116" height="90" rx="4" fill="none" stroke="#B8926A" stroke-width="1"/>' +
  '<text x="300" y="346" text-anchor="middle" font-family="Georgia, serif" font-size="22" font-weight="600" letter-spacing="2" fill="#1C1518">Meryam</text>' +
  '<text x="300" y="374" text-anchor="middle" font-family="sans-serif" font-size="10" letter-spacing="2" fill="#A84A5E">EAU DE PARFUM</text>' +
  '<path d="M220 220 L236 220 L224 468 L210 468 Z" fill="#FFFFFF" opacity="0.22"/>',
  '#F7ECEA'
);

// 4. Body Mist Island Bliss 250 ml — botella estilizada translúcida
const bodyMistSvg = svgDataUri(
  '<defs>' +
    '<linearGradient id="bm-body" x1="0" y1="0" x2="1" y2="1">' +
      '<stop offset="0%" stop-color="#F2D7CE"/>' +
      '<stop offset="50%" stop-color="#DDA699"/>' +
      '<stop offset="100%" stop-color="#B8926A"/>' +
    '</linearGradient>' +
  '</defs>' +
  '<ellipse cx="300" cy="510" rx="86" ry="15" fill="#1C1518" opacity="0.08"/>' +
  '<rect x="268" y="88" width="64" height="68" rx="6" fill="#FDF9F8" stroke="#B8926A" stroke-width="1.5"/>' +
  '<rect x="276" y="156" width="48" height="22" fill="#B8926A"/>' +
  '<rect x="224" y="178" width="152" height="320" rx="34" fill="url(#bm-body)"/>' +
  '<rect x="242" y="268" width="116" height="148" rx="8" fill="#FDF9F8" opacity="0.93"/>' +
  '<text x="300" y="318" text-anchor="middle" font-family="Georgia, serif" font-size="22" font-weight="600" fill="#1C1518">Island</text>' +
  '<text x="300" y="346" text-anchor="middle" font-family="Georgia, serif" font-size="22" font-weight="600" fill="#A84A5E">Bliss</text>' +
  '<line x1="274" y1="364" x2="326" y2="364" stroke="#B8926A" stroke-width="1"/>' +
  '<text x="300" y="390" text-anchor="middle" font-family="sans-serif" font-size="10" letter-spacing="2" fill="#62535A">BODY MIST · 250 ML</text>' +
  '<rect x="240" y="198" width="14" height="278" rx="7" fill="#FFFFFF" opacity="0.26"/>',
  '#FDF9F8'
);

// 5. Labial Mate Terciopelo — generador por tono
function lipstickSvg(shadeHex, label, bg = '#F7ECEA') {
  return svgDataUri(
    '<ellipse cx="300" cy="508" rx="84" ry="14" fill="#1C1518" opacity="0.09"/>' +
    // Tubo inferior negro mate
    '<rect x="246" y="316" width="108" height="184" rx="10" fill="#1C1518"/>' +
    // Aro dorado
    '<rect x="246" y="278" width="108" height="38" fill="#B8926A"/>' +
    '<rect x="246" y="294" width="108" height="4" fill="#E3C7A3" opacity="0.7"/>' +
    // Barra labial biselada
    `<path d="M262 278 L262 156 Q262 114 338 148 L338 278 Z" fill="${shadeHex}"/>` +
    `<ellipse cx="300" cy="144" rx="38" ry="14" transform="rotate(24 300 144)" fill="${shadeHex}" stroke="#FFFFFF" stroke-opacity="0.28" stroke-width="2"/>` +
    '<rect x="272" y="168" width="10" height="96" rx="5" fill="#FFFFFF" opacity="0.2"/>' +
    `<text x="300" y="424" text-anchor="middle" font-family="Georgia, serif" font-size="16" letter-spacing="3" fill="#B8926A">LUCIRTE</text>` +
    `<text x="300" y="452" text-anchor="middle" font-family="sans-serif" font-size="11" letter-spacing="2" fill="#FDF9F8">${label}</text>`,
    bg
  );
}

// 6. Lip Gloss Hyaluron Tint — tubo translúcido con aplicador
function glossSvg(tintHex, label, bg = '#FDF9F8') {
  return svgDataUri(
    '<ellipse cx="300" cy="508" rx="76" ry="14" fill="#1C1518" opacity="0.08"/>' +
    '<rect x="266" y="128" width="68" height="118" rx="10" fill="#1C1518"/>' +
    '<rect x="266" y="232" width="68" height="14" fill="#B8926A"/>' +
    `<rect x="258" y="246" width="84" height="248" rx="18" fill="${tintHex}" stroke="#1C1518" stroke-opacity="0.1" stroke-width="2"/>` +
    '<rect x="270" y="264" width="14" height="212" rx="7" fill="#FFFFFF" opacity="0.38"/>' +
    '<rect x="270" y="346" width="60" height="62" rx="6" fill="#FDF9F8" opacity="0.82"/>' +
    '<text x="300" y="374" text-anchor="middle" font-family="Georgia, serif" font-size="14" font-weight="600" fill="#1C1518">GLOSS</text>' +
    `<text x="300" y="394" text-anchor="middle" font-family="sans-serif" font-size="9" letter-spacing="1.5" fill="#62535A">${label}</text>`,
    bg
  );
}

// 7. Máscara de Pestañas Volumen — tubo y cepillo
const mascaraSvg = svgDataUri(
  '<ellipse cx="300" cy="508" rx="106" ry="14" fill="#1C1518" opacity="0.08"/>' +
  // Tubo principal
  '<g transform="rotate(-12 245 310)">' +
    '<rect x="210" y="140" width="70" height="330" rx="22" fill="#1C1518"/>' +
    '<rect x="210" y="220" width="70" height="8" fill="#B8926A"/>' +
    '<rect x="222" y="160" width="10" height="290" rx="5" fill="#FFFFFF" opacity="0.12"/>' +
    '<text x="245" y="365" text-anchor="middle" font-family="Georgia, serif" font-size="18" letter-spacing="3" fill="#B8926A" transform="rotate(-90 245 365)">VOLUMEN</text>' +
  '</g>' +
  // Cepillo aplicador
  '<g transform="rotate(14 365 290)">' +
    '<rect x="342" y="128" width="46" height="128" rx="12" fill="#A84A5E"/>' +
    '<rect x="360" y="256" width="10" height="148" fill="#1C1518"/>' +
    '<g stroke="#1C1518" stroke-width="5" stroke-linecap="round">' +
      '<line x1="344" y1="398" x2="386" y2="398"/>' +
      '<line x1="340" y1="412" x2="390" y2="412"/>' +
      '<line x1="338" y1="426" x2="392" y2="426"/>' +
      '<line x1="338" y1="440" x2="392" y2="440"/>' +
      '<line x1="342" y1="454" x2="388" y2="454"/>' +
      '<line x1="348" y1="468" x2="382" y2="468"/>' +
    '</g>' +
  '</g>',
  '#F7ECEA'
);

// 8. Combo Regalo Fragancia + Labial
const comboSvg = svgDataUri(
  '<ellipse cx="300" cy="500" rx="164" ry="20" fill="#1C1518" opacity="0.09"/>' +
  // Caja regalo detrás
  '<rect x="148" y="294" width="304" height="196" rx="14" fill="#FDF9F8" stroke="#B8926A" stroke-width="2"/>' +
  '<rect x="288" y="294" width="24" height="196" fill="#A84A5E" opacity="0.88"/>' +
  '<rect x="148" y="380" width="304" height="22" fill="#A84A5E" opacity="0.88"/>' +
  // Perfume a la izquierda
  '<g transform="translate(-54 -28) scale(0.86)">' +
    '<rect x="248" y="128" width="84" height="58" rx="8" fill="#B8926A"/>' +
    '<rect x="210" y="186" width="160" height="218" rx="34" fill="#D495A2"/>' +
    '<rect x="234" y="256" width="112" height="72" rx="8" fill="#FDF9F8"/>' +
    '<text x="290" y="298" text-anchor="middle" font-family="Georgia, serif" font-size="18" font-weight="600" fill="#1C1518">YARA</text>' +
  '</g>' +
  // Labial a la derecha
  '<g transform="translate(154 20) scale(0.76)">' +
    '<rect x="246" y="280" width="88" height="150" rx="8" fill="#1C1518"/>' +
    '<rect x="246" y="250" width="88" height="30" fill="#B8926A"/>' +
    '<path d="M258 250 L258 156 Q258 122 322 148 L322 250 Z" fill="#A84A5E"/>' +
  '</g>' +
  '<text x="300" y="458" text-anchor="middle" font-family="Georgia, serif" font-size="19" font-weight="600" letter-spacing="2" fill="#1C1518">COMBO REGALO</text>',
  '#EFE4E1'
);

export const DEMO_CATEGORIES = [
  { id: 'demo-cat-perfumes', name: 'Perfumes' },
  { id: 'demo-cat-body-mist', name: 'Body Mist' },
  { id: 'demo-cat-maquillaje', name: 'Maquillaje' },
  { id: 'demo-cat-labiales', name: 'Labiales' },
  { id: 'demo-cat-combos', name: 'Combos' },
];

export const DEMO_PRODUCTS = [
  {
    id: 'demo-lattafa-yara',
    name: 'Lattafa Yara Eau de Parfum 100 ml',
    category: 'Perfumes',
    price: 28500,
    sku: 'LUC-001',
    description:
      'Fragancia árabe dulce y aterciopelada con notas de orquídea, vainilla, heliotropo y almizcle suave. Ideal para todos los días y excelente fijación.',
    variants: ['Único'],
    image: yaraSvg,
    images: [yaraSvg, yaraDetailSvg],
    createdAt: Date.UTC(2026, 2, 20, 14),
  },
  {
    id: 'demo-afnan-9pm',
    name: 'Afnan 9PM Eau de Parfum 100 ml',
    category: 'Perfumes',
    price: 36900,
    sku: 'LUC-002',
    description:
      'Aroma intenso y envolvente con salida frutal especiada, corazón dulce y fondo de ámbar y vainilla. Un clásico nocturno de gran proyección.',
    variants: ['Único'],
    image: afnanSvg,
    images: [afnanSvg],
    createdAt: Date.UTC(2026, 2, 19, 12),
  },
  {
    id: 'demo-meryam-edp',
    name: 'Meryam Eau de Parfum 100 ml',
    category: 'Perfumes',
    price: 24500,
    sku: 'LUC-003',
    description:
      'Perfume femenino floral y cálido, delicado desde la salida y persistente en piel. Presentación ideal para regalar o sumar a tu tocador.',
    variants: ['Único'],
    image: meryamSvg,
    images: [meryamSvg],
    createdAt: Date.UTC(2026, 2, 18, 10),
  },
  {
    id: 'demo-body-mist-island-bliss',
    name: 'Body Mist Island Bliss 250 ml',
    category: 'Body Mist',
    price: 11800,
    sku: 'LUC-004',
    description:
      'Bruma corporal fresca y luminosa para reaplicar durante el día. Deja la piel suavemente perfumada con un toque tropical y delicado.',
    variants: ['Único'],
    image: bodyMistSvg,
    images: [bodyMistSvg],
    createdAt: Date.UTC(2026, 2, 17, 16),
  },
  {
    id: 'demo-labial-mate-terciopelo',
    name: 'Labial Mate Terciopelo',
    category: 'Labiales',
    price: 8900,
    sku: 'LUC-005',
    description:
      'Textura cremosa que seca en acabado mate suave sin resecar los labios. Alta pigmentación desde la primera pasada.',
    variants: ['Rojo Rubí', 'Nude Rosa', 'Borravino'],
    image: lipstickSvg('#A82A3B', 'ROJO RUBÍ'),
    variantImages: {
      'Rojo Rubí': lipstickSvg('#A82A3B', 'ROJO RUBÍ'),
      'Nude Rosa': lipstickSvg('#C68B8E', 'NUDE ROSA'),
      Borravino: lipstickSvg('#6C2235', 'BORRAVINO'),
    },
    createdAt: Date.UTC(2026, 2, 16, 11),
  },
  {
    id: 'demo-lip-gloss-hyaluron',
    name: 'Lip Gloss Hyaluron Tint',
    category: 'Labiales',
    price: 7500,
    sku: 'LUC-006',
    description:
      'Brillo labial hidratante efecto espejo con color translúcido y sensación liviana. Suma volumen natural al instante.',
    variants: ['Rosa Suave', 'Durazno', 'Berry'],
    image: glossSvg('#E8A6B2', 'ROSA SUAVE'),
    variantImages: {
      'Rosa Suave': glossSvg('#E8A6B2', 'ROSA SUAVE'),
      Durazno: glossSvg('#EAB79D', 'DURAZNO'),
      Berry: glossSvg('#B85D78', 'BERRY'),
    },
    createdAt: Date.UTC(2026, 2, 15, 15),
  },
  {
    id: 'demo-mascara-volumen',
    name: 'Máscara de Pestañas Volumen',
    category: 'Maquillaje',
    price: 9400,
    sku: 'LUC-007',
    description:
      'Cepillo cónico de precisión que separa, alarga y aporta volumen intenso desde la raíz sin dejar grumos.',
    variants: ['Negro Intenso'],
    image: mascaraSvg,
    images: [mascaraSvg],
    createdAt: Date.UTC(2026, 2, 14, 9),
  },
  {
    id: 'demo-combo-regalo',
    name: 'Combo Regalo Fragancia + Labial',
    category: 'Combos',
    price: 34900,
    sku: 'LUC-008',
    description:
      'Presentación lista para obsequiar que combina una fragancia árabe de 100 ml y un labial mate terciopelo a elección.',
    variants: ['Yara + Rojo Rubí', 'Yara + Nude Rosa'],
    image: comboSvg,
    images: [comboSvg, yaraSvg, lipstickSvg('#A82A3B', 'ROJO RUBÍ')],
    createdAt: Date.UTC(2026, 2, 13, 18),
  },
];
