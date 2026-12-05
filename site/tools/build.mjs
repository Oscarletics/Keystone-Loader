// Builds the static site into ../ (one level up). Usage: npm install && node build.mjs
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { PAGES, GROUPS, renderMarkdown, docPage, searchEntries } from './docs.mjs';
import { layout } from './lib.mjs';
import { home } from './pages-home.mjs';
import { features } from './pages-features.mjs';
import { downloads } from './pages-downloads.mjs';
import { roadmap } from './pages-roadmap.mjs';
import { about, configurationHtml, faqHtml, docsHub, FAQ } from './pages-misc.mjs';

const here = path.dirname(fileURLToPath(import.meta.url));
const out = path.resolve(here, '..');
const repo = path.resolve(out, '..');
const write = (rel, s) => { fs.mkdirSync(path.dirname(path.join(out, rel)), { recursive: true }); fs.writeFileSync(path.join(out, rel), s); };
const read = f => fs.readFileSync(path.join(repo, f), 'utf8');

const index = [];
const strip = h => h.replace(/<script[\s\S]*?<\/script>/g, '').replace(/<[^>]+>/g, ' ').replace(/&lt;/g, '<').replace(/&gt;/g, '>').replace(/&quot;/g, '"').replace(/&#39;|&#x27;/g, "'").replace(/&amp;/g, '&').replace(/\s+/g, ' ').trim();

// ---- docs pages ----
for (const p of PAGES) {
  let html, toc, title = p.title, note;
  if (p.id === 'index') {
    const terms = renderMarkdown('## Terms used' + read('docs/README.md').split('## Terms used')[1], 'docs/README.md');
    const hubHtml = docsHub(terms.html.replace(/<h2 id="terms-used">[\s\S]*?<\/h2>/, '<h2 id="terms-used">Terms used</h2>'), GROUPS);
    write('docs/index.html', docPage({ id: 'index', title: 'Documentation', bodyHtml: hubHtml, toc: [{ d: 2, id: 'terms-used', text: 'Terms used' }] }));
    index.push(...searchEntries('index', 'Docs home', terms.html));
    continue;
  }
  if (p.src) {
    const r = renderMarkdown(read(p.src), p.src); html = r.html; toc = r.toc;
    note = `Rendered from <code>${p.src}</code> in the repository. Links to source files point at the GitHub repo.`;
  } else {
    html = p.id === 'configuration' ? configurationHtml() : faqHtml();
    const seen = new Set(); toc = [...html.matchAll(/<h([23]) id="([^"]+)"[^>]*>([\s\S]*?)<\/h\1>/g)].filter(m => !/display:none/.test(m[0])).map(m => ({ d: +m[1], id: m[2], text: strip(m[3]) }));
    note = 'Compiled from the player guide, mod format and Python mods docs.';
  }
  // add heading anchors for authored pages
  html = html.replace(/<h([234]) id="([^"]+)"([^>]*)>([\s\S]*?)<\/h\1>/g, (m, d, id, a, t) => /class="anchor"/.test(t) ? m : `<h${d} id="${id}"${a}>${t}<a class="anchor" href="#${id}" aria-label="Link to this section">#</a></h${d}>`);
  write(`docs/${p.id}.html`, docPage({ id: p.id, title: p.title, bodyHtml: html, toc, note }));
  index.push(...searchEntries(p.id, p.title, html));
}

// ---- top-level pages ----
const top = { 'index.html': ['Home', home()], 'features.html': ['Features', features()], 'downloads.html': ['Downloads', downloads()], 'roadmap.html': ['Roadmap', roadmap()], 'about.html': ['About', about()] };
for (const [f, [t, html]] of Object.entries(top)) {
  write(f, html);
  if (f === 'index.html') continue;
  for (const m of html.matchAll(/<section class="s[^"]*" id="([^"]+)">([\s\S]*?)<\/section>/g)) {
    const h = m[2].match(/<h2[^>]*>([\s\S]*?)<\/h2>/);
    index.push({ p: f, t, h: h ? strip(h[1]) : t, a: m[1], x: strip(m[2]).slice(0, 900) });
  }
}

write('404.html', layout({
  title: 'Page not found · Keystone',
  desc: 'That page is not on the Keystone site.',
  path: '404.html',
  body: `<section class="phead"><div class="hero-bg"><div class="grid-px"></div></div><div class="wrap"><span class="kicker">404</span><h1>This page is <span class="grad">not here</span></h1><p>The link may be outdated, or the page may have moved. Try the home page, the docs, or downloads.</p><div class="cta" style="margin-top:28px"><a class="btn primary" href="index.html">Home</a><a class="btn ghost" href="docs/index.html">Docs</a><a class="btn ghost" href="downloads.html">Downloads</a></div></div></section>`
}));

write('assets/js/search-index.js', 'window.KS_INDEX=' + JSON.stringify(index) + ';\n');
console.log(`built ${PAGES.length} doc pages + ${Object.keys(top).length} site pages, ${index.length} search entries`);
