# Keystone

Keystone is a Minecraft mod loader written from scratch. Its own mods (built on the **Keystone API**, in Java or
**Python**) run unchanged on every Minecraft version Keystone supports. It can also load many **Fabric, NeoForge and
Forge** mods in a compatibility mode; those stay tied to the game version they were built for.

**Latest build: [v0.1.0-alpha.1](https://github.com/Oscarletics/Keystone-Loader/releases/tag/v0.1.0-alpha.1) (private alpha, 29 Nov 2026).**
These are **private alpha builds**. When they go public, the same version numbering will be used as **public alpha builds**.
Version `0.1.0-alpha.1` (Gradle artifacts still use `0.1.0-SNAPSHOT`, as on the dev builds); the API can still change before 1.0.

- Players: [install and play](docs/PLAYERS.md)
- Modders: [first mod](docs/FIRST_MOD.md), [API](docs/API.md), [Python mods](docs/PYTHON_MODS.md)
- Contributors: [developing Keystone](docs/DEVELOPING.md)
- All docs: [docs/README.md](docs/README.md)

## Supported platforms

| Minecraft | Java | Native Keystone mods | Compatibility mode |
|---|---|---|---|
| 26.3 | 25 | yes (client + server) | Fabric 26.3 and NeoForge 26.3 mods (client + server; known gaps below) |
| 26.2 | 25 | yes (client + server) | 26.3 only: Fabric/NeoForge mods are blocked with a message |
| 26.1.2 | 25 | yes (client + server) | 26.3 only: Fabric/NeoForge mods are blocked with a message |
| 26.1.1 | 25 | yes (client + server) | 26.3 only: Fabric/NeoForge mods are blocked with a message |
| 26.1 | 25 | yes (client + server) | 26.3 only: Fabric/NeoForge mods are blocked with a message |
| 1.21.1 | 21 | yes | Fabric 1.21.1 and NeoForge 1.21.1 mods |
| 1.20.1 | 17 | yes | Fabric 1.20.1 and Forge 1.20.1 mods (basic) |

Native Keystone mods (Java and Python) run on **26.1, 26.1.1, 26.1.2, 26.2 and 26.3** (client and server). The Fabric and NeoForge compatibility layer on the 26 line is **26.3 only** for now: on 26.1 to 26.2 those mods are cleanly blocked with a message (for example "built for Minecraft 26.3, but this is 26.1") and the game starts normally.

Clients run on Windows, macOS and Linux through the Minecraft Launcher or Prism Launcher; dedicated servers on any OS
with the right Java. The Minecraft Launcher brings its own Java and Prism can download it. On 1.21.1 and 1.20.1 the first
launch downloads Mojang's mappings and remaps the game locally (cached); nothing from Minecraft is redistributed.

**Cross-version guarantee:** only mods written against the stable Keystone API run on every supported version.
Mods using Minecraft classes directly (direct-access modules) work on the versions they declare. Converted Fabric /
NeoForge / Forge mods run only on their original game version.

![Title screen with Keystone](docs/img/client-title-26.3.png)

One jar, three game versions (the byte-identical `glowberries` jar, in a singleplayer world):

| 26.3 | 1.21.1 | 1.20.1 |
|---|---|---|
| ![26.3](docs/img/client-world-26.3.png) | ![1.21.1](docs/img/client-world-1.21.1.png) | ![1.20.1](docs/img/client-world-1.20.1.png) |

## Features

**For players**
- Loads many **Fabric**, **NeoForge 26.3 / 1.21.1** and **Forge 1.20.1** mods in a compatibility mode, each on its original game version (see [Compatibility](#compatibility-status-alpha1)).
- Supports **Minecraft 26.1–26.3** (native Keystone mods, client and server), plus **1.21.1 and 1.20.1**. Fabric/NeoForge compatibility on the 26 line is 26.3 only for now. Keystone picks the right adapter for the game version, so Keystone API mods don't ship per-version builds.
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
- **Python mods** ([docs/PYTHON_MODS.md](docs/PYTHON_MODS.md)): `"main": "py:mymod.main:init"`, a Pythonic `keystone` package (items, blocks, events, commands, config, packets), and Python tracebacks on the error screen and in the log. Python mods run on GraalPy 24.2.2, which implements Python 3.11. GraalPy (about 198 MB) is downloaded and SHA-256-checked the first time a Python mod loads, and nothing is downloaded otherwise. There's a Python mod template and the example Python Berries.

| Python Berries on 1.20.1 | Python error screen |
|---|---|
| ![Python Berries](docs/img/python-berries-1.20.1.png) | ![Python error](docs/img/python-error.png) |

## The API update (Stages 1–6)

The Keystone API now covers, on all seven versions and for both Java and Python mods: blocks, items, tools and armour, entities, sounds, particles, effects, menus, screens and the HUD, saved data and synced config, and the Stage 6 additions: item and block rendering hooks, recipes (shaped, shapeless, cooking, stonecutting), tags, loot tables and injections, advancements, ore and flower worldgen with biome changes, enchantments (data-driven on 1.21.1 and 26.x, resolved by Keystone itself on 1.20.1, including tags and exact weights), and cross-mod hooks (`Mods.provide`, `Mods.call`, messages). Keystone tools and armour are automatically enchantable like vanilla ones. **[Starloom](examples/starloom/README.md)** (Java, with a Python twin) shows all of it in one small mod; see [docs/API.md](docs/API.md) for the reference.

## Compatibility status (alpha.1)

Short version; details, evidence and the full table are in [docs/COMPAT.md](docs/COMPAT.md).

| What | Status |
|---|---|
| Native Keystone mods (Java, Python) on 26.1 / 26.1.1 / 26.1.2 / 26.2 / 26.3 / 1.21.1 / 1.20.1 | works (example mods tested on client and server) |
| Fabric / NeoForge compatibility on 26.1, 26.1.1, 26.1.2 and 26.2 | **not yet** (compat layer is 26.3 only for now) |
| Fabric mods on 26.3 | works (client + server); see the COMPAT.md 26.3 rows |
| NeoForge content mods on 26.3 | implemented (client + server). Project Tester PASS of `b832415`: JEI, Traveler's Backpack, Sophisticated Backpacks, Advanced Netherite and the 27-mod content set. Open: Sophisticated Backpacks Alchemy / Advanced Alchemy Upgrade icons are missing textures (names are correct); custom ingredients are not yet serialized through `Ingredient.CODEC` / `CONTENTS_STREAM_CODEC`; leftover `particle` texture-slot warnings on custom backpack models |
| JEI (NeoForge 1.21.1) | mostly works: automated probes and real-input QA |
| Farmer's Delight (NeoForge 1.21.1) | mostly works: cooking pot GUI, recipe book, cutting board, crops; gaps listed in [PLAYERS.md](docs/PLAYERS.md#known-caveats) |
| Sodium | works through its **Fabric** build, also mixed with NeoForge mods in one install; the NeoForge/Forge builds are **blocked** |
| Basic NeoForge / Fabric / Forge 1.20.1 content and library mods | many load and pass smoke tests; see the table in COMPAT.md |

Nothing here means "fully compatible"; most mods were checked by automated smoke tests, and a few (JEI, Farmer's
Delight) by deeper probes plus human testing. See [docs/TESTING.md](docs/TESTING.md) for the record.

## Downloads

From the [v0.1.0-alpha.1 release](https://github.com/Oscarletics/Keystone-Loader/releases/tag/v0.1.0-alpha.1):

| File | Use |
|---|---|
| `Keystone-Installer-0.1.0-SNAPSHOT.exe` | Windows installer (native, needs no Java to install; not code-signed). Pick 26.1, 26.1.1, 26.1.2, 26.2, 26.3, 1.21.1 or 1.20.1 (default 26.3) |
| `keystone-installer-0.1.0-SNAPSHOT.jar` | The same installer for macOS, Linux or Windows with Java 8+ (`--minecraft` or the version picker) |
| `Keystone-<mc>-prism.zip` | Prism Launcher instance (Add Instance > Import) for 26.1, 26.1.1, 26.1.2, 26.2, 26.3, 1.21.1 or 1.20.1, with the Java examples Glow Berries and Starloom (no Python, nothing to download) |
| `Keystone-<mc>-prism-python.zip` | The same plus the Python examples Python Berries and Starloom (Python) (downloads GraalPy, about 198 MB, on first launch) |
| `Keystone-<mc>-server.zip` | Dedicated server folder with `start.sh` / `start.bat` and the four example mods, one zip per version above |
| `glowberries-…jar`, `pythonberries-…jar`, `starloom-…jar`, `starloom-python-…jar` | The example mods |

No third-party mods are distributed; put your own mod jars in the `mods` folder. Install, upgrade and troubleshooting
steps: [docs/PLAYERS.md](docs/PLAYERS.md).

## Quick start: modders

Keystone isn't on a public Maven repository yet, so publish it locally once:

```bash
git clone https://github.com/Oscarletics/Keystone-Loader && cd Keystone-Loader
./gradlew publishToMavenLocal          # dev.keystone:* and the dev.keystone.mod plugin into ~/.m2
cp -r templates/mod-template ~/mymod && cd ~/mymod   # or templates/python-mod-template
./gradlew build                        # compiles and runs keystone-check
./gradlew runClient                    # or runServer (needs JDK 25)
```

Walkthrough: [docs/FIRST_MOD.md](docs/FIRST_MOD.md). Building Keystone itself: [docs/DEVELOPING.md](docs/DEVELOPING.md).

## Repository layout

| Path | What |
|---|---|
| `keystone-api/` | The stable modding API (Java 8) |
| `keystone-manifest/` | `keystone.mod.json` model, parser, validator, version ranges and load checks |
| `keystone-loader/` | Loader core: `KeystoneLauncher`, adapter selection, runtime remapping to Mojang names, transforming class loader, mod discovery, Mixin service, config files |
| `keystone-adapter-26x/` | Minecraft **26.x** adapter (Java 25; compiled against 26.3, runs native Keystone mods on 26.1–26.3): hooks, registries, networking, client UI; builds the Prism instance zip |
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

## Roadmap

| Phase | Scope | Status |
|---|---|---|
| 1 | API design and mod format | done |
| 2 | Loader core on 26.x and dev kit | done (native Keystone mods on 26.1–26.3; Fabric/NeoForge compat is 26.3 only for now) |
| 3 | 1.21.1 and 1.20.1 adapters: the same jar runs on all three | done |
| 4 | Python mods (GraalPy) | done (type stubs, hot reload not yet) |
| 5 | Loading Fabric, NeoForge and Forge mods | Fabric + NeoForge on **26.3** client/server implemented (alpha.1); not on earlier 26.x yet; some finish-criteria gaps remain ([details](docs/ROADMAP.md)) |
| 6 | Older versions (1.19.x, 1.18.2, 1.16.5, 1.12.2) | planned |

## Known limitations

- Native Keystone mods run on **26.1, 26.1.1, 26.1.2, 26.2, 26.3**, 1.21.1 and 1.20.1 (client and server). Fabric/NeoForge compatibility on the 26 line is **26.3 only** for now.
- The API covers content, data, worldgen, enchantments, item and block rendering hooks, screens and the HUD (see [API.md](docs/API.md)); anything beyond that (for example custom world-generation structures or dimensions) still needs Mixins.
- Compatibility mode is partial: see [COMPAT.md](docs/COMPAT.md) and [PLAYERS.md](docs/PLAYERS.md#known-caveats). Open on 26.3 include missing Alchemy Upgrade icons and custom-ingredient codecs.
- Python mods: Python 3.11 on GraalPy 24.2.2; first use downloads about 198 MB; about 3 s extra startup; no native packages (numpy).
- Not on a public Maven repository; the Windows installer is not code-signed.
- Servers with Keystone content refuse vanilla clients and clients with different Keystone mods (by design).
- Upgrading an existing install from an older dev build has **not** been tested; see [PLAYERS.md](docs/PLAYERS.md#upgrading).

## Authors and licence

Keystone is developed by **Oscar (Oscarletics)** with **Grok Bot**.

Keystone is licensed under the **GNU Lesser General Public License v3.0** ([LICENSE](LICENSE); the GPL-3.0 text it
builds on is in [LICENSES/GPL-3.0.txt](LICENSES/GPL-3.0.txt)). Mods that only use the Keystone API can use any licence; changes to Keystone itself
must be shared under the LGPL. Minecraft is not affiliated with this project; Keystone never redistributes Minecraft
code, mappings or third-party mods.
