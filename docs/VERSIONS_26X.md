# Supporting Minecraft 26.x

The 26.x adapter is compiled against **Minecraft 26.3** and, by runtime version gating (mixin config plugin, reflection, and small shims), also runs **native Keystone mods** on the other supported 26.x releases. Fabric and NeoForge conversion runs on every version in the table. A mod whose own Minecraft range excludes the running version is still refused (`built for Minecraft RANGE, but this is MC`). 26.0, 26.5 and 26.4.2 are not in the supported list.

| Minecraft | Native Keystone mods (Java + Python) | Fabric / NeoForge compatibility layer |
|---|---|---|
| **26.4.1** | yes (client + server) | dedicated server: Fabric Chunky 1.5.3 + FerriteCore 9.0.0, and NeoForge Chunky 1.5.4, `SMOKE result: ALL PASSED` (27 Dec 2026). Headless client title smoke with the Fabric pair: `CLIENT-SMOKE result: ALL PASSED`. |
| **26.4** | yes (client + server) | same mods and the same two ALL PASSED results (27 Dec 2026). |
| **26.3** | yes (client + server) | yes (client + server; known gaps in COMPAT.md). Dedicated-server regression the same day: Fabric set including Clumps 26.3.2, and NeoForge Chunky, both `SMOKE result: ALL PASSED`. Headless native client title smoke `CLIENT-SMOKE result: ALL PASSED`. |
| **26.2** | yes (client + server) | dedicated server: Fabric Chunky + FerriteCore, and NeoForge Chunky, `SMOKE result: ALL PASSED` (27 Dec 2026). Client title smoke with the Fabric pair: `CLIENT-SMOKE result: ALL PASSED` (QA of `2a7740f`). |
| **26.1.2** | yes (client + server) | dedicated server, same mods, `SMOKE result: ALL PASSED`. Client title smoke with the Fabric pair: `CLIENT-SMOKE result: ALL PASSED` (QA of `2a7740f`). |
| **26.1.1** | yes (client + server) | Fabric and NeoForge dedicated servers `SMOKE result: ALL PASSED`. The earlier Fabric `TagValueInput.create` failure was the smoke harness picking the wrong overload; with the `CompoundTag` parameter check it passes. Client title smoke: `CLIENT-SMOKE result: ALL PASSED` (QA of `2a7740f`). |
| **26.1** | yes (client + server) | dedicated server, same mods, `SMOKE result: ALL PASSED`. Client title smoke with the Fabric pair: `CLIENT-SMOKE result: ALL PASSED` (QA of `2a7740f`). |

Gaps that remain on purpose:

