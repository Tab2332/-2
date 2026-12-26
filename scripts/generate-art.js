/**
 * 生成电脑展示插画 SVG（frontend/public/images/pc-01.svg ~ pc-12.svg）
 * 运行：node scripts/generate-art.js
 */
const fs = require('fs');
const path = require('path');

const OUT = path.join(__dirname, '..', 'frontend', 'public', 'images');
fs.mkdirSync(OUT, { recursive: true });

const themes = [
  { id: 1, kind: 'laptop', variant: 'clean', c1: '#E7EEFB', c2: '#F8FAFE', accent: '#1F49F2', accent2: '#6E8CFF', dark: '#1B2433', base: ['#F7F9FC', '#C4CCD8'], screen: ['#2749F5', '#152C9E'] },
  { id: 2, kind: 'laptop', variant: 'clean', c1: '#E6F5F3', c2: '#F7FCFB', accent: '#12A594', accent2: '#6AD9CC', dark: '#1D2528', base: ['#F4F6F8', '#C2C9D1'], screen: ['#16B8A6', '#0B6B74'] },
  { id: 3, kind: 'laptop', variant: 'design', c1: '#EFEAFB', c2: '#FAF8FE', accent: '#7658F5', accent2: '#F2A65A', dark: '#1C1A26', base: ['#3B3F4A', '#20232C'], screen: ['#8B6CFF', '#3A2A9E'] },
  { id: 4, kind: 'laptop', variant: 'game', c1: '#E8ECF8', c2: '#F7F8FC', accent: '#1F49F2', accent2: '#FFD23F', dark: '#14171E', base: ['#39414F', '#191D26'], screen: ['#1B2A6B', '#080C1C'] },
  { id: 5, kind: 'laptop', variant: 'game', c1: '#FBECE8', c2: '#FFF9F7', accent: '#F2543D', accent2: '#FFC24B', dark: '#1A1618', base: ['#3A3538', '#1B181B'], screen: ['#4A1620', '#12060B'] },
  { id: 6, kind: 'laptop', variant: 'game', c1: '#E7F5EC', c2: '#F7FCF8', accent: '#12A150', accent2: '#B9F26B', dark: '#141B17', base: ['#353D38', '#171D19'], screen: ['#0F3B2A', '#05130D'] },
  { id: 7, kind: 'laptop', variant: 'design', c1: '#EAEEF8', c2: '#F9FAFD', accent: '#4F6FF5', accent2: '#FF8A5B', dark: '#1B1F2A', base: ['#454B57', '#22262F'], screen: ['#5B7CFA', '#1F2E86'] },
  { id: 8, kind: 'laptop', variant: 'clean', c1: '#E4F2F9', c2: '#F6FBFD', accent: '#168FCC', accent2: '#6FD0F2', dark: '#1A232B', base: ['#F2F5F8', '#BFC8D2'], screen: ['#2AA7DD', '#0F4E7C'] },
  { id: 9, kind: 'laptop', variant: 'design', c1: '#FAF1DE', c2: '#FEFBF3', accent: '#E3A008', accent2: '#F26D4F', dark: '#1E1B16', base: ['#3C3831', '#1E1B17'], screen: ['#F2B233', '#8A4B0A'] },
  { id: 10, kind: 'mini', variant: 'mini', c1: '#E9EDF4', c2: '#F9FAFC', accent: '#1F49F2', accent2: '#FFD23F', dark: '#1B2029', base: ['#E9EDF2', '#B8C0CC'], screen: ['#4B5568', '#1B2029'] },
  { id: 11, kind: 'tower', variant: 'tower', c1: '#E7EBF8', c2: '#F8F9FD', accent: '#1F49F2', accent2: '#F2543D', dark: '#14171E', base: ['#343C4A', '#171B23'], screen: ['#1F49F2', '#FFD23F'] },
  { id: 12, kind: 'laptop', variant: 'clean', c1: '#F1EBFB', c2: '#FBF9FE', accent: '#8B5CF6', accent2: '#F2A65A', dark: '#1D1A26', base: ['#EEF0F5', '#C3C8D4'], screen: ['#9D74FF', '#4B2CA8'] }
];

