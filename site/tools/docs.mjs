// Renders the repo's markdown docs into static pages (with sidebar, table of contents, pager and search index).
import fs from 'node:fs';
import path from 'node:path';
import { Marked, Renderer } from 'marked';
import { layout, esc, icon, REPO, hl, SRC_REF, BRANCH } from './lib.mjs';

const ALIAS = { sh: 'bash', shell: 'bash', console: 'bash', toml: 'ini', gradle: 'groovy', kotlin: 'groovy', properties: 'ini', html: 'xml' };

export const slug = (s, seen) => {
  let b = s.toLowerCase().trim().replace(/[^\p{L}\p{N}\s_-]/gu, '').replace(/\s/g, '-');
  let id = b, n = 0;
  while (seen.has(id)) id = `${b}-${++n}`;
  seen.add(id); return id;
};

// Page registry: repo-relative source -> output file (inside docs/)
export const GROUPS = [
  ['Start here', [
    ['overview', 'Overview', 'README.md', 'What Keystone is, supported versions, features, install and status'],
    ['index', 'Docs home', null, ''],
  ]],
  ['Players', [
    ['players', 'Player guide', 'docs/PLAYERS.md', 'Install, upgrade, use Fabric / NeoForge / Forge mods, caveats'],
    ['compat', 'Compatibility layer', 'docs/COMPAT.md', 'How compatibility mode works, per-mod results, known gaps'],
    ['configuration', 'Configuration & files', null, 'Where Keystone keeps config, caches, logs and settings'],
    ['faq', 'FAQ & troubleshooting', null, 'Quick answers and what to check when something breaks'],
  ]],
  ['Mod developers', [
    ['first-mod', 'Your first mod', 'docs/FIRST_MOD.md', 'From the template to a running mod'],
    ['api', 'Keystone API', 'docs/API.md', 'The stable API, events, modules and Python equivalents'],
    ['java-api-guide', 'Java API guide', 'docs/JAVA_API_GUIDE.md', 'Task-by-task Java guide: setup, manifest, Gradle plugin and every Stage 1–6 API'],
    ['mod-format', 'Mod format', 'docs/MOD_FORMAT.md', 'keystone.mod.json, overlays, direct access, load checks'],
    ['python-mods', 'Python mods', 'docs/PYTHON_MODS.md', 'GraalPy mods: setup, API, errors, limits'],
    ['python-api-guide', 'Python API guide', 'docs/PYTHON_API_GUIDE.md', 'Task-by-task Python guide: the keystone package, every Stage 1–6 API, Java interop, GraalPy'],
  ]],
  ['Contributors', [
    ['developing', 'Developing Keystone', 'docs/DEVELOPING.md', 'Building, tests, repository layout, compatibility internals'],
    ['design', 'Design', 'docs/DESIGN.md', 'Architecture and the key design decisions'],
    ['versions-26x', 'Minecraft 26.x notes', 'docs/VERSIONS_26X.md', 'Notes on supporting 26.x'],
    ['roadmap-full', 'Full roadmap document', 'docs/ROADMAP.md', 'Phases, release stages, planned work, risks'],
    ['testing', 'Testing log', 'docs/TESTING.md', 'Dated log of test runs (historical records)'],
  ]],
];
export const PAGES = GROUPS.flatMap(([, l]) => l).map(([id, title, src, desc]) => ({ id, title, src, desc }));
const srcMap = new Map(PAGES.filter(p => p.src).map(p => [p.src, p.id]));

