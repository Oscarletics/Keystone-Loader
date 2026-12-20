import { layout, icon, badge, callout, codeBlock, head, pageHead, REPO, TAG, BUILD, esc } from './lib.mjs';

export function about() {
  const principles = [
    ['scale', '', 'Honest claims', 'Docs say \u201Cprobe\u201D for automated checks, \u201CQA\u201D only for human testing, and \u201Cemulated\u201D when vanilla behaviour is imitated rather than the full event. Nothing is labelled \u201Cfully compatible\u201D.'],
    ['layers', 'ice', 'A stable core', 'Only mods on the stable Keystone API are cross-version. That is deliberate: it keeps the promise honest and gives developers a reason to target the loader.'],
    ['wrench', 'ok', 'Generic fixes', 'Compatibility gaps are fixed in the shims where possible, not with per-mod hacks.'],
    ['lock', '', 'No redistribution', 'Keystone never ships Minecraft code, mappings or third-party mods. Mappings are downloaded and applied locally.'],
    ['shield', 'ice', 'Readable failures', 'A failing mod produces an error screen and a crash report that say what went wrong, not a silent half-loaded game.'],
    ['heart', 'ok', 'Free software', 'LGPL-3.0. Mods that only use the API can use any licence.'],
  ];
  const stack = [['keystone-api', 'The stable modding API (Java 8)'], ['keystone-loader', 'Loader core: launcher, adapter selection, runtime remapping, transforming class loader, Mixin service'], ['keystone-adapter-26x / 1211 / 1201', 'One adapter per game version (Java 25 / 21 / 17)'], ['keystone-installer', 'Swing/FlatLaf GUI + CLI, native Windows installer (Go), server zip'], ['keystone-python', 'GraalPy host and the Python <code>keystone</code> package'], ['compat-shims', 'Fabric, NeoForge and Forge API re-implementations for compatibility mode']];
  const body = pageHead('About', 'A mod loader, <span class="grad">written from scratch</span>', 'Keystone exists so that one mod can run on many Minecraft versions, without giving up the mods people already use.') + `
<section class="s"><div class="wrap">
  ${head('The project', 'Why Keystone', 'Mods built on the Keystone API (in Java or Python) run unchanged on every Minecraft version Keystone supports. Many Fabric, NeoForge and Forge mods also load in a compatibility mode; those stay tied to the game version they were built for.')}
  <div class="people">
    <article class="person reveal"><div class="avatar">O</div><div><h3>Oscar</h3><small>@Oscarletics &middot; creator &amp; maintainer</small><p>Sets the direction, playtests every milestone build and decides what ships.</p></div></article>
    <article class="person reveal" style="--rd:.08s"><div class="avatar ice">G</div><div><h3>Grok Bot</h3><small>co-developer</small><p>Writes code, tests and docs with Oscar. Keystone is developed by <b>Oscar (Oscarletics)</b> with <b>Grok Bot</b>.</p></div></article>
  </div>
</div></section>
<section class="s alt"><div class="wrap">
  ${head('Principles', 'How the project is run', '', false, true)}
  <div class="cards">${principles.map(([ic, t, h, p], i) => `<article class="card reveal" style="--rd:${(i % 3) * .08}s"><div class="ico ${t}">${icon(ic)}</div><h3>${h}</h3><p>${p}</p></article>`).join('')}</div>
</div></section>
<section class="s"><div class="wrap">
  ${head('Under the hood', 'What\u2019s in the repository', 'A multi-module Gradle project. Full layout in the <a href="docs/developing.html">developer docs</a>.')}
  <div class="table-wrap reveal"><table><thead><tr><th>Module</th><th>What it is</th></tr></thead><tbody>${stack.map(([m, d]) => `<tr><td><code>${m}</code></td><td>${d}</td></tr>`).join('')}</tbody></table></div>
  <div class="two" style="margin-top:36px">
    <div class="card reveal"><div class="ico ice">${icon('scale')}</div><h3>Licence</h3><p>Keystone is licensed under the <b>GNU Lesser General Public License v3.0</b>. The licence is in a single <code>LICENSE</code> at the repo root; the GPL-3.0 text it builds on is in <code>LICENSES/GPL-3.0.txt</code>. Mods that only use the Keystone API can use any licence; changes to Keystone itself must be shared under the LGPL.</p></div>
    <div class="card reveal" style="--rd:.08s"><div class="ico">${icon('info')}</div><h3>Status</h3><p>${BUILD.version} is an <b>alpha</b> pre-release (${BUILD.date}); artifacts are still versioned <code>0.1.0-SNAPSHOT</code>. The API can still change before 1.0, so back up worlds before playing. See the <a href="roadmap.html">roadmap</a> for what comes next.</p></div>
  </div>
  <p class="note-p" style="margin-top:36px">Minecraft is not affiliated with this project. Keystone depends on SpongePowered Mixin (MIT), ASM (BSD) and GraalPy Community (UPL). This site\u2019s fonts (Inter, Space Grotesk, JetBrains Mono) are bundled under the SIL Open Font License; icons are from Lucide (ISC). The wordmark uses Inter Bold converted to paths.</p>
</div></section>
<section class="s alt" id="brand"><div class="wrap">
  ${head('Brand', 'The Keystone mark', 'The symbol is a five-stone arch: a gradient keystone holding four side stones together. Use the symbol for icons and tight spaces, and the wordmark for the site and other landscape layouts.')}
  <div class="brand-kit">
    <figure class="bk light"><img src="assets/brand/keystone-symbol.svg" alt="Keystone symbol on a light background"><figcaption>Symbol \u00b7 light</figcaption></figure>
    <figure class="bk dark"><img src="assets/brand/keystone-symbol-dark.svg" alt="Keystone symbol on a dark background"><figcaption>Symbol \u00b7 dark</figcaption></figure>
    <figure class="bk light wide"><img src="assets/brand/keystone-wordmark.svg" alt="Keystone wordmark on a light background"><figcaption>Wordmark \u00b7 light</figcaption></figure>
    <figure class="bk dark wide"><img src="assets/brand/keystone-wordmark-dark.svg" alt="Keystone wordmark on a dark background"><figcaption>Wordmark \u00b7 dark</figcaption></figure>
  </div>
  <p class="brand-dl">Download the SVGs:
    <a href="assets/brand/keystone-symbol.svg" download>Symbol, light</a>
    <a href="assets/brand/keystone-symbol-dark.svg" download>Symbol, dark</a>
    <a href="assets/brand/keystone-wordmark.svg" download>Wordmark, light</a>
    <a href="assets/brand/keystone-wordmark-dark.svg" download>Wordmark, dark</a>
  </p>
</div></section>`;
  return layout({ title: 'About · Keystone Loader', desc: 'About Keystone Loader: a Minecraft mod loader written from scratch by Oscar (Oscarletics) with Grok Bot, licensed under the LGPL-3.0.', active: 'about', path: 'about.html', body });
}