- A mod built for a different Minecraft version is still blocked. Clumps 26.3.2 logs `built for Minecraft 26.3, but this is 26.4` (and `26.4.1`, `26.1`, `26.2`).
- Convention tags are filtered to ids that exist. Dedicated-server logs before the fluid change: 26.1 / 26.1.1 / 26.1.2 dropped 20 entries in 20 tags; 26.2 dropped 13; 26.3 / 26.4 / 26.4.1 dropped 0. Fluid ids are filtered against a non-empty fluid registry even when it has fewer than 10 entries (vanilla fluids are a small set; an empty registry still fails open). That drops `minecraft:flowing_water` and `minecraft:flowing_lava` from `c:water` / `c:lava` on 26.4, where those ids are gone. Other registries below 10 entries still fail open.
- 26.4 command registration accepts `SerializableArgument` wrappers only. A wrapper the game already built (`ContextfulBrigadierWrapper` or `ContextFreeBrigadierWrapper`) is left unchanged, so vanilla commands such as `/setblock` and `/give` keep their arguments. Keystone rewrites `Commands.argument` so `DimensionArgument`, `EntityArgument`, Brigadier `StringArgumentType` and `IntegerArgumentType` become those wrappers, and rewrites `requires` / `suggests` so a legacy predicate or suggestion provider does not abort the snapshot. Custom `requires` predicates are evaluated against the command source (denied when that source cannot be recovered). Legacy suggestions serialize as {@code AskServer}, so a remote client asks the server and the original provider runs there. When {@code AskServer} is absent the serialized form stays a unit type and stays quiet. `SharedSuggestionProvider` is gone; Chunky Fabric logs one unresolved reference and still loads. BlockPos, Vec3, Vec2, column, rotation, Identifier, item, block, GameProfile, message, entity, entities and players keep their 26.3 factory descriptors. Bool, float, double and long Brigadier types are wrapped like string and integer. Anything else is logged once and rejects only that argument.
- Client hooks that now follow the method that actually exists: 26.1.x screen open/close/tick goes through `Minecraft.setScreen` and `Minecraft.tick` (one `Screen.removed()` and one `Screen.tick()` on 26.1, 26.1.1 and 26.1.2). 26.2 and 26.4 tooltips post `RenderTooltipEvent`. The NeoForge `tooltip(..., ItemStack)` helper calls 26.4's `tooltip` with max lines 0; that method's bytecode skips truncation when the count is not positive (`ifle`). Vanilla's own max-line argument is left as the caller passed it. 26.4 extract-phase `ScreenEvents` use `extractRenderStateWithTooltipAndSubtitles(GuiGraphicsExtractor)`, with mouse coordinates from `MouseHandler.getScaledXPos` / `getScaledYPos` and the partial tick from `DeltaTracker`. 26.4 container screens still expose `getLeftPos` / `getHoveredSlot()`; the slot comes from `getHoveredSlot()`'s `SlotWidget` via `slot()`. Id-mapper events (`ItemTintSources`, `SpriteSources`, `ItemModels`, the three item-model property registries, `SpecialModelRenderers`) register into the `WritableRegistry` passed to `bootstrap` on 26.4, and still read `ID_MAPPER` on 26.1–26.3. `fluid_container` and `NamespacedDirectoryLister` are still registered before the event. Fabric client commands still run when typed on 26.4 (`sendCommand` / `sendUnattendedCommand`); tab completion is not merged, because `ClientPacketListener.getCommands()`, `handleCommands` and `ClientSuggestionProvider` are gone and `SuggestionBox` has no method that adds a node. None of these client paths have been watched in a live client yet.
- HUD layer compositing is still 26.2 / 26.3 only. 26.1 has no `Hud`; the extractors are private methods on `Gui.extractRenderState(GuiGraphicsExtractor, DeltaTracker)`, including `extractTabList`. Replacing that would mean cancelling the whole extract and replaying every private extractor. 26.4 `Hud.extractRenderState(GuiGraphicsExtractor)` dropped `DeltaTracker` from every extractor except `extractSavingIndicator`, and `extractTabList` is gone, so the 26.3 layer anchors do not exist to insert around.
- NeoForge contextual place sounds: on 26.4 / 26.4.1 `BlockItem.place` calls `getPlaceSound(BlockSoundSet)` and plays a `Holder`. Keystone rewrites that invoke to `BlockSounds.placeSoundHolder`, which uses a mod override of `getPlaceSound(BlockState, Level, BlockPos, Player)` or a different contextual sound event and otherwise keeps the vanilla holder (volume and pitch stay on the sound set). 26.1–26.3 still redirect `getPlaceSound(BlockState)`. `IBlockExtension.getSoundType` and `IBlockStateExtension.getSoundType` return `Object` and do not name `SoundType`, so reflective walks of `Block` and `BlockState` can resolve on 26.4. A 26.1–26.3 override that still returns `SoundType` is looked up in the class file and invoked when that class exists. `ServerTransformerTest` checks the rewrite on the 26.4 and 26.4.1 `BlockItem` bytes and that the extension classes do not name `SoundType`. The override lookup and an actual block place have not been watched.
- `downloadClient` used to skip the whole download once `client.jar` existed, so a 26.1–26.2 cache with no `libraries/` died in `runClient` with `NoClassDefFoundError: joptsimple/OptionSpec`. The task now keeps a `libraries.sha1` list and downloads any linux library (or the client jar) that is missing or whose SHA-1 does not match the version manifest. A second run on a complete 26.1 cache is skipped. QA's title smokes for those versions passed after the libraries were filled in a separate cache copy.
- NeoForge biome modifiers and custom ingredient codecs stay unported, as before.

