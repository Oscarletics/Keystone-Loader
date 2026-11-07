# Roadmap

| Phase | Scope | Milestone / exit criteria |
|---|---|---|
| **1 — API design & format** ✅ done (Nov 2026) | Module list, core/events/registries/items/blocks API, manifest schema, design reviews | Javadoc'd API stubs; sample mods compile; manifest validator |
| **2 — Core on 26.x, dev kit** ✅ done for 26.3 (Nov 2026): client + server, Mixin, networking + handshake, mods screen, error screens, installer (GUI/CLI, native Windows .exe, universal jar), Gradle plugin, template, javadoc ([TESTING.md](TESTING.md)). The 1.21.1 adapter moves to phase 3. | Bootstrap, classloading, Mixin, remapping, 26.x adapter (first, no remapping needed) and 1.21.1 adapter (core, events, items, blocks, commands, config), installer, mod list, error screens, Gradle plugin, templates | Sample mod runs in client + dedicated server; installer creates a working profile |
| **3 — More adapters: 1.21.1, 1.20.1** ✅ done (Nov 2026): runtime remapping to Mojang names, adapter selection by game version, version overlays; the same Glow Berries jar passes server and client smoke tests on 26.3, 1.21.1 and 1.20.1 ([TESTING.md](TESTING.md)) | `adapter-1.21.1` (obfuscated, remapping), `adapter-1.20.1`, `runMatrix`, feature flags | **The same jar runs on 26.3, 1.21.1 and 1.20.1** in CI |
| **4 — Python** | GraalPy runtime component, bindings generator, type stubs, hot reload | ✅ Done (dev3): GraalPy 24.2.2 downloaded on demand with SHA-256 checks, `py:` entrypoints, a Pythonic `keystone` package, tracebacks, Python Berries on 1.20.1/1.21.1/26.3, startup numbers in [PYTHON_MODS.md](PYTHON_MODS.md). Not done yet: type stubs and hot reload |
| **5 — Forge/NeoForge + Fabric loading** | Remapper, compatibility layers for Forge 1.20.1 / NeoForge 1.21.1 and Fabric (Fabric Loader + Fabric API shims, intermediary mapping), cache, reports | Exit criteria: **Fabric mods work very well; basic NeoForge/Forge content mods work decently; a few popular mods work via specialist compat patches.** Priority NeoForge > Fabric polish > Forge, then API expansion. Status (dev4): Fabric and Forge 1.20.1 test sets pass; 21 of 26 NeoForge test mods load and pass client/server smoke (Jade partially), the rest fail cleanly or are blocked with a message; compat patch table in place. Status (dev5): Sodium (Fabric) and Farmer's Delight (NeoForge) work partially; single failing mixins are dropped instead of the whole mod; **26.x compat mode** runs Fabric 26.3 mods (7 of 9 test mods fully, 2 partially); compatibility report on every mods screen. Status (batch/jei-fd, 7 Nov 2026, not merged): JEI + Farmer's Delight on NeoForge 1.21.1 pass probe and real-input QA for tooltips, search, recipe pages, key binds, crop growth, drinks, cutting board, in-world clicks; cooking pot GUI now opens in probes (integrated and a separate dedicated server), pending independent QA. **Phase 5 finish criteria (narrowed Nov 2026):** Farmer's Delight and Sodium work pretty well, plus basic NeoForge/Forge/Fabric mods; exhaustive popular-mod coverage is out of scope. Sodium counts via its **Fabric** build (works alone and mixed with NeoForge mods); the native NeoForge Sodium build stays **blocked** (needs NeoForge-patched rendering). Not yet confirmed: NeoForge enum extensions (`enumextensions.json`) are now implemented at class load (FD cooking pot screen, recipe book and skillet arm pose pass programmatic probes, including a dedicated-server run), but independent manual QA has not passed yet, so the criteria are not declared met. Remaining FD gaps: villager trades (event not posted), cosmetic tooltip/event items. See [COMPAT.md](COMPAT.md) |
| **6 — Older versions** | Adapters for 1.19.x, 1.18.2, 1.16.5, 1.12.2 (LWJGL2, pre-flattening) | API mods run on 1.12.2–1.21.x |
| ongoing | Fill out the API (gui, rendering, networking, worldgen, data, sounds, particles, entities) | Coverage tracker: "can a mod author do X?" |

## Risks
| Risk | Mitigation |
|---|---|
| The API can't express every version (e.g. worldgen differs a lot before 1.18) | Feature flags, graceful degradation, direct-access escape hatch |
| 1.12.2 is very different (no flattening, LWJGL2, Java 8) | Do it last; the API avoids concepts that can't be backported, or makes them optional |
| Forge conversion has a low success rate | Start with simple mods, publish a compatibility list, accept per-mod fixes |
| Mapping licence and availability for old versions | Remap locally only; never redistribute (see below) |
| Python performance | Recommend Java for hot paths; Graal JIT where available |
| Scope and maintenance load (every MC release needs an adapter) | Thin adapters, generated glue code, adapter test suite |
| Ecosystem adoption | Great dev kit, cross-version as the headline feature |

## Testing strategy
- **Unit tests** for the API and loader (JUnit).
- **Headless game runs:** a dedicated server for each adapter, plus clients under a virtual display (Xvfb) with a test harness mod that runs scripted scenarios: register, place a block, use an item, send a packet, then quit and report.
- **Matrix CI:** every test mod × every adapter version.
- **Golden-file tests** for the Forge converter (input jar → expected rewritten output and report).
- **Compat corpus:** a set of real Forge/NeoForge mods (downloaded at test time, never committed) that are converted and smoke-tested.
- **Screenshot tests** for GUI and rendering.
- Oscar playtests each milestone build.

## Licensing and EULA notes
- **Never distribute Minecraft code or remapped Minecraft jars.** The installer downloads the vanilla jar from Mojang and remaps it on the user's machine.
- **Mojang's official mappings** licence (header of every map file): "You may copy and use the mappings for development purposes, but you may not redistribute the mappings complete and unmodified", and use of Minecraft source is governed by the EULA. We download and apply them locally (as Loom and NeoForge do) and never ship them. 26.1+ needs no mappings because it is unobfuscated.
- Follow the Minecraft EULA and the usage guidelines for mods (no claim of affiliation with Mojang/Microsoft; don't sell game content).
- Dependencies: SpongePowered Mixin (MIT), ASM (BSD), GraalPy Community (UPL).
- Do not copy Forge (LGPL) or NeoForge (LGPL) source into the compatibility layer without honouring the LGPL, or reimplement the API clean-room. Fabric is Apache 2.0. Sinytra Connector is MIT; check before reusing code.
- **Project licence: LGPL-3.0** (decided Nov 2026). Mods choose their own licence.

## Decisions (Nov 2026)
1. **Python mods: 1.18+ only for now** (GraalPy needs Java 17+). Older versions may come later.
2. **Licence: LGPL-3.0** for Keystone itself.
3. **26.x early:** the 26.x adapter (unobfuscated, Java 25) is built in phase 2 alongside 1.21.1. See [VERSIONS_26X.md](VERSIONS_26X.md).