function laptop(t, p) {
  const a = t.accent, a2 = t.accent2;
  let screenContent = '';
  if (t.variant === 'clean') {
    screenContent = `
      <circle cx="412" cy="112" r="70" fill="url(#glow${p})" opacity=".85"/>
      <circle cx="230" cy="214" r="58" fill="#fff" opacity=".16"/>
      <rect x="226" y="112" width="122" height="72" rx="9" fill="#fff" opacity=".92"/>
      <rect x="238" y="124" width="46" height="7" rx="3.5" fill="${a}"/>
      <rect x="238" y="139" width="86" height="5" rx="2.5" fill="#C9D2E3"/>
      <rect x="238" y="151" width="66" height="5" rx="2.5" fill="#DCE3F0"/>
      <rect x="238" y="164" width="34" height="10" rx="5" fill="${a2}"/>
      <rect x="360" y="168" width="68" height="40" rx="8" fill="#fff" opacity=".2"/>`;
  } else if (t.variant === 'design') {
    screenContent = `
      <circle cx="248" cy="128" r="26" fill="${a2}"/>
      <circle cx="282" cy="128" r="26" fill="#fff" opacity=".55"/>
      <rect x="318" y="102" width="104" height="52" rx="8" fill="#fff" opacity=".92"/>
      <path d="M330 138 C 350 112, 372 150, 408 122" stroke="${a}" stroke-width="4" fill="none" stroke-linecap="round"/>
      <circle cx="330" cy="138" r="4.5" fill="${a}"/><circle cx="408" cy="122" r="4.5" fill="${a}"/>
      <rect x="226" y="172" width="78" height="50" rx="8" fill="#fff" opacity=".2"/>
      <path d="M240 206 l 16 -16 l 14 12 l 20 -22" stroke="#fff" stroke-width="3.5" fill="none" stroke-linecap="round" stroke-linejoin="round"/>
      <rect x="320" y="172" width="102" height="12" rx="6" fill="#fff" opacity=".4"/>
      <rect x="320" y="192" width="74" height="12" rx="6" fill="#fff" opacity=".28"/>
      <rect x="320" y="212" width="88" height="12" rx="6" fill="#fff" opacity=".2"/>`;
  } else if (t.variant === 'game') {
    screenContent = `
      <rect x="198" y="88" width="244" height="158" fill="url(#scr${p})"/>
      <circle cx="356" cy="152" r="76" fill="${a}" opacity=".55" filter="url(#soft${p})"/>
      <circle cx="356" cy="152" r="44" fill="none" stroke="#fff" stroke-width="3" opacity=".7"/>
      <circle cx="356" cy="152" r="24" fill="${a2}" opacity=".95"/>
      <path d="M198 246 L 330 150 L 376 150 L 244 246 Z" fill="#fff" opacity=".10"/>
      <path d="M252 246 L 384 150 L 402 150 L 270 246 Z" fill="${a2}" opacity=".85"/>
      <rect x="214" y="102" width="62" height="22" rx="6" fill="#000" opacity=".42"/>
      <text x="224" y="117" font-family="Arial, sans-serif" font-size="11" font-weight="700" fill="#fff" letter-spacing="1">240Hz</text>
      <rect x="366" y="214" width="60" height="18" rx="9" fill="${a2}"/>
      <text x="378" y="227" font-family="Arial, sans-serif" font-size="10" font-weight="700" fill="#12161C">RTX INSIDE</text>`;
  }
  return `
  <ellipse cx="320" cy="372" rx="212" ry="20" fill="#0E1420" opacity=".14"/>
  <rect x="186" y="74" width="268" height="190" rx="16" fill="${t.dark}"/>
  <rect x="196" y="84" width="248" height="164" rx="9" fill="url(#scr${p})"/>
  ${t.variant === 'game' ? '' : `<rect x="196" y="84" width="248" height="164" rx="9" fill="url(#scr${p})"/>`}
  <g clip-path="url(#clip${p})">${screenContent}</g>
  <circle cx="320" cy="80" r="2.6" fill="#4A5466"/>
  <path d="M 320 262 L 320 282" stroke="#0E1420" stroke-opacity=".0" />
  <path d="M 164 280 L 476 280 L 516 326 Q 522 338 508 338 L 132 338 Q 118 338 124 326 Z" fill="url(#base${p})"/>
  <path d="M 164 280 L 476 280 L 482 288 L 158 288 Z" fill="#000" opacity=".22"/>
  <rect x="284" y="282" width="72" height="7" rx="3.5" fill="#000" opacity=".16"/>
  <rect x="264" y="312" width="112" height="12" rx="6" fill="#000" opacity=".10"/>
  <path d="M 152 322 L 488 322" stroke="#fff" stroke-opacity=".28" stroke-width="1.5"/>
  ${t.variant === 'game' ? `<circle cx="160" cy="334" r="4" fill="${a}"/><circle cx="174" cy="334" r="4" fill="${a2}"/>` : ''}`;
}