Evidence (29 Nov 2026, `batch/mc26-multi`): example-mod server smokes and client title + single-player world smokes (Glow Berries and Python Berries) passed on 26.1, 26.1.1, 26.1.2, 26.2 and 26.3. `scripts/smoke-mc26.sh` runs those with `-Pkeystone.headless=true` (a real GLFW window under Xvfb on 26.1–26.2; SDL offscreen on 26.3). Dedicated-server join and restart were verified separately, not by that script. Milestone runs have also been watched on a visible desktop display. Earlier 26.x clients use GLFW (26.3 uses SDL). API differences that are gated include `Ingredient.getSingleItem()`, `RegistryDataLoader` field names, the 26.2 `Gui`/`Hud` rewrite, `ItemContainerContents.size()`, `Prediction` / `placeItemBackInInventory`, tooltip method descriptors, and custom-payload codec registration (NeoForge recipe/registry sync payloads are only sent after NeoForgePayloads.registerCodecs(), which runs when converted NeoForge mods are present).

Decision (Nov 2026): the 26.x adapter is built in **phase 2, alongside 1.21.1**, and it comes first because it needs no remapping. It is compiled against **26.3** and tested on the 26.x releases in the table above.

## Facts (checked 1 Nov 2026)
| Item | Value | Source |
|---|---|---|
| Releases | 26.1, 26.1.1, 26.1.2, 26.2, **26.3** (latest); snapshot 26.4-snapshot-6 | Mojang `version_manifest_v2.json` |
| Java | **25** (`javaVersion.majorVersion: 25`, launcher component `java-runtime-epsilon`) | 26.3 version JSON; minecraft.wiki |
| Obfuscation | **None.** 26.1 is the first unobfuscated release; official names and parameter names ship in the jar. Obfuscation maps exist only for 1.14.4–1.21.11 | minecraft.wiki "Obfuscation map"; Fabric 26.1 blog |
| Server jar | A "bundler" jar (`Main-Class: net.minecraft.bundler.Main`, `Bundler-Format: 1.0`) holding the real jar at `META-INF/versions/26.3/server-26.3.jar` plus 39 libraries in `META-INF/libraries/` (`libraries.list`). Real main class: `net.minecraft.server.Main` | inspected on the box |
| Client | `client.jar` (~41 MB) from the same version JSON; main class `net.minecraft.client.main.Main`; libraries are listed in the version JSON | 26.3 version JSON |
| Versioning | Year-based (`26.x`), so version comparison must be numeric: 26.1 > 1.21.11 (handled by `Version`) | |

## How the others handled 26.x
- **Fabric:** Yarn and intermediary are dropped for 26.1+, and mods use the official names. A new `net.fabricmc.fabric-loom` plugin does no remapping, uses plain `implementation`/`jar`, and needs Java 25 and Gradle 9.4. **No 1.21.11-or-older mod works on 26.1 without recompiling.**
- **NeoForge:** NeoForm (its MCP descendant) was simplified, versioned as `26.1-N`; Parchment is no longer needed. NeoForge signalled 26.1 as the next stable modding version, replacing 1.21.1.
- **Sinytra Connector:** actively supports 26.1 and 26.2; 1.21.1 is LTS.

## What this means for Keystone
1. **No remapping on 26.x.** The adapter compiles straight against the official jar, and the loader's class names at runtime equal the dev-time names. Direct-access modules and Mixins for 26.x use official names.
2. **Pre-26 adapters still need remapping** (Mojang maps for 1.14.4–1.21.11, community maps for older versions). The remapper is a pre-26 concern only.
3. **Java:** the loader core and API stay at Java 8 bytecode (they load fine on 25). The 26.x adapter is compiled with `--release 25`. Mods stay at Java 8 to remain cross-version; 26.x-only direct modules may use newer Java.
4. **Converted mods:** a NeoForge 26.x mod uses official names directly, so the future converter has no SRG/intermediary step on 26.x. Converted mods remain pinned to their exact version.
5. **Dev kit:** must run on Gradle 9.x and provide a Java 25 toolchain for 26.x targets (this repo now uses Gradle 9.2.0).

