# Keystone

Keystone is a Minecraft mod loader written from scratch. The goal is that **one mod jar runs on every Minecraft version Keystone supports**, through a stable API with an adapter for each game version. Mods can also be written in **Python** (GraalPy), and later on **Forge, NeoForge and Fabric mods** can be loaded in a compatibility mode.

**Status (November 2026): `0.1.0-SNAPSHOT`, development builds**

| | |
|---|---|
| Phase 1: API design and mod format | ✅ done |
| Phase 2: loader core and dev kit | ✅ done on **Minecraft 26.3**: client and dedicated server, Mixin, networking and join handshake, Mods screen, error screen, installer, Gradle plugin, mod template |
| Phase 3: 1.21.1 and 1.20.1 adapters | ✅ done: **the same Glow Berries jar runs on 26.3, 1.21.1 and 1.20.1** (client and server) |
| Phase 4: Python mods | ✅ done: **Python Berries, a mod written only in Python, runs on 26.3, 1.21.1 and 1.20.1** (client and server) via GraalPy |

![Title screen with Keystone](docs/img/client-title-26.3.png)

One jar, three game versions (the byte-identical `glowberries` jar, in a singleplayer world):

| 26.3 | 1.21.1 | 1.20.1 |
|---|---|---|
| ![26.3](docs/img/client-world-26.3.png) | ![1.21.1](docs/img/client-world-1.21.1.png) | ![1.20.1](docs/img/client-world-1.20.1.png) |

## Features

**For players**
- Supports **Minecraft 26.3, 1.21.1 and 1.20.1**. Keystone picks the right adapter for the game version, so mods don't ship per-version builds.
- An installer for the Minecraft Launcher (adds a "Keystone <version>" profile), Prism Launcher (creates an instance or an importable zip) and dedicated servers (downloads the server from Mojang and checks its SHA-1).
- A **Mods** button on the title screen and a mod list, with a "Keystone <version> (N mods)" line on the title screen.
- If a mod fails while the game starts, the game still opens and shows which mod failed and why. A crash report goes to `crash-reports/keystone-<date>.txt`, and a dedicated server stops cleanly instead of running half-loaded.
- A join handshake: vanilla clients, and clients with different Keystone mods, get a clear disconnect message.

| Mods screen | Error screen |
|---|---|
| ![Mods screen](docs/img/mods-screen.png) | ![Error screen](docs/img/error-screen.png) |