function mini(t, p) {
  const a = t.accent, a2 = t.accent2;
  return `
  <ellipse cx="320" cy="366" rx="176" ry="18" fill="#0E1420" opacity=".14"/>
  <rect x="222" y="166" width="196" height="168" rx="26" fill="url(#base${p})"/>
  <rect x="222" y="166" width="196" height="168" rx="26" fill="none" stroke="#fff" stroke-opacity=".6" stroke-width="2"/>
  <rect x="240" y="184" width="160" height="132" rx="18" fill="#fff" opacity=".28"/>
  <circle cx="320" cy="250" r="36" fill="${t.dark}" opacity=".9"/>
  <circle cx="320" cy="250" r="22" fill="none" stroke="${a2}" stroke-width="4" opacity=".9"/>
  <circle cx="320" cy="250" r="8" fill="${a2}"/>
  <circle cx="404" cy="312" r="4" fill="${a}"/>
  <rect x="262" y="334" width="14" height="10" rx="3" fill="#7C8696"/>
  <rect x="284" y="334" width="14" height="10" rx="3" fill="#7C8696"/>
  <rect x="306" y="334" width="14" height="10" rx="3" fill="#7C8696"/>
  <rect x="328" y="334" width="14" height="10" rx="3" fill="#7C8696"/>
  <!-- keyboard & mouse silhouette -->
  <rect x="150" y="376" width="180" height="26" rx="11" fill="#fff" opacity=".72"/>
  <rect x="160" y="383" width="160" height="12" rx="5" fill="#C9D1DD" opacity=".7"/>
  <ellipse cx="410" cy="390" rx="30" ry="20" fill="#fff" opacity=".72"/>
  <path d="M 410 374 L 410 390" stroke="#C9D1DD" stroke-width="2"/>
  <rect x="434" y="122" width="104" height="26" rx="13" fill="${a2}"/>
  <text x="450" y="139" font-family="Arial, sans-serif" font-size="11" font-weight="700" fill="#12161C" letter-spacing=".6">M4 · 静音小巧</text>`;
}

function tower(t, p) {
  const a = t.accent, a2 = t.accent2;
  const fan = (cx, cy, r, col, col2) => `
    <circle cx="${cx}" cy="${cy}" r="${r}" fill="#0C1018" stroke="${col}" stroke-width="3"/>
    <circle cx="${cx}" cy="${cy}" r="${r - 7}" fill="none" stroke="${col2}" stroke-width="2" opacity=".8"/>
    ${[0, 60, 120, 180, 240, 300].map(deg => `<path d="M ${cx} ${cy} Q ${cx + Math.cos((deg) * Math.PI / 180) * r * 0.5} ${cy + Math.sin((deg) * Math.PI / 180) * r * 0.5} ${cx + Math.cos((deg + 35) * Math.PI / 180) * (r - 8)} ${cy + Math.sin((deg + 35) * Math.PI / 180) * (r - 8)}" stroke="${col}" stroke-width="2.4" fill="none" opacity=".65" stroke-linecap="round"/>`).join('')}
    <circle cx="${cx}" cy="${cy}" r="5" fill="${col2}"/>`;
  return `
  <ellipse cx="320" cy="408" rx="170" ry="18" fill="#0E1420" opacity=".16"/>
  <rect x="228" y="58" width="184" height="336" rx="18" fill="url(#base${p})"/>
  <rect x="244" y="78" width="96" height="290" rx="10" fill="#0B0F17" opacity=".92"/>
  <rect x="244" y="78" width="96" height="290" rx="10" fill="url(#scr${p})" opacity=".16"/>
  <circle cx="292" cy="150" r="46" fill="${a}" opacity=".16" filter="url(#soft${p})"/>
  ${fan(292, 142, 34, a, a2)}
  ${fan(292, 224, 34, a2, a)}
  ${fan(292, 306, 34, '#7DE2D1', a)}
  <rect x="356" y="82" width="40" height="8" rx="4" fill="#fff" opacity=".18"/>
  <rect x="356" y="100" width="40" height="8" rx="4" fill="#fff" opacity=".12"/>
  <rect x="356" y="118" width="40" height="8" rx="4" fill="#fff" opacity=".12"/>
  <circle cx="376" cy="366" r="11" fill="none" stroke="${a2}" stroke-width="3"/>
  <circle cx="376" cy="366" r="3.5" fill="${a2}"/>
  <rect x="242" y="394" width="34" height="12" rx="4" fill="#0E1420" opacity=".6"/>
  <rect x="364" y="394" width="34" height="12" rx="4" fill="#0E1420" opacity=".6"/>
  <rect x="432" y="110" width="118" height="26" rx="13" fill="${a2}"/>
  <text x="448" y="127" font-family="Arial, sans-serif" font-size="11" font-weight="700" fill="#fff" letter-spacing=".6">RTX 4070 SUPER</text>`;
}