// ---------- docs: configuration page (compiled from the repo docs) ----------
export function configurationHtml() {
  return `<h1>Configuration &amp; files</h1>
<p>Where Keystone keeps things, which settings exist today, and what is planned. Everything here is compiled from the player guide, the mod format and the Python mods docs. A dedicated in-game settings screen is <a href="../roadmap.html#settings">planned</a> for alpha; until then, configuration is files and a few launch properties.</p>
<h2 id="files">Files and folders</h2>
<div class="table-wrap"><table><thead><tr><th>Path</th><th>What it is</th></tr></thead><tbody>
<tr><td><code>mods/</code></td><td>Your mod jars: Keystone mods and Fabric / NeoForge / Forge jars for compatibility mode. The installer shows the folder.</td></tr>
<tr><td><code>config/&lt;modid&gt;.toml</code></td><td>A Keystone mod\u2019s config file (for example <code>config/glowberries.toml</code>).</td></tr>
<tr><td><code>~/.keystone/cache</code></td><td>The cache: converted mods, Mojang mappings, the GraalPy runtime. Always safe to delete.</td></tr>
<tr><td><code>~/.keystone/cache/converted/&lt;sha256&gt;/</code></td><td>A converted mod: the rewritten jar, a generated manifest and <code>report.json</code>.</td></tr>
<tr><td><code>logs/keystone-compat.txt</code></td><td>The compatibility report: what converted, what was blocked or reported missing.</td></tr>
<tr><td><code>logs/latest.log</code></td><td>The normal game log.</td></tr>
<tr><td><code>crash-reports/keystone-&lt;date&gt;.txt</code></td><td>Written when a mod fails or the game crashes.</td></tr>
<tr><td><code>eula.txt</code></td><td>Dedicated servers: set <code>eula=true</code> to accept Mojang\u2019s EULA on first start.</td></tr>
<tr><td><code>%LOCALAPPDATA%\\Keystone\\installer.log</code></td><td>The Windows installer\u2019s log.</td></tr></tbody></table></div>
<h2 id="cache">The conversion cache</h2>
<p>Converted jars are cached in <code>~/.keystone/cache/converted</code>, keyed by the original jar\u2019s SHA-256, the game version and the converter format version. So:</p>
<ul><li>replacing or updating a mod jar converts it again (new hash);</li><li>a Keystone update that changes conversion bumps the format version and reconverts everything;</li><li>deleting <code>~/.keystone/cache</code> is always safe: it only costs a slower next launch, and on 1.21.1 / 1.20.1 a mappings re-download.</li></ul>
<h2 id="properties">Launch properties</h2>
<div class="table-wrap"><table><thead><tr><th>Property</th><th>Effect</th></tr></thead><tbody>
<tr><td><code>-Dkeystone.cacheDir=PATH</code></td><td>Moves the whole cache.</td></tr>
<tr><td><code>-Dkeystone.graalpyDir=PATH</code></td><td>Offline or pre-provisioned installs: use GraalPy jars from this folder (the hashes are still checked).</td></tr>
<tr><td><code>-Pkeystone.acceptEula=true</code></td><td>Gradle dev runs of a dedicated server: you agree to Mojang\u2019s EULA.</td></tr>
<tr><td><code>-Pkeystone.smokeTest=true</code></td><td>Gradle dev runs: smoke-test mode, used by the project\u2019s own tests.</td></tr></tbody></table></div>
<h2 id="manifest">The mod manifest</h2>
<p>Mod authors configure a mod\u2019s identity and requirements in <code>keystone.mod.json</code> (see <a href="mod-format.html">Mod format</a> and the <a href="keystone.mod.schema.json">JSON schema</a>).</p>
<div class="table-wrap"><table><thead><tr><th>Field</th><th>Meaning</th></tr></thead><tbody>
<tr><td><code>schema</code>, <code>id</code>, <code>version</code>, <code>name</code>, <code>authors</code>, <code>license</code></td><td>Identity and metadata.</td></tr>
<tr><td><code>api</code>, <code>modules</code></td><td>The API range and modules the mod needs. These make a jar cross-version.</td></tr>
<tr><td><code>entrypoints</code></td><td><code>main</code> (both sides) and <code>client</code>; a Java class name or <code>py:&lt;package.module&gt;:&lt;function&gt;</code>.</td></tr>
<tr><td><code>depends</code>, <code>optional</code></td><td>Required and optional dependencies, as version ranges.</td></tr>
<tr><td><code>side</code></td><td>Where the mod runs, e.g. <code>both</code>.</td></tr>
<tr><td><code>direct</code></td><td>Version-specific direct-access modules, with optional Mixins.</td></tr></tbody></table></div>
<p>Version ranges: <code>*</code>, an exact version, space-separated comparators that must all hold (<code>&gt;=1.20.1 &lt;1.21</code>), and alternatives joined by <code>||</code>.</p>
<h2 id="installer">Installer options</h2>
<p>The installer is a GUI by default; the command line takes <code>--official | --prism | --prism-zip | --server [--minecraft 26.4.1|26.4|26.3|26.2|26.1.2|26.1.1|26.1|1.21.1|1.20.1] [--dir PATH] [--example] [--python-example]</code>. <code>--help</code> lists everything.</p>
<h2 id="planned">Planned: the settings screen</h2>
<p>A dedicated Keystone settings page (opened from the Mods screen) is built on the <code>batch/api-expansion</code> branch and not released yet; it was planned for alpha, with sections for privacy and telemetry, mods, the compatibility layer, updates, Python mods, diagnostics, and language and accessibility. The same options will be available in a config file and in server config. See the <a href="../roadmap.html#settings">roadmap</a>.</p>`;
}