## Current state (groundwork, done)
- `keystone-loader`: `KeystoneLauncher` → child-first `KeystoneClassLoader` (game, libraries, adapter and mods) with a `ClassTransformer` pipeline (ServiceLoader), and `ModDiscovery` using `keystone-manifest` (manifest errors, load checks, Forge/Fabric jars reported and skipped).
- `keystone-adapter-26x`:
  - `downloadMinecraft` fetches the server from Mojang's version manifest, verifies its SHA-1 and unpacks the bundler into `.cache/` (git-ignored, never committed).
  - Compiles against the real **26.3** jar, and runs that same binary against earlier 26.x game jars via `-Pkeystone.mc26.version`.
  - An ASM transformer injects hooks into `DedicatedServer.initServer()` (mod init) and `MinecraftServer.tickServer()` (server started/tick events).
  - `runServer` boots a headless dedicated server with the example mod: `./gradlew :keystone-adapter-26x:runServer -Pkeystone.acceptEula=true -Pkeystone.smokeTest=true` (the EULA flag means you agree to the Minecraft EULA). Native Keystone example-mod smokes pass on 26.1, 26.1.1, 26.1.2, 26.2 and 26.3 (`-Pkeystone.mc26.version=<v>`).

Proof (26.3, 1 Nov 2026):
```
    [Keystone] Keystone 0.1.0-SNAPSHOT starting Minecraft 26.3 (Java 25.0.5)
    [Keystone] Transformer: dev.keystone.adapter.v26.ServerTransformer
    [Keystone] Loading 1 mod(s): glowberries 0.1.0
    [12:09:30] [Server thread/INFO]: [STDOUT]: [Keystone] 26.x adapter: initServer hook reached; initializing mods
    [12:09:30] [Server thread/INFO]: Glow Berries ready on Minecraft 26.3
    [12:09:30] [Server thread/INFO]: [STDOUT]: [Keystone] Initialized Glow Berries (glowberries 0.1.0)
    [12:09:30] [Server thread/INFO]: [STDOUT]: [Keystone] Recorded registrations: 1 item(s) [glowberries:glow_pie], 1 block(s) [glowberries:glow_lamp], commands [glow]
    [12:09:33] [Server thread/INFO]: Done (2.224s)! For help, type "help"
    [12:09:33] [Server thread/INFO]: [STDOUT]: [Keystone] Server started on tick 0 with 1 Keystone mod(s)
    [12:09:33] [Server thread/INFO]: [STDOUT]: [Keystone] Smoke test: stopping server
    [12:09:33] [Server thread/INFO]: Stopping server
```

## NeoForge 26.3 client and server (implemented, v0.1.0-alpha.1)

**Status (29 Nov 2026, historical):** Fabric and NeoForge compatibility shipped in **v0.1.0-alpha.1** for the **26.3** client and a dedicated 26.3 server. Project Tester PASSed `b832415` on 26.3. The 26.3-only gate was lifted afterwards; the table at the top is the current behaviour. The notes below are the 26.3 working log.


