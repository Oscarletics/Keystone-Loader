import { layout, icon, badge, callout, codeBlock, head, pageHead, REPO, RELEASES, TAG, ASSET, BUILD } from './lib.mjs';

const art = (ic, tone, name, desc, tag, href) => `<article class="dl reveal"><div class="ico ${tone}">${icon(ic)}</div><div><h3>${href ? `<a href="${href}" rel="noopener"><code>${name}</code></a>` : `<code>${name}</code>`}</h3><p>${desc}</p>${tag ? `<p style="margin-top:8px">${tag}</p>` : ''}</div></article>`;
const KIT = `git clone ${REPO} && cd Keystone-Loader
./gradlew publishToMavenLocal          # dev.keystone:* and the dev.keystone.mod plugin into ~/.m2
cp -r templates/mod-template ~/mymod && cd ~/mymod   # or templates/python-mod-template
./gradlew build                        # compiles and runs keystone-check
./gradlew runClient                    # or runServer (needs JDK 25)`;
const CLI = `java -jar keystone-installer-0.1.0-SNAPSHOT.jar --official | --prism | --prism-zip | --server \\
    [--minecraft 26.4.1|26.4|26.3|26.2|26.1.2|26.1.1|26.1|1.21.1|1.20.1] [--dir PATH] [--example] [--python-example]
java -jar keystone-installer-0.1.0-SNAPSHOT.jar --help`;
const SERVER = `unzip Keystone-26.3-server.zip && cd Keystone-26.3-server
# first start creates eula.txt: set eula=true (you agree to Mojang's EULA)
./start.sh        # macOS / Linux   (start.bat on Windows)`;