export const FAQ = [
  ['General', [
    ['What is Keystone?', 'A Minecraft mod loader written from scratch. Its own mods (built on the Keystone API, in Java or Python) run unchanged on every Minecraft version Keystone supports. It can also load many Fabric, NeoForge and Forge mods in a compatibility mode.'],
    ['Which Minecraft versions are supported?', '26.1 through 26.4.1 (Java 25), 1.21.1 (Java 21) and 1.20.1 (Java 17); pre-built alpha.1 packages cover 26.3, 1.21.1 and 1.20.1. Older versions (1.19.x, 1.18.2, 1.16.5, 1.12.2) are planned for Phase 6.'],
    ['Is it ready for everyday play?', 'It is early alpha. v0.1.0-alpha.1 is a pre-release (artifacts still versioned 0.1.0-SNAPSHOT); the API can still change before 1.0. Back up your worlds before using it.'],
    ['What licence is it under?', 'LGPL-3.0. The licence is in <code>LICENSE</code> at the repo root; the GPL-3.0 text it builds on is in <code>LICENSES/GPL-3.0.txt</code>. Mods that only use the Keystone API can use any licence; changes to Keystone itself must be shared under the LGPL.'],
    ['Does Keystone redistribute Minecraft or other people\u2019s mods?', 'No. It never redistributes Minecraft code, mappings or third-party mods. The installer downloads the vanilla jar from Mojang and remaps it locally; you supply your own mod jars.'],
    ['Is there telemetry?', 'Telemetry is planned, not something the docs describe as shipped. When it exists it will be off by default, opt-in, anonymous and switchable at any time; see the roadmap.'],
  ]],
  ['Using mods', [
    ['Can I run Fabric, NeoForge or Forge mods?', 'Many, in compatibility mode: Fabric and NeoForge on 26.3 and 1.21.1; Fabric and basic Forge on 1.20.1. On the 26 line the compatibility layer is 26.3 only — converted mods are refused on 26.1–26.2 and on 26.4 / 26.4.1 with a clear message. Drop the jar into <code>mods</code>; Keystone converts it on first launch.'],
    ['Will a 1.21.1 mod run on 26.3?', 'Not if it is a converted Fabric / NeoForge / Forge mod: those only run on the game version they were built for. Only mods written against the stable Keystone API run on all three versions.'],
    ['Does NeoForge work on 26.x?', 'Not yet; it is deferred. Fabric 26.3 mods do run in compatibility mode.'],
    ['Can I use Sodium?', 'Yes, through its <b>Fabric</b> build, alone or mixed with NeoForge mods. The NeoForge and Forge Sodium builds are blocked with a message. FerriteCore: also use the Fabric build.'],
    ['How well do JEI and Farmer\u2019s Delight work?', 'Mostly. Both passed automated probes and real-input QA on NeoForge 1.21.1. Farmer\u2019s Delight has documented gaps (some events only emulated, tooltip details) and an accepted drop risk when breaking a filled cooking pot. Forge Farmer\u2019s Delight 1.20.1 does not load (85 missing Forge APIs).'],
    ['Can I mix mods from different loaders?', 'Yes. For example Fabric Sodium with NeoForge Farmer\u2019s Delight and JEI on 1.21.1. Install the Fabric API jar if a Fabric mod needs it, as usual.'],
    ['Why must client and server mods match?', 'A Keystone server with Keystone content refuses vanilla clients and clients with different Keystone mods. For NeoForge mods that add enum constants (Farmer\u2019s Delight\u2019s recipe book does), the sides must have exactly the same mods or ordinals can disagree.'],
  ]],
  ['Installing', [
    ['Do I need to install Java?', 'The Minecraft Launcher brings its own Java and Prism can download it. A dedicated server needs the right Java installed (25 for 26.3, 21 for 1.21.1, 17 for 1.20.1). The .exe installer needs no Java; the universal jar needs Java 8+.'],
    ['Windows warns about the installer. Is that expected?', 'Yes: the Windows exe is not code-signed, so SmartScreen or antivirus tools may warn.'],
    ['The first launch on 1.21.1 / 1.20.1 is slow.', 'On those versions the first launch downloads Mojang\u2019s mappings and remaps the game locally (a few seconds, cached in <code>~/.keystone/cache</code>).'],
    ['Can I upgrade from an older dev build?', 'It has not been tested. Back up the world and <code>mods</code>, install alpha.1 as a new installation / instance / server folder, then copy <code>mods</code> and the world across.'],
    ['Why does my Python mod download 198 MB?', 'GraalPy (about 198 MB) is downloaded and SHA-256-checked the first time a Python mod loads; nothing is downloaded otherwise. Startup is about 3 s slower, and native packages such as numpy are not supported. For offline installs use <code>-Dkeystone.graalpyDir</code>.'],
  ]],
  ['Mod developers', [
    ['Is Keystone on Maven?', 'Not yet. Publish it locally with <code>./gradlew publishToMavenLocal</code>, then copy a template (<code>templates/mod-template</code> or <code>templates/python-mod-template</code>).'],
    ['What does the API cover today?', 'In the released alpha.1: common and client entrypoints, registries, blocks, items, food, creative tabs, events (e.g. block break), commands, TOML config, typed networking, logging, and wrappers for players, worlds, entities and item stacks. <b>The API update</b> (Stages 1\u20136: events, block entities, menus, screens and HUD, tools and armour, entities, saved data and config sync, recipes, tags, loot, worldgen, enchantments, rendering hooks and cross-mod hooks) is built and tested on the <code>batch/api-expansion</code> branch but <b>not released yet</b>. Anything else: use direct access (Mixins).'],
    ['Where can I try the API update?', 'It is not part of any public release: the public alpha \u201CThe API update\u201D is not out and the merge to <code>main</code> is on hold. Build Keystone from the <code>batch/api-expansion</code> branch to try it; the Starloom example (Java and Python) shows all of it. See the <a href="../roadmap.html#testing">roadmap</a>.'],
    ['How do I target one version only?', 'Use a <code>direct</code> module in <code>keystone.mod.json</code>, declared per version range. It loads only on matching game versions.'],
    ['Are Python type stubs or hot reload available?', 'Not yet; both are listed as not done.'],
  ]],
];