function resolveLink(href, srcFile) {
  if (/^([a-z]+:|#|\/\/)/i.test(href)) return href;
  const [p, hash] = href.split('#');
  const rel = path.posix.normalize(path.posix.join(path.posix.dirname(srcFile), p)).replace(/^\.\//, '');
  const h = hash ? '#' + hash : '';
  if (rel === 'docs/README.md') return 'index.html' + h;
  if (srcMap.has(rel)) return srcMap.get(rel) + '.html' + h;
  if (rel === 'docs/keystone.mod.schema.json') return 'keystone.mod.schema.json';
  if (rel === '..' || rel === '.' || rel === '') return REPO;
  return `${REPO}/${/\.[a-z0-9]+$/i.test(rel) ? 'blob' : 'tree'}/${SRC_REF}/${rel}${h}`;
}
const resolveImg = h => '../assets/img/docs/' + path.posix.basename(h).replace(/\.png$/, '.webp');

// Source markdown keeps its readable ASCII diagrams; known ones are swapped for styled HTML at build time.
const layer = (cls, title, sub, chips, tag) => `<div class="dg-layer ${cls}"><div class="dg-main"><b>${title}</b>${sub ? `<span>${sub}</span>` : ''}</div>${chips ? `<div class="dg-chips">${chips.map(c => `<i${c[1] ? ` class="${c[1]}"` : ''}>${c[0]}</i>`).join('')}</div>` : ''}${tag ? `<em class="dg-tag">${tag}</em>` : ''}</div>`;
const arrow = lbl => `<div class="dg-arrow" aria-hidden="true"><svg viewBox="0 0 24 28"><path d="M12 2v20M5 15l7 8 7-8"/></svg>${lbl ? `<span>${lbl}</span>` : ''}</div>`;
const DIAGRAMS = [{
  test: /Version adapter/,
  render: () => `<figure class="dg" role="img" aria-label="Architecture layers, top to bottom: mods (API mods, mixed mods, converted mods); the stable Keystone API; a version adapter per game version; the loader core; Minecraft, remapped locally.">
${layer('mods', 'Mods <small>Java / Python</small>', '', [['API mods', 'a'], ['Mixed mods'], ['Converted Forge / NeoForge / Fabric mods']], '')}
${arrow('calls only the API (converted mods via the compatibility layer)')}
${layer('api', 'Keystone API', 'stable, versioned, abstract', null, 'the \u201Cintermediate language\u201D')}
${arrow('implemented by')}
${layer('adapter', 'Version adapter', '1.12.2 \u2026 1.21.x, one each (design target)', [['26.x', 'a'], ['1.21.1', 'a'], ['1.20.1', 'a'], ['older versions: planned', 'p']], 'bundled in the loader, not in mods')}
${arrow('built on')}
${layer('core', 'Loader core', '', [['classloading'], ['transformers'], ['Mixin'], ['dependency resolution'], ['mappings']], '')}
${arrow('injects at runtime')}
${layer('mc', 'Minecraft', 'vanilla jar, remapped locally', null, 'never redistributed')}
<figcaption>Keystone architecture. Chips in amber are the adapters that exist today; the dashed chip is planned.</figcaption>
</figure>
`,
}];

export function renderMarkdown(md, srcFile) {
  const seen = new Set(); const toc = []; let title = '';
  const r = new Renderer();
  const base = Renderer.prototype;
  r.heading = function (t) {
    const text = t.text.replace(/[*_`]/g, '');
    const id = slug(text, seen);
    const inner = this.parser.parseInline(t.tokens);
    if (t.depth === 1 && !title) title = text;
    if (t.depth === 2 || t.depth === 3) toc.push({ d: t.depth, id, text });
    return `<h${t.depth} id="${id}">${inner}${t.depth > 1 ? `<a class="anchor" href="#${id}" aria-label="Link to this section">#</a>` : ''}</h${t.depth}>\n`;
  };
  r.link = function (t) {
    const href = resolveLink(t.href, srcFile);
    const ext = /^https?:/.test(href);
    return `<a href="${esc(href)}"${ext ? ' rel="noopener"' : ''}${t.title ? ` title="${esc(t.title)}"` : ''}>${this.parser.parseInline(t.tokens)}</a>`;
  };
  r.image = t => `<img src="${resolveImg(t.href)}" alt="${esc(t.text || '')}" loading="lazy" decoding="async">`;
  r.table = function (t) { return `<div class="table-wrap">${base.table.call(this, t)}</div>`; };
  r.code = t => {
    const dg = !t.lang && DIAGRAMS.find(x => x.test.test(t.text)); if (dg) return dg.render();
    let lang = (t.lang || '').trim().split(/\s/)[0].toLowerCase(); lang = ALIAS[lang] || lang;
    const html = hl(t.text, lang);
    const label = t.lang ? t.lang : 'text';
    return `<div class="code"><div class="code-head"><div class="dots"><i></i><i></i><i></i><span>${esc(label)}</span></div><button class="copy" type="button" aria-label="Copy code">${icon('copy')}<span>Copy</span></button></div><pre><code class="hljs language-${esc(lang || 'text')}">${html}</code></pre></div>\n`;
  };
  const m = new Marked({ renderer: r, gfm: true, breaks: false });
  // raw <img src="docs/img/x.png"> tags in the README (its screenshot table) point at the bundled .webp copies
  const html = m.parse(md).replace(/(<img [^>]*?src=")(?:\.\.\/)?(?:docs\/)?img\/([^"\/]+?)\.png"/g, '$1../assets/img/docs/$2.webp"');
  return { html, toc, title };
}

const strip = h => h.replace(/<(pre|div class="code")[\s\S]*?<\/(pre|div)>/g, m => m).replace(/<[^>]+>/g, ' ').replace(/&lt;/g, '<').replace(/&gt;/g, '>').replace(/&quot;/g, '"').replace(/&#39;|&#x27;/g, "'").replace(/&amp;/g, '&').replace(/#\s/g, ' ').replace(/\s+/g, ' ').trim();

export function searchEntries(pageId, pageTitle, html) {
  const out = [];
  const parts = html.split(/(?=<h[23] id=)/);
  for (const part of parts) {
    const m = part.match(/^<h([23]) id="([^"]+)">([\s\S]*?)<\/h\1>/);
    const text = strip(part.replace(/^<h[23][\s\S]*?<\/h[23]>/, ''));
    const hd = m ? strip(m[3]) : '';
    if (!hd && !text) continue;
    out.push({ p: 'docs/' + pageId + '.html', t: pageTitle, h: hd, a: m ? m[2] : '', x: text.slice(0, 900) });
  }
  return out;
}

export function sidebar(current) {
  return `<aside class="side"><nav aria-label="Documentation">${GROUPS.map(([g, items]) => `<h4>${g}</h4>${items.map(([id, t]) => `<a href="${id}.html"${id === current ? ' aria-current="page"' : ''}>${esc(t)}</a>`).join('')}`).join('')}</nav></aside>`;
}

export function docPage({ id, title, bodyHtml, toc, note }) {
  const idx = PAGES.findIndex(p => p.id === id);
  const flat = PAGES.filter(p => p.id !== 'index' );
  const i = flat.findIndex(p => p.id === id);
  const prev = i > 0 ? flat[i - 1] : null, next = i >= 0 && i < flat.length - 1 ? flat[i + 1] : null;
  const pager = `<div class="pager">${prev ? `<a class="prev" href="${prev.id}.html"><small>&larr; Previous</small>${esc(prev.title)}</a>` : '<span></span>'}${next ? `<a class="next" href="${next.id}.html"><small>Next &rarr;</small>${esc(next.title)}</a>` : ''}</div>`;
  const tocHtml = toc.length ? `<aside class="toc"><h4>On this page</h4>${toc.map(t => `<a class="l${t.d}" href="#${t.id}">${esc(t.text)}</a>`).join('')}</aside>` : '<aside></aside>';
  const body = `<div class="wrap docs">${sidebar(id)}<article class="prose"><div class="note-bar preview">${icon('alert')}<span><b>Preview docs.</b> These pages are built from the <a href="${BRANCH}" rel="noopener"><code>${SRC_REF}</code> branch</a> and describe <b>The API update</b> (Stages 1\u20136), which is <b>not released yet</b>: the public alpha is not out and the merge to <code>main</code> is on hold. The latest release, <a href="../downloads.html">v0.1.0-alpha.1</a>, does not include it.</span></div>${note ? `<div class="note-bar">${icon('info')}<span>${note}</span></div>` : ''}${bodyHtml}${pager}</article>${tocHtml}</div>`;
  return layout({ title: `${title} · Keystone docs`, desc: `${title}: Keystone Loader documentation.`, root: '../', active: 'docs', path: `docs/${id}.html`, body });
}
