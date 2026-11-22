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

## 5. Strategy (Phase 5, dev4)
Priority: **Fabric first-class, NeoForge content mods next, Forge 1.20.1 after that.** Generic gaps are fixed in the shims rather than with per-mod hacks:
- **Patched vanilla members.** NeoForge adds methods/fields to vanilla classes. `PatchedMembers` rewrites references to them at conversion time (NeoForge mods only) into static helpers (`Patched`, `ClientPatched`): creative tab builder extras, `Ingredient` list codecs, `BlockEntityType.getValidBlocks`, payload `send`/`hasChannel`, `getPersistentData`, `getCapability` on levels/entities/stacks, `isMultipartEntity`, NeoForge `KeyMapping` constructors, `ItemProperties`/render layer registration.
- **Client-only members on servers.** `@OnlyIn(CLIENT)` / `@Environment(CLIENT)` members are stripped from mod classes at load time on a dedicated server (`DistStripper`), so it is not done during conversion and the same cached jar serves both sides.
- **Jar-in-jar mods** (e.g. SpectreLib inside Comforts) are initialised as mods, before their parent.
- **Failure isolation.** A mod that throws during registration or a mod-bus event is reported and skipped; the others keep loading. The client lists it in the Mods screen; a dedicated server refuses to start.
- **Compat report.** The Mods screen shows, per converted mod, its loader, target version and status (works / partial with warnings / not supported), lists blocked mods with the reason, and summarises the totals on the Keystone entry. The full report is `logs/keystone-compat.txt`.

## 6. Compat patches
`CompatPatches` is a table keyed on **loader + mod id + version prefix**, applied after conversion. A patch either **blocks** a mod with a readable message or **warns**. Current entries:
- FerriteCore (NeoForge): blocked. It rewrites NeoForge-patched internals; its Fabric build works on Keystone.
- Sodium (Fabric): warns, experimental specialist support (works since dev5).
- Sodium (NeoForge / Forge builds): blocked; they rely on loader-patched rendering hooks. Use the Fabric build.
Third-party mods are never redistributed; patches are applied to the user's own jar on their machine.

## 7. Results (dev5 baseline, JEI / Farmer's Delight / Sodium rows updated for dev7)
Rows come from the client smoke (world load, mods screen, screenshot) plus server smoke, run on 1 Nov 2026; the JEI, Farmer's Delight and Sodium rows were updated with the dev7 probes and QA (7 Nov 2026), see [TESTING.md](TESTING.md#feature-probes-jei-and-farmers-delight-on-neoforge-1211-7-nov-2026-branch-batchjei-fd). Test mods are downloaded locally and never redistributed.