const TROUBLE = `<h2 id="troubleshooting">Troubleshooting</h2>
<ol class="steps">
<li><b>Read the logs</b><code>logs/keystone-compat.txt</code> (what converted, what was blocked or reported missing) and <code>logs/latest.log</code>.</li>
<li><b>Check for a crash report</b>If the game crashes, Keystone writes one into <code>crash-reports/</code>.</li>
<li><b>Bisect your mods</b>Remove compatibility-mode mods one at a time to find the cause. For rendering problems remove Sodium first.</li>
<li><b>Check the known gaps</b>Look in <a href="compat.html">Compatibility</a> and the <a href="players.html#known-caveats">known caveats</a> before reporting.</li>
<li><b>Report it</b>Reports go to the repository\u2019s issues; attach both log files and the crash report.</li></ol>
<h3 id="common">Common situations</h3>
<div class="table-wrap"><table><thead><tr><th>You see\u2026</th><th>What it means</th></tr></thead><tbody>
<tr><td>The game opens and a mod is red on the Mods screen</td><td>That mod failed while starting; the screen shows why. The game stays usable and a crash report is written.</td></tr>
<tr><td>A dedicated server stops at startup</td><td>A mod failed to load; servers stop cleanly instead of running half-loaded.</td></tr>
<tr><td>\u201CMod X needs Mod Y\u201D style message</td><td>A dependency check failed before the game loaded; Keystone does not half-load mods that fail checks.</td></tr>
<tr><td>A vanilla client can\u2019t join your server</td><td>By design: servers with Keystone content refuse vanilla clients and clients with different Keystone mods.</td></tr>
<tr><td>A mod is \u201Cblocked\u201D</td><td>Keystone refuses to load it on purpose and says why (for example the NeoForge/Forge Sodium builds).</td></tr>
<tr><td>Strange behaviour after replacing a mod jar</td><td>It is converted again (new hash). If in doubt, delete <code>~/.keystone/cache</code>: always safe.</td></tr></tbody></table></div>`;

