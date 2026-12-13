import { layout, icon, badge, callout, head, pageHead } from './lib.mjs';

const phase = (n, cls, title, status, scope, extra = '') => `<li class="${cls}"><span class="node">${n}</span><div class="ph reveal"><header><h3>${title}</h3>${status}</header><p>${scope}</p>${extra}</div></li>`;
const bl = a => `<ul class="plan-list">${a.map(x => `<li>${x}</li>`).join('')}</ul>`;
const checks = a => `<ul class="checks">${a.map(x => `<li>${x}</li>`).join('')}</ul>`;
const feat = (id, ic, tone, title, st, stage, blurb, items) => `<article class="rcard reveal" id="${id}"><div class="rc-head"><div class="ico ${tone}">${icon(ic)}</div><div><h3>${title}</h3><div class="rc-tags">${st}<span class="stagetag">${stage}</span></div></div></div><p>${blurb}</p>${bl(items)}</article>`;

export function roadmap() {
  const planned = badge('todo', 'Planned'), done = badge('ok', 'Done'), prog = badge('warn', 'In progress');
  const legend = `<div class="legend">${done}${prog}${planned}<span>Status as stated in the repo\u2019s roadmap document</span></div>`;

  const phases = `<section class="s alt" id="phases"><div class="wrap">
  ${head('Phase details', 'Six phases to a <span class="grad">full loader</span>', 'The detail behind the first stage of the track above.')}
  ${legend}
  <ol class="tl">
    ${phase(1, 'done', 'API design &amp; format', done, 'Module list, core/events/registries/items/blocks API, manifest schema, design reviews.', '<p class="crit"><b>Exit:</b> javadoc\u2019d API stubs; sample mods compile; manifest validator. <i>Done Nov 2026.</i></p>')}
    ${phase(2, 'done', 'Core on 26.x &amp; dev kit', done, 'Bootstrap, classloading, Mixin, remapping, the 26.x adapter, installer (GUI/CLI, native Windows .exe, universal jar), mod list, error screens, Gradle plugin, templates, javadoc. Client + server, networking and handshake.', '<p class="crit"><b>Exit:</b> a sample mod runs in client + dedicated server; the installer creates a working profile. <i>Done for 26.3, Nov 2026.</i></p>')}
    ${phase(3, 'done', 'More adapters: 1.21.1 &amp; 1.20.1', done, 'Runtime remapping to Mojang names, adapter selection by game version, version overlays.', '<p class="crit"><b>Exit:</b> <b>the same jar runs on 26.3, 1.21.1 and 1.20.1</b>; the Glow Berries jar passes server and client smoke tests on all three. <i>Done Nov 2026.</i></p>')}
    ${phase(4, 'done', 'Python mods', done, 'GraalPy 24.2.2 downloaded on demand with SHA-256 checks, <code>py:</code> entrypoints, a Pythonic <code>keystone</code> package, tracebacks, Python Berries on all three versions.', '<p class="crit"><b>Not done yet:</b> type stubs and hot reload.</p>')}
    ${phase(5, 'prog', 'Fabric, NeoForge &amp; Forge loading', prog, 'Remapper and compatibility layers for Forge 1.20.1 / NeoForge 1.21.1 and 26.3, and Fabric, with a cache and reports. Status at alpha.1 (29 Nov 2026): Fabric and NeoForge content mods work on the 26.3 client and server (Project Tester PASS of <code>b832415</code>); JEI and Farmer\u2019s Delight on NeoForge 1.21.1 pass automated probes and real-input QA; Sodium works via its Fabric build (alone and mixed with NeoForge mods); the native NeoForge Sodium build stays blocked. The compatibility layer on the 26 line is 26.3 only.', '<p class="crit"><b>Finish criteria (narrowed Nov 2026):</b> Farmer\u2019s Delight and Sodium work pretty well, plus basic NeoForge / Forge / Fabric mods. Exhaustive popular-mod coverage is out of scope.</p><p class="crit"><b>Not declared finished:</b> known Farmer\u2019s Delight gaps remain (some events only emulated, tooltip details), and an occasional unexplained missing or displaced drop after breaking a filled cooking pot was accepted as a risk. On 26.3, Sophisticated Backpacks Alchemy / Advanced Alchemy Upgrade icons and custom ingredient codecs are still open.</p>')}
    ${phase(6, 'plan', 'Older versions', planned, 'Adapters for 1.19.x, 1.18.2, 1.16.5 and 1.12.2 (LWJGL2, pre-flattening).', '<p class="crit"><b>Exit:</b> API mods run on 1.12.2\u20131.21.x.</p>')}
  </ol>
  <p class="note-p">An <b>ongoing</b> track fills out the API (gui, rendering, networking, worldgen, data, sounds, particles, entities), tracked by a coverage list: \u201Ccan a mod author do X?\u201D</p>
</div></section>`;

  const seg = (n, k, label) => `<li class="${k}"><span>${n}</span><small>${label}</small></li>`;
  const stages = `<section class="s rt-sec" id="stages"><div class="wrap">
  ${head('The road to release', 'From today\u2019s alpha to a <span class="grad">stable release</span>', 'One track: where Keystone is now, then what later alpha, beta and the 1.0 release each require. Those stages are defined by what a player or mod developer can rely on, not just by how much exists.')}
  <ol class="rt">
    <li class="rt-stage cur reveal">
      <div class="rt-node">${icon('route')}</div>
      <span class="rt-tag">Now &middot; v0.1.0-alpha.1</span>
      <h3>Alpha</h3>
      <p class="rt-sum">Started <b>29 Nov 2026</b> &middot; phases 1–4 done &middot; phase 5 in progress</p>
      <div class="phbar" role="img" aria-label="Phases 1 to 4 done, phase 5 in progress, phase 6 planned">
        <div class="here"><span>You are here</span></div>
        <ol>${seg(1, 'done', 'API')}${seg(2, 'done', 'Core')}${seg(3, 'done', 'Adapt.')}${seg(4, 'done', 'Python')}${seg(5, 'prog', 'Compat')}${seg(6, 'plan', 'Older')}</ol>
      </div>
      <h4>What shipped in alpha.1</h4>
      ${checks(['Native Keystone mods (Java and Python) on 26.1–26.3, 1.21.1 and 1.20.1, client and server', 'Fabric and NeoForge content mods on the 26.3 client and server (Project Tester PASS of b832415)', 'JEI and Farmer\u2019s Delight pass probes and real-input QA on NeoForge 1.21.1', 'Sodium works via its Fabric build (alone and mixed with NeoForge mods)'])}
      <h4>Still open (phase 5 is not declared finished)</h4>
      ${bl(['Farmer\u2019s Delight gaps (some events only emulated, tooltip details) and an accepted cooking-pot drop risk', 'On 26.3: Alchemy Upgrade icons and custom ingredient codecs', 'The native NeoForge Sodium build stays blocked', 'Fabric / NeoForge compatibility on 26.1–26.2 is not available yet'])}
      <h4>Planned during alpha</h4>
      ${bl(['<a href="#isolation">Mod failure isolation</a>', 'API docs good enough to write mods without help', '<a href="#settings">Settings screen</a>', '<a href="#ai">AI porting tool</a> (late alpha)', 'Local crash reports (opt-in, export button)'])}
    </li>
    <li class="rt-stage alpha reveal" style="--rd:.08s">
      <div class="rt-node">${icon('layers')}</div>
      <span class="rt-tag">Alpha continues &middot; v0.1.0-alpha.N</span>
      <h3>Later alpha builds</h3>
      <p class="rt-sum">Same stage; later tags will add isolation, settings and docs</p>
      <h4>Start criteria (met by alpha.1)</h4>
      ${checks(['Fabric and basic NeoForge content mods work on the <b>26.3 client and server</b>, plus 1.21.1 (NeoForge) and 1.20.1 (Forge, which stays 1.20.1-only)', 'Farmer\u2019s Delight and Sodium (Fabric build) work pretty well, with documented caveats', 'Project Tester passed the 26.3 work with real-input QA (<code>b832415</code>)'])}
    </li>
    <li class="rt-stage beta reveal" style="--rd:.16s">
      <div class="rt-node">${icon('shield')}</div>
      <span class="rt-tag">Later &middot; v0.N.0-beta.N</span>
      <h3>Beta</h3>
      <p class="rt-sum">Starts when <b>all four</b> of these hold</p>
      <h4>Criteria</h4>
      ${checks(['<b>More Minecraft versions:</b> the versions most people play, plus each new release soon after it ships', '<b>Superb, frozen API:</b> no breaking changes between betas; complete guides and javadoc', '<b>Broader compatibility:</b> most ordinary NeoForge and Fabric content mods, plus an agreed list of popular mods', '<b>Stability:</b> no known crashes or data-loss bugs in the tested set; updates keep worlds and configs working'])}
      <h4>Planned during beta</h4>
      ${bl(['Opt-in crash-report upload and usage stats', '<a href="#dashboard">Public insights dashboard</a>', 'Signed <a href="#telemetry">mod blocklist</a>'])}
    </li>
    <li class="rt-stage rel reveal" style="--rd:.24s">
      <div class="rt-node">${icon('check')}</div>
      <span class="rt-tag">Goal &middot; v1.0.0</span>
      <h3>Release</h3>
      <p class="rt-sum">Starts when <b>all of these</b> hold, on top of the beta criteria</p>
      <h4>Criteria</h4>
      ${checks(['<b>Compatibility across the board:</b> small and medium NeoForge and Fabric mods work pretty well without changes. Very large mods that change the engine deeply (for example Create) need conversion to the native API, helped by the <a href="#ai">AI porting tool</a>', '<b>Fast adapters:</b> a new Minecraft release gets an adapter built and tested quickly after it ships', '<b>More Minecraft versions:</b> 1.18 and 1.16, and potentially 1.12.2, alongside 1.20.1, 1.21.1 and the latest 26.x', '<b>Proven in public:</b> a beta period with real players and no open crash or data-loss bugs in the supported mod set', '<b>API locked under semver:</b> breaking changes only in a new major version, with shims so older mods keep running', '<b>Safety and trust in production:</b> failure isolation, the signed blocklist and opt-in telemetry all running; releases are signed', '<b>Docs and tools:</b> complete player and developer docs, and the AI porting tool working on real mods'])}
      <h4>Goal, not a gate</h4>
      ${bl(['<b>Prism Launcher integration</b> as a loader option would be great, but Keystone first needs to be proven good and widely used enough for the Prism team to want to add it'])}
    </li>
  </ol>
  <p class="note-p">Everything to the right of the current alpha stage is planned, not built. Phase details are below. The full, dated write-up is in the <a href="docs/roadmap-full.html">roadmap document</a>.</p>
</div></section>`;

  const features = `<section class="s" id="planned"><div class="wrap">
  ${head('Planned work', 'What\u2019s <span class="grad">coming</span>', 'Everything on this page below the phases is <b>planned</b>, not part of the current pre-release.')}
  <div class="rgrid">
    ${feat('isolation', 'shield', '', 'Mod failure isolation', planned, 'Alpha', 'One broken mod is disabled while the game keeps running: for Keystone mods, Python mods and compatibility-layer mods alike.', ['<b>Load time:</b> a mod that fails to load is reported and skipped; the rest keep loading. Dedicated servers start with the mod disabled (a server setting can make them stop instead).', '<b>Runtime:</b> every call from Keystone into a mod is guarded; a handler that keeps failing is switched off with a warning instead of crashing the game.', '<b>After a real crash:</b> the report is matched to the responsible mod and the next launch offers a safe start with it disabled.', '<b>World protection:</b> blocks, items and entities of a disabled mod are kept as placeholders so they return when the mod is fixed.', '<b>Limits:</b> compatibility-layer mods often hook straight into game code (mixins), where some crashes can\u2019t be caught, so crash attribution and safe start are their main safety net.'])}
    ${feat('settings', 'sliders', 'ice', 'Keystone settings screen', planned, 'Alpha', 'A dedicated in-game page so players and server operators can change options without digging through files. Opened from the title screen and the Mods screen; the same options live in a config file and in server config.', ['<b>Privacy and telemetry:</b> the telemetry and blocklist toggles, changeable at any time.', '<b>Mods:</b> enable or disable mods, see failure-isolation status, re-enable disabled mods.', '<b>Compatibility layer:</b> clear and rebuild the conversion cache; per-loader toggles.', '<b>Updates</b>, <b>Python mods</b>, <b>Diagnostics</b> (export a crash report, open the logs), <b>Language and accessibility</b>.'])}
    ${feat('ai', 'sparkles', 'ok', 'AI porting tool', planned, 'Late alpha', 'Helps NeoForge (and later Fabric) developers port mods to Keystone\u2019s native API, especially large mods the compatibility layer can\u2019t reasonably run. Depends on a stable, documented API.', ['<b>1. Port report (no AI, free):</b> lists each NeoForge API used, the matching Keystone API, anything with no equivalent yet, and a complexity score.', '<b>2. AI rewrite:</b> works on the mod\u2019s source in small steps, building and running smoke tests after each, fixing what breaks.', '<b>3. Output:</b> a branch or patch to review, plus a checklist of what still needs a human.', '<b>4. Fallback:</b> anything not ported can keep running through the compatibility layer.', '<b>Engine:</b> our own mapping table and rule-based converter handle routine code deterministically; Grok (via its API) handles the rest in a build, test and fix loop.', '<b>Tiers:</b> Keystone itself stays free and LGPL-3.0; only the hosted porting service is paid. <b>Free:</b> unlimited port reports plus a few AI ports of basic mods. <b>Paid:</b> complex mods and higher limits, priced per port or monthly, shown before anything is spent. Bring your own AI key or tool for cheaper or free tooling.', '<b>Deliverables:</b> well-commented ported code on every tier; a full system-by-system port report on the paid tier.', '<b>Rules:</b> only port mods you own or have rights to port; source is used only for that port and not kept for training.'])}
    ${feat('telemetry', 'lock', 'ice', 'Telemetry &amp; mod blocklist', planned, 'Alpha / beta', 'An anonymous, optional way to learn which mods crash or are widely used, plus a separate way to disable known malicious mods (inspired by the 2023 Fractureiser incident). All of it can be switched off.', ['<b>Off by default.</b> The first launch explains what would be sent; nothing uploads unless you opt in.', '<b>Change your mind any time:</b> a toggle on the settings screen, in the config file, and as a server option. Opting out deletes pending unsent reports.', '<b>Crash reports</b> are scrubbed; <b>usage stats</b> are aggregate counts only.', '<b>Never collected:</b> usernames, UUIDs, IPs, world names, file paths or chat.', '<b>Blocklist:</b> a signed static file with its own toggle; entries match jar hash or mod id + version range; a blocked mod goes through the isolation path with a clear message, with a user override for false positives.', 'Designed with UK and EU GDPR in mind; a docs page will list exactly what is sent.'])}
    ${feat('dashboard', 'chart', '', 'Public insights dashboard', planned, 'Beta', 'A public page, built alongside the stats backend, showing aggregate insights for everyone.', ['Popular mods; preferred and original loaders (Fabric, NeoForge, Forge, native Keystone); Minecraft versions.', 'Compatibility success rates and common crash causes.', 'Only mods above a minimum install threshold are listed, so rare setups can\u2019t identify anyone. Aggregates only; no per-player data.', 'No live dashboard exists yet: telemetry is not implemented, and this site does not show invented usage numbers.', 'Backend: a small VPS (an OVHcloud VPS-1, about \u00A348 a year, is planned). The blocklist is a static signed file instead, served from static hosting.'])}
    ${feat('site', 'book', 'ok', 'Website &amp; docs standard', planned, 'Alpha', 'This public site hosts downloads, docs and the roadmap, rendered from the repository. Docs will keep improving through alpha so outside developers can write mods without help.', ['Hosted on GitHub Pages; downloads come from GitHub Releases. Modrinth is a later option.', 'A custom domain can come later.', 'Docs standard: complete guides and javadoc, frozen before beta.'])}
  </div>
</div></section>`;

  const risks = `<section class="s alt" id="risks"><div class="wrap">
  ${head('Risks', 'Known risks and how they\u2019re <span class="grad-ice">handled</span>', '', false, true)}
  <div class="table-wrap reveal"><table><thead><tr><th>Risk</th><th>Mitigation</th></tr></thead><tbody>
    <tr><td>The API can\u2019t express every version (e.g. worldgen differs a lot before 1.18)</td><td>Feature flags, graceful degradation, direct-access escape hatch</td></tr>
    <tr><td>1.12.2 is very different (no flattening, LWJGL2, Java 8)</td><td>Do it last; keep the API free of concepts that can\u2019t be backported</td></tr>
    <tr><td>Forge conversion has a low success rate</td><td>Start with simple mods, publish a compatibility list, accept per-mod fixes</td></tr>
    <tr><td>Mapping licence and availability for old versions</td><td>Remap locally only; never redistribute</td></tr>
    <tr><td>Python performance</td><td>Recommend Java for hot paths; Graal JIT where available</td></tr>
    <tr><td>Scope and maintenance load (every Minecraft release needs an adapter)</td><td>Thin adapters, generated glue code, an adapter test suite</td></tr>
    <tr><td>Ecosystem adoption</td><td>Great dev kit, cross-version as the headline feature</td></tr></tbody></table></div>
  <p class="note-p">The complete roadmap, including testing strategy and licensing notes, is in the <a href="docs/roadmap-full.html">full roadmap document</a>.</p>
</div></section>`;

  return layout({ title: 'Roadmap · Keystone', desc: 'Keystone roadmap: six phases, current alpha status, beta and 1.0 release criteria, and planned work such as mod failure isolation, the AI porting tool, telemetry and a settings screen.', active: 'roadmap', path: 'roadmap.html',
    body: pageHead('Roadmap', 'Where Keystone is <span class="grad">headed</span>', 'Phases and their honest status, what alpha, beta and the 1.0 release will require, and everything that is planned but not built yet.') + stages + phases + features + risks });
}
