# Keystone API

> **Guide.** For a task-by-task walkthrough of everything below, with complete examples, see the [Java API guide](JAVA_API_GUIDE.md) and the [Python API guide](PYTHON_API_GUIDE.md).

> **Status.** Stages 1–6 of the API expansion (events, block entities, menus, screens and HUD, tools and armour, sounds and particles, entities, saved data, config sync, and the data, worldgen, enchantment, rendering and cross-mod APIs) are **released** in [v0.1.0-alpha.2](https://github.com/Oscarletics/Keystone-Loader/releases/tag/v0.1.0-alpha.2), "The API Update" (20 December 2026).

## Principles
- **Stable and versioned (semver).** Breaking changes only in a new major version; older majors are kept through shim modules.
- **Abstract:** no Minecraft types appear in signatures. Our own types are `Block`, `ItemStack`, `World`, `Identifier`, `BlockPos`, `Text` and so on.
- **Modular:** each module is a separate artifact, and mods depend only on what they use.
- **Data-driven where possible:** JSON/data packs for models, loot, recipes and tags, translated per version by the adapter.

## Modules (final target)
| Module | Covers |
|---|---|
| core | lifecycle, identifiers, logging, registries, `Features` |
| events | event bus: priorities, cancellation, typed events |
| world | blocks in world, block states, dimensions, time, weather, chunks (read) |
| blocks | block definitions, properties, block entities, interactions |
| items | items, tools, armour, food, creative tabs, item components (NBT fallback) |
| entities | custom entities, attributes, AI goals, spawning, players |
| gui | screens, menus/containers, widgets, HUD overlays |
| rendering | models, block/entity renderers, render layers, colours |
| networking | packets (typed, auto-serialised), sync helpers |
| worldgen | features, ores, structures, biomes (where the version allows) |
| data | recipes, tags, loot tables, advancements, data generation |
| config | typed config, auto config screen, server sync |
| commands | Brigadier-style command builder |
| sounds / particles | registration and playback |
| storage | persistent data on entities, chunks and worlds (capability-like attachments) |
| enchant / effects | enchantments, potion effects |
| compat | interop hooks with other mods (optional APIs) |

## Java example
Real, compiling code: [examples/glowberries](../examples/glowberries/src/main/java/com/example/glowberries/GlowBerries.java).
```java
@Mod("glowberries")
public final class GlowBerries implements ModInitializer {
    static RegistryRef<Item> glowPie;

    @Override public void init(ModContext ctx) {
        glowPie = Registries.items().register("glow_pie",
            ItemDefinition.builder().food(Food.of(8, 0.6f)).tab(CreativeTabs.FOOD).build());
        Registries.blocks().register("glow_lamp",
            BlockDefinition.builder().material(BlockDefinition.Material.GLASS).light(15).strength(0.3f).withItem().build());

        ctx.events().on(PlayerEvents.BLOCK_BREAK, e -> {
            if (e.state().is(Identifier.parse("minecraft:sweet_berry_bush")))
                e.player().sendMessage(Text.literal("Berries!").color(Color.GOLD));
        });
        ctx.commands().register("glow", (source, args) -> {
            source.player().give(glowPie.get().stack(1));
            return 1;
        });
    }
}
```
Registration takes a version-independent *definition* (`ItemDefinition`, `BlockDefinition`) and returns a `RegistryRef` to the live object, which the adapter builds in each game version's own registration phase.

## Events

| Event | Java | Python | Since |
|---|---|---|---|
| Server started | `LifecycleEvents.SERVER_STARTED` | `events.SERVER_STARTED` | dev1 |
| Server tick | `LifecycleEvents.SERVER_TICK` | `events.SERVER_TICK` | dev1 |
| Player breaks a block (cancellable) | `PlayerEvents.BLOCK_BREAK` | `events.BLOCK_BREAK` | dev1 |
| Player joined | `PlayerEvents.JOIN` | `events.PLAYER_JOIN` | dev4 (declared earlier but never fired; now fired on all adapters) |
| Player leaving | `PlayerEvents.LEAVE` | `events.PLAYER_LEAVE` | dev4 |
| Player uses an item (cancellable) | `PlayerEvents.USE_ITEM` | `events.USE_ITEM` | api-expansion stage 1 |
| Player right-clicks a block (cancellable) | `PlayerEvents.BLOCK_INTERACT` | `events.BLOCK_INTERACT` | api-expansion stage 1 |
| Player right-clicks an entity (cancellable) | `PlayerEvents.ENTITY_INTERACT` | `events.ENTITY_INTERACT` | api-expansion stage 1 |
| Living entity takes damage (cancellable; `setAmount`) | `PlayerEvents.DAMAGE` | `events.DAMAGE` | api-expansion stage 1 |
| Living entity dies | `PlayerEvents.DEATH` | `events.DEATH` | api-expansion stage 1 |
| Player chat (cancellable; `setMessage` is experimental) | `PlayerEvents.CHAT` | `events.CHAT` | api-expansion stage 1 |
| Player takes a crafted result | `PlayerEvents.CRAFT` | `events.CRAFT` | api-expansion stage 1 |
| Client tick | `LifecycleEvents.CLIENT_TICK` | `events.CLIENT_TICK` | api-expansion stage 1 |
| Chunk first-ticked / unloaded | `WorldEvents.CHUNK_LOAD` / `CHUNK_UNLOAD` | `events.CHUNK_LOAD` / `CHUNK_UNLOAD` | api-expansion stage 1 |

A listener that throws is reported and skipped. `post` does not propagate that exception to the caller, and later listeners still run. `VirtualMachineError` (such as `OutOfMemoryError`) and `ThreadDeath` still propagate.

All events fire identically on 1.20.1, 1.21.1 and 26.x. The Glow Berries example (`glow_jar`) shows a `BooleanProperty` (`lit`), a sneak-use light toggle, a ticking block entity with `PersistentData`, a one-slot container menu, and counters on the new events. `Features.Feature.BLOCK_ENTITIES`, `GUI_MENUS`, `HUD`, `EQUIPMENT`, `SOUNDS`, `PARTICLES`, `MOB_EFFECTS` and `KEY_INPUT` are available on every supported version. `KEY_INPUT` is experimental (1.20.1/1.21.1 use GLFW, 26.x uses SDL, so key names are best-effort). `GUI_MENUS` is experimental: slot layout helpers may change.

Blocks may declare `property(...)`, `onUse(...)` and `blockEntity(BlockEntityDefinition)` on `BlockDefinition`. `World.getBlockEntity` returns Keystone block entities only. `Player` extends `LivingEntity` (`health`, `addEffect`, `hasEffect`) and adds `sneaking()`, `openMenu(...)` and `openSimpleScreen(...)`.

## Menus, screens and HUD
Register a container menu with `Registries.menus().register(path, MenuDefinition.builder().slots(n).playerInventory().handler(...).build())`. On the server, `player.openMenu(type, title, pos)` opens it for that player. If `pos` is set and the block has a Keystone block entity, the slots load from and save to `PersistentData`. The client gets a texture-less container screen (filled rectangles and vanilla slot rendering).

Register a simple (non-container) screen with `Gui.registerScreen(id, title -> SimpleScreen.panel(title, ...))` or your own `SimpleScreen` implementation. `player.openSimpleScreen(id, title)` tells that player's client to open it. `Gui.openScreen(screen)` opens one directly on the client.

Register a HUD overlay with `Gui.hud(ctx -> { ctx.text(8, 8, Text.literal("Hello")); })`. It is called every client frame while a world is loaded, in scaled GUI coordinates (`fill` and `text`). The Glow Berries client draws a small label; `/glow screen` opens the info panel. A normal use of a `glow_jar` opens the jar menu. Sneak-use toggles `lit` (handled on `BLOCK_INTERACT`, because vanilla does not call the block's `onUse` while sneaking).



## Tools, armour, sounds, particles, effects and keys
`ItemDefinition.builder().tool(ToolType.SWORD, ToolTier.IRON)` or `.armor(ArmorSlot.HEAD, ArmorMaterial.IRON)` turns a registered item into a tool or a piece of humanoid armour (vanilla-equivalent tiers and materials; `COPPER` falls back to iron on 1.20.1 and 1.21.1). Put them in `CreativeTabs.COMBAT` or `TOOLS`.

Register a sound event with `Registries.sounds().register("chime", SoundDefinition.of())` and list its samples in `assets/<modid>/sounds.json`. `Sound.play(world, x, y, z, id, volume, pitch)` plays a registered or vanilla sound (`minecraft:...`) at a position so nearby players hear it. `player.playSound(id, volume, pitch)` (and `Sound.play(player, ...)`) plays it only for that player (on 26.x this is a sound packet to their connection; on 1.20.1/1.21.1 it uses `playNotifySound`).

Register a custom particle type with `Registries.particles().register("spark", ParticleDefinition.of())`, list its sprites in `assets/<modid>/particles/spark.json`, and put the textures in `assets/<modid>/textures/particle/`. `Particles.spawn(world, type.get().id(), x, y, z, count)` (or a vanilla id such as `minecraft:happy_villager`) spawns them for nearby players.

Register a mob effect with `Registries.effects().register("boost", MobEffectDefinition.builder().color(0x66FF88).beneficial(true).onTick((entity, amp) -> {}).build())`. `player.addEffect(id, durationTicks, amplifier)` and `hasEffect(id)` work for both custom and vanilla effects (`minecraft:speed`, and so on).


Register a custom mob with `Registries.entities().register("mite", EntityDefinition.mob().size(0.4f, 0.4f).attributes(EntityAttributes.builder().health(8).movementSpeed(0.28).build()).spawnEgg(0x7CFF6A, 0x2A6B22).naturalSpawn(6, 1, 2).build())`. The default AI is a peaceful wanderer (`EntityAi.peaceful()`: float, panic, stroll, look at the player, look around). Hostile steps such as `meleeAttack` and `nearestPlayerTarget` are also available. By default the adapter uses a shared mite model; call `EntityDefinition.model(MobModel.builder()...)` to supply your own box-and-pivot shape (walk/look swings are optional). Put an original texture in `assets/<modid>/textures/entity/<path>.png`. A spawn egg is registered as `<path>_spawn_egg` (1.20.1/1.21.1 tint the vanilla template with the two colours; 26.x uses `assets/<modid>/textures/item/<path>_spawn_egg.png`). `Entities.spawn(world, id, x, y, z)` and `/summon` both work once the type is registered. Optional `naturalSpawn(weight, min, max)` adds the mob to every overworld biome of its category; pass biome ids afterwards to limit it (`naturalSpawn(5, 1, 2, Identifier.parse("minecraft:plains"))`). Custom AI beyond the built-in kinds is `EntityAi.builder().custom(priority, EntityBehaviours.ticking(entity -> ...))` (or `customTarget` for a target-selector goal).

A non-living thrown projectile is `EntityDefinition.projectile().projectileItem(itemId).build()`. It is rendered as a flying item and deals a little thrown damage on hit. Throw it from a player with `Entities.shoot(player, id)` (optional speed, default 1.5) so it leaves the eye along the look direction. `EntityEvents.SPAWN` fires when any entity — vanilla, custom, or projectile — is successfully added to a server world (summon, natural spawn, or throw). Custom entity types are not in the vanilla data-fixer schema; the adapter returns `null` for those lookups without logging an error.

On the client, `KeyEvents.KEY` fires for each key press, repeat and release (`key()` is a best-effort name such as `G`). `KeyBinding.register(id, "G", "My Mod", () -> ...)` runs once per press, appears in the vanilla Controls screen under a category named for the mod (`key.categories.<modid>` on 1.20.1/1.21.1; `key.category.<modid>.<slug>` on 26.x), can be rebound, and is saved in `options.txt`.

The Glow Berries example adds a `glow_blade` and `glow_cap`, a `glow_chime` sound, a `glow_spark` particle, a `glow_boost` effect (`/glow fx` or using the blade), a G key binding, a wandering `glow_mite` (`/glow mite`) with a spawn egg, persistent harvest/mite data (`/glow data`), and a synced in-game config (`/glow config`).

The [Starloom](../examples/starloom) showcase (with a [Python twin](../examples/starloom-python)) is a small stargazer's workbench that uses the Stage 1–6 APIs together: shards and glass, a ticking loom and menu, a needle and circlet, a custom `star_glint` particle, a player-only chime, Starblessed, Controls-menu keys (J / K), a short status packet, a wandering `star_mite`, a thrown `star_bolt` (`/starloom mite` / `/starloom bolt`), persistent shard data (`/starloom data`), and a synced in-game config (`/starloom config`). Stage 6 adds Star Ore (original model, tint, ore veins and biome changes), lit and tinted item rendering, recipes of every kind, tags, loot and a chest injection, three advancements, the Star Edge and Star Ward enchantments (tools and armour are enchantable at the table, the anvil and with `/enchant` on every version), and the two twins calling each other through `Mods` and `interMod`. `/starloom tour` hands out one of everything. See the [Starloom README](../examples/starloom/README.md).


## Config files, the config screen and server sync
`ctx.config(spec)` loads `config/<modid>.toml` (creating it with every key, comment, range and default). `ConfigSpec` supports booleans, integers with min/max, and quoted strings. `spec.syncToClients()` marks the file as server-authoritative: after a player passes the Keystone handshake the server sends the live values, they apply in memory on the client (the client's file is not overwritten), and they are sent again whenever the server `set`s a value or the file is reloaded (including when the toml's mtime changes). Leaving the server restores the client's own file.

The Mods screen has a **Config** button for any mod that registered a spec. It edits every key type — On/Off for booleans, validated text fields for integers (range is enforced) and strings — with Reset, Done and Cancel. In singleplayer, or for a local unsynced file, Done writes the toml. On a dedicated server a synced config is read-only for ordinary players and operators submit changes with a `keystone:config_change` packet, which validates, saves on the server and re-syncs everyone. `/glow config` (and the other examples) open the same screen. `Features.Feature.CONFIG_SCREEN` and `CONFIG_SYNC` are always available on current adapters.

## Saved data
`World.data()`, `Player.data()` / `Entity.data()`, and `BlockEntity.data()` return a `PersistentData` store (`putInt` / `getInt`, `putString`, `putBoolean`, `remove`, `clear`). World data is saved per dimension as `data/keystone.dat` (use namespaced keys such as `glowberries:harvests`). Player and entity data is saved in that entity's NBT under `KeystoneData`. Writes on the server are flushed when the world or entity is saved, and survive a restart. The current dimension's world data and the local player's data are also synced to the client after the handshake and after changes, so client code can read them. Entity data other than the local player stays server-side. `Features.Feature.SAVED_DATA` is always available on current adapters.

The Glow Berries example increments harvest counts on the world and the player, stores mite tick counts on the mite, and exposes `/glow data` and `/glow config`. Starloom does the same for shards (`/starloom data`, `/starloom config`).

## Data, worldgen, enchantments, rendering and other mods (Stage 6)
Everything below works on 26.x, 1.21.1 and 1.20.1, and Keystone writes each version's own data format. Data registered in code goes into a generated pack (`.keystone/generated` in the game folder), which is loaded after the mod jars. On 1.21.1 and 26.x it has a known-pack identity, so worlds open without the "experimental settings" warning.

- **Recipes** (`dev.keystone.api.data.Recipes`): `shaped(id).pattern(...).key('P', "item or #tag").result(item, count).register()`, `shapeless(...)`, and `smelting`, `blasting`, `smoking`, `campfire` and `stonecutting` (each takes an ingredient, a result, XP and cooking ticks).
- **Tags** (`Tags.add(TagType.BLOCK, tag, values...)`, `Tags.contains(type, tag, entry)`): block, item, entity type, biome and enchantment tags. Values can be ids or `#tags`. Enchantment tags work the same on every version, including the vanilla ones such as `#minecraft:non_treasure` and `#minecraft:exclusive_set/armor`; 1.20.1 has no data-driven enchantments, so Keystone loads `data/<ns>/tags/enchantment/*.json` itself and computes the vanilla tags.
- **Loot** (`LootTables`): `blockDropsSelf`, `blockDrops(block, item, min, max)`, `entityDrops`, `register(table, LootTableDefinition)` with `LootPool`, and `inject(vanillaTable, pool)`, which adds a pool to an existing table (for example a chest).
- **Advancements** (`Advancements.register(id, AdvancementDefinition.builder()...)` with `hasItem`, `impossible` or `onJoin` criteria, a frame, an icon and text or translation keys), plus `grant`, `revoke` and `has` for a player.
- **Data files** (`DataFiles.add(path, json)`): any other data file, written as-is.
- **Worldgen** (`Worldgen`):
  - `ore(id, OreDefinition)`: a stone or deepslate target, vein size, veins per chunk and a height range.
  - `patch(id, PatchDefinition)`: a block scattered on a surface.
  - `feature(id, featureJson, placedJson, step, biomes)`.
  - `place(world, placedFeature, pos)` and `biomeAt(world, pos)`. `place` loads the chunks around `pos` first, so it also works at a position nobody is near.
- **Biome modifications** (`BiomeModifications`): `addFeature`, `removeFeature`, `addSpawn(biomes, entity, category, weight, min, max)` and `removeSpawn`.
  - `BiomeSelector` takes `all()`, `overworld()`, `nether()`, `end()`, `of("id or #tag", ...)` and `.excluding(...)`.
  - Changes apply when a server's levels are created.
- **Enchantments** (`Registries.enchantments().register(path, EnchantmentDefinition.builder()...)`):
  - Definition fields: target, max level, weight, costs, treasure, curse, `exclusiveWith`, `damageBonus`, `protection` and `onHit` hooks.
  - Helpers: `Enchantments.level`, `apply`, `all` and `book`.
  - Enchantments are data-driven on 1.21 and later and registered as classes on 1.20.1. The weight, costs, treasure/curse flags and `exclusiveWith` (ids or `#tags`) are honoured exactly on every version, including 1.20.1's enchanting table and loot.
  - The hooks run the same way on every version.
  - On 1.20.1 vanilla's Sweeping Edge is `minecraft:sweeping`; Keystone also accepts the newer id `minecraft:sweeping_edge` there, so mods can use one id everywhere.
- **Enchantable items** (automatic): every Keystone tool, armour piece and durable item is placed in the vanilla item tags that decide enchanting (`#minecraft:swords`, `#minecraft:enchantable/sword`, `.../sharp_weapon`, `.../mining`, `.../head_armor`, `.../durability`, and so on), so it works with the enchanting table, the anvil, `/enchant` and loot like its vanilla equivalent on 1.21.1 and 26.x; 1.20.1 uses its own enchantment categories. `Enchantments.canApply(stack, id)` asks the same question from code.
- **Rendering** (`dev.keystone.api.client.render.Rendering`, client only):
  - `blockEntity(block, renderer)`: draws extra items, blocks or text in the block's space after vanilla's renderer.
  - `entity(type, hook)`: draws after the entity.
  - `itemProperty(id, fn)`: a number that item models can switch on.
    - 26.x: the `keystone:property` range-dispatch model.
    - 1.21.1 and 1.20.1: an `overrides` predicate.
  - `itemTint`, `blockTint` (the block's item uses it too) and `blockLayer(block, RenderLayer.CUTOUT / CUTOUT_MIPPED / TRANSLUCENT)`.
  - Glass and plant blocks get a cutout layer by default.
- **Other mods** (`dev.keystone.api.Mods`):
  - Finding mods: `isLoaded(id)` and `isLoaded(id, versionRange)`, `get`, `all`.
  - Sharing an API: `provide(key, api)`, `api(key)`, `call(key, arg)` and `whenAvailable(key, callback)`.
  - Messages: `ctx.interMod().send(targetMod, method, payload)` and `onMessage(handler)`. Messages sent before the target is listening are queued.

The Glow Berries example uses all of these (`glow_ore`, `glow_jar` renderer, `glowing_edge`, `glowberries:api`), and Python Berries uses the same features from Python.

## Python mods
Python mods are implemented (phase 4). They use a Pythonic `keystone` package (`mod.items.register`, `@mod.on(...)`, `@mod.command`, `mod.channel`, `mod.config`) rather than the Java API directly. See [PYTHON_MODS.md](PYTHON_MODS.md) and [examples/pythonberries](../examples/pythonberries).

## Python runtime: GraalPy vs Jython
| | GraalPy | Jython |
|---|---|---|
| Python version | 3.11 (GraalPy 24.2.2, the version Keystone bundles; the running interpreter reports 3.11.7) | **2.7 only** (no Jython 3 release) |
| Speed | ~4x faster than CPython with the Graal JIT; ~4x *slower* than CPython without it (stock OpenJDK) | moderate |
| Java interop | good (polyglot API) | excellent |
| Size | large (~100 MB standalone; embedding artifacts are tens of MB) | ~40 MB standalone jar |
| Native C extensions | partial | none |
| JVM needed | 17+ for embedding | 8+ |
| Licence | UPL (Community) / GFTC (Oracle build) | PSF |
| Maintenance | active (Oracle, releases every quarter) | minimal |

**Choice: GraalPy Community (UPL).** Python 2.7 is a dealbreaker. Consequence: Python mods need a Java 17+ game (1.18+); see the open question in ROADMAP.md. Tradeoffs:
- Python is much slower than Java, especially on a stock JVM without the Graal JIT. Python is fine for event handlers, commands, items, recipes and GUI logic, but per-tick work on many entities and rendering code should be written in Java.
- We provide `@hot` warnings and a profiler overlay in development builds.
- Startup costs about 1–3 seconds for the first Python context; one shared context is used for all Python mods.
- Python mods are packaged as `.py` source (or bytecode) in a normal mod jar, so the format is the same (see MOD_FORMAT.md).

## Versioning and features
```java
if (ctx.features().has(Features.Feature.ITEM_COMPONENTS)) { ... } // 1.20.5+
// The required API range is declared in keystone.mod.json ("api": ">=0.1 <1.0")
```