for (const t of themes) {
  const p = t.id;
  let body;
  let clip = '';
  if (t.kind === 'laptop') {
    clip = `<clipPath id="clip${p}"><rect x="196" y="84" width="248" height="164" rx="9"/></clipPath>`;
    body = laptop(t, p);
  } else if (t.kind === 'mini') {
    body = mini(t, p);
  } else {
    body = tower(t, p);
  }
  const svg = `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 640 480" role="img" aria-label="电脑展示图 ${p}">
  <defs>
    <linearGradient id="bg${p}" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="${t.c1}"/><stop offset="1" stop-color="${t.c2}"/></linearGradient>
    <linearGradient id="scr${p}" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="${t.screen[0]}"/><stop offset="1" stop-color="${t.screen[1]}"/></linearGradient>
    <linearGradient id="base${p}" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="${t.base[0]}"/><stop offset="1" stop-color="${t.base[1]}"/></linearGradient>
    <radialGradient id="glow${p}" cx=".5" cy=".5" r=".5"><stop offset="0" stop-color="${t.accent2}" stop-opacity=".95"/><stop offset="1" stop-color="${t.accent}" stop-opacity="0"/></radialGradient>
    <pattern id="grid${p}" width="32" height="32" patternUnits="userSpaceOnUse"><path d="M32 0H0V32" fill="none" stroke="#0E1420" stroke-opacity=".045" stroke-width="1"/></pattern>
    <filter id="soft${p}" x="-60%" y="-60%" width="220%" height="220%"><feGaussianBlur stdDeviation="16"/></filter>
    ${clip}
  </defs>
  <rect width="640" height="480" fill="url(#bg${p})"/>
  <rect width="640" height="480" fill="url(#grid${p})"/>
  <circle cx="548" cy="86" r="104" fill="${t.accent}" opacity=".10"/>
  <circle cx="86" cy="408" r="84" fill="${t.accent2}" opacity=".14"/>
  <circle cx="566" cy="418" r="26" fill="none" stroke="${t.accent}" stroke-width="2" opacity=".25" stroke-dasharray="4 7"/>
  <g transform="translate(26,26)">
    <rect width="116" height="28" rx="14" fill="#12161C" opacity=".9"/>
    <circle cx="16" cy="14" r="4" fill="${t.accent2}"/>
    <text x="27" y="18.5" font-family="Arial, Helvetica, sans-serif" font-size="10.5" font-weight="700" fill="#FFFFFF" letter-spacing="1.3">GEEK RENT</text>
  </g>
  <text x="612" y="45" text-anchor="end" font-family="Arial, Helvetica, sans-serif" font-size="13" font-weight="700" fill="${t.dark}" opacity=".45" letter-spacing="1.5">NO.${String(p).padStart(2, '0')}</text>
  ${body}
</svg>
`;
  fs.writeFileSync(path.join(OUT, `pc-${String(p).padStart(2, '0')}.svg`), svg, 'utf8');
}
console.log('Generated', themes.length, 'SVG illustrations in', OUT);
