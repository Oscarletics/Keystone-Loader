# Keystone

Keystone is a from-scratch Minecraft mod loader. Write one Java or Python mod against a
version-independent API, and the same jar runs on Minecraft **26.1 through 26.4.1**, **1.21.1**
and **1.20.1**, on both the client and a dedicated server. A compatibility layer also loads
many Fabric, NeoForge and Forge mods — on 26.3 and 1.21.1, and at a basic level on 1.20.1.

> **Alpha software.** Keystone is a pre-1.0 alpha: the API can still change, compatibility
> with other loaders is incomplete, and you should back up worlds before playing.
>
> The latest release is
> [v0.1.0-alpha.2](https://github.com/Oscarletics/Keystone-Loader/releases/tag/v0.1.0-alpha.2),
> "The API Update" (20 December 2026). It is on this `main` branch and ships pre-built
> packages for all nine supported Minecraft versions: **26.4.1, 26.4, 26.3, 26.2, 26.1.2,
> 26.1.1, 26.1, 1.21.1 and 1.20.1**.
>
> **The API update (Stages 1–6) is released** in v0.1.0-alpha.2, together with the Starloom
> example mods, the in-game Keystone Settings screen and opt-in local crash reports.
> Everything about Stages 1–6 below (and Starloom) describes this release.

[Player guide](docs/PLAYERS.md) ·
[Write a first mod](docs/FIRST_MOD.md) ·
[Java API](docs/API.md) ·
[Java API guide](docs/JAVA_API_GUIDE.md) ·
[Python mods](docs/PYTHON_MODS.md) ·
[Python API guide](docs/PYTHON_API_GUIDE.md) ·
[Building](docs/DEVELOPING.md) ·
[All docs](docs/README.md) ·
[Roadmap](docs/ROADMAP.md) ·
[Website](https://oscarletics.github.io/keystone/) ·
[Licence](LICENSE)

Keystone is licensed under the [GNU Lesser General Public License v3.0](LICENSE).
Minecraft is the property of Mojang Studios and Microsoft; this project is not affiliated
with them. The game itself is **not** redistributed here — you need a paid Minecraft
account and official game files.

## Supported versions

Native Keystone mods (Java and Python) run on every version below, client and dedicated
server. The Fabric / NeoForge / Forge compatibility layer is version-specific.

| Minecraft | Java | Native Keystone mods | Other-loader mods |
|---|---|---|---|
| **26.4.1** | 25 | client + server | not yet (refused with a clear message) |
| **26.4** | 25 | client + server | not yet (refused with a clear message) |
| **26.3** | 25 | client + server | Fabric 26.3 and NeoForge 26.3 ([known gaps](docs/COMPAT.md)) |
| **26.2** | 25 | client + server | not yet (refused with a clear message) |
| **26.1.2** | 25 | client + server | not yet |
| **26.1.1** | 25 | client + server | not yet |
| **26.1** | 25 | client + server | not yet |
| **1.21.1** | 21 | client + server | Fabric and NeoForge |
| **1.20.1** | 17 | client + server | Fabric; basic Forge only |

The 26.x adapter is compiled against Minecraft 26.3 and uses runtime gating so native
Keystone mods also run on the other 26.x releases, 26.1–26.2 and 26.4 / 26.4.1. Details:
[Supporting Minecraft 26.x](docs/VERSIONS_26X.md).

<p align="center">
  <img src="docs/img/client-title-26.1.png" alt="Minecraft 26.1 title screen running Keystone with two example mods" width="720">
</p>
<p align="center"><em>Minecraft 26.1, running Keystone 0.1.0-SNAPSHOT with the Glow Berries and Python Berries example mods.</em></p>

## Features

**For players**

- An installer for the official Minecraft Launcher and [Prism Launcher](https://prismlauncher.org/), plus importable Prism instance zips and dedicated-server zips.
- A Mods button on the title screen, a handshake so a Keystone server and client must share the same mods, and a full-screen error when they don't.
- Drop Fabric, NeoForge or Forge jars into `mods/` — where the compatibility layer is available, Keystone converts them on first launch.
- Python mods are ordinary Keystone jars. The first one you install downloads a pinned, SHA-256-verified GraalPy runtime (about 198 MB) from Maven Central; later launches reuse the cache.
- A **Keystone Settings** screen in game (**Mods > Keystone Settings**) with three tabs: **Privacy & Diagnostics**, **Compatibility Cache** and **Mods & Info**.
- **Opt-in local crash reports**, off by default. When turned on, Keystone saves crash reports to `keystone/crash-reports/`, and **Export crash report** copies the latest one for sharing. Reports stay on your computer: nothing is uploaded and no network traffic is involved.

**For mod developers**

- One API jar, compiled as Java 8, with no Minecraft types on the classpath. The same mod jar is meant to run on every supported game version.
- Registries for blocks and items (real `BuiltInRegistries` injection, recipes, tags, loot, and generated client assets), Brigadier commands, typed events, configuration, and a packet API.
- Java mods use a Gradle plugin (`dev.keystone.mod`). Python 3.11 mods use the same Keystone surface (`import keystone as ks`) and ship as a normal jar.
- Mixin 0.8.7 is on the runtime classpath if you need your own mixins.
- **The API update (Stages 1–6)** widens the API on all nine supported versions, for Java and Python mods:
  see [below](#the-api-update-stages-16).

### In game

<table>
<tr>
<td width="50%"><img src="docs/img/client-world-26.3.png" alt="Glow Lamp and Glow Pie placed in a Minecraft 26.3 world"></td>
<td width="50%"><img src="docs/img/mods-screen-26.1.png" alt="Keystone Mods screen on Minecraft 26.1 listing Keystone, Glow Berries and Python Berries"></td>
</tr>
<tr>
<td><em>Glow Berries on Minecraft 26.3: a Glow Lamp and Glow Pie, plus a client–server ping.</em></td>
<td><em>The Mods screen on Minecraft 26.1, showing the two example mods.</em></td>
</tr>
<tr>
<td><img src="docs/img/python-berries-26.3.png" alt="Python Berries items and snake lamp in a Minecraft 26.3 world"></td>
<td><img src="docs/img/installer-windows-client.png" alt="Keystone installer on Windows, client install for the official launcher"></td>
</tr>
<tr>
<td><em>Python Berries on 26.3 — the same idea, written in Python.</em></td>
<td><em>The Windows installer, installing a Keystone client into the official launcher.</em></td>
</tr>
</table>

The same example mods also run on 1.21.1 and 1.20.1
([title](docs/img/client-title-1.21.1.png),
[world](docs/img/client-world-1.21.1.png);
[title](docs/img/client-title-1.20.1.png),
[world](docs/img/client-world-1.20.1.png)).
The handshake has a [full-screen error](docs/img/error-screen.png) when the server and
client disagree about which mods to load.

## Install

Build artifacts are still versioned `0.1.0-SNAPSHOT`. Full player instructions, including
upgrading, conversion-cache notes and troubleshooting, are in the
[player guide](docs/PLAYERS.md).

### Pre-built packages (v0.1.0-alpha.2)

Download from the
[v0.1.0-alpha.2 release](https://github.com/Oscarletics/Keystone-Loader/releases/tag/v0.1.0-alpha.2)
("The API Update", 20 December 2026). That release ships packages for all nine supported
versions: **26.4.1, 26.4, 26.3, 26.2, 26.1.2, 26.1.1, 26.1, 1.21.1 and 1.20.1**.

| Package | Files |
|---|---|
| Installer (Windows) | `Keystone-Installer-0.1.0-SNAPSHOT.exe` |
| Installer (any OS, Java 8+) | `keystone-installer-0.1.0-SNAPSHOT.jar` |
| Prism instances | `Keystone-v0.1.0-alpha.2-prism-packs.zip`: the alpha.2 release shipped 18 zips (a plain and a `-prism-python` zip per version). Builds from this tree ship one `Keystone-<mc>-prism.zip` per version, with Python included |
| Dedicated servers | `Keystone-v0.1.0-alpha.2-server-packs.zip`: 9 zips, `Keystone-<mc>-server.zip` for each of the nine versions |
| Example mods | `Keystone-v0.1.0-alpha.2-examples.zip`: `glowberries-0.1.0-SNAPSHOT.jar`, `pythonberries-0.1.0-SNAPSHOT.jar`, `starloom-0.1.0-SNAPSHOT.jar`, `starloom-python-0.1.0-SNAPSHOT.jar` |
| Core jars | `Keystone-v0.1.0-alpha.2-core-jars.zip`: `keystone-api`, `keystone-loader` and the `keystone-adapter` jars for 26.x, 1.21.1 and 1.20.1 |
| Checksums | `SHA256SUMS.txt`: SHA-256 checksums of the six files above (verify with `sha256sum -c SHA256SUMS.txt`) |

Each Prism zip includes Glow Berries, Starloom, Python Berries and Starloom (Python).
Python support is on by default. Turn it off in the game under Mods → Keystone Settings
(Privacy & Diagnostics) and restart to leave Python mods unloaded (no packs, not in the mods
list) and skip the GraalPy download.
Server zips include the same four example mods. The installers can install Keystone for
any of the nine versions directly.

**Installer.** Download the `.exe` (Windows) or the `.jar` (any OS; run
`java -jar keystone-installer-0.1.0-SNAPSHOT.jar`). Pick the Minecraft version, then
**Client** (Minecraft Launcher or Prism) or **Server**. Optionally tick the example mods
(Glow Berries and Starloom; the Python option adds Python Berries and Starloom (Python))
and click **Install**. In the official launcher, choose the "Keystone \<version\>"
installation and press Play. In Prism, press F5 and launch "Keystone \<version\>". Put
further mod jars in the `mods` folder the installer shows.

The Windows exe is not code-signed; SmartScreen or antivirus tools may warn. The installer
logs to `%LOCALAPPDATA%\Keystone\installer.log` on Windows. CLI flags are listed by
`--help`: `--example` installs Glow Berries and Starloom, `--python-example` installs Python Berries and
Starloom (Python) (GraalPy is downloaded on first start). The installer's default game version is 26.4.1.

**Prism zip.** In Prism Launcher: **Add Instance → Import**, choose
`Keystone-<mc>-prism.zip`, launch it, and add mods to the instance's `mods` folder.
The instance includes Python support. To skip Python mods, turn Python support off in
Keystone Settings and restart.

**Dedicated server.** Unzip `Keystone-<mc>-server.zip` and run `start.sh` (macOS/Linux) or
`start.bat` (Windows) with the matching Java version (25 / 21 / 17). On first start, set
`eula=true` in `eula.txt` (Mojang's EULA). Put the **same mods** in the server's and every
client's `mods` folder. A Keystone server with Keystone content refuses vanilla clients
and clients with a different mod set.

## The API update (Stages 1–6)

> **Status: released** in
> [v0.1.0-alpha.2](https://github.com/Oscarletics/Keystone-Loader/releases/tag/v0.1.0-alpha.2),
> "The API Update" (20 December 2026), which is on this `main` branch. The pre-built
> packages on that release include it.

The Keystone API covers, on all nine supported versions and for both Java and Python mods: blocks, items,
tools and armour, entities, sounds, particles, effects, menus, screens and the HUD, saved data and
synced config, and the Stage 6 additions: item and block rendering hooks, recipes (shaped, shapeless,
cooking, stonecutting), tags, loot tables and injections, advancements, ore and flower worldgen with
biome changes, enchantments (data-driven on 1.21.1 and 26.x, resolved by Keystone itself on 1.20.1,
including tags and exact weights), and cross-mod hooks (`Mods.provide`, `Mods.call`, messages).
Keystone tools and armour are automatically enchantable like vanilla ones, and `Enchantments.canApply` tells a mod
whether an enchantment fits a stack.
Prism zips and server zips include Glow Berries, Starloom and the Python twins. Python support
can be turned off in Keystone Settings.
**[Starloom](examples/starloom/README.md)** (Java, with a Python twin) shows all of it in one small mod;
see [docs/API.md](docs/API.md) for the reference.

## Write a mod

The same jar is meant to run on every supported Minecraft version. These snippets are
shortened from the in-repo examples; the full walkthrough is in
[FIRST_MOD.md](docs/FIRST_MOD.md).

### Java

```java
@Mod("glowberries")
public final class GlowBerries implements ModInitializer {
    @Override
    public void init(ModContext ctx) {
        RegistryRef<Item> pie = Registries.items().register("glow_pie",
                ItemDefinition.builder().food(Food.of(8, 0.6f)).tab(CreativeTabs.FOOD).build());
        Registries.blocks().register("glow_lamp",
                BlockDefinition.builder().material(BlockDefinition.Material.GLASS)
                        .light(15).strength(0.3f).withItem().build());

        ctx.events().on(PlayerEvents.BLOCK_BREAK, e -> {
            if (e.state().is(Identifier.parse("minecraft:sweet_berry_bush")))
                e.player().sendMessage(Text.literal("Berries!").color(Color.GOLD));
        });
        ctx.commands().register("glow", (source, args) -> {
            if (source.player() == null) return 0;
            source.player().give(pie.get().stack(1));
            return 1;
        });
    }
}
```

### Python

```python
import keystone as ks

def init(mod: ks.Mod):
    pie = mod.items.register("python_pie", food=ks.Food(6, 0.6))
    mod.blocks.register("snake_lamp", material=ks.materials.GLASS, light=12, strength=0.3)

    @mod.on(ks.events.BLOCK_BREAK)
    def on_break(e):
        if e.state.is_("minecraft:sweet_berry_bush"):
            e.player.give(pie)
            e.player.send("Sss! A Python Pie!", ks.Color.AQUA)

    @mod.command("pyberries")
    def pyberries(source, args):
        if source.player is None:
            return 0
        source.player.give(pie, 2)
        return 2
```

Java mods use the `dev.keystone.mod` Gradle plugin after
`./gradlew publishToMavenLocal` in this repo (or start from `templates/mod-template`).
Python mods start from `templates/python-mod-template`. The complete example mods live
in [`examples/glowberries`](examples/glowberries) and
[`examples/pythonberries`](examples/pythonberries); the [Starloom](examples/starloom) showcase
(with a [Python twin](examples/starloom-python)) uses the Stage 1–6 APIs together. API reference:
[API.md](docs/API.md) and [PYTHON_MODS.md](docs/PYTHON_MODS.md).

## Building from source

You need **JDK 17+** to run Gradle, plus **JDK 25, 21 and 17** for the 26.x, 1.21.1 and
1.20.1 adapters. The first build downloads Minecraft and official mappings into `.cache/`
(never committed or redistributed). The Windows installer exe also needs Go 1.22+ and
Node.js.

```bash
./gradlew build                 # everything, with unit tests
./gradlew publishToMavenLocal   # API, plugin and loader into ~/.m2 (for your own mods)
```

Run Keystone from this tree (accepts Mojang's EULA via the property):

```bash
# 26.3 client (default). Other 26.x: -Pkeystone.mc26.version=26.1
./gradlew :keystone-adapter-26x:runClient -Pkeystone.acceptEula=true
./gradlew :keystone-adapter-1211:runClient -Pkeystone.acceptEula=true
./gradlew :keystone-adapter-1201:runClient -Pkeystone.acceptEula=true
```

Package Prism instances and the installer, including every 26.x version (outputs under each
module's `build/distributions/`):

```bash
./gradlew :keystone-adapter-26x:prismInstances    # Keystone-<mc>-prism.zip for all seven 26.x versions (Python included)
./gradlew :keystone-adapter-1211:prismInstance :keystone-adapter-1201:prismInstance
./gradlew :keystone-installer:assemble            # installer jar + Windows exe + server zips
```

More commands, tests and layout notes: [DEVELOPING.md](docs/DEVELOPING.md).

## Compatibility

Keystone can convert many Fabric, NeoForge and Forge mods and run them on their original
game version. Conversion happens on first launch and is cached. Results and known gaps
are documented in [COMPAT.md](docs/COMPAT.md).

Notable current limits:

- On the 26 line, Fabric and NeoForge mods load when their own Minecraft range includes the
  running version (26.1 through 26.4.1). A mod built for a different version is still refused
  with a clear message. Client-event and 26.4 command gaps are listed in
  [docs/VERSIONS_26X.md](docs/VERSIONS_26X.md).
- 26.3 content-mod support has been exercised with a 27-mod set (Project Tester PASS of
  `b832415`), including JEI, Traveler's Backpack and Sophisticated Backpacks. Remaining
  26.3 gaps include missing-texture icons for Sophisticated Backpacks Alchemy / Advanced
  Alchemy Upgrade, custom ingredient codecs, and leftover `particle` texture-slot warnings.
- Farmer's Delight and Sodium (the **Fabric** build) work reasonably well, with caveats
  in the player guide. The native NeoForge Sodium build is blocked on purpose.
- Forge 1.20.1 supports basic mods only (for example, Forge Farmer's Delight 1.20.1 does
  not load).

## Roadmap

Phases 1–3 (API, core on 26.x, and the 1.21.1 / 1.20.1 adapters) are done. Python mods
and a substantial Fabric / NeoForge / Forge compatibility layer are in place; Phase 5
is not declared finished while the known gaps above remain. Older Minecraft versions
(1.19, 1.18, 1.16, potentially 1.12.2) are still ahead. Stages 1–6 of the API expansion (GUI,
entities, rendering, worldgen, data, enchantments and more) shipped in v0.1.0-alpha.2
("The API Update"), along with the Keystone Settings screen and opt-in local crash
reports; later API gaps follow the coverage tracker.

The honest, dated status of each phase, plus planned alpha work (mod failure isolation,
broader 26.x compatibility, an AI porting tool), is in
[ROADMAP.md](docs/ROADMAP.md).

## Repository layout

| Path | Contents |
|---|---|
| `keystone-api/` | Stable modding API (Java 8): the only cross-version contract |
| `keystone-loader/` | Loader core: discovery, manifests, class loading, Mixin, compatibility conversion |
| `keystone-adapter-26x/`, `-1211/`, `-1201/` | Per-version adapters (Java 25 / 21 / 17) |
| `compat-shims/` | Fabric / NeoForge / Forge API re-implementations, per version |
| `keystone-python/` | GraalPy bridge and the `keystone` Python package |
| `keystone-installer/` | Installer (jar, Windows exe, server zips) |
| `keystone-gradle/`, `keystone-checker/`, `keystone-manifest/` | Mod Gradle plugin, `keystone-check`, manifest model |
| `templates/` | `mod-template`, `python-mod-template` |
| `examples/` | `glowberries` (Java), `pythonberries` (Python), `starloom` (Java) and `starloom-python` (Python) showcases |
| `scripts/` | `verify-packages.sh` (package check), `smoke-mc26.sh` |
| `docs/` | Player, developer and design documentation |

Architecture and design decisions: [DESIGN.md](docs/DESIGN.md).

## Licence and credits

Keystone is [LGPL-3.0](LICENSE) (the GNU GPL v3 text is included in
[`LICENSES/GPL-3.0.txt`](LICENSES/GPL-3.0.txt) as required). Compatibility shims
re-implement Fabric, NeoForge and Forge APIs; they are Keystone-authored, not a
redistribution of those loaders or of the game.

Authors: **Oscar (Oscarletics)** and **Grok Bot**.
