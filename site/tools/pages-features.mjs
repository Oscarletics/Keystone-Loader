import { layout, icon, badge, callout, codeBlock, head, pageHead, REPO } from './lib.mjs';

const MANIFEST = `{
  "schema": 1,
  "id": "glowberries",
  "version": "1.0.0",
  "name": "Glow Berries",
  "authors": ["Oscar"],
  "license": "LGPL-3.0-only",
  "api": ">=1.0 <2.0",
  "modules": ["core", "items", "blocks", "events", "commands"],
  "entrypoints": {
    "main":   "com.example.GlowBerries",
    "client": "com.example.GlowBerriesClient"
  },
  "side": "both"
}`;
const DIRECT = `"direct": [
  { "versions": "1.21.1",
    "entry": "com.example.direct.v1211.Hooks",
    "mixins": "glow.mixins.1211.json",
    "required": false },
  { "versions": ">=1.20.1 <1.21 || 1.12.2",
    "entry": "com.example.direct.v1201.Hooks",
    "required": false }
]`;
const JAVA = `@Mod("glowberries")
public final class GlowBerries implements ModInitializer {
    @Override public void init(ModContext ctx) {
        Registries.items().register("glow_pie",
            ItemDefinition.builder().food(Food.of(8, 0.6f)).tab(CreativeTabs.FOOD).build());

        ctx.events().on(PlayerEvents.BLOCK_BREAK, e -> { /* ... */ });
        ctx.commands().register("glow", (source, args) -> {
            source.player().give(glowPie.get().stack(1));
            return 1;
        });
    }
}`;
const APIUP = `// From examples/starloom (Stage 6; unreleased API update)
Recipes.shaped(Identifier.of("starloom", "star_glass")).pattern("GGG", "GSG", "GGG")
        .key('G', "minecraft:glass").key('S', "starloom:star_shard")
        .result("starloom:star_glass", 4).register();

Worldgen.ore(STAR_ORE, OreDefinition.builder().block("starloom:star_ore")
        .veinSize(5).veinsPerChunk(5).height(-16, 96).triangle()
        .biomes(BiomeSelector.overworld().excluding("#minecraft:is_ocean")).build());

Mods.provide("starloom:api", new StarloomApi());`;
const PYC = `{ "entrypoints": { "main": "py:mymod.main:init" } }

src/main/python/mymod/__init__.py
src/main/python/mymod/main.py        # def init(mod): ...
src/main/resources/keystone.mod.json`;
const TREE = `glowberries-1.0.0.jar
├── keystone.mod.json        manifest
├── com/example/...class     Java code, Java 8 bytecode target, API calls only
├── python/<package>/...     Python sources (py: entrypoints)
├── assets/ data/            resources (resource/data pack layout)
└── direct/1.21.1/...        optional version-specific direct-access modules`;

const img = (n, alt) => `<figure class="media"><div class="frame"><img loading="lazy" src="assets/img/docs/${n}.webp" alt="${alt}"></div><figcaption>${alt}</figcaption></figure>`;
const sec = ({ id, ic, tone = '', kicker, title, lead, body, media, flip, alt }) => `<section class="s ${alt ? 'alt' : ''}" id="${id}"><div class="wrap"><div class="frow ${flip ? 'flip' : ''}">
  <div class="ftext reveal"><div class="ico ${tone}">${icon(ic)}</div><span class="kicker ${tone === 'ice' ? 'ice' : ''}">${kicker}</span><h2 class="title">${title}</h2><p class="sub">${lead}</p>${body}</div>
  <div class="fmedia reveal" style="--rd:.1s">${media}</div></div></div></section>`;
const bl = a => `<ul class="plan-list">${a.map(x => `<li>${x}</li>`).join('')}</ul>`;
const more = (href, t) => `<a class="more-link" href="${href}">${t} ${icon('arrow')}</a>`;

