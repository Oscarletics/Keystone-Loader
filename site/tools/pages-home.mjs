import { layout, icon, badge, callout, codeBlock, head, REPO, RELEASES, TAG, BUILD } from './lib.mjs';

const JAVA = `@Mod("glowberries")
public final class GlowBerries implements ModInitializer {
    static RegistryRef<Item> glowPie;

    @Override public void init(ModContext ctx) {
        glowPie = Registries.items().register("glow_pie",
            ItemDefinition.builder().food(Food.of(8, 0.6f)).build());
        Registries.blocks().register("glow_lamp",
            BlockDefinition.builder().light(15).withItem().build());

        ctx.events().on(PlayerEvents.BLOCK_BREAK, e -> {
            if (e.state().is(Identifier.parse("minecraft:sweet_berry_bush")))
                e.player().sendMessage(Text.literal("Berries!").color(Color.GOLD));
        });
    }
}`;
const PY = `import keystone as ks

def init(mod: ks.Mod):
    cfg = mod.config(bonus=ks.Bool(True, "comment"), count=ks.Int(2, 1, 64, "comment"))
    pie = mod.items.register("python_pie", food=ks.Food(6, 0.6), tab=ks.tabs.FOOD)
    lamp = mod.blocks.register("snake_lamp", material=ks.materials.GLASS, light=12, strength=0.3)

    @mod.on(ks.events.BLOCK_BREAK)
    def on_break(e):
        if e.state.is_("minecraft:sweet_berry_bush") and cfg.bonus:
            e.player.give(pie)
            e.player.send("Sss!", ks.Color.AQUA)`;
const QUICK = `git clone ${REPO}
cd Keystone-Loader && ./gradlew publishToMavenLocal
cp -r templates/mod-template ~/mymod && cd ~/mymod
./gradlew build        # compiles + runs keystone-check
./gradlew runClient    # or runServer (needs JDK 25)`;

const feat = (ic, tone, h, p, bullets, href) => `<article class="card reveal"><div class="ico ${tone}">${icon(ic)}</div><h3>${h}</h3><p>${p}</p>${bullets ? `<ul>${bullets.map(b => `<li>${b}</li>`).join('')}</ul>` : ''}${href ? `<a class="more" href="${href}">Learn more ${icon('arrow')}</a>` : ''}</article>`;