The 26.3 client runs headless here with `-Pkeystone.headless=true` (SDL offscreen + Mesa software GL). Native and Fabric client work was already in place. The NeoForge client layer now includes fluid models (`FluidModel.Unbaked`/`FluidTintSource`, `RegisterFluidModelsEvent`, `neoforge:fluid_container`, `neoforge:namespaced_directory`), item/model property and tint/special-renderer registration events, `Minecraft.getBlockModelResolver()`, late entity-model layers, configuration-phase custom payloads (`PayloadRegistrar.configurationToClient`/`ToServer`, `RegisterClientPayloadHandlersEvent`), `ClientPacketDistributor.sendToServer`, and `ModelEvent.RegisterLoaders` / `UnbakedModelParser` (custom loader models, plus `ItemDisplayContext` enum extensions and official `ItemTransform`/`ItemTransforms`/`QuadBakingVertexConsumer` APIs used to bake them). Headless title smoke with the 27-mod content set (`t-neo26-content`) reaches a rendered title and mods screen (26 mods, including Traveler's Backpack). Headless world smoke with that set is CLIENT-SMOKE ALL PASSED: the player joins, `RecipesReceivedEvent` posts 3952 recipes / 9 types, custom backpack loaders register (`travelersbackpack:backpack`, `sophisticatedbackpacks:backpack`), zero models fail to load, and the smoke opens a Sophisticated Backpack and a Traveler's Backpack GUI with item/tank models present (screenshots under `/workspace/qa/neo26-client/`, including `*-models.png`). The world-smoke harness now fails fast with a screenshot if vanilla Quick Play drops the player on the title screen (for example after a resource-reload crash) instead of hanging. Headless world smoke with the Chunky/JEI set (`t-neo-26`) remains ALL PASSED from earlier the same day (inventory, JEI overlay, JEI crafting recipes, 2044 recipes / 8 types). A dedicated 26.3 server plus a headless client (`-Pkeystone.clientServer=host:port`) with `t-neo26-content` is CLIENT-SMOKE ALL PASSED (22 Nov 2026, Europe/London 14:40): official `RecipeContentPayload` (`neoforge:recipe_content`) is sent after `OnDatapackSyncEvent` (3476 recipes / 5 types), both Sophisticated and Traveler's Backpack GUIs open, and `SyncAttachmentsPayload` codecs and handlers are registered. `RenderTooltipEvent` (Pre, Texture, GatherComponents), `ClientChatEvent`, HUD layer compositing (`RegisterGuiLayersEvent`, 26 layers), and `FluidUtil` interact/pickup are implemented. Advanced Netherite 2.4.4 title + mods smoke is ALL PASSED after `ModLoadingContext` keeps the active container set while mod-bus events run. A dedicated 26.3 join with that content set plus JEI 31.17.0.109 is CLIENT-SMOKE ALL PASSED (22 Nov 2026, Europe/London 15:15): Keystone sends `keystone:registry_ids` during configuration so the client remaps built-in registry raw ids (client-only JEI recipe serializers and other order differences otherwise shift later ids). The official `RecipeContentPayload` then decodes (3954 recipes / 11 types), JEI overlay and crafting GUI open, and both backpack GUIs open. Still open: leftover `particle` texture-slot warnings on custom backpack loader JSONs; custom ingredients work in memory (`ICustomIngredient.toVanilla()`, `Ingredient.getCustomIngredient()`; Sophisticated Backpacks' JEI upgrade and dye recipes display) but are not yet serialized through the vanilla ingredient codecs; attachment sync is wired but was not exercised by a visible attachment in the short session; FluidUtil is compile-complete, not runtime-smoked. Sophisticated Backpacks Alchemy Upgrade and Advanced Alchemy Upgrade show missing-texture icons in JEI and creative on 26.3 (names are correct; noted on tester PASS of b832415, not a blocker). See [COMPAT.md](COMPAT.md).