export function faqHtml() {
  const groups = FAQ.map(([g, qs]) => `<h2 id="faq-${g.toLowerCase().replace(/\s+/g, '-')}">${g}</h2>${qs.map(([q, a]) => `<details class="faq"><summary>${q}</summary><div>${a}</div></details>`).join('')}`).join('');
  return `<h1>FAQ &amp; troubleshooting</h1><p>Quick answers, and what to check when something goes wrong. Each answer is drawn from the project\u2019s docs; the guide it comes from is linked from the sidebar.</p>${TROUBLE}<h2 id="faq" style="display:none">FAQ</h2>${groups}`;
}

export function docsHub(termsHtml, groups) {
  const cards = groups.filter(([g]) => g !== 'Start here').map(([g, items]) => `<div class="group-label">${g}</div><div class="docs-hub">${items.map(([id, t, , d]) => `<a class="card" href="${id}.html" style="color:inherit;text-decoration:none"><h3>${esc(t)}</h3><p>${esc(d)}</p></a>`).join('')}</div>`).join('');
  return `<h1>Keystone documentation</h1>
<p>Current build: <a href="${TAG}" rel="noopener"><strong>${BUILD.version}</strong></a> (pre-release, ${BUILD.date}). The guides below are rendered from the repository\u2019s own docs, so they match the code.</p>
<button class="hub-search" type="button" data-search>${icon('search')}<span>Search the docs</span><kbd>Ctrl K</kbd></button>
<div class="docs-hub" style="margin-top:28px">
<a class="card" href="players.html#installing" style="color:inherit;text-decoration:none"><div class="ico">${icon('download')}</div><h3>Install Keystone</h3><p>Installer, Prism zip or dedicated server.</p></a>
<a class="card" href="api.html" style="color:inherit;text-decoration:none"><div class="ico ice">${icon('layers')}</div><h3>Native API</h3><p>The stable, cross-version modding API.</p></a>
<a class="card" href="compat.html" style="color:inherit;text-decoration:none"><div class="ico ok">${icon('puzzle')}</div><h3>Compatibility layer</h3><p>Fabric, NeoForge and Forge mods, and known gaps.</p></a>
<a class="card" href="python-mods.html" style="color:inherit;text-decoration:none"><div class="ico">${icon('terminal')}</div><h3>Python mods</h3><p>Write mods in Python on GraalPy.</p></a>
<a class="card" href="configuration.html" style="color:inherit;text-decoration:none"><div class="ico ice">${icon('sliders')}</div><h3>Configuration</h3><p>Files, caches, logs and launch properties.</p></a>
<a class="card" href="faq.html" style="color:inherit;text-decoration:none"><div class="ico ok">${icon('info')}</div><h3>FAQ &amp; troubleshooting</h3><p>Quick answers and what to check.</p></a>
</div>${cards}${termsHtml}`;
}
