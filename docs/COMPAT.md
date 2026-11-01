# Compatibility

## 1. Native mods: cross-version
Only mods built for Keystone are cross-version. This is deliberate: it keeps the promise honest and gives developers a reason to target the loader.

## 2. Direct-access mode
Mods may use Minecraft classes and Mixins in `direct` modules, declared per version range (see MOD_FORMAT.md).
- **Mixed mods** are supported: mostly API code, plus small per-version modules.
- Unsupported versions get a clear message, not a crash.
- The dev kit can build one jar with several direct modules, each compiled against its own version's remapped Minecraft jar.

## 3. Forge / NeoForge compatibility mode (first-run conversion)
**Pipeline**
1. Detect `META-INF/mods.toml` (Forge) or `META-INF/neoforge.mods.toml` (NeoForge).
2. **Remap** SRG/official names into the loader's runtime names.
3. **Rewrite** Forge API references (`net.minecraftforge.*`, `net.neoforged.*`) to `keystone.compat.forge.*`, a re-implementation of Forge's API surface on top of Keystone and the adapter. Covered: event bus, `DeferredRegister`, capabilities/attachments, networking (SimpleChannel/payloads), config, tags, `IForgeItem`-style extension methods.
4. **Patch semantics:** Forge patches vanilla code (extra hooks and method extensions). We reproduce the commonly used ones with our own Mixins in the compatibility layer.
5. **Analyse:** list unmappable references (unknown Forge internals, access transformers we can't satisfy, coremods).
6. **Cache** the result by jar hash and loader version, so later launches are instant.
7. **Report** a per-mod status of Converted, Converted with warnings or Blocked, with a readable report.

**Converted mods stay tied to their original game version.** They call Minecraft internals directly, so a 1.20.1 Forge mod only runs on Keystone for 1.20.1.

**Honest difficulty assessment**
- Precedent: **Sinytra Connector** (MIT, started May 2023) runs Fabric mods on NeoForge, the easier direction. After 3+ years it still uses a separate Forgified Fabric API port, and its automated checker reports ~349/400 popular Fabric mods compatible on 26.2 (Oct 2026), with in-game issues still possible. Its 1.20.1 line is now end-of-life. Forge → anything is harder because Forge mods depend on a heavily patched game.
- Big mods (Create, Mekanism, etc.) depend on deep Forge internals and rendering hooks. Expect them to fail or need per-mod fixes for a long time.
- Coremods and ASM transformers in old Forge (1.12.2) are mostly not convertible.
- Each Forge version has a different API, so the layer is per Forge version: we start with 1.20.1 Forge and 1.21.1 NeoForge.
- **Goal:** a high percentage of simple/content mods (blocks, items, recipes, events), with a public compatibility list.

## 4. Fabric compatibility (phase 5)
Fabric is closer in design (Mixin, intermediary), so it is easier: provide Fabric Loader and Fabric API shims plus a mapping translation. Sinytra Connector's approach is the reference. Planned for phase 5, alongside the Forge/NeoForge layer, so the remapper, cache and reports are shared.

## 5. Mixing ecosystems
Converted Forge mods and native mods share registries and the event bus through the compatibility layer. Cross-ecosystem interactions (for example a Forge mod's capability read by a native mod) go through `storage` attachments.
