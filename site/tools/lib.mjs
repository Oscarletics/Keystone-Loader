// Shared helpers: icons, layout, small components. No dependencies.
import hljs from 'highlight.js/lib/core';
import bash from 'highlight.js/lib/languages/bash';
import java from 'highlight.js/lib/languages/java';
import python from 'highlight.js/lib/languages/python';
import json from 'highlight.js/lib/languages/json';
import ini from 'highlight.js/lib/languages/ini';
import groovy from 'highlight.js/lib/languages/groovy';
import yaml from 'highlight.js/lib/languages/yaml';
import xml from 'highlight.js/lib/languages/xml';
for (const [n, m] of Object.entries({ bash, java, python, json, ini, groovy, yaml, xml })) hljs.registerLanguage(n, m);
export const hl = (code, lang) => (lang && hljs.getLanguage(lang)) ? hljs.highlight(code, { language: lang, ignoreIllegals: true }).value : esc(code);

export const REPO = 'https://github.com/Oscarletics/Keystone-Loader';
export const RELEASES = REPO + '/releases';
export const TAG = REPO + '/releases/tag/v0.1.0-alpha.1';
export const ASSET = REPO + '/releases/download/v0.1.0-alpha.1';
export const SITE = 'https://oscarletics.github.io/keystone';
// Source files that docs link to are read from this ref. The API update (Stages 1–6) and its examples exist only on the
// branch until the merge to main; change this to 'main' once that merge has happened.
export const SRC_REF = 'batch/api-expansion';
export const BRANCH = REPO + '/tree/' + SRC_REF;
export const BUILD = { version: 'v0.1.0-alpha.1', date: '29 Nov 2026' };