**For modders**
- A stable Java 8 API (`keystone-api`, with javadoc): mod entrypoints (common and client), registries, blocks, items, food, creative tabs, events (e.g. block break), commands, on-disk config (TOML), networking with typed packets, logging, and wrappers for players, worlds, entities and item stacks.
- Mod jars load as built-in resource and data packs, so `assets/` and `data/` work like vanilla's: textures, models, lang, loot tables, recipes.
- Version overlays for data whose format changed between versions: files under `mc1_21_1/` or `mc1_20_1/` in the mod jar replace the base ones on that version (e.g. 1.20.1's `recipes/` and `loot_tables/` folders). See [docs/MOD_FORMAT.md](docs/MOD_FORMAT.md).
- Mixin support (sponge-mixin 0.8.7) for direct access to Minecraft code when the API isn't enough.
- A manifest format, `keystone.mod.json`, with a [JSON schema](docs/keystone.mod.schema.json), version ranges and load-time checks with readable messages.
- `keystone-check`: validates a mod jar's manifest, API-only bytecode (Mixin packages excepted) and Java 8 target.
- The Gradle plugin `dev.keystone.mod`, with `runClient`, `runServer` and `keystoneCheck`, plus a mod template and the example mod Glow Berries.
- **Python mods** ([docs/PYTHON_MODS.md](docs/PYTHON_MODS.md)): `"main": "py:mymod.main:init"`, a Pythonic `keystone` package (items, blocks, events, commands, config, packets), and Python tracebacks on the error screen and in the log. GraalPy (about 198 MB) is downloaded and SHA-256-checked the first time a Python mod loads, and nothing is downloaded otherwise. There's a Python mod template and the example Python Berries.

| Python Berries on 1.20.1 | Python error screen |
|---|---|
| ![Python Berries](docs/img/python-berries-1.20.1.png) | ![Python error](docs/img/python-error.png) |

## Downloads

Development builds are on the pre-release [**v0.1.0-dev3**](https://github.com/Oscarletics/Keystone-Loader/releases/tag/v0.1.0-dev3):

| File | Use |
|---|---|
| `Keystone-Installer-0.1.0-SNAPSHOT.exe` | Windows installer: a native app that needs no Java to install |
| `keystone-installer-0.1.0-SNAPSHOT.jar` | The same installer for macOS, Linux or Windows with Java 8+ |
| `Keystone-<mc>-prism.zip` | A Prism Launcher instance (Add Instance > Import), for 26.3, 1.21.1 or 1.20.1 |
| `Keystone-<mc>-prism-python.zip` | The same, plus the Python Berries example (downloads GraalPy, about 198 MB, on first launch) |
| `Keystone-<mc>-server.zip` | A dedicated server folder with `start.sh` / `start.bat` and both example mods, for 26.3, 1.21.1 or 1.20.1 |

Oscar confirmed in his own game that the same Glow Berries jar from dev2 works on 26.3 and 1.21.1 (1.20.1 passes the automated server and client tests).

**Java:** 26.3 needs Java 25, 1.21.1 needs Java 21 and 1.20.1 needs Java 17. The Minecraft Launcher brings its own; Prism can download it.

On 1.21.1 and 1.20.1, the first launch downloads Mojang's official mappings and remaps the game locally (a few seconds, cached in `~/.keystone/cache`). Nothing from Minecraft is redistributed.

## Quick start: players

**Installer**
1. Run the installer (exe or jar).
2. Pick the Minecraft version, then **Client**, then Minecraft Launcher or Prism, or pick **Server**. Optionally tick the Glow Berries and/or Python Berries example mods, then click **Install**.
3. In the Minecraft Launcher, choose the "Keystone <version>" installation and press Play. In Prism, press F5 and launch "Keystone <version>".
4. Put mods (`.jar`) in the `mods` folder the installer shows.

**Prism zip**
- In Prism: **Add Instance > Import**, choose `Keystone-<mc>-prism.zip`, then launch it.

**Command line**
- `Keystone-Installer.exe` or `java -jar keystone-installer.jar` with `--official | --prism | --prism-zip | --server [--minecraft 26.3|1.21.1|1.20.1] [--dir PATH] [--example] [--python-example]`.
- `--help` lists everything.

| Windows installer | Installer jar |
|---|---|
| ![Windows installer](docs/img/installer-windows-client.png) | ![Installer jar](docs/img/installer-client.png) |

If something fails, see [docs/TESTING.md](docs/TESTING.md). Logs are in the instance's `logs/latest.log`, and the Windows installer writes `%LOCALAPPDATA%\Keystone\installer.log`.

## Quick start: modders

Keystone isn't on a public Maven repository yet, so you publish it locally once:

```bash
git clone https://github.com/Oscarletics/Keystone-Loader && cd Keystone-Loader
./gradlew publishToMavenLocal          # dev.keystone:* and the dev.keystone.mod plugin into ~/.m2
cp -r templates/mod-template ~/mymod && cd ~/mymod   # or templates/python-mod-template
./gradlew build                        # compiles and runs keystone-check
./gradlew runClient                    # or runServer (needs JDK 25)
```

The full walkthrough is in [docs/FIRST_MOD.md](docs/FIRST_MOD.md). For the API, see [docs/API.md](docs/API.md) or run `./gradlew javadocAll`.

## Repository layout

| Path | What |
|---|---|
| `keystone-api/` | The stable modding API (Java 8) |
| `keystone-manifest/` | `keystone.mod.json` model, parser, validator, version ranges and load checks |
| `keystone-loader/` | Loader core: `KeystoneLauncher`, adapter selection, runtime remapping to Mojang names, transforming class loader, mod discovery, Mixin service, config files |
| `keystone-adapter-26x/` | Minecraft 26.x adapter (Java 25): hooks, registries, networking, client UI; builds the Prism instance zip |
| `keystone-adapter-1211/` | Minecraft 1.21.1 adapter (Java 21), compiled against Mojang-mapped names |
| `keystone-adapter-1201/` | Minecraft 1.20.1 adapter (Java 17), compiled against Mojang-mapped names |
| `keystone-checker/` | The `keystone-check` CLI |
| `keystone-gradle/` | The Gradle plugin `dev.keystone.mod` |
| `keystone-installer/` | The installer jar (Swing/FlatLaf GUI + CLI), the native Windows installer (`src/native`, Go) and the server zip |
| `keystone-python/` | The Python bridge: GraalPy host, the `keystone` Python package, the pinned runtime lock file |
| `templates/mod-template/` | A starter mod project |
| `templates/python-mod-template/` | A starter Python mod project |
| `examples/glowberries/` | The example mod: items, a block, a command, config, packets, a Mixin, resources |
| `examples/pythonberries/` | The Python example mod: an item, a block, a command, config, an event and a packet |
| `docs/` | Design docs, guides, the manifest schema and screenshots |

## Building from source

You need:
- **JDK 17+** to run Gradle.
- **JDK 25, 21 and 17** for the 26.x, 1.21.1 and 1.20.1 adapters. Gradle finds installed JDKs; otherwise set `org.gradle.java.installations.paths` in `~/.gradle/gradle.properties`.
- **Go 1.22+ and Node.js** for the Windows installer exe only.

The first build downloads Minecraft and Mojang's mappings into `.cache/`. Neither is committed or redistributed.

```bash
./gradlew build                                       # everything, with tests
./gradlew prismInstance                              # Prism instance zips (26.3, 1.21.1, 1.20.1)
./gradlew :keystone-installer:assemble                # installer jar + Windows exe
./gradlew :keystone-installer:serverZip               # server zips
./gradlew :keystone-adapter-1201:runServer -Pkeystone.acceptEula=true -Pkeystone.smokeTest=true   # headless server smoke test (also -26x, -1211)
./gradlew :keystone-adapter-1201:runClient -Pkeystone.clientSmokeTest=true -Pkeystone.clientWorld=true   # client smoke test (needs a display, e.g. Xvfb)
```

## Roadmap

| Phase | Scope | Status |
|---|---|---|
| 1 | API design and mod format | ✅ done |
| 2 | Loader core on 26.x and dev kit: client + server, Mixin, networking, handshake, Mods and error screens, installer, Gradle plugin, template | ✅ done (26.3) |
| 3 | Adapters for 1.21.1 and 1.20.1: **the same jar runs on 26.3, 1.21.1 and 1.20.1** | ✅ done |
| 4 | Python mods (GraalPy): `py:` entrypoints, Pythonic API, on-demand verified runtime | ✅ done |
| 5 | Loading Forge, NeoForge and Fabric mods (compatibility layers, remapping, cache) | ⏭ next |
| 6 | Older versions: 1.19.x, 1.18.2, 1.16.5, 1.12.2 | planned |
| ongoing | More API: GUI, rendering, worldgen, sounds, particles, more entities | in progress |

Details and risks are in [docs/ROADMAP.md](docs/ROADMAP.md).

## Known limitations

- **Three Minecraft versions: 26.3, 1.21.1 and 1.20.1.** Older ones come in phase 6.
- 1.21.1 and 1.20.1 need internet on the first launch to download Mojang's mappings (then cached).
- The API isn't complete yet: there's no GUI, rendering or worldgen API, so use Mixins for those.
- Forge/NeoForge/Fabric loading isn't implemented yet (phase 5).
- Python mods: the first launch with a Python mod downloads about 198 MB (GraalPy), and every launch with one adds about 3 s. GraalPy runs interpreted on standard JDKs, and native packages (numpy) aren't supported.
- Artifacts aren't on a public Maven repository; modders use `publishToMavenLocal`.
- The Windows installer is **not code-signed**. It works on real Windows (tested by creating a Prism zip), but Norton flags it as an unsigned, little-known app, and SmartScreen may warn too.
- Servers with Keystone content refuse vanilla clients (by design, with a clear message).
- Everything is `0.1.0-SNAPSHOT`, and the API can still change before 1.0.

## Docs

- [FIRST_MOD.md](docs/FIRST_MOD.md): create your first mod
- [TESTING.md](docs/TESTING.md): how to try Keystone, what's been tested, the installer
- [API.md](docs/API.md): API modules and examples
- [MOD_FORMAT.md](docs/MOD_FORMAT.md): mod jar layout and `keystone.mod.json`
- [PYTHON_MODS.md](docs/PYTHON_MODS.md): writing mods in Python
- [DESIGN.md](docs/DESIGN.md): architecture
- [VERSIONS_26X.md](docs/VERSIONS_26X.md): supporting Minecraft 26.x
- [COMPAT.md](docs/COMPAT.md): Forge/NeoForge/Fabric compatibility and direct access
- [ROADMAP.md](docs/ROADMAP.md): phases, risks, decisions

## Licence

Keystone is licensed under the **GNU Lesser General Public License v3.0** ([LICENSE](LICENSE); the GPL-3.0 text it builds on is in [COPYING](COPYING)). Mods that only use the Keystone API can use any licence; changes to Keystone itself must be shared under the LGPL.
