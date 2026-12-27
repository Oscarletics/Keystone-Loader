# Roadmap

| Phase | Scope | Milestone / exit criteria |
|---|---|---|
| **1 — API design & format** ✅ done (Nov 2026) | Module list, core/events/registries/items/blocks API, manifest schema, design reviews | Javadoc'd API stubs; sample mods compile; manifest validator |
| **2 — Core on 26.x, dev kit** ✅ done for 26.3 (Nov 2026): client + server, Mixin, networking + handshake, mods screen, error screens, installer (GUI/CLI, native Windows .exe, universal jar), Gradle plugin, template, javadoc ([TESTING.md](TESTING.md)). The 1.21.1 adapter moves to phase 3. | Bootstrap, classloading, Mixin, remapping, 26.x adapter (first, no remapping needed) and 1.21.1 adapter (core, events, items, blocks, commands, config), installer, mod list, error screens, Gradle plugin, templates | Sample mod runs in client + dedicated server; installer creates a working profile |
| **3 — More adapters: 1.21.1, 1.20.1** ✅ done (Nov 2026): runtime remapping to Mojang names, adapter selection by game version, version overlays; the same Glow Berries jar passes server and client smoke tests on 26.3, 1.21.1 and 1.20.1 ([TESTING.md](TESTING.md)) | `adapter-1.21.1` (obfuscated, remapping), `adapter-1.20.1`, `runMatrix`, feature flags | **The same jar runs on 26.3, 1.21.1 and 1.20.1** in CI |
| **4 — Python** | GraalPy runtime component, bindings generator, type stubs, hot reload | ✅ Done (dev3): GraalPy 24.2.2 downloaded on demand with SHA-256 checks, `py:` entrypoints, a Pythonic `keystone` package, tracebacks, Python Berries on 1.20.1/1.21.1/26.3, startup numbers in [PYTHON_MODS.md](PYTHON_MODS.md). Not done yet: type stubs and hot reload |
| **5 — Forge/NeoForge + Fabric loading** | Remapper, compatibility layers for Forge 1.20.1 / NeoForge 1.21.1 and Fabric (Fabric Loader + Fabric API shims, intermediary mapping), cache, reports | Exit criteria: **Fabric mods work very well; basic NeoForge/Forge content mods work decently; a few popular mods work via specialist compat patches.** Priority NeoForge > Fabric polish > Forge, then API expansion. Status (dev4): Fabric and Forge 1.20.1 test sets pass; 21 of 26 NeoForge test mods load and pass client/server smoke (Jade partially), the rest fail cleanly or are blocked with a message; compat patch table in place. Status (dev5): Sodium (Fabric) and Farmer's Delight (NeoForge) work partially; single failing mixins are dropped instead of the whole mod; **26.x compat mode** runs Fabric 26.3 mods (7 of 9 test mods fully, 2 partially); compatibility report on every mods screen. Status (dev7, 7 Nov 2026, merged to main): JEI + Farmer's Delight on NeoForge 1.21.1 pass automated probes and real-input QA for tooltips, search, recipe pages, key binds, crop growth, cutting board, in-world clicks, the cooking pot GUI with its recipe book, and a Survival break / pickup / place cycle that keeps the pot's meal. Generic NeoForge enum extensions (`enumextensions.json`) are implemented at class load. **Phase 5 finish criteria (narrowed Nov 2026):** Farmer's Delight and Sodium work pretty well, plus basic NeoForge/Forge/Fabric mods; exhaustive popular-mod coverage is out of scope. Sodium counts via its **Fabric** build (works alone and mixed with NeoForge mods); the native NeoForge Sodium build stays **blocked**. **Status (alpha.1, 29 Nov 2026):** Fabric and NeoForge content mods work on the **26.3 client and server** (not 26.1, 26.1.1, 26.1.2 or 26.2; Project Tester PASS of `b832415`: JEI, Traveler's Backpack, Sophisticated Backpacks, Advanced Netherite and the 27-mod content set). Known remaining 26.3 gaps: Sophisticated Backpacks Alchemy / Advanced Alchemy Upgrade missing-texture icons (names are correct); custom ingredients are not yet serialized through `Ingredient.CODEC` / `CONTENTS_STREAM_CODEC`; leftover `particle` texture-slot warnings on custom backpack models. **Phase 5 is not declared fully finished:** known FD gaps remain (some events only emulated, tooltip details) and an occasional unexplained missing/displaced drop after breaking a filled cooking pot was accepted as a risk (dev7). The native NeoForge Sodium build stays blocked. See [COMPAT.md](COMPAT.md) |
| **6 — Older versions** | Adapters for 1.19.x, 1.18.2, 1.16.5, 1.12.2 (LWJGL2, pre-flattening) | API mods run on 1.12.2–1.21.x |
| ongoing | Keep filling out the API. **Stages 1–6 are done on all nine supported versions** and **released in v0.1.0-alpha.2, "The API Update"** (20 December 2026) (events, menus, screens and HUD, networking, saved data and config, entities, sounds and particles; rendering hooks, recipes, tags, loot, advancements, worldgen and biome changes, enchantments, cross-mod hooks), shown by the Starloom example (Java + Python) | Coverage tracker: "can a mod author do X?"; the next gaps are driven by it |

## Release stages

Alpha has started at **v0.1.0-alpha.1** (29 Nov 2026). Later stages are defined by what a player or mod developer can rely on, not just by how much exists.

### Alpha (`v0.1.0-alpha.N`)
Started with **v0.1.0-alpha.1** (29 Nov 2026) after Fabric and NeoForge content mods were verified on the **26.3** client and server (Project Tester PASS of `b832415`). Native Keystone mods also run on 26.1, 26.1.1, 26.1.2 and 26.2 (client and server). The Fabric/NeoForge layer started as 26.3 only; dedicated-server conversion now covers 26.1 through 26.4.1, with the gaps in [VERSIONS_26X.md](VERSIONS_26X.md). The start criteria were:
- Fabric and basic NeoForge content mods work on the **26.3 client and server**, as well as on 1.21.1 (NeoForge) and 1.20.1 (Forge, which stays 1.20.1-only for now).
- Farmer's Delight and Sodium (Fabric build) work pretty well (with the known caveats in [PLAYERS.md](PLAYERS.md#known-caveats)).
- Project Tester has passed the 26.3 work with real-input QA (`b832415`).

Some Phase 5 finish-criteria gaps remain (see the phase table): Farmer's Delight still has emulated events and an accepted cooking-pot drop risk; the native NeoForge Sodium build stays blocked; on 26.3, Alchemy Upgrade icons and custom-ingredient codecs are still open.

Planned during alpha:
- **Mod failure isolation** (see below).
- **Keystone's API docs** brought up to a standard where outside developers can write mods without help.
- **AI porting tool** (late alpha, see below).
- ~~**Keystone settings screen**~~ done: shipped in v0.1.0-alpha.2 (see below).
- ~~**Local crash reports**~~ done: shipped in v0.1.0-alpha.2 (opt-in, with an export button; uploads, usage stats and the blocklist wait for beta — see Telemetry and mod blocklist below).

### Beta (`v0.N.0-beta.N`)
Starts when all of these hold:
- **More Minecraft versions:** at least the versions most people play (currently 1.20.1, 1.21.1 and the latest 26.x) plus each new release soon after it ships.
- **Superb, frozen API:** no breaking changes to Keystone's own API between betas, so a mod built for one beta keeps working on the next; complete, well-documented guides and javadoc.
- **Broader compatibility:** most ordinary content mods on NeoForge and Fabric work, plus the agreed list of popular mods via specialist patches.
- **Stability:** no known crashes or data-loss bugs in the tested set; updates keep existing worlds, configs and installs working.

Planned during beta (once a small backend exists): opt-in crash-report upload, usage and compatibility stats, a public insights dashboard, and the signed mod blocklist (see Telemetry and mod blocklist below).

### Release (`v1.0.0`)
Starts when all of these hold (on top of the beta criteria):
- **Compatibility across the board:** small and medium NeoForge and Fabric mods work pretty well on Keystone without changes. Very large mods that change the engine deeply (for example Create) are expected to need conversion to Keystone's native API, helped by the AI porting tool, rather than running through the compatibility layer.
- **Fast adapters for new Minecraft releases:** tooling and generated glue code are good enough that an adapter for a new Minecraft release can be built and tested quickly after it ships.
- **More Minecraft versions:** in addition to 1.20.1, 1.21.1 and the latest 26.x, add older versions people still play: 1.18 and 1.16, and potentially 1.12.2.
- **Proven in public:** a beta period with real players and no open crash or data-loss bugs in the supported mod set.
- **API locked under semver:** breaking changes only in a new major version, with shims so older mods keep running.
- **Safety and trust in production:** failure isolation, the signed blocklist and opt-in telemetry all running; releases are signed.
- **Docs and tools:** complete player and developer docs, and the AI porting tool working on real mods.

**Launcher integration (goal, not a gate):** Prism Launcher integration as a loader option would be great, but Keystone first needs to be proven good and widely used enough for the Prism team to want to add it.

## Mod failure isolation (planned, alpha)
Goal: one broken mod is disabled while the game keeps running, for Keystone mods, Python mods and compatibility-layer mods alike.
- **Load time:** a mod that fails to load is reported and skipped; the rest keep loading. Dedicated servers start with the mod disabled (a server setting can make them stop instead).
- **Runtime:** every call from Keystone into a mod (event handlers, scheduled tasks, Keystone API callbacks) is guarded. A handler that keeps failing is switched off with a warning instead of crashing the game.
- **After a real crash:** the crash report is matched to the responsible mod, and the next launch offers a safe start with that mod disabled.
- **World protection:** blocks, items and entities of a disabled mod are kept as placeholders so they return when the mod is fixed, instead of being deleted.
- **Limits:** Keystone and Python mods can be isolated most fully. Compatibility-layer mods often hook straight into the game's code (mixins), where some crashes cannot be caught, so crash attribution and safe start are their main safety net.

## AI porting tool (planned, late alpha)
Goal: help NeoForge (and later Fabric) developers port their mods to Keystone's native API, especially large mods that the compatibility layer cannot reasonably run (heavy rendering, many mixins, deep engine changes). Depends on a stable, documented Keystone API.

**How it works**
1. **Port report (no AI, free):** scans the mod's jar or source with the same analysis the compatibility layer already uses and lists each NeoForge API used, the matching Keystone API, and anything with no equivalent yet. It also gives a complexity score (API surface, mixins, custom rendering, networking, worldgen).
2. **AI rewrite:** works on the mod's source in small steps (registration, events, networking, config, data, then client code), building and running Keystone's smoke tests after each step and fixing what breaks.
3. **Output:** a branch or patch for the developer to review, plus a checklist of what still needs a human (custom rendering, mixins, unsupported APIs).
4. **Fallback:** anything not ported can keep running through the compatibility layer, so a port is never all-or-nothing.
5. **Feedback loop:** APIs that ports keep needing feed the Keystone API coverage tracker.

**Engine design (our own, with Grok as the reasoning layer)**
- **Mapping table:** every NeoForge API mapped to its Keystone equivalent, built by comparing NeoForge code with Keystone code. The compatibility-layer shims already encode many of these mappings.
- **Rule-based converter:** routine code (registration, events, config, networking boilerplate) is converted deterministically, which makes it repeatable and costs no AI usage.
- **Grok (via its API)** handles what the rules can't, given the mapping table, Keystone's docs and paired before/after examples. It works in a build, test and fix loop until the mod passes.
- **Learning:** each successful port adds paired examples, which could later fine-tune a Keystone-specialised model. Training a model from scratch is out of scope.

**Deliverables**
- **Well-commented code (all tiers):** ported code explains what each part does and which NeoForge feature it replaced, so the author can maintain it.
- **Full port report (paid tier):** a system-by-system document (registration, events, networking, rendering, data, worldgen and so on) comparing how the mod works in Keystone with the NeoForge original, why each change was made, behaviour differences, and remaining manual work.

**Tiers and funding**
- **Keystone itself stays free and LGPL-3.0.** Only the hosted porting service is paid.
- **Free tier:** unlimited port reports, plus a few AI ports of basic mods (the report's complexity score decides what counts as basic).
- **Paid tier:** complex mods and higher limits, priced per port or monthly to cover AI running costs. The tier is shown before anything is spent.
- **Bring your own AI:** developers with their own AI key or tool get the tooling cheaper or free.
- Other funding alongside it: donations (e.g. GitHub Sponsors, Ko-fi), and possibly a server-host tier later.

**Rules**
- Only port mods the user owns or has the rights to port; the service checks the stated licence and asks for confirmation. The output belongs to the mod's author.
- Mod source is used only for that port; it is not kept for training or shared.
- No claim of affiliation with Mojang, Microsoft or NeoForge (see the licensing notes below).

**Open questions:** which AI models to use and whether to self-host; pricing numbers; whether to accept compiled jars or source only; Fabric support timing.

## Telemetry and mod blocklist (planned)
Goal: an anonymous, optional way to learn which mods crash or are widely used, so public testing and compatibility work can focus on real problems, plus a separate way to disable known malicious or compromised mods. Inspired by the 2023 Fractureiser incident, where malware spread through trojanised Minecraft mods. All of it can be switched off.

**What it covers**
- **Crash reports:** when a mod fails, a scrubbed report can be sent back so the problem can be diagnosed. This matters most during public-release testing.
- **Usage and compatibility stats:** aggregated counts of which mods people run, on which loaders and game versions, and which combinations work or fail, so patches can be prioritised for mods people actually use.
- **Mod blocklist (production):** a way to disable specific malicious or compromised mods, for example after an incident like Fractureiser.

**Consent**
- Telemetry is off by default.
- The first launch prompts the player and explains what would be sent; nothing is uploaded unless they opt in.
- After first launch, telemetry can be turned on or off at any time if someone changes their mind. The toggle is on the [Keystone settings screen](#keystone-settings-screen-shipped-in-v010-alpha2) (under Privacy and telemetry), in the config file, and as a server config option.
- Changes take effect immediately. If a player opts out, any pending unsent reports are deleted locally.
- Dedicated servers enable or disable it in their config, not via the first-launch prompt.

**Blocklist**
- Kept separate from telemetry. It only fetches a signed list, so it works even with telemetry off, and it has its own toggle.
- Entries match on jar hash, or on mod id plus a version range.
- The list's signature is verified with a Keystone key before it is applied.
- A blocked mod is disabled through the [failure-isolation](#mod-failure-isolation-planned-alpha) path, with a clear message saying it was blocked and why.
- A user override is allowed for false positives, with a warning.

**Privacy**
- No usernames, UUIDs, IPs, world names, file paths or chat.
- Crash reports are scrubbed before they leave the machine.
- Only aggregate counts are kept for usage and compatibility, not per-player records. The same aggregates are what appear on the public dashboard (see below).
- A docs page will list exactly what is sent.
- Data minimisation and retention limits will be designed with UK GDPR and EU GDPR in mind.

**Public dashboard**
- A public insights page for everyone, built in beta alongside the stats backend.
- It shows popular mods; preferred and original loaders (Fabric, NeoForge, Forge, and native Keystone); Minecraft versions; compatibility success rates; and common crash causes.
- Only mods above a minimum install threshold are listed, so rare setups cannot identify anyone.
- Aggregates only; no per-player data.

**Infrastructure**
- Crash uploads and stats need a small backend (planned [OVHcloud VPS-1](https://www.ovhcloud.com/en-gb/vps/), about £48 a year).
- The blocklist is a static signed file, served from static hosting or a CDN, not from that backend.

**Staging**
- **Alpha:** opt-in local crash reports and an "export report" button, alongside failure isolation. Nothing is uploaded yet.
- **Beta:** crash-report upload, usage and compatibility stats, the public insights dashboard, and the blocklist, once the backend exists.

**Open questions:** the exact crash payload after scrubbing, and how long reports are kept; who holds the blocklist signing key and how updates are published; how often clients fetch the list, and what happens while offline; whether dedicated servers should default the blocklist on; the minimum install threshold for a mod to appear on the public dashboard.

## Keystone settings screen (shipped in v0.1.0-alpha.2)

Shipped in **v0.1.0-alpha.2** as **Mods > Keystone Settings**, with three tabs: Privacy & Diagnostics (local crash reports and export), Compatibility Cache, and Mods & Info. The original goal below lists more sections (telemetry, blocklist, per-mod toggles, Python and others) that can be added later.
Goal: a dedicated in-game Keystone settings page, so players and server operators can change Keystone options without digging through files. The same options are available in a config file, and on dedicated servers.

**How to open it**
- From the title screen and the Mods screen.
- The same options live in the config file and in server config, so they can be changed without the GUI.

**Sections**
- **Privacy and telemetry:** the telemetry toggle and the blocklist toggle, both changeable at any time (see [Telemetry and mod blocklist](#telemetry-and-mod-blocklist-planned)).
- **Mods:** enable or disable mods, show failure-isolation status, and re-enable mods that were disabled after a failure.
- **Compatibility layer:** clear and rebuild the conversion cache, and per-loader toggles.
- **Updates.**
- **Python mods.**
- **Diagnostics:** export a crash report, and open the logs.
- **Language and accessibility.**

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
4. **Release stages, failure isolation and the AI porting tool** (15 Nov 2026): see the sections above. Forge stays 1.20.1-only for now; compatibility fixes are made generically so they help many mods.
5. **Telemetry and mod blocklist** (17 Nov 2026): see the section above. Anonymous, off by default, and can be turned on or off at any time from the Keystone settings screen, the config file, or server config. Changes take effect immediately; opting out deletes pending unsent reports. A public insights dashboard (aggregates only, with a minimum install threshold) is planned for beta. The signed mod blocklist is separate so it can work with telemetry off.
6. **Keystone settings screen** (17 Nov 2026): see the section above. A dedicated in-game page, also reachable from the title screen and the Mods screen, with the same options in config and on servers. Planned for alpha.
7. **Release (1.0) criteria** (22 Nov 2026): see the section above. Small and medium mods work without changes, while very large mods such as Create need conversion; new Minecraft releases get adapters quickly; 1.18, 1.16 and possibly 1.12.2 are added; Prism integration is a goal once Keystone is proven.