export function downloads() {
  const banner = `<div class="callout info" style="margin-top:0">${icon('info')}<p>Pre-built packages on the <a href="${TAG}" rel="noopener">${BUILD.version}</a> release are for <strong>26.3, 1.21.1 and 1.20.1</strong>. Current <code>main</code> can also build installer, Prism and server packages for 26.1, 26.1.1, 26.1.2 and 26.2; those zips are not attached to this tag. See the <a href="docs/developing.html">developer docs</a> to build them from source.</p></div>`;
  const preview = `<div class="callout" style="margin-top:18px">${icon('alert')}<p><strong>The API update is not in these downloads.</strong> The Stage 1\u20136 API and the Starloom example live on the <a href="${REPO}/tree/batch/api-expansion" rel="noopener"><code>batch/api-expansion</code> branch</a>. The public alpha \u201CThe API update\u201D is not out and the merge to <code>main</code> is on hold. Build from that branch to try it; packages built there include Glow Berries and Starloom (and the Python twins in <code>-prism-python</code> and server zips).</p></div>`;
  const latest = `<div class="latest reveal">
    <div><span class="status warn">Alpha</span><h3>Keystone ${BUILD.version}</h3><p>Released ${BUILD.date} &middot; artifacts still versioned <code>0.1.0-SNAPSHOT</code> &middot; pre-built for Minecraft 26.3, 1.21.1 and 1.20.1. Alpha software: the API can still change before 1.0, so back up worlds first.</p></div>
    <div class="cta" style="margin:0"><a class="btn primary" href="${TAG}" rel="noopener">${icon('github')} Open ${BUILD.version} on GitHub</a><a class="btn ghost" href="${RELEASES}" rel="noopener">All releases</a></div>
  </div>`;
  const players = `<section class="s" id="players"><div class="wrap">
  ${head('For players', 'Download &amp; <span class="grad">install</span>', 'Everything below is attached to the ' + BUILD.version + ' release. No third-party mods are distributed; put your own mod jars in the <code>mods</code> folder.')}
  ${banner}${preview}${latest}
  <h3 class="sub-h">What\u2019s in the release</h3>
  <div class="dl-grid">
    ${art('monitor', '', 'Keystone-Installer-0.1.0-SNAPSHOT.exe', 'Windows installer. Native, needs no Java to install. Not code-signed, so SmartScreen or antivirus tools may warn.', badge('ok', 'Windows'), `${ASSET}/Keystone-Installer-0.1.0-SNAPSHOT.exe`)}
    ${art('cpu', 'ice', 'keystone-installer-0.1.0-SNAPSHOT.jar', 'The same installer for macOS, Linux or Windows with Java 8+. Run <code>java -jar keystone-installer-0.1.0-SNAPSHOT.jar</code>.', badge('ok', 'Any OS'), `${ASSET}/keystone-installer-0.1.0-SNAPSHOT.jar`)}
    ${art('box', '', 'Keystone-&lt;mc&gt;-prism.zip', 'Prism Launcher instance (<b>Add Instance &gt; Import</b>). On this release: 26.3, 1.21.1 and 1.20.1.', badge('todo', 'Prism'), RELEASES)}
    ${art('terminal', 'ok', 'Keystone-&lt;mc&gt;-prism-python.zip', 'The same plus the Python Berries example. Downloads GraalPy (about 198 MB) on first launch.', badge('todo', 'Prism + Python'), RELEASES)}
    ${art('server', 'ice', 'Keystone-&lt;mc&gt;-server.zip', 'Dedicated server folder with <code>start.sh</code> / <code>start.bat</code> and both example mods. On this release: 26.3, 1.21.1 and 1.20.1.', badge('ok', 'Server'), RELEASES)}
    ${art('puzzle', '', 'glowberries / pythonberries', 'The example mods: Glow Berries (Java) and Python Berries. Handy to check an install works.', badge('warn', 'Examples'), `${ASSET}/glowberries-0.1.0-SNAPSHOT.jar`)}
  </div>
  <p class="note-p">Direct links for the published Prism and server zips:
    <a href="${ASSET}/Keystone-26.3-prism.zip" rel="noopener">26.3 Prism</a> &middot;
    <a href="${ASSET}/Keystone-26.3-prism-python.zip" rel="noopener">26.3 Prism + Python</a> &middot;
    <a href="${ASSET}/Keystone-26.3-server.zip" rel="noopener">26.3 server</a> &middot;
    <a href="${ASSET}/Keystone-1.21.1-prism.zip" rel="noopener">1.21.1 Prism</a> &middot;
    <a href="${ASSET}/Keystone-1.21.1-prism-python.zip" rel="noopener">1.21.1 Prism + Python</a> &middot;
    <a href="${ASSET}/Keystone-1.21.1-server.zip" rel="noopener">1.21.1 server</a> &middot;
    <a href="${ASSET}/Keystone-1.20.1-prism.zip" rel="noopener">1.20.1 Prism</a> &middot;
    <a href="${ASSET}/Keystone-1.20.1-prism-python.zip" rel="noopener">1.20.1 Prism + Python</a> &middot;
    <a href="${ASSET}/Keystone-1.20.1-server.zip" rel="noopener">1.20.1 server</a> &middot;
    <a href="${ASSET}/pythonberries-0.1.0-SNAPSHOT.jar" rel="noopener">pythonberries.jar</a>.</p>

  <h3 class="sub-h" id="reqs">Requirements</h3>
  <div class="table-wrap reveal"><table><thead><tr><th>Minecraft</th><th>Java</th><th>Native Keystone mods</th><th>Compatibility mode</th></tr></thead><tbody>
    <tr><td><strong>26.4.1, 26.4</strong></td><td>25</td><td>Yes (client + server; <code>batch/api-expansion</code> branch, not released)</td><td>not yet (refused with a clear message)</td></tr>
    <tr><td><strong>26.3</strong></td><td>25</td><td>Yes (client + server)</td><td>Fabric 26.3 and NeoForge 26.3 (known gaps)</td></tr>
    <tr><td><strong>26.2, 26.1.2, 26.1.1, 26.1</strong></td><td>25</td><td>Yes (client + server)</td><td>not yet (refused with a clear message)</td></tr>
    <tr><td><strong>1.21.1</strong></td><td>21</td><td>Yes (client + server)</td><td>Fabric and NeoForge</td></tr>
    <tr><td><strong>1.20.1</strong></td><td>17</td><td>Yes (client + server)</td><td>Fabric; basic Forge only</td></tr></tbody></table></div>
  <p class="note-p">Clients run on Windows, macOS and Linux through the Minecraft Launcher or Prism Launcher. The Minecraft Launcher brings its own Java and Prism can download it; a dedicated server needs that Java installed. On 1.21.1 and 1.20.1 the first launch downloads Mojang\u2019s mappings and remaps the game locally (a few seconds, cached in <code>~/.keystone/cache</code>).</p>

  <h3 class="sub-h" id="install">Step-by-step install</h3>
  <div class="tabs" data-tabs>
    <div class="tab-bar" role="tablist" aria-label="Install method"><button role="tab" aria-selected="true" data-tab="inst">Installer</button><button role="tab" aria-selected="false" data-tab="prism">Prism zip</button><button role="tab" aria-selected="false" data-tab="srv">Dedicated server</button></div>
    <div class="tab-pane" data-pane="inst"><ol class="steps">
      <li><b>Download the installer</b><code>Keystone-Installer-0.1.0-SNAPSHOT.exe</code> (Windows) or <code>keystone-installer-0.1.0-SNAPSHOT.jar</code> (any OS, Java 8+).</li>
      <li><b>Choose what to install</b>Pick the Minecraft version, then <b>Client</b> (Minecraft Launcher or Prism) or <b>Server</b>. Optionally tick the example mods (Glow Berries and Starloom; the Python option adds Python Berries and Starloom (Python)).</li>
      <li><b>Click Install</b>The installer logs to <code>%LOCALAPPDATA%\\Keystone\\installer.log</code> on Windows.</li>
      <li><b>Launch</b>Minecraft Launcher: choose the \u201CKeystone &lt;version&gt;\u201D installation and press Play. Prism: press F5 and launch \u201CKeystone &lt;version&gt;\u201D.</li>
      <li><b>Add mods</b>Put mod jars in the <code>mods</code> folder the installer shows.</li></ol>
      ${codeBlock('bash', CLI, 'command line')}</div>
    <div class="tab-pane" data-pane="prism"><ol class="steps">
      <li><b>Download the zip</b><code>Keystone-&lt;mc&gt;-prism.zip</code> (or <code>-prism-python.zip</code> for the Python example).</li>
      <li><b>Import it</b>In Prism Launcher: <b>Add Instance &gt; Import</b> and choose the zip.</li>
      <li><b>Launch and add mods</b>Start the instance, then add mods to the instance\u2019s <code>mods</code> folder.</li></ol></div>
    <div class="tab-pane" data-pane="srv"><ol class="steps">
      <li><b>Unzip the server</b><code>Keystone-&lt;mc&gt;-server.zip</code>.</li>
      <li><b>Start it with the right Java</b><code>start.sh</code> (macOS/Linux) or <code>start.bat</code> (Windows).</li>
      <li><b>Accept the EULA</b>On first start set <code>eula=true</code> in <code>eula.txt</code> (Mojang\u2019s EULA).</li>
      <li><b>Match the mods</b>Put the <b>same mods</b> in the server\u2019s and every client\u2019s <code>mods</code> folder. A Keystone server with Keystone content refuses vanilla clients and clients with different Keystone mods.</li></ol>
      ${codeBlock('bash', SERVER, 'server')}</div>
  </div>
  ${callout('warn', '<strong>Upgrading</strong> from an older dev build has <b>not been tested</b>. Safe route: back up the world and <code>mods</code>, install alpha.1 as a new installation / Prism instance / server folder, then copy <code>mods</code> and the world across.')}
  <p class="note-p">Using Fabric, NeoForge or Forge mods? Just drop the jar into <code>mods</code>; see the <a href="docs/players.html#using-fabric-neoforge-and-forge-mods">player guide</a>. Something wrong? <a href="docs/faq.html">Troubleshooting</a>.</p>
</div></section>`;

  const modders = `<section class="s alt" id="modders"><div class="wrap">
  ${head('For mod developers', 'The <span class="grad-ice">modder kit</span>', 'Keystone isn\u2019t on a public Maven repository yet, so you publish the API and Gradle plugin to your local Maven once, then start from a template.', false, true)}
  <div class="split">
    <div class="reveal">
      <ol class="steps">
        <li><b>Clone and publish</b><code>./gradlew publishToMavenLocal</code> puts <code>dev.keystone:*</code> and the <code>dev.keystone.mod</code> plugin into <code>~/.m2</code>.</li>
        <li><b>Copy a template</b><code>templates/mod-template</code> (Java) or <code>templates/python-mod-template</code>.</li>
        <li><b>Build</b><code>./gradlew build</code> compiles and runs <code>keystone-check</code>.</li>
        <li><b>Run</b><code>./gradlew runClient</code> or <code>runServer</code> (needs JDK 25; add <code>-Pkeystone.acceptEula=true</code> for the server).</li></ol>
    </div>
    <div class="reveal" style="--rd:.1s">${codeBlock('bash', KIT, 'terminal')}</div>
  </div>
  <div class="cards" style="margin-top:56px">
    <article class="card reveal"><div class="ico ice">${icon('wrench')}</div><h3>Gradle plugin</h3><p><code>dev.keystone.mod</code> adds <code>runClient</code>, <code>runServer</code> and <code>keystoneCheck</code> to your mod project.</p><a class="more" href="docs/first-mod.html">First mod ${icon('arrow')}</a></article>
    <article class="card reveal" style="--rd:.08s"><div class="ico">${icon('layers')}</div><h3>API &amp; javadoc</h3><p><code>keystone-api</code> is the stable Java 8 API, with javadoc. The only part with a cross-version guarantee.</p><a class="more" href="docs/api.html">API reference ${icon('arrow')}</a></article>
    <article class="card reveal" style="--rd:.16s"><div class="ico ok">${icon('terminal')}</div><h3>Python template</h3><p><code>templates/python-mod-template</code> and the Python Berries example, with a Pythonic <code>keystone</code> package.</p><a class="more" href="docs/python-mods.html">Python mods ${icon('arrow')}</a></article>
    <article class="card reveal"><div class="ico">${icon('file')}</div><h3>Mod format</h3><p>The <code>keystone.mod.json</code> manifest, version ranges, direct access, and the <a href="docs/keystone.mod.schema.json">JSON schema</a>.</p><a class="more" href="docs/mod-format.html">Mod format ${icon('arrow')}</a></article>
    <article class="card reveal" style="--rd:.08s"><div class="ico ice">${icon('gitbranch')}</div><h3>Build Keystone itself</h3><p>Building from source, dev/test commands and the repository layout, for contributors.</p><a class="more" href="docs/developing.html">Developing ${icon('arrow')}</a></article>
    <article class="card reveal" style="--rd:.16s"><div class="ico ok">${icon('blocks')}</div><h3>Example mods</h3><p><code>examples/glowberries</code>: items, a block, a command, config, packets, a Mixin and resources; attached to the release. <code>examples/starloom</code> (Java and Python) shows the unreleased API update and is built from the branch.</p><a class="more" href="${REPO}/tree/main/examples" rel="noopener">Browse examples ${icon('arrow')}</a></article>
  </div>
</div></section>`;

  return layout({ title: 'Downloads · Keystone', desc: 'Download Keystone v0.1.0-alpha.1: Windows installer, universal jar, Prism instance zips, dedicated server folders and example mods. Pre-built packages cover 26.3, 1.21.1 and 1.20.1.', active: 'downloads', path: 'downloads.html',
    body: pageHead('Downloads', 'Get <span class="grad">Keystone</span>', 'Installers for players and a kit for mod developers. This is an alpha pre-release, hosted on GitHub Releases.') + players + modders });
}