## Next steps
1. ~~**Real registry injection:** register recorded blocks/items into `BuiltInRegistries` before they freeze (hook in `Bootstrap`/registry freeze), and create `Item`/`Block` with `ResourceKey`-based properties.~~ **Done** (see [Real registrations](#real-registrations-nov-2026) below).
2. ~~Brigadier bridge for commands; a block-break event hook; config files on disk.~~ **Done**.
3. ~~Bring in Mixin (official names, no refmap needed on 26.x) to replace hand-written ASM.~~ **Done**.
4. ~~Client: download the client jar and libraries from the version JSON; headless client smoke test under Xvfb.~~ **Done**.
5. Run the smoke test on every 26.x release in CI (26.1, 26.1.1, 26.1.2, 26.2, 26.3, 26.4, 26.4.1). Local and branch smokes already pass on all seven; there is no GitHub Actions workflow yet.
6. ~~Then the 1.21.1 adapter (needs the remapper) to prove one jar works on both lines.~~ **Done**.


## Real registrations (Nov 2026)

Mods now initialize at the head of `BuiltInRegistries.freeze()` (injected), so their blocks, block items and items are
created as real vanilla objects (`BlockBehaviour.Properties`/`Item.Properties` with `setId`, `FoodProperties`) and
registered before the freeze. Block states are added to `Block.BLOCK_STATE_REGISTRY`. Creative tab placement wraps the
tab's display generator after tab holders bind (server init). Commands become Brigadier literals (with a greedy `args`
argument) injected at the end of the `Commands` constructor. `ServerPlayerGameMode.destroyBlock` posts
`PlayerEvents.BLOCK_BREAK` (cancel returns false). Configs live in `config/<modid>.toml`.

Smoke test (`./gradlew :keystone-adapter-26x:runServer -Pkeystone.acceptEula=true -Pkeystone.smokeTest=true`),
headless 26.3 server, Java 25. The player-side checks use an offline in-process `ServerPlayer` (no network connection):

```
[Keystone] 26.x adapter: registries about to freeze; initializing mods
[main/INFO]: Config loaded from /workspace/mod-loader/run/26.3/config/glowberries.toml
[Keystone] Bound into vanilla registries: items [glowberries:glow_lamp, glowberries:glow_pie], blocks [glowberries:glow_lamp]; creative tabs [minecraft:building_blocks, minecraft:food_and_drinks]; commands [glow]
[Server thread/INFO]: [Keystone] 26.x adapter: initServer reached with 1 mod(s)
[Server thread/INFO]: [Keystone] SMOKE PASS BuiltInRegistries.ITEM.getValue(glowberries:glow_pie) = glowberries:glow_pie food=FoodProperties[nutrition=8, saturation=0.6, canAlwaysEat=false]
[Server thread/INFO]: [Keystone] SMOKE PASS BuiltInRegistries.BLOCK.getValue(glowberries:glow_lamp) = Block{glowberries:glow_lamp} light=15
[Server thread/INFO]: [Keystone] SMOKE PASS block item glowberries:glow_lamp -> glowberries:glow_lamp
[Server thread/INFO]: [Keystone] SMOKE PASS creative tab food_and_drinks contains glow_pie
[Server thread/INFO]: [Keystone] SMOKE console> /setblock 0 200 0 glowberries:glow_lamp
[Server thread/INFO]: System chat: Changed the block at 0, 200, 0
[Server thread/INFO]: [Keystone] SMOKE PASS setblock placed glow_lamp: state at 0,200,0 = Block{glowberries:glow_lamp}
[Server thread/INFO]: [Keystone] SMOKE console> /glow
[Server thread/INFO]: System chat: Players only
[Server thread/INFO]: [Keystone] SMOKE console> /glow
[Server thread/INFO]: [Keystone] SMOKE PASS /glow as player gave pies: inventory has 1
[Server thread/INFO]: [Keystone] SMOKE console> /give @s glowberries:glow_pie 3
[Server thread/INFO]: System chat: Gave 3 [item.glowberries.glow_pie] to KeystoneSmoke
[Server thread/INFO]: [Keystone] SMOKE PASS vanilla /give @s glowberries:glow_pie 3: inventory 1 -> 4
[Server thread/INFO]: [to KeystoneSmoke] Berries!
[Server thread/INFO]: [Keystone] SMOKE PASS player broke sweet_berry_bush via ServerPlayerGameMode.destroyBlock (BLOCK_BREAK fired; see 'Berries!' above)
[Server thread/INFO]: [Keystone] SMOKE PASS ItemStack wrapper: 5x glowberries:glow_pie item.id=glowberries:glow_pie maxStack=64
[Server thread/INFO]: [Keystone] SMOKE result: ALL PASSED
```

Known limits: vanilla clients cannot join a server with Keystone content (no registry sync / client side yet);
no textures, models, lang or loot tables are generated (the lamp drops nothing; the pie shows a missing texture).

## Client bootstrap plan (started)

Done: `KeystoneLauncher` falls back to `java.class.path` and `net.minecraft.client.main.Main` when launched by
Prism; the Prism instance zip (`prismInstance` task) wires that up; registry/commands/break hooks are common code so they
also apply to the integrated server; creative tabs bind on the first server tick.

Next:
1. Launch in Prism with a real account and capture `latest.log` (Oscar). Fix whatever the client classloader trips on
   (LWJGL natives / Prism's `EntryPoint` → our main, Log4j config).
2. `ClientModInitializer`: inject at `Minecraft.<init>` end; `Context.side()` must report CLIENT.
3. Resources: register a Keystone resource pack source so mod jars' `assets/` and `data/` load (models, textures,
   lang, loot tables, recipes); the Glow Lamp needs a loot table to drop itself.
4. Dedicated server + modded client: handshake listing Keystone content; refuse vanilla clients with a clear message.
5. Replace hand-written ASM with Mixin once hook count grows.
