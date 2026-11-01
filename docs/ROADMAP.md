# Roadmap

| Phase | Scope | Milestone / exit criteria |
|---|---|---|
| **1 — API design & format** ✅ done (Nov 2026) | Module list, core/events/registries/items/blocks API, manifest schema, design reviews | Javadoc'd API stubs; sample mods compile; manifest validator |
| **2 — Core on 1.21.1 + dev kit** | Bootstrap, classloading, Mixin, remapping, 1.21.1 adapter (core, events, items, blocks, commands, config), installer, mod list, error screens, Gradle plugin, templates | Sample mod runs in client + dedicated server; installer creates a working profile |
| **3 — Second adapter: 1.20.1** | `adapter-1.20.1`, `runMatrix`, feature flags | **The same jar runs on 1.20.1 and 1.21.1** in CI |
| **4 — Python** | GraalPy runtime component, bindings generator, type stubs, hot reload | Python sample mod at parity with the Java sample; performance numbers published |
| **5 — Forge/NeoForge converter** | Remapper, compatibility layer for Forge 1.20.1 / NeoForge 1.21.1, cache, reports | Top-N simple content mods converted and passing smoke tests |
| **6 — Older versions & Fabric** | Adapters for 1.19.x, 1.18.2, 1.16.5, 1.12.2 (LWJGL2, pre-flattening) and the new 26.x line (Java 25, unobfuscated), Fabric shim | API mods run on 1.12.2–1.21.x; Fabric sample mods load |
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
- **Proposed project licence:** LGPL-3.0 or MIT for the loader; mods choose their own.

## Open questions for Oscar
1. **Python on old versions:** GraalPy embedding needs Java 17+, so Python mods would only run on 1.18+ (or older versions launched on a newer JVM, which is possible but less stable). Is that acceptable?
2. **Project licence:** MIT (simplest; anyone can reuse) or LGPL-3.0 (changes to the loader must be shared)?
3. **Newest versions:** add the unobfuscated 26.x line (Java 25) early, alongside 1.21.1, or keep it for phase 6?
