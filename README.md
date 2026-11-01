# Project "Keystone" (placeholder name) — a cross-version Minecraft mod loader

A new Minecraft mod loader, built from scratch. **One mod jar runs on every game version the loader supports** (target: 1.12.2 → 1.21.x), mods can be written in **Java or Python**, and existing **Forge/NeoForge mods** can run in a compatibility mode.

> Status: **Phase 1 done**: the stable API (Java 8 source), the manifest schema, parser and validator, the `keystone-check` tool and an example mod. **Phase 2 has started**: the loader core and a Minecraft 26.x adapter boot a headless 26.3 dedicated server that loads and initializes the example mod (registries are recorded, not yet injected).

## Repository layout
| Path | What |
|---|---|
| `keystone-api/` | The stable modding API (Java 8, javadoc'd): core, registries, blocks, items, events, world, entities, text, config, networking and commands skeletons |
| `keystone-manifest/` | `keystone.mod.json` model, parser/validator, version ranges, load-time checks (with the player-facing messages) |
| `keystone-loader/` | Loader core: `KeystoneLauncher`, transforming class loader, mod discovery |
| `keystone-adapter-26x/` | Minecraft 26.x adapter (Java 25); downloads the server from Mojang into `.cache/` |
| `keystone-checker/` | `keystone-check` CLI: validates a mod jar (manifest, API-only bytecode, Java 8 target) |
| `examples/glowberries/` | Example mod in Java, plus a Python sketch; `check` runs `keystone-check` on its jar |
| `docs/` | Design docs and `keystone.mod.schema.json` |

## Build
Requires JDK 17+ to run Gradle, plus a **JDK 25** toolchain for the 26.x adapter (point Gradle at it with `org.gradle.java.installations.paths` in `~/.gradle/gradle.properties`). `./gradlew build` downloads the Minecraft server jar from Mojang into `.cache/` the first time (never committed).
```
./gradlew build                                   # compile, javadoc, tests, check the example mod
./gradlew :keystone-checker:run --args="path/to/mod.jar"
./gradlew :keystone-adapter-26x:runServer -Pkeystone.acceptEula=true -Pkeystone.smokeTest=true   # boots a 26.3 server with the example mod
```

## Name ideas
| Name | Why |
|---|---|
| **Keystone** | The piece that holds every version together |
| **Polymer** | Many versions, one chain (check for clashes with the existing Fabric "Polymer" library) |
| **Bedrock Loader** | Stable base under everything (may be confused with Bedrock Edition) |
| **Anvil** | Mods are forged once, fit everywhere (clashes with the Anvil world format name) |
| **Prism** | One mod, split cleanly across every version |

## Goals
1. **Write once, run on every supported version**, for mods built against our API.
2. **Fully featured API**, so most mods never need to touch Minecraft code.
3. **Direct access when you need it**: an opt-in mode for Minecraft classes and Mixins, checked per version.
4. **Python and Java**, both first-class and using the same API.
5. **Compatibility mode** for Forge and NeoForge mods, converted on first run and cached.
6. **Intuitive**: a one-click installer, a launcher profile, a mod list screen and clear errors for players; a Gradle dev kit, templates and docs for developers.

## Non-goals
- Making Forge, NeoForge or Fabric mods cross-version. Converted mods stay on their original game version.
- Shipping Minecraft code. We never redistribute it.

## Roadmap (summary)
| Phase | Deliverable |
|---|---|
| 1 ✅ | API design and mod format |
| 2 | Loader core on 1.21.1, plus the dev kit |
| 3 | 1.20.1 adapter: the **same jar runs on both** |
| 4 | Python mods |
| 5 | Forge/NeoForge converter |
| 6 | Older versions back to 1.12.2; optional Fabric compatibility |

See [docs/ROADMAP.md](docs/ROADMAP.md).

## Docs
- [DESIGN.md](docs/DESIGN.md): architecture
- [API.md](docs/API.md): API modules, plus Java and Python examples
- [MOD_FORMAT.md](docs/MOD_FORMAT.md): mod file layout and manifest
- [COMPAT.md](docs/COMPAT.md): Forge/NeoForge/Fabric compatibility and direct-access mode
- [ROADMAP.md](docs/ROADMAP.md): phases, milestones, risks, testing and licensing

## Licence
Keystone is licensed under the **GNU Lesser General Public License v3.0** ([LICENSE](LICENSE); the GPL-3.0 text it builds on is in [COPYING](COPYING)). Mods that only use the Keystone API can use any licence they like; changes to Keystone itself must be shared under the LGPL.

## Trying it

See [docs/TESTING.md](docs/TESTING.md): build `./gradlew :keystone-adapter-26x:prismInstance` and import the zip into Prism Launcher.