const P = {
  layers: '<path d="m12.83 2.18a2 2 0 0 0-1.66 0L2.6 6.08a1 1 0 0 0 0 1.83l8.58 3.91a2 2 0 0 0 1.66 0l8.58-3.9a1 1 0 0 0 0-1.83Z"/><path d="m22 17.65-9.17 4.16a2 2 0 0 1-1.66 0L2 17.65"/><path d="m22 12.65-9.17 4.16a2 2 0 0 1-1.66 0L2 12.65"/>',
  blocks: '<rect width="7" height="7" x="14" y="3" rx="1"/><path d="M10 21V8a1 1 0 0 0-1-1H4a1 1 0 0 0-1 1v12a1 1 0 0 0 1 1h12a1 1 0 0 0 1-1v-5a1 1 0 0 0-1-1H3"/>',
  terminal: '<polyline points="4 17 10 11 4 5"/><line x1="12" x2="20" y1="19" y2="19"/>',
  download: '<path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"/><polyline points="7 10 12 15 17 10"/><line x1="12" x2="12" y1="15" y2="3"/>',
  shield: '<path d="M20 13c0 5-3.5 7.5-7.66 8.95a1 1 0 0 1-.67-.01C7.5 20.5 4 18 4 13V6a1 1 0 0 1 1-1c2 0 4.5-1.2 6.24-2.72a1.17 1.17 0 0 1 1.52 0C14.51 3.81 17 5 19 5a1 1 0 0 1 1 1z"/><path d="m9 12 2 2 4-4"/>',
  wrench: '<path d="M14.7 6.3a1 1 0 0 0 0 1.4l1.6 1.6a1 1 0 0 0 1.4 0l3.77-3.77a6 6 0 0 1-7.94 7.94l-6.91 6.91a2.12 2.12 0 0 1-3-3l6.91-6.91a6 6 0 0 1 7.94-7.94l-3.76 3.76z"/>',
  box: '<path d="M21 8a2 2 0 0 0-1-1.73l-7-4a2 2 0 0 0-2 0l-7 4A2 2 0 0 0 3 8v8a2 2 0 0 0 1 1.73l7 4a2 2 0 0 0 2 0l7-4A2 2 0 0 0 21 16Z"/><path d="m3.3 7 8.7 5 8.7-5"/><path d="M12 22V12"/>',
  arrow: '<path d="M5 12h14"/><path d="m12 5 7 7-7 7"/>',
  github: '<path d="M15 22v-4a4.8 4.8 0 0 0-1-3.5c3 0 6-2 6-5.5.08-1.25-.27-2.48-1-3.5.28-1.15.28-2.35 0-3.5 0 0-1 0-3 1.5-2.64-.5-5.36-.5-8 0C6 2 5 2 5 2c-.3 1.15-.3 2.35 0 3.5A5.403 5.403 0 0 0 4 9c0 3.5 3 5.5 6 5.5-.39.49-.68 1.05-.85 1.65-.17.6-.22 1.23-.15 1.85v4"/><path d="M9 18c-4.51 2-5-2-7-2"/>',
  copy: '<rect width="14" height="14" x="8" y="8" rx="2" ry="2"/><path d="M4 16c-1.1 0-2-.9-2-2V4c0-1.1.9-2 2-2h10c1.1 0 2 .9 2 2"/>',
  check: '<path d="M20 6 9 17l-5-5"/>',
  lock: '<rect width="18" height="11" x="3" y="11" rx="2" ry="2"/><path d="M7 11V7a5 5 0 0 1 10 0v4"/>',
  alert: '<path d="m21.73 18-8-14a2 2 0 0 0-3.48 0l-8 14A2 2 0 0 0 4 21h16a2 2 0 0 0 1.73-3"/><path d="M12 9v4"/><path d="M12 17h.01"/>',
  info: '<circle cx="12" cy="12" r="10"/><path d="M12 16v-4"/><path d="M12 8h.01"/>',
  book: '<path d="M4 19.5v-15A2.5 2.5 0 0 1 6.5 2H19a1 1 0 0 1 1 1v18a1 1 0 0 1-1 1H6.5a1 1 0 0 1 0-5H20"/>',
  route: '<circle cx="6" cy="19" r="3"/><path d="M9 19h8.5a3.5 3.5 0 0 0 0-7h-11a3.5 3.5 0 0 1 0-7H15"/><circle cx="18" cy="5" r="3"/>',
  sliders: '<line x1="21" x2="14" y1="4" y2="4"/><line x1="10" x2="3" y1="4" y2="4"/><line x1="21" x2="12" y1="12" y2="12"/><line x1="8" x2="3" y1="12" y2="12"/><line x1="21" x2="16" y1="20" y2="20"/><line x1="12" x2="3" y1="20" y2="20"/><line x1="14" x2="14" y1="2" y2="6"/><line x1="8" x2="8" y1="10" y2="14"/><line x1="16" x2="16" y1="18" y2="22"/>',
  sparkles: '<path d="m12 3-1.912 5.813a2 2 0 0 1-1.275 1.275L3 12l5.813 1.912a2 2 0 0 1 1.275 1.275L12 21l1.912-5.813a2 2 0 0 1 1.275-1.275L21 12l-5.813-1.912a2 2 0 0 1-1.275-1.275L12 3Z"/>',
  chart: '<line x1="18" x2="18" y1="20" y2="10"/><line x1="12" x2="12" y1="20" y2="4"/><line x1="6" x2="6" y1="20" y2="14"/>',
  search: '<circle cx="11" cy="11" r="8"/><path d="m21 21-4.3-4.3"/>',
  puzzle: '<path d="M19.439 7.85c-.049.322.059.648.289.878l1.568 1.568c.47.47.706 1.087.706 1.704s-.235 1.233-.706 1.704l-1.611 1.611a.98.98 0 0 1-.837.276c-.47-.07-.802-.48-.968-.925a2.501 2.501 0 1 0-3.214 3.214c.446.166.855.497.925.968a.979.979 0 0 1-.276.837l-1.61 1.61a2.404 2.404 0 0 1-1.705.707 2.402 2.402 0 0 1-1.704-.706l-1.568-1.568a1.026 1.026 0 0 0-.877-.29c-.493.074-.84.504-1.02.968a2.5 2.5 0 1 1-3.237-3.237c.464-.18.894-.527.967-1.02a1.026 1.026 0 0 0-.289-.877l-1.568-1.568A2.402 2.402 0 0 1 1.998 12c0-.617.236-1.234.706-1.704L4.23 8.77c.24-.24.581-.353.917-.303.515.077.877.528 1.073 1.01a2.5 2.5 0 1 0 3.259-3.259c-.482-.196-.933-.558-1.01-1.073-.05-.336.062-.676.303-.917l1.525-1.525A2.402 2.402 0 0 1 12 1.998c.617 0 1.234.236 1.704.706l1.568 1.568c.23.23.556.338.877.29.493-.074.84-.504 1.02-.968a2.5 2.5 0 1 1 3.237 3.237c-.464.18-.894.527-.967 1.02Z"/>',
  gitbranch: '<line x1="6" x2="6" y1="3" y2="15"/><circle cx="18" cy="6" r="3"/><circle cx="6" cy="18" r="3"/><path d="M18 9a9 9 0 0 1-9 9"/>',
  monitor: '<rect width="20" height="14" x="2" y="3" rx="2"/><line x1="8" x2="16" y1="21" y2="21"/><line x1="12" x2="12" y1="17" y2="21"/>',
  server: '<rect width="20" height="8" x="2" y="2" rx="2"/><rect width="20" height="8" x="2" y="14" rx="2"/><line x1="6" x2="6.01" y1="6" y2="6"/><line x1="6" x2="6.01" y1="18" y2="18"/>',
  heart: '<path d="M19 14c1.49-1.46 3-3.21 3-5.5A5.5 5.5 0 0 0 16.5 3c-1.76 0-3 .5-4.5 2-1.5-1.5-2.74-2-4.5-2A5.5 5.5 0 0 0 2 8.5c0 2.3 1.5 4.05 3 5.5l7 7Z"/>',
  scale: '<path d="m16 16 3-8 3 8c-.87.65-1.92 1-3 1s-2.13-.35-3-1Z"/><path d="m2 16 3-8 3 8c-.87.65-1.92 1-3 1s-2.13-.35-3-1Z"/><path d="M7 21h10"/><path d="M12 3v18"/><path d="M3 7h2c2 0 5-1 7-2 2 1 5 2 7 2h2"/>',
  file: '<path d="M15 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V7Z"/><path d="M14 2v4a2 2 0 0 0 2 2h4"/>',
  refresh: '<path d="M3 12a9 9 0 0 1 9-9 9.75 9.75 0 0 1 6.74 2.74L21 8"/><path d="M21 3v5h-5"/><path d="M21 12a9 9 0 0 1-9 9 9.75 9.75 0 0 1-6.74-2.74L3 16"/><path d="M8 16H3v5"/>',
  cpu: '<rect width="16" height="16" x="4" y="4" rx="2"/><rect width="6" height="6" x="9" y="9" rx="1"/><path d="M15 2v2M15 20v2M2 15h2M2 9h2M20 15h2M20 9h2M9 2v2M9 20v2"/>',
  sun: '<circle cx="12" cy="12" r="4"/><path d="M12 2v2M12 20v2M4.93 4.93l1.41 1.41M17.66 17.66l1.41 1.41M2 12h2M20 12h2M6.34 17.66l-1.41 1.41M19.07 4.93l-1.41 1.41"/>',
  moon: '<path d="M12 3a6 6 0 0 0 9 9 9 9 0 1 1-9-9Z"/>',
};
export const icon = (n, cls = '') => `<svg class="i ${cls}" viewBox="0 0 24 24" aria-hidden="true" focusable="false">${P[n]}</svg>`;