| Mod | Loader | MC | Result | Notes |
|---|---|---|---|---|
| Chunky, Clumps, No Chat Reports, AppleSkin, Fast IP Ping, Packet Fixer | NeoForge | 1.21.1 | works | client world + dedicated server smoke |
| Cloth Config, Balm (+Kuma API), Searchables | NeoForge | 1.21.1 | works | libraries |
| Waystones, Gravestone, Iron Furnaces, Torchmaster, Nature's Compass, NetherPortalFix, Macaw's Bridges / Doors / Windows | NeoForge | 1.21.1 | works | smoke only; deeper gameplay not exhaustively tested |
| Jade | NeoForge | 1.21.1 | works | load and render |
| **JEI** | NeoForge | 1.21.1 | **mostly works** (probes + real-input QA, dev7) | 19 categories; recipe/uses lookups (U/R), history (back key), tag pages, search typing, hover tooltips, overlay on inventory screens, Key Binds screen. Not yet: NeoForge brewing recipes (empty list), `RenderTooltipEvent` getters |
| **Farmer's Delight** | NeoForge | 1.21.1 | **mostly works** (feature-probed) | 0 recipe errors (cutting 105, cooking 28; Create/IE integration recipes skipped by their conditions); custom ingredients; global loot modifiers (straw from grass with a knife); cutting board and cooking pot produce results; JEI categories; cooking pot screen, recipe book tabs, cooking, serving, steam; skillet arm pose; Survival break / pickup / place keeps the meal (probes on integrated + dedicated server, and real-input QA). Since batch/fd-gaps (format 80): villager/wanderer trades, FD biome modifiers (wild crops/mushroom colonies generate; NeoForge `neoforge:add_features`/`remove_features`/`add_spawns`/`remove_spawns` + `c:` biome tags), soup tooltip lines (`ItemTooltipEvent`) and NeoForge-style tooltip wrapping, `ModifyDefaultComponentsEvent` (stew stacks to 16), `LivingEntityUseItemEvent.Start/Finish` (Nourishment/Comfort), `PlayerInteractEvent.EntityInteract` (horse feed), `LivingIncomingDamageEvent.setAmount`, `LivingDamageEvent.Pre/Post`, `LivingKnockBackEvent`. Not yet: break-progress hiding mixin, fluid types, `RenderTooltipEvent.GatherComponents`, trades re-posted on `/reload`; crop/griefing/effect-cure events are emulated, not full NeoForge semantics. Accepted risk: occasional unexplained missing/displaced drop after breaking a filled pot (see [PLAYERS.md](PLAYERS.md#known-caveats-dev7)) |
| Mouse Tweaks | NeoForge | 1.21.1 | fails cleanly | init NPE (needs `Minecraft.getInstance()` during construction) |
| Architectury | NeoForge | 1.21.1 | blocked | needs NeoForge's SecureJar module system |
| Controlling | NeoForge | 1.21.1 | blocked | accessor targets a NeoForge-patched `KeyBindsScreen` field |
| Comforts (+ SpectreLib) | NeoForge | 1.21.1 | fails | parked |
| FerriteCore, Lithium | NeoForge | 1.21.1 / 26.3 | blocked (by design) | compat patch: use the Fabric build (both work there) |
| **Sodium** 0.8.13 | Fabric | 1.21.1 | **works** (feature-probed) | Sodium renderer active and drawing chunks, option change saved and reloaded, video settings screen opens; also works next to NeoForge mods (JEI + FD) in one install. No performance measurement yet (software GL on the test box). The **NeoForge build of Sodium stays blocked**: it is a service jar whose real mod needs NeoForge-patched rendering (ChunkRenderTypeSet, BlockRenderTypes, AddSectionGeometryEvent, AuxiliaryLightManager, FML loading internals); use the Fabric build. Sodium has no Forge 1.20.1 build |
| Chunky, Clumps, No Chat Reports, AppleSkin, Fast IP Ping, FerriteCore, Krypton, Lithium, Packet Fixer, ThreadTweak | Fabric | 1.21.1 | works | Fabric API jar is skipped; Keystone provides it |
| Chunky, Clumps, No Chat Reports, AppleSkin, Fast IP Ping, FerriteCore, Packet Fixer | Forge | 1.20.1 | works | client world + server smoke |
| **Chunky, Clumps, No Chat Reports, AppleSkin, Cloth Config, Fast IP Ping, FerriteCore, Lithium** | Fabric | **26.3** | **works** (new) | 26.x compat mode; Fabric API 0.165 jar is skipped, Keystone provides it |
| JEI (+MezzConfig) | Fabric | 26.3 | partial | server loads; every Fabric API class JEI references is provided: recipe sync (Keystone's own `keystone:recipe_sync` payload, single- and multiplayer, Keystone server + Keystone client only), screen/keyboard/mouse events, client commands v2, chat receive events, fluid attributes/rendering (no sprites), `ContainerItemContext` + `FluidStorage.ITEM` (buckets). Client side compile-checked only: the 26.3 client cannot open a window here |
| **Advanced Netherite** 2.4.4 | NeoForge | **26.3** | **server works** (server probe, batch/neo-26x) | DeferredRegister items/blocks (48/4), recipes (53, using `c:` tags), smithing, `ModConfigSpec` files (`-local`/`-synced`), creative tab, global loot modifiers (extra ore drops), block-state ids. Client not yet run with this jar on 26.x (the NeoForge client layer now exists; see the Chunky/JEI row). `EndermanAngerEvent`/`LivingChangeTargetEvent` are not fired (also on 1.21.1) |
| Chunky, Clumps, No Chat Reports, AppleSkin, Cloth Config, JEI (+MezzConfig) | NeoForge | **26.3** | **server loads; client title + world + JEI GUI smoke pass** (batch/neo-26x, 22 Nov 2026) | dedicated server smoke as before. Headless 26.3 client (`-Pkeystone.headless=true`): title, mods screen and a singleplayer world are CLIENT-SMOKE ALL PASSED, including opening the creative inventory, the JEI ingredient overlay, and the JEI crafting recipe GUI (screenshots under `/workspace/qa/neo26-client/`). `RecipesReceivedEvent` is posted on integrated-server login so JEI starts on time. FerriteCore and Lithium NeoForge builds stay blocked (use the Fabric builds). |
| Biomes O' Plenty, TerraBlender, GlitchCore, Serene Seasons, Nature's Compass, Terralith, Lithostitched, Balm, Waystones, Cooking for Blockheads, Crafting Tweaks, Corpse, Gravestone, Easy Villagers, Macaw's Bridges/Doors/Windows, Sophisticated Backpacks/Core, Traveler's Backpack (27-mod set `t-neo26-content`) | NeoForge | **26.3** | **server starts, smoke passes; client title + world + backpack GUI smoke pass** (batch/neo-26x, 22 Nov 2026) | all mods construct and register, datapacks load (worldgen, recipes with `neoforge:conditions`, mod data pack registries, registry aliases), world loads and ticks. Block entity onLoad/onChunkUnloaded/persistent data and hoppers into Sophisticated Backpacks are smoke-checked. Not checked in play: worldgen output, saved data contents, worldgen visuals; NeoForge biome modifiers are not applied on 26.x. Headless client (22 Nov 2026): title and mods screen, then a singleplayer world join is CLIENT-SMOKE ALL PASSED (26 mods). `PayloadRegistrar.configurationToClient`/`ToServer` and `RegisterClientPayloadHandlersEvent` carry GlitchCore config sync so the set no longer disconnects on join; `ClientPacketDistributor.sendToServer` and play-phase S2C handlers run (no leftover `Unknown custom packet payload`). The smoke opens a Sophisticated Backpack GUI (`BackpackScreen`) and a Traveler's Backpack GUI (`BackpackScreen`); screenshots under `/workspace/qa/neo26-client/`. Traveler's backpack item/tank models still bake as `ModelWrapper` instead of `BackpackDynamicModel` (`ModelEvent.RegisterLoaders` is still open). RecipesReceivedEvent posted 3952 recipes / 9 types on integrated-server login. |
| Farmer's Delight | NeoForge | 26.3 | n/a | no 26.x build published yet |

**NeoForge on 26.x** (batch/neo-26x, server side plus a first client port): the 1.21.1 NeoForge shims are translated to 26.x at build time (same renames plus `ResourceKey.identifier()`, `lookupOrThrow`, `FarmlandBlock`; lines ending in `// not26x` are dropped and `//26x` lines enabled), with 26.x rewrites in `compat-shims/v26x/java`. Parts not ported yet are listed in `compat-shims/v26x/neo-excluded.txt` and fall back to API stubs generated from a local NeoForge 26.3.0.102 reference jar (never committed). A hand-written class marked `@dev.keystone.compat.StubRest` gets the reference members it does not implement added as throwing stubs, so a shim can implement only what mods use.
- Ported on 26.x (server): DeferredRegister/DeferredHolder, `NewRegistryEvent`/`RegistryBuilder`, `NewDatapackRegistryEvent` (mod data pack registries, appended to vanilla's loader lists; entries under `data/<ns>/<registry ns>/<path>` as on NeoForge), registry aliases (unknown ids resolve to the alias target), `neoforge:conditions` on every data pack registry entry (recipes, loot tables, advancements, worldgen), global loot modifiers with `neoforge:loot_table_id` and `can_item_perform_ability`, the transfer API (`ResourceHandler`, item/fluid/energy handlers, `VanillaContainerWrapper`, `PlayerInventoryWrapper`, `ItemAccess`), capabilities (`BlockCapability`/`EntityCapability` with a fallback to vanilla containers and player inventories), `FluidType`/`FluidStack`/`BaseFlowingFluid`/milk fluid, `FluidInteractionRegistry`, data attachments (saved on entities, block entities, levels and chunks, copied on respawn; **not synced to clients**), entity `getPersistentData()`, `ModifyDefaultComponentsEvent`, `FMLConstructModEvent`, IMC streams, `IModFile.getContents()`, `SidedThreadGroups`/`EffectiveSide`/`LogicalSide`, NeoForge's 3-argument `SavedDataType`, NeoForge's rule-generated access widening (creative tab ids, block and particle constructors, etc., written from NeoForge's published rule descriptions, not copied), and mod access transformers including `*()` (all methods).
- Mixins that target code only NeoForge's patched game has are skipped with a warning: the converter checks the target method and, for `@At(INVOKE)`, that the vanilla method really makes that call.
- **No Forge/NeoForge access transformer file is shipped** (all versions). Forge and NeoForge open some vanilla members to their mods; instead of bundling their `accesstransformer.cfg`, Keystone reads the converted Forge/NeoForge mods' bytecode at startup and opens exactly the vanilla classes and members they reference but cannot reach: non-public classes, private/package/protected members used from outside, final fields they write, final classes/methods they extend, private methods they override (opened to protected). Mixin code is checked as if it ran in its target. Mods' own access transformers still apply. Cost: about 0.1–0.8 s at startup (100 rules for 23 NeoForge 26.3 mods). The NeoForge 26.x rule-generated widening (creative tab ids, block constructors, ...) stays as Keystone-authored rules.
- **Convention (`c:`) tags on 26.x are Keystone's own list** (`compat-shims/v26x/convention-tags.txt`, generated into the `keystone/compat-data` pack). NeoForge's and Fabric API's tag files are not copied or bundled; only the tag names (the API mods compile against) are shared. A `c:` tag NeoForge declares but Keystone's list does not fill exists empty, so recipes load but match nothing until a mod adds to it.
- Ported on 26.x (client, continued 22 Nov 2026): the first-pass events above, plus `RegisterFluidModelsEvent`, `FluidTintSource`/`FluidTintSources`, `RegisterItemModelsEvent` (including `neoforge:fluid_container`), `RegisterSpriteSourcesEvent` (`neoforge:namespaced_directory`), `RegisterColorHandlersEvent.ItemTintSources`, `RegisterConditionalItemModelPropertyEvent`, `RegisterRangeSelectItemModelPropertyEvent`, `RegisterSelectItemModelPropertyEvent`, `RegisterSpecialModelRendererEvent`, `RecipesReceivedEvent` (posted from the integrated server's recipe manager on login; official `neoforge:recipe_content` is not sent yet), `AbstractContainerScreen` getters (`getLeftPos`/`getTopPos`/`getImageWidth`/`getImageHeight`/`getHoveredSlot`), `FluidStack.getTooltipLines`, fluid slot-display types (`FluidSlotDisplay`/`FluidStackSlotDisplay`/`FluidTagSlotDisplay`/`FluidStackContentsFactory`), `IClientItemExtensions.getFont`, and `Minecraft.getBlockModelResolver()`. Late-registered entity layers are served from `ClientContentHooks.LAYERS`. Configuration-phase custom payloads (`PayloadRegistrar.configurationToClient`/`ToServer`/`Bidirectional` and the `common*` overloads, `RegisterClientPayloadHandlersEvent`, config-listener dispatch) and `ClientPacketDistributor.sendToServer` are implemented; play-phase S2C NeoForge handlers are registered on Fabric's play receivers. Headless title and world+JEI GUI smoke with the NeoForge 26.3 Chunky/JEI set passed. The 27-mod content set reaches the title screen, joins a world, and opens Sophisticated and Traveler's Backpack GUIs.
- Not ported on 26.x yet: official `RecipeContentPayload` / `SyncAttachmentsPayload`, attachment sync, biome modifiers, custom ingredients, data-driven trades, the recipe book, `ModelEvent.RegisterLoaders` / `UnbakedModelParser` (44 `BackpackDynamicModel` bake errors in the content-set smoke; Traveler's tank/item textures missing), a full fluid-mask `fluid_container` bake, `RenderTooltipEvent` posting, `ClientChatEvent` mixins, compositing registered HUD layers with every vanilla layer, and FluidUtil interact/pickup. The 37349c6 server restart/hopper smoke was re-run after the configuration-payload work and is ALL PASSED, including the plain-setblock no-UUID Sophisticated Backpack hopper path.

**26.x compat mode** (dev5): 26.x mods use Mojang names, so no remapping. The shared Fabric shims are translated to 26.x names at build time (`ResourceLocation`→`Identifier`, `GuiGraphics`→`GuiGraphicsExtractor`, `isClientSide`→`isClientSide()`), with 26.x-specific files in `compat-shims/v26x`. 26.x Fabric access wideners are `.classtweaker` files (`classTweaker v1` header); Keystone reads both formats and also applies Fabric API's transitive wideners, since its jar is skipped (dev6 fix for No Chat Reports crashing on first boot). The mods screen shows a compatibility report on 26.3, 1.21.1 and 1.20.1.

## 8. NeoForge enum extensions (dev7)
NeoForge mods can add enum constants through `enumextensions.json` + `EnumProxy`. Keystone's `EnumExtender` (`compat-shims/v1211/java/dev/keystone/compat/neoforge/EnumExtender.java`) does this while the enum class is defined, modelled on FML 1.21.1 `RuntimeEnumExtender`; it never changes an enum after it is loaded.
- Supported targets: enums implementing `IExtensibleEnum`, plus `RecipeBookType`, `RecipeBookCategories` and `HumanoidModel.ArmPose` (with NeoForge's added constructors). Other vanilla enums NeoForge marks extensible are **not** supported yet.
- Entries are sorted by (mod id, field name), so **client and server must have the same mods** to get the same ordinals (`RecipeBookType` goes over the network).
- Unsupported entries are rejected one by one with a log line and a compat failure for that mod; the enum stays usable.
- Details and tests: [TESTING.md](TESTING.md#neoforge-enum-extensions-cooking-pot-screen-recipe-book-skillet), [DEVELOPING.md](DEVELOPING.md#compatibility-internals).

## 9. Mixing ecosystems
Converted Forge mods and native mods share registries and the event bus through the compatibility layer. Cross-ecosystem interactions (for example a Forge mod's capability read by a native mod) go through `storage` attachments.


## 10. Chat mods (7 Nov 2026)

| Mod | Loader | Game | Status | Evidence |
|---|---|---|---|---|
| No Chat Reports 2.9.1 + No Chat Restrictions 1.0.3 | NeoForge | 1.21.1 | loads; chat works | both initialise, NCR writes its configs, a typed chat message round-trips through the integrated server to the chat HUD, chat status ENABLED. One NCR mixin skipped (title-screen Realms button, NeoForge-patched code) |
| No Chat Reports 2.2.3 + No Chat Restrictions 1.0.0 | Forge | 1.20.1 | loads | both load and NCR reads its configs; client world smoke passes. No chat feature probe on 1.20.1 yet |

These checks show the mods load and chat still works. They do **not** verify NCR's message-signing/reporting behaviour or any privacy guarantee; that needs a test against a real online-mode server.

## NeoForge event and data coverage added in batch/fd-gaps (1.21.1)
Generic, not FD-specific; any NeoForge 1.21.1 mod benefits.
| Feature | How | Limits |
|---|---|---|
| `VillagerTradesEvent`, `WandererTradesEvent` | posted on server start (game bus) against a vanilla copy of the trade tables, written back to `VillagerTrades` | not re-posted on `/reload`; experimental trade-rebalance tables untouched (as NeoForge 21.1) |
| Biome modifiers | `data/*/neoforge/biome_modifier/*.json` decoded with registry ops at server start, `neoforge:conditions` honoured; built-ins `none`, `add_features`, `remove_features`, `add_spawns`, `remove_spawns`; mod serializers from `NeoForgeRegistries.BIOME_MODIFIER_SERIALIZERS`; features-per-step rebuilt for every dimension generator | applied once per server start; climate/effects builders supported but untested by a real mod; feature-order cycles across mods would throw like vanilla |
| `c:` biome tags | Keystone built-in data pack (`keystone-compat-data`, only when compat mods are loaded) with 36 common convention biome tags | hand-written lists of vanilla biomes; modded biomes are only in them if their mod adds them |
| `ModifyDefaultComponentsEvent` | posted after COMMON/STARTUP configs load | — |
| `ItemTooltipEvent` | posted at the end of `ItemStack.getTooltipLines` | `RenderTooltipEvent.GatherComponents` still not posted |
| Tooltip wrapping | NeoForge rule: wrap only when the tooltip fits neither side of the cursor | active only when a NeoForge mod is loaded (also affects vanilla tooltips then, like NeoForge) |
| `LivingEntityUseItemEvent` | `Start` (cancel), `Finish` (result stack replaceable) | `Tick`/`Stop` not posted; duration changes in `Start` ignored |
| `LivingIncomingDamageEvent` | `setAmount` now applied | — |
| `LivingDamageEvent.Pre/Post` | around `actuallyHurt` (LivingEntity and Player), `Pre.setNewDamage` applied | `DamageContainer` reductions approximate, modifiers unsupported |
| `LivingKnockBackEvent` | strength/ratio editable, cancelable | — |
| `PlayerInteractEvent.EntityInteract` | `Player.interactOn` head, cancellation result returned | `EntityInteractSpecific` not posted |
| `DatagenModLoader.isRunningDataGen()` | handwritten, returns false (the stub extended an unstubbed internal class) | — |
| `DeferredHolder` in vanilla holder slots | registry codecs unwrap a DeferredHolder to the registry's `Holder.Reference` (`Registry.safeCastToReference`); `Holder.Reference` equals/hashes by key against DeferredHolders, so effect/attribute maps match after save/load (fixes QA crash: saving a player with Nourishment) | a Reference hashes by key once bound (before binding: identity) |