export function features() {
  const toc = [['api', 'Stable API'], ['api-update', 'API update (preview)'], ['cross', 'One jar, every version'], ['direct', 'Direct access'], ['compat', 'Compatibility layer'], ['python', 'Python mods'], ['installer', 'Installer'], ['ux', 'In-game experience'], ['devkit', 'Dev kit'], ['legal', 'Licensing'], ['planned', 'Planned']];
  const jump = `<nav class="jump" aria-label="Jump to a feature"><div class="wrap">${toc.map(([i, t]) => `<a href="#${i}">${t}</a>`).join('')}</div></nav>`;
  const body = [
    sec({ id: 'api', ic: 'layers', kicker: 'Native API', title: 'A stable API that does not <span class="grad">leak Minecraft</span>', lead: 'Keystone mods are written against <code>keystone-api</code>, a Java 8 API with its own types: <code>Block</code>, <code>ItemStack</code>, <code>World</code>, <code>Identifier</code>, <code>BlockPos</code>, <code>Text</code>. No Minecraft types appear in signatures.',
      body: bl(['<b>Versioned (semver).</b> Breaking changes only in a new major version; older majors are kept through shim modules.', '<b>Modular.</b> Each module is a separate artifact; mods depend only on what they use.', '<b>Data-driven where possible.</b> JSON data for models, loot, recipes and tags, translated per version by the adapter.', '<b>Definitions, not live objects.</b> Registration takes a version-independent <code>ItemDefinition</code> / <code>BlockDefinition</code> and returns a <code>RegistryRef</code>, which each adapter builds in its own registration phase.', '<b>Today:</b> common and client entrypoints, registries, blocks, items, food, creative tabs, events (e.g. block break), commands, TOML config, typed networking, logging, and wrappers for players, worlds, entities and item stacks.', '<b>The API update (Stages 1\u20136) is not released yet.</b> It is in testing on the <code>batch/api-expansion</code> branch; see <a href="#api-update">below</a>. For anything the released API lacks, use direct access (Mixins).']) + more('docs/api.html', 'Read the API reference'),
      media: codeBlock('java', JAVA, 'GlowBerries.java (excerpt)') }),
    sec({ id: 'api-update', ic: 'sparkles', tone: 'ice', alt: true, flip: true, kicker: 'API update \u00b7 not released', title: 'The API update: <span class="grad-ice">Stages 1\u20136</span>', lead: 'A much wider API for Java and Python mods on all nine supported versions. It is built and tested on the <code>batch/api-expansion</code> branch and is <b>not part of any public release yet</b>: the public alpha \u201CThe API update\u201D is not out, and the merge to <code>main</code> is on hold.',
      body: bl(['<b>Events and blocks:</b> use, interact, damage, death, chat, craft, chunk events; block entities, properties and sneak-use.', '<b>Interface:</b> container menus, simple screens, HUD overlays, a config screen with server sync, Controls-menu key bindings.', '<b>Content:</b> tools and armour, sounds, particles, mob effects, custom entities with AI and spawn eggs, thrown projectiles.', '<b>Data and world:</b> recipes, tags, loot, advancements, ore and flower worldgen, biome changes, saved data on worlds, players and entities.', '<b>Enchantments:</b> data-driven on 1.21.1 and 26.x, exact weights on 1.20.1; Keystone tools are enchantable like vanilla ones.', '<b>Rendering and cross-mod:</b> block-entity and entity render hooks, item properties and tints, <code>Mods.provide</code> / <code>call</code> and messages.', '<b>Showcase:</b> Starloom, in Java and in Python, uses all of it together.']) + more('docs/api.html', 'Read the API reference') + ' ' + more('roadmap.html#testing', 'See it on the roadmap'),
      media: codeBlock('java', APIUP, 'Starloom-style registration (excerpt)') }),
    sec({ id: 'cross', ic: 'box', tone: 'ice', alt: true, flip: true, kicker: 'Cross-version', title: 'One jar, <span class="grad-ice">every version</span>', lead: 'A Keystone mod is a normal <code>.jar</code>. Its manifest declares the API range and the modules it needs; the loader runs it on any game version whose adapter provides them.',
      body: bl(['<b>Adapters per game version:</b> 26.x (Java 25), 1.21.1 (Java 21) and 1.20.1 (Java 17). Keystone picks the right one automatically.', '<b>Runtime remapping:</b> on 1.21.1 and 1.20.1 the first launch downloads Mojang\u2019s mappings and remaps the game locally (cached). 26.x is unobfuscated and needs none. Nothing from Minecraft is redistributed.', '<b>Version overlays:</b> when a data format differs between versions, put the file under <code>mc1_21_1/</code> or <code>mc1_20_1/</code>; it replaces the base file on that version.', '<b>Java 8 bytecode target</b> for mod jars, so one build works on every adapter.', '<b>Load-time checks</b> validate the manifest, API version, modules and dependencies, then scan the bytecode: <code>keystone-check</code> verifies that \u201CAPI-only\u201D code really names no <code>net.minecraft.*</code>, Forge, NeoForge, Fabric or Mixin classes.', 'Problems appear on an <b>error screen</b> before the game loads.']) + more('docs/mod-format.html', 'Mod format reference'),
      media: codeBlock('json', MANIFEST, 'keystone.mod.json') + codeBlock('text', TREE, 'jar layout') }),
    sec({ id: 'direct', ic: 'cpu', kicker: 'Escape hatch', title: 'Direct access when the API <span class="grad">isn\u2019t enough</span>', lead: 'Mods may use Minecraft classes and Mixins in <code>direct</code> modules, declared per version range. Mixed mods are supported: mostly API code, plus small per-version modules.',
      body: bl(['A direct block loads <b>only on matching game versions</b>.', 'With <code>"required": false</code> the mod runs without it; with <code>true</code> the loader shows a clear message such as \u201CGlow Berries is not supported on 1.12.2 (its direct-access code only targets 1.20.1\u20131.21.1).\u201D', 'Unsupported versions get a clear message, not a crash.', 'The dev kit can build one jar with several direct modules, each compiled against its own version\u2019s remapped Minecraft jar.']) + more('docs/compat.html#2-direct-access-mode', 'How direct access works'),
      media: codeBlock('json', DIRECT, 'keystone.mod.json (direct)') }),
    sec({ id: 'compat', ic: 'puzzle', tone: 'ice', alt: true, flip: true, kicker: 'Compatibility layer', title: 'Fabric, NeoForge and Forge mods, <span class="grad-ice">converted on first run</span>', lead: 'Drop a jar into <code>mods</code>. Keystone detects the loader, checks the Minecraft range, converts the mod and writes a report to <code>logs/keystone-compat.txt</code>. Each mod runs only on the game version it was built for.',
      body: `<ol class="steps tight"><li><b>Detect</b><code>META-INF/mods.toml</code> (Forge) or <code>neoforge.mods.toml</code> (NeoForge).</li><li><b>Remap</b> SRG / intermediary / official names to the loader\u2019s runtime names.</li><li><b>Rewrite</b> Forge and NeoForge API references to a re-implementation on top of Keystone (event bus, <code>DeferredRegister</code>, capabilities, networking, config\u2026).</li><li><b>Patch semantics</b> the commonly used Forge changes to vanilla, using Keystone\u2019s own Mixins.</li><li><b>Analyse &amp; cache</b> unmappable references; results are cached by jar hash.</li><li><b>Report</b> each mod as converted, converted with warnings, or blocked.</li></ol>`
        + bl(['<b>Supported:</b> Fabric and NeoForge on 26.3 and 1.21.1; Fabric and basic Forge on 1.20.1. On the 26 line the compatibility layer is <b>26.3 only</b> (converted mods are refused on 26.1–26.2).', '<b>Mixed installs work:</b> Fabric Sodium with NeoForge Farmer\u2019s Delight and JEI on 1.21.1.', '<b>Blocked on purpose:</b> NeoForge and Forge Sodium builds, with a message. Use the Fabric build.', '<b>Generic fixes:</b> NeoForge methods on vanilla classes, enum extensions (<code>enumextensions.json</code>) and jar-in-jar mods are handled in the shims, not per-mod hacks.', '<b>Known gaps</b> are documented per mod, including Farmer\u2019s Delight caveats and an accepted drop risk.']) + more('docs/compat.html', 'Compatibility details') + ' ' + more('docs/players.html#known-caveats', 'Known caveats'),
      media: img('mods-screen-failed', 'The Mods screen lists each mod and why one failed') + img('mods-screen', 'The Keystone Mods screen') }),
    sec({ id: 'python', ic: 'terminal', tone: 'ok', kicker: 'Python', title: 'Mods in <span class="grad-ice">Python</span>, no Java required', lead: 'Python 3.11 mods run on GraalPy 24.2.2 Community (UPL-1.0) inside the game\u2019s JVM, on Minecraft 26.1 through 26.4.1, 1.21.1 and 1.20.1. A Python mod is a normal Keystone jar, and the same jar runs on every supported version.',
      body: bl(['Entrypoints: <code>"main": "py:mymod.main:init"</code>; a jar may mix Java and Python entrypoints.', 'A Pythonic <code>keystone</code> package: items, blocks, events, commands, config, packets.', 'Python <b>tracebacks</b> on the error screen and in the log.', 'GraalPy (about 198 MB) is <b>downloaded and SHA-256-checked the first time</b> a Python mod loads; nothing is downloaded otherwise.', 'About 3 s extra startup; no native packages (numpy). Type stubs and hot reload are <b>not done yet</b>.']) + more('docs/python-mods.html', 'Python mods guide'),
      media: codeBlock('text', PYC, 'layout') + img('python-berries-1.20.1', 'Python Berries running on 1.20.1') }),
    sec({ id: 'installer', ic: 'download', alt: true, flip: true, kicker: 'Installer', title: 'An installer for <span class="grad">launchers and servers</span>', lead: 'A Swing GUI plus a command line, shipped as a native Windows exe (no Java needed to install; not code-signed) and as a universal jar for macOS, Linux or Windows with Java 8+.',
      body: bl(['<b>Minecraft Launcher:</b> adds a \u201CKeystone &lt;version&gt;\u201D profile.', '<b>Prism Launcher:</b> creates an instance, or saves an importable zip.', '<b>Dedicated server:</b> downloads the server from Mojang and checks its SHA-1; ships <code>start.sh</code> / <code>start.bat</code>.', 'Optionally includes the example mods (<code>--example</code>: Glow Berries and Starloom; <code>--python-example</code>: Python Berries and Starloom (Python)); detects the Java it needs and logs to <code>%LOCALAPPDATA%\\Keystone\\installer.log</code> on Windows.', 'Scriptable: <code>--official | --prism | --prism-zip | --server [--minecraft 26.4.1|26.4|26.3|26.2|26.1.2|26.1.1|26.1|1.21.1|1.20.1] [--dir PATH] [--example] [--python-example]</code>. The installer attached to the alpha.1 release offers 26.3, 1.21.1 and 1.20.1; a build from current <code>main</code> also offers 26.1–26.2, and a build from <code>batch/api-expansion</code> also offers 26.4 and 26.4.1.']) + more('downloads.html#install', 'Install steps'),
      media: img('installer-client', 'The Keystone installer, client tab') }),
    sec({ id: 'ux', ic: 'shield', tone: 'ice', kicker: 'In-game experience', title: 'When something breaks, <span class="grad-ice">you can tell why</span>', lead: 'Keystone adds a Mods button to the title screen, a mod list, and a \u201CKeystone &lt;version&gt; (N mods)\u201D line. If a mod fails while the game starts, the game still opens and says which mod failed and why.',
      body: bl(['A <b>crash report</b> goes to <code>crash-reports/keystone-&lt;date&gt;.txt</code>.', 'A dedicated server <b>stops cleanly</b> instead of running half-loaded.', 'Mods that fail checks are listed with the reason; Keystone does not half-load them.', '<b>Join handshake:</b> vanilla clients, and clients with different Keystone mods, get a clear disconnect message.', 'A compatibility report on every Mods screen: loader, target version and status per converted mod.']) + more('docs/faq.html', 'Troubleshooting'),
      media: img('error-screen', 'An error screen naming the failed mod') + img('handshake-version-mismatch', 'A clear message when client and server mods differ') }),
    sec({ id: 'devkit', ic: 'wrench', tone: 'ok', alt: true, flip: true, kicker: 'Dev kit', title: 'Tools for <span class="grad-ice">mod authors</span>', lead: 'Everything lives in the repository: the API, the manifest validator, the loader and adapters, a Gradle plugin, templates and example mods.',
      body: `<div class="table-wrap"><table><thead><tr><th>Piece</th><th>What it is</th></tr></thead><tbody>
        <tr><td><code>keystone-api</code></td><td>The stable modding API (Java 8), with javadoc</td></tr>
        <tr><td><code>keystone-gradle</code></td><td>Plugin <code>dev.keystone.mod</code>: <code>runClient</code>, <code>runServer</code>, <code>keystoneCheck</code></td></tr>
        <tr><td><code>keystone-checker</code></td><td>The <code>keystone-check</code> CLI</td></tr>
        <tr><td><code>keystone-manifest</code></td><td><code>keystone.mod.json</code> model, parser, validator, version ranges</td></tr>
        <tr><td><code>templates/</code></td><td><code>mod-template</code> and <code>python-mod-template</code></td></tr>
        <tr><td><code>examples/</code></td><td>Glow Berries (Java), Python Berries, and the Starloom showcase in Java and Python (part of the unreleased API update)</td></tr></tbody></table></div>` + bl(['Mod jars load as built-in <b>resource and data packs</b>: <code>assets/</code> and <code>data/</code> work like vanilla\u2019s.', 'Not on a public Maven repository yet: publish locally with <code>publishToMavenLocal</code>.']) + more('docs/first-mod.html', 'Build your first mod') + ' ' + more('docs/developing.html', 'Developing Keystone'),
      media: img('python-berries-26.3', 'Python Berries on 26.3') + img('title-mods-button', 'The Mods button on the title screen') }),
  ].join('');

  const legal = `<section class="s" id="legal"><div class="wrap">
  ${head('Licensing &amp; safety', 'Free software, <span class="grad">no redistribution</span>', 'Keystone follows the Minecraft EULA and the usage guidelines for mods.', true)}
  <div class="cards">
    <article class="card reveal"><div class="ico">${icon('scale')}</div><h3>LGPL-3.0</h3><p>Keystone is licensed under the GNU LGPL v3.0. Mods that only use the Keystone API can use any licence; changes to Keystone itself must be shared under the LGPL.</p></article>
    <article class="card reveal" style="--rd:.08s"><div class="ico ice">${icon('lock')}</div><h3>Nothing redistributed</h3><p>Keystone never redistributes Minecraft code, mappings, remapped jars or third-party mods. The installer downloads the vanilla jar from Mojang and remaps it on your machine.</p></article>
    <article class="card reveal" style="--rd:.16s"><div class="ico ok">${icon('shield')}</div><h3>Not affiliated</h3><p>Minecraft is not affiliated with this project. Dependencies: SpongePowered Mixin (MIT), ASM (BSD), GraalPy Community (UPL).</p></article>
  </div></div></section>`;

  const planned = `<section class="s alt" id="planned"><div class="wrap">
  ${head('On the roadmap', 'Planned, <span class="grad-ice">not shipped yet</span>', 'These are plans from the roadmap, not features of the current pre-release.', false, true)}
  <div class="cards">
    ${[['shield', 'Mod failure isolation', 'Skip a broken mod at load, guard runtime handlers, attribute crashes and offer a safe start.', 'roadmap.html#isolation', 'Alpha'], ['sliders', 'Keystone settings screen', 'One in-game page for privacy, mods, compatibility cache, updates, Python and diagnostics.', 'roadmap.html#settings', 'Alpha'], ['sparkles', 'AI porting tool', 'Port reports plus AI-assisted ports of NeoForge mods to the native API.', 'roadmap.html#ai', 'Late alpha'], ['lock', 'Telemetry &amp; blocklist', 'Opt-in crash reports and stats, off by default, plus a signed blocklist for malicious mods.', 'roadmap.html#telemetry', 'Alpha / beta'], ['chart', 'Public insights dashboard', 'Aggregate popular mods, loaders and versions for everyone to see.', 'roadmap.html#dashboard', 'Beta'], ['book', 'Docs to a public standard', 'Complete guides and javadoc so outside developers can write mods without help.', 'roadmap.html#stages', 'Alpha / beta']].map(([ic, t, d, h, s], i) => `<article class="card reveal" style="--rd:${(i % 3) * .08}s"><div class="ico ice">${icon(ic)}</div><h3>${t} ${badge('todo', s)}</h3><p>${d}</p><a class="more" href="${h}">Roadmap ${icon('arrow')}</a></article>`).join('')}
  </div></div></section>`;

  return layout({ title: 'Features · Keystone Loader', desc: 'How Keystone works: the stable native API, one jar on every supported version, direct access, the Fabric/NeoForge/Forge compatibility layer, Python mods, the installer and the dev kit.', active: 'features', path: 'features.html',
    body: pageHead('Features', 'Everything Keystone <span class="grad">does</span>, and how', 'One section per feature, each taken from the project\u2019s own docs. Planned work is marked as planned.') + jump + body + legal + planned });
}