export const brandWordmark = (root = '') => `<span class="brand-mark wordmark" aria-hidden="true"><img class="brand-img light" src="${root}assets/brand/keystone-wordmark.svg" width="107" height="32" alt=""><img class="brand-img dark" src="${root}assets/brand/keystone-wordmark-dark.svg" width="107" height="32" alt=""></span>`;
export const brandSymbol = (root = '') => `<span class="brand-mark symbol" aria-hidden="true"><img class="brand-img light" src="${root}assets/brand/keystone-symbol.svg" width="30" height="30" alt=""><img class="brand-img dark" src="${root}assets/brand/keystone-symbol-dark.svg" width="30" height="30" alt=""></span>`;

export const esc = s => String(s).replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');

const NAV = [
  ['index.html', 'Home', 'home'], ['features.html', 'Features', 'features'], ['downloads.html', 'Downloads', 'downloads'],
  ['docs/index.html', 'Docs', 'docs'], ['roadmap.html', 'Roadmap', 'roadmap'], ['about.html', 'About', 'about'],
];

export function layout({ title, desc, root = '', active = '', body, cls = '', path = '' }) {
  const nav = NAV.map(([h, l, k]) => `<a href="${root}${h}"${k === active ? ' aria-current="page"' : ''}>${l}</a>`).join('');
  const pageUrl = path ? `${SITE}/${path}` : SITE;
  const ogImage = `${SITE}/assets/brand/og-image.png`;
  return `<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<title>${esc(title)}</title>
<meta name="description" content="${esc(desc)}">
<meta name="theme-color" content="#0b0d11" id="theme-color">
<link rel="canonical" href="${esc(pageUrl)}">
<link rel="icon" href="${root}assets/brand/favicon.ico" sizes="any">
<link rel="icon" href="${root}assets/brand/favicon.svg" type="image/svg+xml">
<link rel="apple-touch-icon" href="${root}assets/brand/apple-touch-icon.png">
<meta property="og:type" content="website">
<meta property="og:site_name" content="Keystone">
<meta property="og:title" content="${esc(title)}">
<meta property="og:description" content="${esc(desc)}">
<meta property="og:url" content="${esc(pageUrl)}">
<meta property="og:image" content="${esc(ogImage)}">
<meta name="twitter:card" content="summary_large_image">
<meta name="twitter:title" content="${esc(title)}">
<meta name="twitter:description" content="${esc(desc)}">
<meta name="twitter:image" content="${esc(ogImage)}">
<script>(function(){try{var t=localStorage.getItem('ks-theme');if(t!=='light'&&t!=='dark')t=matchMedia('(prefers-color-scheme: light)').matches?'light':'dark';document.documentElement.setAttribute('data-theme',t);document.documentElement.style.colorScheme=t;var m=document.getElementById('theme-color')||document.querySelector('meta[name="theme-color"]');if(m)m.setAttribute('content',t==='light'?'#faf6f1':'#0b0d11');}catch(e){document.documentElement.setAttribute('data-theme','dark');}document.documentElement.classList.add('js');})();</script>
<link rel="stylesheet" href="${root}assets/css/site.css">
</head>
<body class="${cls}">
<a class="skip" href="#main">Skip to content</a>
<header class="nav">
  <div class="wrap">
    <a class="brand" href="${root}index.html" aria-label="Keystone Loader, home">${brandWordmark(root)}<small>alpha</small></a>
    <nav class="nav-links" aria-label="Main">${nav}</nav>
    <div class="nav-end">
      <button class="search-btn" type="button" data-search aria-label="Search the docs"><svg class="i" viewBox="0 0 24 24" aria-hidden="true">${P.search}</svg><span>Search</span><kbd>Ctrl K</kbd></button>
      <button class="theme-btn" type="button" data-theme-toggle aria-label="Switch to light theme" title="Switch theme">${icon('sun', 'sun')} ${icon('moon', 'moon')}<span class="visually-hidden">Toggle colour theme</span></button>
      <a class="pill-gh" href="${REPO}" rel="noopener">${icon('github')}<span>GitHub</span></a>
    </div>
  </div>
</header>
<main id="main">
${body}
</main>
<footer>
  <div class="wrap">
    <div class="foot">
      <div>
        <a class="brand" href="${root}index.html">${brandSymbol(root)}<span>Keystone</span></a>
        <p>A Minecraft mod loader written from scratch. Native mods run unchanged on every supported version; many Fabric, NeoForge and Forge mods load in a compatibility mode.</p>
      </div>
      <div><h4>Project</h4><ul>
        <li><a href="${root}features.html">Features</a></li><li><a href="${root}downloads.html">Downloads</a></li>
        <li><a href="${root}roadmap.html">Roadmap</a></li><li><a href="${root}about.html">About</a></li></ul></div>
      <div><h4>Docs</h4><ul>
        <li><a href="${root}docs/players.html">Player guide</a></li><li><a href="${root}docs/first-mod.html">Your first mod</a></li>
        <li><a href="${root}docs/api.html">Keystone API</a></li><li><a href="${root}docs/compat.html">Compatibility</a></li>
        <li><a href="${root}docs/faq.html">FAQ &amp; troubleshooting</a></li></ul></div>
      <div><h4>Source</h4><ul>
        <li><a href="${REPO}" rel="noopener">Repository</a></li>
        <li><a href="${RELEASES}" rel="noopener">Releases</a></li>
        <li><a href="${REPO}/blob/main/LICENSE" rel="noopener">LGPL-3.0 licence</a></li></ul></div>
    </div>
    <div class="legal">
      <p>Keystone is licensed under the GNU LGPL v3.0. Developed by Oscar (Oscarletics) with Grok Bot. Minecraft is not affiliated with this project; Keystone never redistributes Minecraft code, mappings or third-party mods.</p>
      <p>Content from the Keystone repository docs (${BUILD.version}, ${BUILD.date})</p>
    </div>
  </div>
</footer>
<div class="search-modal" id="search" hidden role="dialog" aria-modal="true" aria-label="Search the docs">
  <div class="search-box">
    <div class="search-input">${icon('search')}<input id="q" type="search" placeholder="Search the docs: install, Sodium, Python, config…" autocomplete="off" spellcheck="false" aria-label="Search query"><kbd>Esc</kbd></div>
    <div class="search-results" id="results" aria-live="polite"></div>
  </div>
</div>
<script>window.KS_ROOT=${JSON.stringify(root)}</script>
<script src="${root}assets/js/search-index.js" defer></script>
<script src="${root}assets/js/site.js" defer></script>
</body>
</html>`;
}

export const badge = (kind, text) => `<span class="status ${kind}">${text}</span>`;
export const callout = (kind, html) => `<div class="callout ${kind === 'info' ? 'info' : ''}">${icon(kind === 'info' ? 'info' : 'alert')}<p>${html}</p></div>`;
export const codeBlock = (lang, code, label) => `<div class="code"><div class="code-head"><div class="dots"><i></i><i></i><i></i><span>${esc(label || lang)}</span></div><button class="copy" type="button" aria-label="Copy code">${icon('copy')}<span>Copy</span></button></div><pre><code class="hljs language-${lang}">${hl(code, lang)}</code></pre></div>`;
export const head = (kicker, title, sub, center = false, ice = false) => `<div class="head reveal ${center ? 'center' : ''}"><span class="kicker ${ice ? 'ice' : ''}">${kicker}</span><h2 class="title">${title}</h2>${sub ? `<p class="sub">${sub}</p>` : ''}</div>`;
export const pageHead = (kicker, title, sub) => `<section class="phead"><div class="hero-bg"><div class="grid-px"></div></div><div class="wrap"><span class="kicker">${kicker}</span><h1>${title}</h1><p>${sub}</p></div></section>`;