export function home() {
  const cells = Array.from({ length: 16 }, (_, i) => {
    const x = (i * 7 + 3) % 22, y = (i * 5 + 1) % 8;
    const kind = i % 4 === 0 ? 'ice' : (i % 5 === 0 ? 'pop' : 'ember');
    return `<i class="${kind}" style="left:${x * 56}px;top:${y * 56}px;--d:${6 + (i % 5)}s;--delay:${-(i * 1.3).toFixed(1)}s"></i>`;
  }).join('');
  const hero = `<section class="hero">
  <div class="hero-bg"><div class="grid-px"></div><i class="orb-3" aria-hidden="true"></i><div class="cells" aria-hidden="true">${cells}</div><div class="fade"></div></div>
  <div class="wrap hero-inner">
    <div>
      <a class="eyebrow" href="${TAG}" rel="noopener"><b>PRE-RELEASE</b> ${BUILD.version} &middot; ${BUILD.date} ${icon('arrow')}</a>
      <h1>Write a mod once. <span class="grad">Run it on every version.</span></h1>
      <p class="lead">Keystone is a Minecraft mod loader written from scratch. Mods built on its stable API run unchanged on Minecraft 26.3, 1.21.1 and 1.20.1, and many Fabric, NeoForge and Forge mods load in a compatibility mode.</p>
      <div class="cta">
        <a class="btn primary" href="downloads.html">${icon('download')} Get ${BUILD.version}</a>
        <a class="btn ghost" href="docs/index.html">${icon('book')} Read the docs</a>
      </div>
      <div class="chips" aria-label="Supported Minecraft versions">
        <span class="chip"><i></i>26.3 &middot; Java 25</span><span class="chip ice"><i></i>1.21.1 &middot; Java 21</span><span class="chip"><i></i>1.20.1 &middot; Java 17</span><span class="chip ok"><i></i>LGPL-3.0</span>
      </div>
    </div>
    <div class="shot">
      <div class="float-tag b"><span class="dot">${icon('layers')}</span><span>One jar<small>3 game versions</small></span></div>
      <div class="win"><div class="win-bar"><i></i><i></i><i></i><span>Minecraft 26.3 &middot; Keystone 0.1.0 (1 mod)</span></div>
        <img src="assets/img/docs/client-world-26.3.webp" alt="Keystone running Minecraft 26.3 in a singleplayer world" width="1100" height="700" fetchpriority="high"></div>
      <div class="float-tag a"><span class="dot">${icon('puzzle')}</span><span>Fabric &middot; NeoForge &middot; Forge<small>compatibility mode</small></span></div>
    </div>
  </div>
</section>
<div class="strip"><div class="wrap">
  <div class="fact"><strong>3</strong><span>Minecraft versions: 26.3, 1.21.1, 1.20.1</span></div>
  <div class="fact"><strong>1 jar</strong><span>the same example mod, byte-identical, on all three</span></div>
  <div class="fact"><strong>3 loaders</strong><span>Fabric, NeoForge and Forge mods in compatibility mode</span></div>
  <div class="fact"><strong>LGPL-3.0</strong><span>free software; mods on the API can use any licence</span></div>
</div></div>`;

  const features = `<section class="s" id="features"><div class="wrap">
  ${head('What you get', 'A loader built around <span class="grad">one stable API</span>', 'Keystone does not try to be a clone of an existing loader. Native mods get a stable, version-independent API; everything else runs through a compatibility layer on its original game version.')}
  <div class="cards">
    ${feat('layers', '', 'Native, stable API', 'A Java 8 API with no Minecraft types in its signatures. Registries, blocks, items, events, commands, config, networking and more.', ['Same mod jar on every supported version', 'Versioned with semver; javadoc included', 'Optional direct access (Mixins) per version'], 'features.html#api')}
    ${feat('puzzle', 'ice', 'Fabric, NeoForge &amp; Forge', 'Drop a Fabric, NeoForge 1.21.1 or Forge 1.20.1 jar into <code>mods</code>. Keystone detects the loader, converts it and writes a report.', ['Mixed installs work (Fabric Sodium + NeoForge mods)', 'Each converted mod stays on its original game version', 'Honest status per mod, never "fully compatible"'], 'features.html#compat')}
    ${feat('terminal', 'ok', 'Python mods', 'Write mods in Python 3.11 with no Java. <code>"main": "py:mymod.main:init"</code> and a Pythonic <code>keystone</code> package.', ['Runs on GraalPy inside the game\u2019s JVM', 'Python tracebacks on the error screen and in the log', 'Same jar on all three versions, like Java mods'], 'features.html#python')}
    ${feat('download', '', 'One-click installer', 'A Windows .exe and a universal jar for the Minecraft Launcher, Prism Launcher and dedicated servers.', ['Adds a \u201CKeystone &lt;version&gt;\u201D profile', 'Prism instance or importable zip', 'Server download checked against Mojang\u2019s SHA-1'], 'features.html#installer')}
    ${feat('shield', 'ice', 'Failures you can read', 'If a mod fails while the game starts, the game still opens and shows which mod failed and why. No wall of stack traces.', ['Crash report in <code>crash-reports/keystone-&lt;date&gt;.txt</code>', 'Dedicated servers stop cleanly, not half-loaded', 'Clear join-handshake disconnect messages'], 'features.html#ux')}
    ${feat('wrench', 'ok', 'A real dev kit', 'The <code>dev.keystone.mod</code> Gradle plugin with <code>runClient</code>, <code>runServer</code> and <code>keystoneCheck</code>, plus Java and Python templates.', ['Example mods: Glow Berries and Python Berries', '<code>keystone-check</code> verifies API-only code', 'Mod jars load as resource and data packs'], 'features.html#devkit')}
  </div>
</div></section>`;

  const versions = `<section class="s alt stone-tex" id="versions"><div class="wrap">
  ${head('Supported versions', 'One jar, <span class="grad-ice">three game versions</span>', 'The byte-identical Glow Berries jar, in a singleplayer world on each version. Keystone picks the right adapter for the game version, so mods don\u2019t ship per-version builds.', false, true)}
  <div class="versions">
    <article class="ver v1 reveal"><span class="tag">Minecraft</span><div class="num">26.3</div>
      <dl><dt>Java</dt><dd>25</dd><dt>Native mods</dt><dd>Yes (client + server)</dd><dt>Compatibility</dt><dd>Fabric 26.3 mods (NeoForge for 26.x deferred)</dd></dl></article>
    <article class="ver v2 reveal" style="--rd:.08s"><span class="tag">Minecraft</span><div class="num">1.21.1</div>
      <dl><dt>Java</dt><dd>21</dd><dt>Native mods</dt><dd>Yes</dd><dt>Compatibility</dt><dd>Fabric 1.21.1 and NeoForge 1.21.1 mods</dd></dl></article>
    <article class="ver v3 reveal" style="--rd:.16s"><span class="tag">Minecraft</span><div class="num">1.20.1</div>
      <dl><dt>Java</dt><dd>17</dd><dt>Native mods</dt><dd>Yes</dd><dt>Compatibility</dt><dd>Fabric 1.20.1 and Forge 1.20.1 mods (basic)</dd></dl></article>
  </div>
  <div class="trio">
    <figure class="reveal"><div class="frame"><img loading="lazy" src="assets/img/docs/client-world-26.3.webp" alt="Glow Berries on Minecraft 26.3"></div><figcaption><b>26.3</b><span>glowberries.jar</span></figcaption></figure>
    <figure class="reveal" style="--rd:.08s"><div class="frame"><img loading="lazy" src="assets/img/docs/client-world-1.21.1.webp" alt="Glow Berries on Minecraft 1.21.1"></div><figcaption><b>1.21.1</b><span>glowberries.jar</span></figcaption></figure>
    <figure class="reveal" style="--rd:.16s"><div class="frame"><img loading="lazy" src="assets/img/docs/client-world-1.20.1.webp" alt="Glow Berries on Minecraft 1.20.1"></div><figcaption><b>1.20.1</b><span>glowberries.jar</span></figcaption></figure>
  </div>
  <p style="color:var(--muted);margin:36px 0 0;max-width:52em"><strong style="color:var(--text)">Cross-version guarantee:</strong> only mods written against the stable Keystone API run on all three versions. Mods using Minecraft classes directly (direct-access modules) work on the versions they declare. Converted Fabric / NeoForge / Forge mods run only on their original game version. Clients run on Windows, macOS and Linux; dedicated servers on any OS with the right Java.</p>
</div></section>`;

  const compat = `<section class="s" id="compat"><div class="wrap">
  ${head('Compatibility, honestly', 'What works <span class="grad">today</span>', 'Nothing here means \u201Cfully compatible\u201D. Most mods were checked by automated smoke tests, and a few (JEI, Farmer\u2019s Delight) by deeper probes plus human testing.')}
  <div class="table-wrap reveal"><table><thead><tr><th>What</th><th>Status (dev7)</th><th>Detail</th></tr></thead><tbody>
    <tr><td><strong>Native Keystone mods</strong> (Java, Python)</td><td>${badge('ok', 'Works')}</td><td>Example mods tested on 26.3, 1.21.1 and 1.20.1</td></tr>
    <tr><td><strong>JEI</strong> (NeoForge 1.21.1)</td><td>${badge('ok', 'Mostly works')}</td><td>Automated probes and real-input QA</td></tr>
    <tr><td><strong>Farmer\u2019s Delight</strong> (NeoForge 1.21.1)</td><td>${badge('ok', 'Mostly works')}</td><td>Cooking pot GUI, recipe book, cutting board, crops; <a href="docs/players.html#known-caveats-dev7">gaps listed</a></td></tr>
    <tr><td><strong>Sodium</strong></td><td>${badge('ok', 'Works (Fabric build)')}</td><td>Also mixed with NeoForge mods in one install; the NeoForge/Forge builds are <strong>blocked</strong></td></tr>
    <tr><td>Basic Fabric / NeoForge / Forge 1.20.1 content and library mods</td><td>${badge('warn', 'Partial')}</td><td>Many load and pass smoke tests; see the <a href="docs/compat.html">full table</a></td></tr>
    <tr><td>NeoForge mods on 26.x</td><td>${badge('no', 'Not yet')}</td><td>Deferred</td></tr>
  </tbody></table></div>
</div></section>`;

  const modders = `<section class="s alt" id="modders"><div class="wrap">
  <div class="split">
    <div class="reveal">
      <span class="kicker ice">For modders</span>
      <h2 class="title">From zero to <span class="grad-ice">running mod</span> in four commands</h2>
      <p class="sub">Keystone isn\u2019t on a public Maven repository yet, so publish it locally once, copy a template and run it.</p>
      <ol class="steps">
        <li><b>Publish locally</b>Run <code>./gradlew publishToMavenLocal</code> in the repo.</li>
        <li><b>Copy a template</b><code>templates/mod-template</code> (Java) or <code>templates/python-mod-template</code>.</li>
        <li><b>Build</b>Compiles and runs <code>keystone-check</code> on your jar.</li>
        <li><b>Run</b><code>runClient</code> or <code>runServer</code> (needs JDK 25).</li>
      </ol>
      <a class="btn ghost sm" href="docs/first-mod.html">Walk through your first mod ${icon('arrow')}</a>
    </div>
    <div class="reveal" style="--rd:.1s">
      ${codeBlock('bash', QUICK, 'terminal')}
      <div class="tabs" data-tabs>
        <div class="tab-bar" role="tablist" aria-label="Language"><button role="tab" aria-selected="true" data-tab="java">Java</button><button role="tab" aria-selected="false" data-tab="py">Python</button></div>
        <div class="tab-pane" data-pane="java">${codeBlock('java', JAVA, 'GlowBerries.java (excerpt)')}</div>
        <div class="tab-pane" data-pane="py">${codeBlock('python', PY, 'main.py')}</div>
      </div>
    </div>
  </div>
</div></section>`;

  const phases = [['1', 'API design &amp; format', 'ok', 'Done'], ['2', 'Core on 26.x &amp; dev kit', 'ok', 'Done'], ['3', 'Adapters 1.21.1 &amp; 1.20.1', 'ok', 'Done'], ['4', 'Python mods', 'ok', 'Done'], ['5', 'Fabric / NeoForge / Forge loading', 'warn', 'In progress'], ['6', 'Older versions', 'todo', 'Planned']];
  const release = [
    ['now', 'Now &middot; v0.1.0-dev7', 'Current dev', 'Four of six phases done. Phase 5 (compatibility) is in progress.'],
    ['alpha', 'Next &middot; v0.1.0-alpha.N', 'Alpha', 'Starts when Phase 5 is finished, including 26.x, and the Project Tester has passed the release candidate.'],
    ['beta', 'Later &middot; v0.N.0-beta.N', 'Beta', 'A frozen API, broader compatibility, and no known crashes or data-loss bugs in the tested set.'],
    ['rel', 'Goal &middot; v1.0.0', 'Release', 'Small and medium mods work pretty well; large mods like Create need conversion. Adapters ship quickly. 1.18, 1.16 and possibly 1.12.2 are added.'],
  ];
  const road = `<section class="s" id="roadmap"><div class="wrap">
  ${head('Roadmap', 'Where it is, <span class="grad">where it\u2019s going</span>', 'Keystone uses <code>-dev</code> builds until Phase 5 is finished. Alpha, beta and the 1.0 release are defined by what a player or mod developer can rely on, not just by how much exists.')}
  <ol class="stage-strip reveal">${release.map(([k, tag, t, p]) => `<li class="${k}"><span class="stag">${tag}</span><b>${t}</b><p>${p}</p></li>`).join('')}</ol>
  <ol class="track reveal">${phases.map(([n, t, k, s]) => `<li class="${k === 'ok' ? 'done' : k === 'warn' ? 'prog' : 'plan'}"><span class="n">${n}</span><b>${t}</b>${badge(k, s)}</li>`).join('')}</ol>
  <div style="margin-top:36px" class="reveal"><a class="btn ghost" href="roadmap.html">See the full roadmap ${icon('arrow')}</a></div>
</div></section>`;

  const status = `<section class="s" style="padding:0"><div class="wrap">
  ${callout('warn', '<strong>This is a development pre-release.</strong> Version <code>0.1.0-SNAPSHOT</code>; the API can still change before 1.0. Back up worlds before using it. Upgrading from an older dev build has not been tested, and the Windows installer is not code-signed.')}
</div></section>
<section class="s" style="padding-top:56px"><div class="wrap"><div class="band reveal">
  <h2>Try the ${BUILD.version} pre-release</h2>
  <p>Installer, Prism instances, server folders and example mods are on GitHub Releases. The repository is private for now, so you\u2019ll need access to download.</p>
  <div class="cta"><a class="btn primary" href="downloads.html">${icon('download')} Downloads</a><a class="btn ghost" href="docs/players.html">${icon('book')} Player guide</a></div>
</div></div></section>`;

  return layout({ title: 'Keystone Loader: one stable API, every Minecraft version', desc: 'Keystone is a Minecraft mod loader written from scratch. Native mods run unchanged on 26.3, 1.21.1 and 1.20.1; many Fabric, NeoForge and Forge mods load in compatibility mode.', active: 'home', body: hero + features + versions + compat + modders + road + status });
}
