# Java API guide

> **Status.** This guide describes the API in [v0.1.0-alpha.2](https://github.com/Oscarletics/Keystone-Loader/releases/tag/v0.1.0-alpha.2), "The API Update" (20 December 2026), including **Stages 1–6 of the API update**.

This is a task-by-task guide to writing a Keystone mod in **Java**. It covers getting a project running, then every part of the stable API: events, blocks and block entities, items, recipes, loot, entities, world and chunks, commands, networking, config, saved data, client UI, rendering, worldgen, enchantments and talking to other mods. Every code sample uses classes and methods that exist in this release, and the samples were compiled against `keystone-api`.

Other pages:
- [API.md](API.md) is the short reference and lists the events table.
- [MOD_FORMAT.md](MOD_FORMAT.md) describes `keystone.mod.json` in full.
- [FIRST_MOD.md](FIRST_MOD.md) is the ten-minute walkthrough.
- [PYTHON_API_GUIDE.md](PYTHON_API_GUIDE.md) covers the same features in Python.
- The javadoc (`./gradlew javadocAll`, then `build/docs/javadoc-all/index.html`) lists every signature.

## Contents
1. [How the API works](#how-the-api-works)
2. [Getting started](#getting-started)
3. [The manifest: keystone.mod.json](#the-manifest-keystonemodjson)
4. [The dev.keystone.mod Gradle plugin and keystone-check](#the-devkeystonemod-gradle-plugin-and-keystone-check)
5. [Entrypoints and ModContext](#entrypoints-and-modcontext)
6. [Identifiers, text and logging](#identifiers-text-and-logging)
7. [Registering content](#registering-content)
8. [Events and interactions (Stage 1)](#events-and-interactions-stage-1)
9. [Blocks, block states and block entities (Stage 1)](#blocks-block-states-and-block-entities-stage-1)
10. [Menus, screens and HUD (Stage 2)](#menus-screens-and-hud-stage-2)
11. [Items, tools and armour (Stage 3)](#items-tools-and-armour-stage-3)
12. [Sounds, particles, mob effects and keys (Stage 3)](#sounds-particles-mob-effects-and-keys-stage-3)
13. [Entities (Stage 4)](#entities-stage-4)
14. [World, chunks and saved data (Stages 1 and 5)](#world-chunks-and-saved-data-stages-1-and-5)
15. [Commands](#commands)
16. [Networking](#networking)
17. [Config, the config screen and server sync (Stage 5)](#config-the-config-screen-and-server-sync-stage-5)
18. [Recipes, tags, loot and advancements (Stage 6)](#recipes-tags-loot-and-advancements-stage-6)
19. [World generation and biomes (Stage 6)](#world-generation-and-biomes-stage-6)
20. [Enchantments (Stage 6)](#enchantments-stage-6)
21. [Client rendering (Stage 6)](#client-rendering-stage-6)
22. [Working with other mods (Stage 6)](#working-with-other-mods-stage-6)
23. [Features and game versions](#features-and-game-versions)
24. [Resources: models, lang, overlays](#resources-models-lang-overlays)
25. [Cookbook: a small complete mod](#cookbook-a-small-complete-mod)
26. [Troubleshooting](#troubleshooting)

## How the API works

- **One jar, every supported version.** A mod that only calls `dev.keystone.api.*` runs unchanged on Minecraft 26.1–26.4.1, 1.21.1 and 1.20.1. No Minecraft class appears in any API signature. You work with Keystone's own types: `Identifier`, `BlockState`, `World`, `Player`, `ItemStack`, `Text` and so on.
- **Definitions, not subclasses.** You describe new content with a definition (`ItemDefinition`, `BlockDefinition`, `EntityDefinition`...) and register it. The adapter for the running game version builds the real object.
- **Java 8 bytecode.** Mods compile with `--release 8`, so the same class files load on Java 17, 21 and 25. You can still use lambdas.
- **Checked.** `keystone-check` scans your jar. It fails the build if code outside a declared `direct` module refers to Minecraft, Forge, NeoForge, Fabric or Mixin classes, or if any class targets a Java version newer than 8.

## Getting started

Requirements: **JDK 17 or newer** to run Gradle, and **JDK 25** for `runClient` / `runServer` (they run Minecraft 26.3). Gradle finds installed JDKs. If it can't, set `org.gradle.java.installations.paths=/path/to/jdk25` in `~/.gradle/gradle.properties`.

Keystone isn't on a public Maven repository yet, so publish it to your local Maven repository once:

```bash
git clone https://github.com/Oscarletics/Keystone-Loader && cd Keystone-Loader
git switch main                     # the API update (Stages 1-6) is released in v0.1.0-alpha.2
./gradlew publishToMavenLocal
```

Then copy the template:

```bash
cp -r templates/mod-template ~/mymod && cd ~/mymod
./gradlew build        # compiles, builds the jar and runs keystone-check
./gradlew runClient    # or: ./gradlew runServer -Pkeystone.acceptEula=true
```

### Project layout

```
mymod/
├── build.gradle                         plugins { id 'dev.keystone.mod' ... } and keystone { minecraft = '26.3' }
├── settings.gradle                      mavenLocal() first, so the plugin is found
├── gradlew, gradle/wrapper/             Gradle wrapper
└── src/main/
    ├── java/com/example/mymod/
    │   ├── MyMod.java                   "main" entrypoint (both sides)
    │   └── MyModClient.java             optional "client" entrypoint (game client only)
    ├── python/                          optional: Python sources in the same jar
    └── resources/
        ├── keystone.mod.json            the manifest
        └── assets/mymod/
            ├── lang/en_us.json          names shown in game
            ├── blockstates/<block>.json
            ├── models/block/<block>.json, models/item/<item>.json
            ├── items/<item>.json        item model definitions (used on 1.21.4+ / 26.x)
            ├── textures/item/, textures/block/, textures/entity/, textures/particle/
            ├── particles/<particle>.json
            ├── sounds.json
            └── icon.png                 optional mod icon
```

To rename the template mod, change `id` in `keystone.mod.json`, the `@Mod("...")` value, the `assets/<id>` folder and the package name. Ids are lowercase (`a-z`, `0-9`, `_`, `-`, `.`).

## The manifest: keystone.mod.json

A minimal Java manifest:

```json
{
  "schema": 1,
  "id": "mymod",
  "version": "0.1.0",
  "name": "My Mod",
  "description": "My first Keystone mod.",
  "authors": ["You"],
  "license": "LGPL-3.0-only",
  "api": ">=0.1 <1.0",
  "entrypoints": {
    "main": "com.example.mymod.MyMod",
    "client": "com.example.mymod.MyModClient"
  },
  "side": "both"
}
```

| Key | Required | Meaning |
|---|---|---|
| `schema` | yes | Manifest format version, currently `1` |
| `id` | yes | Mod id and namespace for everything you register |
| `version` | yes | Your mod's version |
| `api` | yes | Keystone API range the mod needs, e.g. `>=0.1 <1.0` |
| `entrypoints` | yes | `main` (both sides) and optionally `client` (game client only) |
| `name`, `description`, `authors`, `license`, `icon` | no | Shown in the Mods screen |
| `modules` | no | API modules you use (`core`, `events`, `blocks`, `items`, `gui`, `entities`, `networking`, `config`, `commands`, `sounds`, `particles`, `data`, `worldgen`, `enchant`, `effects`, `rendering`, ...) |
| `depends`, `optional`, `breaks` | no | Other mods and version ranges |
| `side` | no | `both`, `client` or `server` |
| `direct` | no | Optional version-specific code (Minecraft classes, Mixins); see [MOD_FORMAT.md](MOD_FORMAT.md) |

Version ranges accept `*`, an exact version, space-separated comparators (`>=1.20.1 <1.21`) and alternatives joined by `||`. The formal rules are in [keystone.mod.schema.json](keystone.mod.schema.json).

## The dev.keystone.mod Gradle plugin and keystone-check

The plugin applies the Java plugin and adds:

| Item | What it does |
|---|---|
| `keystone { minecraft = '26.3' }` | Game version for `runClient` / `runServer` (default 26.3; also `-Pkeystone.minecraft=`) |
| `keystone { version = ... }` | Keystone version to depend on (default: the plugin's own version) |
| `keystone { acceptEula = true }` | Accept the Minecraft EULA for `runServer` (or `-Pkeystone.acceptEula=true`) |
| `compileOnly dev.keystone:keystone-api` | The API is added for you; it is provided by the loader at runtime |
| Java release 8 | Classes compile to Java 8 bytecode |
| `keystoneCheck` | Runs `keystone-check` on the built jar; `check` and `build` depend on it |
| `runClient`, `runServer` | Start the game with Keystone and your mod from `run/client` or `run/server` |
| `src/main/python` | Packed into the jar under `python/` (for mixed Java/Python mods) |

A passing check prints:

```
> Task :keystoneCheck
build/libs/mymod-0.1.0.jar: OK, 0 warning(s)
```

You can also run the checker yourself on any jar from the Keystone repo: `java -jar keystone-checker/build/libs/keystone-checker-*.jar path/to/mod.jar`.

## Entrypoints and ModContext

The `main` entrypoint implements `ModInitializer`. Mark the class with `@Mod("<id>")`, using the same id as the manifest:

```java
package com.example.mymod;

import dev.keystone.api.Mod;
import dev.keystone.api.ModContext;
import dev.keystone.api.ModInitializer;

@Mod("mymod")
public final class MyMod implements ModInitializer {
    @Override
    public void init(ModContext ctx) {
        ctx.logger().info("My Mod loaded on Minecraft {}", ctx.features().gameVersion());
    }
}
```

The optional `client` entrypoint implements `ClientModInitializer`. It runs only in the game client, after `init`. Put screens, HUD overlays, key bindings and rendering hooks there:

```java
package com.example.mymod;

import dev.keystone.api.ClientModInitializer;
import dev.keystone.api.ModContext;

public final class MyModClient implements ClientModInitializer {
    @Override
    public void initClient(ModContext ctx) {
        ctx.logger().info("client side ready");
    }
}
```

`ModContext` gives you everything scoped to your mod:

| Method | Returns |
|---|---|
| `info()` | `ModInfo`: `id()`, `version()`, `name()` from the manifest |
| `logger()` | `Logger` with `info`, `warn`, `error`, `debug`; `{}` is replaced by the arguments |
| `events()` | The global `EventBus` |
| `commands()` | `Commands` registrar |
| `network()` | `Networking` for your mod's channels |
| `config(ConfigSpec)` | Loads `config/<modid>.toml` and returns a `ModConfig` |
| `side()` | `Side.CLIENT` (game client) or `Side.SERVER` (dedicated server) |
| `features()` | `Features`: `has(Feature)`, `gameVersion()`, `apiVersion()` |
| `id(path)` | `Identifier` in your namespace, e.g. `mymod:path` |
| `interMod()` | `Mods.InterMod` for messages to other mods |

Register all content, listeners and packets inside `init`. Registries close after loading.

## Identifiers, text and logging

```java
import dev.keystone.api.Identifier;

Identifier pie = Identifier.of("mymod", "ruby_pie");   // mymod:ruby_pie
Identifier stone = Identifier.parse("minecraft:stone");
Identifier apple = Identifier.parse("apple");            // bare path means minecraft:apple
String ns = pie.namespace();                              // "mymod"
```

`Text` builds chat and UI text. `color` takes a `Color`: `Color.WHITE`, `GOLD`, `RED`, `GREEN` or `Color.rgb(0x33AAFF)`.

```java
import dev.keystone.api.text.Color;
import dev.keystone.api.text.Text;

Text hello = Text.literal("Hello ").color(Color.GOLD).append(Text.literal("there").bold());
Text named = Text.translatable("item.mymod.ruby_pie");
```

## Registering content

`Registries` exposes one registry per content type. `register(path, definition)` puts the content in **your mod's namespace** and returns a `RegistryRef<T>`. The live object is created later, during the game's registration phase, so only call `ref.get()` from handlers, commands or ticks, not during `init`. `ref.id()` and `ref.isBound()` are always safe.

| Registry | Definition | Live type |
|---|---|---|
| `Registries.blocks()` | `BlockDefinition` | `Block` |
| `Registries.items()` | `ItemDefinition` | `Item` |
| `Registries.menus()` | `MenuDefinition` | `MenuType` |
| `Registries.sounds()` | `SoundDefinition` | `SoundEvent` |
| `Registries.effects()` | `MobEffectDefinition` | `MobEffect` |
| `Registries.particles()` | `ParticleDefinition` | `ParticleType` |
| `Registries.entities()` | `EntityDefinition` | `EntityType` |
| `Registries.enchantments()` | `EnchantmentDefinition` | `Enchantment` |

`registry.get(id)` looks up any content, including vanilla and other mods' content, and returns an `Optional`.

## Events and interactions (Stage 1)

Subscribe on `ctx.events()`. A listener is a lambda that receives the event object.

```java
import dev.keystone.api.event.PlayerEvents;
import dev.keystone.api.event.Priority;
import dev.keystone.api.text.Color;
import dev.keystone.api.text.Text;

ctx.events().on(PlayerEvents.BLOCK_BREAK, e -> {
    if (e.state().is(Identifier.parse("minecraft:sweet_berry_bush"))) {
        e.player().sendMessage(Text.literal("Berries!").color(Color.GOLD));
    }
});

// With a priority (HIGHEST runs first) and receiving events another listener already cancelled:
ctx.events().on(PlayerEvents.CHAT, Priority.HIGH, true, e -> ctx.logger().info("chat: {}", e.message()));
```

`on` returns a `Subscription`; call `unsubscribe()` to remove the listener. Mods can define their own events with `EventKey.of(id, type)` and deliver them with `events().post(key, event)`. `post` does not propagate a listener exception back to the poster: that listener is reported and skipped, and later listeners still run. `VirtualMachineError` and `ThreadDeath` still propagate.

| Event | Key | Cancellable | Event data |
|---|---|---|---|
| Server started | `LifecycleEvents.SERVER_STARTED` | no | none |
| Server tick | `LifecycleEvents.SERVER_TICK` | no | `tick()` |
| Client tick | `LifecycleEvents.CLIENT_TICK` | no | `tick()` |
| Player breaks a block | `PlayerEvents.BLOCK_BREAK` | yes | `player()`, `world()`, `pos()`, `state()` |
| Player joined | `PlayerEvents.JOIN` | no | `player()` |
| Player leaving | `PlayerEvents.LEAVE` | no | `player()` |
| Player uses an item | `PlayerEvents.USE_ITEM` | yes | `player()`, `world()`, `stack()`, `hand()` |
| Player right-clicks a block | `PlayerEvents.BLOCK_INTERACT` | yes | `player()`, `world()`, `pos()`, `state()`, `stack()`, `hand()`, `face()` |
| Player right-clicks an entity | `PlayerEvents.ENTITY_INTERACT` | yes | `player()`, `world()`, `target()`, `stack()`, `hand()` |
| Living entity takes damage | `PlayerEvents.DAMAGE` | yes | `entity()`, `source()`, `amount()`, `setAmount(float)` |
| Living entity dies | `PlayerEvents.DEATH` | no | `entity()`, `source()` |
| Player chat | `PlayerEvents.CHAT` | yes | `player()`, `message()`, `setMessage(String)` (experimental) |
| Player takes a crafted result | `PlayerEvents.CRAFT` | no | `player()`, `result()` |
| Chunk starts ticking / unloads | `WorldEvents.CHUNK_LOAD`, `CHUNK_UNLOAD` | no | `world()`, `chunkX()`, `chunkZ()` |
| Any entity added to a server world | `EntityEvents.SPAWN` | no | `world()`, `entity()` |
| Key pressed, repeated or released (client) | `KeyEvents.KEY` | yes | `key()`, `keyCode()`, `pressed()`, `released()`, `repeat()`, `shift()`, `ctrl()`, `alt()` |

Cancellable events implement `Cancellable` (`isCancelled()`, `setCancelled(boolean)`). Cancel to stop the vanilla action, for example to stop a block break or drop a chat message.

Example: halve fall damage and greet new players.

```java
ctx.events().on(PlayerEvents.DAMAGE, e -> {
    if (e.source().type().equals(Identifier.parse("minecraft:fall"))) e.setAmount(e.amount() / 2);
});
ctx.events().on(PlayerEvents.JOIN, e ->
    e.player().sendMessage(Text.literal("Welcome, " + e.player().name()).color(Color.GREEN)));
```

`DamageSource` gives `type()` (for example `minecraft:fall`) and `attacker()` (or `null`).

**Sneaking.** Vanilla doesn't call a block's use handler while the player sneaks and holds an item. Handle sneak-use on `BLOCK_INTERACT`, where `player().sneaking()` tells you the state.

## Blocks, block states and block entities (Stage 1)

```java
import dev.keystone.api.block.Block;
import dev.keystone.api.block.BlockDefinition;
import dev.keystone.api.registry.Registries;
import dev.keystone.api.registry.RegistryRef;

RegistryRef<Block> lamp = Registries.blocks().register("ruby_lamp",
    BlockDefinition.builder()
        .material(BlockDefinition.Material.GLASS)   // STONE, WOOD, GLASS, METAL, PLANT, SOIL
        .light(15)                                  // 0-15
        .strength(0.3f)                             // hardness; or strength(hardness, resistance)
        .withItem()                                 // also register mymod:ruby_lamp as an item
        .build());
```

Other builder options: `requiresTool()` (the right tool is needed for drops) and the properties, use handler and block entity described below.

### Block states

Add boolean or integer properties. The default state uses the first value (`false` or the minimum).

```java
import dev.keystone.api.block.BooleanProperty;
import dev.keystone.api.block.IntProperty;

BooleanProperty LIT = BooleanProperty.of("lit");
IntProperty CHARGES = IntProperty.of("charges", 0, 4);

RegistryRef<Block> jar = Registries.blocks().register("ruby_jar",
    BlockDefinition.builder().property(LIT).property(CHARGES).withItem().build());
```

List every combination in the blockstate file, for example `"lit=false,charges=0"`. On a `BlockState`:

| Method | Meaning |
|---|---|
| `block()` | The `Block`; `block().id()` is its id |
| `is(id)` | Whether this is that block |
| `isAir()` | Whether it is air |
| `has(property)` | Whether the block has the property |
| `get(property)` | The value (`Boolean` or `Integer`) |
| `with(property, value)` | A new state with the value changed (this state is unchanged) |

### Use handler

```java
import dev.keystone.api.world.Interaction;

Registries.blocks().register("ruby_switch",
    BlockDefinition.builder().property(LIT).withItem()
        .onUse((world, pos, state, player, hand, stack) -> {
            world.setBlock(pos, state.with(LIT, !state.get(LIT)));
            return Interaction.SUCCESS;   // PASS, SUCCESS, FAIL or CONSUME
        })
        .build());
```

The handler gets `(World world, BlockPos pos, BlockState state, Player player, Hand hand, ItemStack stack)`. Returning `Interaction.PASS` falls through to the default behaviour, for example opening the block entity's menu.

### Block entities

A block entity stores data for a placed block and can tick.

```java
import dev.keystone.api.block.BlockEntityDefinition;

RegistryRef<Block> counter = Registries.blocks().register("ruby_counter",
    BlockDefinition.builder().withItem()
        .blockEntity(BlockEntityDefinition.builder()
            .ticking(be -> {
                int t = be.data().getInt("ticks", 0) + 1;
                be.data().putInt("ticks", t);
            })
            .build())
        .build());
```

`BlockEntity` gives `typeId()`, `pos()`, `world()`, `data()` (a `PersistentData`) and `setChanged()` (marks it for saving). `world.getBlockEntity(pos)` returns the Keystone block entity at a position, or `null`. It only returns Keystone block entities.

## Menus, screens and HUD (Stage 2)

### Container menus

```java
import dev.keystone.api.gui.MenuDefinition;
import dev.keystone.api.gui.MenuHandler;
import dev.keystone.api.gui.MenuType;

RegistryRef<MenuType> jarMenu = Registries.menus().register("ruby_jar",
    MenuDefinition.builder()
        .slots(1)                 // 1-54 container slots
        .playerInventory()        // include the player's inventory (the default)
        .handler(MenuHandler.of(menu -> ctx.logger().info("opened"), menu -> {}))
        .build());

// Open it for a player, bound to a block position:
player.openMenu(jarMenu, Text.literal("Ruby Jar"), pos);
```

When the menu is bound to a position whose block has a Keystone block entity, the slots load from and save to that block entity's `PersistentData`. A `Menu` gives `containerSlots()`, `getContainerSlot(i)`, `setContainerSlot(i, stack)`, `player()`, `blockPos()` and `close()`. The client shows a texture-less container screen. `GUI_MENUS` is marked experimental because slot layout helpers may change.

### Simple screens

Register a screen factory in the **client** entrypoint, then ask a player's client to open it from the server:

```java
import dev.keystone.api.gui.Gui;
import dev.keystone.api.gui.SimpleScreen;

// client entrypoint
Gui.registerScreen(Identifier.of("mymod", "info"), title -> SimpleScreen.panel(title,
    Text.literal("Ruby lamps glow at level 15."),
    Text.literal("Click anywhere to close.")));

// anywhere on the server, e.g. in a command
player.openSimpleScreen(Identifier.of("mymod", "info"), Text.literal("My Mod"));
```

For a custom screen, implement `SimpleScreen`: `title()`, `render(ScreenContext)`, and optionally `init`, `mouseClicked` and `keyPressed`. `ScreenContext` offers `width()`, `height()`, `mouseX()`, `mouseY()`, `fill`, `text`, `centeredText` and `close()`. `Gui.openScreen(screen)` opens a screen directly on the client.

### HUD overlays

```java
Gui.hud(hud -> {
    hud.fill(4, 4, 90, 18, 0x80101018);                  // ARGB
    hud.text(8, 7, Text.literal("My Mod").color(Color.GOLD));
});
```

The overlay runs every client frame while a world is loaded, in scaled GUI coordinates. `HudContext` has `width()`, `height()`, `fill(x1, y1, x2, y2, argb)`, `text(x, y, text)` and `text(x, y, text, argb)`.

## Items, tools and armour (Stage 3)

```java
import dev.keystone.api.item.*;

RegistryRef<Item> pie = Registries.items().register("ruby_pie",
    ItemDefinition.builder().food(Food.of(8, 0.6f)).tab(CreativeTabs.FOOD).build());

RegistryRef<Item> gem = Registries.items().register("ruby",
    ItemDefinition.builder().maxStack(16).tab(CreativeTabs.MISC).build());

RegistryRef<Item> blade = Registries.items().register("ruby_blade",
    ItemDefinition.builder().tool(ToolType.SWORD, ToolTier.IRON).tab(CreativeTabs.COMBAT).build());

RegistryRef<Item> helm = Registries.items().register("ruby_helm",
    ItemDefinition.builder().armor(ArmorSlot.HEAD, ArmorMaterial.IRON).tab(CreativeTabs.COMBAT).build());
```

- `Food.of(nutrition, saturation)`; `alwaysEdible()` lets players eat it when full.
- Creative tabs: `CreativeTabs.BUILDING`, `FOOD`, `TOOLS`, `COMBAT`, `MISC`.
- `durability(n)` makes a damageable item. Tools, armour and durable items stack to 1.
- `ToolType`: `SWORD`, `PICKAXE`, `AXE`, `SHOVEL`, `HOE`. `ToolTier`: `WOOD`, `STONE`, `IRON`, `GOLD`, `DIAMOND`, `NETHERITE`, `COPPER`.
- `ArmorSlot`: `HEAD`, `CHEST`, `LEGS`, `FEET`. `ArmorMaterial`: `LEATHER`, `CHAIN`, `IRON`, `GOLD`, `DIAMOND`, `NETHERITE`, `TURTLE`, `COPPER`.
- `COPPER` falls back to iron on 1.20.1 and 1.21.1.
- An item can't be both a tool and armour.

`ItemStack`: `item()`, `count()`, `setCount(n)`, `isEmpty()`, `enchantmentLevel(id)` and `enchant(id, level)`. Create stacks with `item.stack(count)`. Give items with `player.give(stack)`.

## Sounds, particles, mob effects and keys (Stage 3)

```java
import dev.keystone.api.effect.MobEffect;
import dev.keystone.api.effect.MobEffectDefinition;
import dev.keystone.api.particle.ParticleDefinition;
import dev.keystone.api.particle.ParticleType;
import dev.keystone.api.particle.Particles;
import dev.keystone.api.sound.Sound;
import dev.keystone.api.sound.SoundDefinition;
import dev.keystone.api.sound.SoundEvent;

RegistryRef<SoundEvent> chime = Registries.sounds().register("chime", SoundDefinition.of());
RegistryRef<ParticleType> spark = Registries.particles().register("spark", ParticleDefinition.of());
RegistryRef<MobEffect> boost = Registries.effects().register("boost",
    MobEffectDefinition.builder().color(0x66FF88).beneficial(true)
        .onTick((entity, amplifier) -> { /* every tick while active */ })
        .build());
```

Sounds need `assets/<modid>/sounds.json`, and particles need `assets/<modid>/particles/<path>.json` plus textures in `assets/<modid>/textures/particle/`. A sound can point at a vanilla event:

```json
{
  "chime": {
    "subtitle": "subtitles.mymod.chime",
    "sounds": [{ "name": "minecraft:block.amethyst_block.chime", "type": "event" }]
  }
}
```

```json
{ "textures": ["mymod:spark"] }
```

Playing them:

```java
Sound.play(world, x, y, z, chime.get().id(), 1.0f, 1.0f);     // everyone nearby hears it
player.playSound(chime.get().id(), 1.0f, 1.0f);                // only this player
Sound.play(player, Identifier.parse("minecraft:entity.experience_orb.pickup"), 1.0f, 1.2f);
Particles.spawn(world, spark.get().id(), x, y, z, 12);
world.playSound(chime.get().id(), x, y, z, 1.0f, 1.0f);        // same as Sound.play
world.spawnParticles(spark.get().id(), x, y, z, 12);

player.addEffect(boost.get().id(), 200, 0);                    // 200 ticks, amplifier 0 = level I
boolean boosted = player.hasEffect(Identifier.parse("minecraft:speed"));
```

### Key bindings (client)

```java
import dev.keystone.api.client.KeyBinding;

KeyBinding.register(Identifier.of("mymod", "chime"), "G", "My Mod", () -> {
    // runs once per press on the client
});
```

The binding appears in the vanilla Controls screen, can be rebound and is saved in `options.txt`. Its name comes from the lang key `key.<namespace>.<path>`. For raw key events use `KeyEvents.KEY`, whose key names are best-effort (experimental `KEY_INPUT`).

## Entities (Stage 4)

```java
import dev.keystone.api.entity.*;

RegistryRef<EntityType> mite = Registries.entities().register("ruby_mite",
    EntityDefinition.mob()
        .size(0.4f, 0.4f)
        .attributes(EntityAttributes.builder().health(8).movementSpeed(0.28).followRange(16).build())
        .spawnEgg(0xE0304A, 0x4A0A14)                 // registers ruby_mite_spawn_egg
        .naturalSpawn(6, 1, 2, Identifier.parse("minecraft:plains"))
        .build());

RegistryRef<EntityType> bolt = Registries.entities().register("ruby_bolt",
    EntityDefinition.projectile()
        .size(0.25f, 0.25f)
        .projectileItem(Identifier.of("mymod", "ruby"))   // drawn as this flying item
        .build());
```

- Attributes: `health`, `movementSpeed`, `followRange`, `attackDamage`, `armor`.
- `category(...)` takes an `EntityCategory` (`CREATURE` by default for mobs).
- `naturalSpawn(weight, min, max)` adds the mob to every overworld biome of its category. Add biome ids to limit it.
- `fireImmune()` and `onTick(entity -> ...)` are also available.
- Without `model(...)`, mobs use the shared mite shape. Give your own box-and-pivot model like this:

```java
MobModel model = MobModel.builder().textureSize(64, 32)
    .box("body", 0, 16, 0, -3, 0, -3, 6, 8, 6, 0, 0)
    .box("leg", -2.5f, 19, -2.5f, -1, 0, -1, 2, 3, 2, 40, 0, MobModel.Swing.LEG_A)
    .build();
```

The texture goes in `assets/<modid>/textures/entity/<path>.png`. On 26.x, spawn eggs use `assets/<modid>/textures/item/<path>_spawn_egg.png`; on 1.20.1 and 1.21.1 they tint the vanilla template with the two colours.

### AI

`EntityAi.peaceful()` is the default: float, panic, stroll, look at the player, look around. Build your own:

```java
EntityAi ai = EntityAi.builder()
    .floatGoal(0).meleeAttack(1, 1.0).wander(2, 1.0).lookAround(3)
    .hurtByTarget(0).nearestPlayerTarget(1)
    .custom(5, EntityBehaviours.ticking(e -> {
        if (e.data().getInt("mymod:ticks", 0) % 40 == 0) e.push(0, 0.3, 0);
    }))
    .build();
```

Priorities work like vanilla's: lower runs first. `customTarget(priority, behaviour)` adds a target-selector goal. `EntityBehaviours.of(canStart, canContinue, start, stop, tick)` builds a behaviour with conditions.

### Spawning

```java
Entities.spawn(world, mite.get().id(), x, y, z);     // or world.spawnEntity(...)
Entities.shoot(player, bolt.get().id());             // from the eye along the look direction
Entities.shoot(player, bolt.get().id(), 2.0);        // custom speed
```

### Entity, living entity and player objects

| Type | Members |
|---|---|
| `Entity` | `uuid()`, `world()`, `x()`, `y()`, `z()`, `yaw()`, `pitch()`, `typeId()`, `push(x, y, z)`, `discard()`, `data()` |
| `LivingEntity` | extends `Entity`: `health()`, `maxHealth()`, `addEffect(id, ticks, amplifier)`, `hasEffect(id)` |
| `Player` | extends `LivingEntity`: `name()`, `sendMessage(Text)`, `give(ItemStack)`, `sneaking()`, `openMenu(...)`, `openSimpleScreen(...)`, `playSound(id, volume, pitch)` |

## World, chunks and saved data (Stages 1 and 5)

`World` is a loaded dimension. Call its methods on that world's thread.

| Method | Meaning |
|---|---|
| `dimension()` | e.g. `minecraft:overworld` |
| `isClient()` | true on the logical client |
| `getBlock(pos)`, `setBlock(pos, state)` | Read or change a block |
| `isLoaded(pos)` | Whether that chunk is loaded |
| `getBlockEntity(pos)` | Keystone block entity or `null` |
| `time()`, `minY()`, `maxY()` | Game time and build limits |
| `biomeAt(pos)` | Biome id at a position |
| `data()` | Per-dimension `PersistentData` |
| `playSound`, `spawnParticles`, `spawnEntity` | Shortcuts |

`BlockPos` is immutable: `new BlockPos(x, y, z)`, `x()`, `y()`, `z()`, `offset(dx, dy, dz)`, `offset(Direction)`. `Direction` has the six faces and `opposite()`.

`WorldEvents.CHUNK_LOAD` fires when a chunk starts ticking on the server, and `CHUNK_UNLOAD` when it unloads.

### Saved data

`World.data()`, `Player.data()`, `Entity.data()` and `BlockEntity.data()` return a `PersistentData`:

```java
import dev.keystone.api.block.PersistentData;

PersistentData world = player.world().data();
world.putInt("mymod:harvests", world.getInt("mymod:harvests", 0) + 1);
player.data().putString("mymod:title", "miner");
boolean seen = player.data().getBoolean("mymod:seen", false);
player.data().remove("mymod:seen");
```

- Methods: `putInt`/`getInt`, `putString`/`getString`, `putBoolean`/`getBoolean`, `contains`, `remove`, `clear`, and the key sets `intKeys()`, `stringKeys()`, `booleanKeys()`.
- World data is shared by every mod in the dimension, so use namespaced keys such as `mymod:harvests`.
- World data is saved in `data/keystone.dat`. Entity and player data is saved in the entity's NBT.
- The current dimension's world data and the local player's data are synced to the client. Other entities' data stays on the server.

## Commands

```java
ctx.commands().register("ruby", (source, args) -> {
    if (source.player() == null) { source.reply(Text.literal("Players only")); return 0; }
    if (args.length > 0 && "give".equals(args[0])) {
        if (!source.hasPermission(2)) { source.reply(Text.literal("Operators only").color(Color.RED)); return 0; }
        source.player().give(pie.get().stack(1));
        return 1;
    }
    source.reply(Text.literal("Usage: /ruby give"));
    return 1;
});
```

A command gets the raw arguments after its name as a `String[]`. `CommandSource` has `player()` (null for the console or command blocks), `reply(Text)` and `hasPermission(level)` (levels 0–4). Return 1 on success and 0 on failure.

## Networking

Each packet type gets its own channel, `<modid>:<name>`. Register every packet in `init` on **both sides**, because the same jar runs on client and server.

```java
import dev.keystone.api.network.Networking;
import dev.keystone.api.network.PacketCodec;

public final class Ping {
    public final String message;
    public Ping(String message) { this.message = message; }
    public static final PacketCodec<Ping> CODEC =
        PacketCodec.of((p, buf) -> buf.writeString(p.message), buf -> new Ping(buf.readString()));
}

// in init, on both sides
Networking net = ctx.network();
net.register("ping", Ping.class, Networking.Direction.TO_SERVER, Ping.CODEC, (ping, player) -> {
    ctx.logger().info("ping from {}: {}", player.name(), ping.message);
});

// client -> server
net.sendToServer(new Ping("hello"));
// server -> one player
net.sendTo(player, new Ping("hello"));
```

The handler receives the packet and the other side's player: the sender on the server, the local player on the client. `PacketBuffer` supports `writeInt`/`readInt`, `writeLong`/`readLong`, `writeDouble`/`readDouble`, `writeString`/`readString` and `writeBoolean`/`readBoolean`. Handlers run on the receiving side's game thread.

## Config, the config screen and server sync (Stage 5)

```java
import dev.keystone.api.config.ConfigScreens;
import dev.keystone.api.config.ConfigSpec;
import dev.keystone.api.config.ModConfig;

static final ConfigSpec SPEC = new ConfigSpec();
static final ConfigSpec.Key<Integer> PIES = SPEC.integer("pies", 2, 1, 64, "Pies given by /ruby");
static final ConfigSpec.Key<Boolean> GREET = SPEC.bool("greet", true, "Greet players on join");
static final ConfigSpec.Key<String> NAME = SPEC.string("name", "Ruby", "Name shown in chat");

// in init
SPEC.syncToClients();                 // optional: server values are sent to clients
ModConfig config = ctx.config(SPEC);  // loads or creates config/mymod.toml
int pies = config.get(PIES);
config.set(PIES, 4);                  // saved to disk (and synced if syncToClients)
config.onChange(() -> ctx.logger().info("config changed"));
```

- The file is created with every key, its comment, range and default.
- The Mods screen shows a **Config** button for mods that registered a spec. `ConfigScreens.open(player, "mymod")` opens the same screen from code, for example from a command.
- With `syncToClients()`, the server's values apply on connected clients without overwriting their files, and are sent again when the server changes or reloads them. On a dedicated server, ordinary players see a synced config read-only; operators can change it.

## Recipes, tags, loot and advancements (Stage 6)

Data registered in code goes into a generated pack (`.keystone/generated` in the game folder). Keystone writes each game version's own format, so you don't need per-version JSON. Call these during `init`.

### Recipes

```java
import dev.keystone.api.data.Recipes;

Recipes.shaped(ctx.id("ruby_lamp")).pattern("RRR", "RGR", "RRR")
    .key('R', "mymod:ruby").key('G', "minecraft:glowstone_dust")
    .result("mymod:ruby_lamp", 1).register();
Recipes.shapeless(ctx.id("ruby")).ingredient("mymod:ruby_block").result("mymod:ruby", 9).register();
Recipes.smelting(ctx.id("ruby_from_ore"), "mymod:ruby_ore", "mymod:ruby", 0.7f, 200);
Recipes.blasting(ctx.id("ruby_from_ore_blast"), "mymod:ruby_ore", "mymod:ruby", 0.7f, 100);
Recipes.smoking(ctx.id("cooked"), "mymod:raw", "mymod:cooked", 0.35f, 100);
Recipes.campfire(ctx.id("cooked_campfire"), "mymod:raw", "mymod:cooked", 0.35f, 600);
Recipes.stonecutting(ctx.id("ruby_cut"), "mymod:ruby_block", "mymod:ruby_lamp", 2);
```

Ingredients are item ids or item tags (`#minecraft:planks`). Crafting recipes need `.register()`; cooking and stonecutting recipes register themselves.

### Tags

```java
import dev.keystone.api.data.TagType;
import dev.keystone.api.data.Tags;

Tags.add(TagType.BLOCK, Identifier.parse("minecraft:mineable/pickaxe"), "mymod:ruby_ore");
Tags.add(TagType.ITEM, ctx.id("rubies"), "mymod:ruby", "#minecraft:gems");   // your own tag
// later, once a world is running:
boolean pickaxe = Tags.contains(TagType.BLOCK, Identifier.parse("minecraft:mineable/pickaxe"), ctx.id("ruby_ore"));
```

`TagType` is `BLOCK`, `ITEM`, `ENTITY_TYPE`, `BIOME` or `ENCHANTMENT`. Several additions to one tag merge, and vanilla entries are kept.

### Loot

```java
import dev.keystone.api.data.LootPool;
import dev.keystone.api.data.LootTableDefinition;
import dev.keystone.api.data.LootTables;

LootTables.blockDropsSelf(ctx.id("ruby_lamp"));
LootTables.blockDrops(ctx.id("ruby_ore"), "mymod:ruby", 1, 3);
LootTables.entityDrops(ctx.id("ruby_mite"), "mymod:ruby", 0, 1);
LootTables.inject(Identifier.parse("minecraft:chests/simple_dungeon"),
    LootPool.rolls(1).item("mymod:ruby", 2, 1, 3).chance(0.5f));
LootTables.register(ctx.id("chests/ruby_chest"), LootTableDefinition.of(LootTableDefinition.Kind.CHEST)
    .pool(LootPool.rolls(3).item("mymod:ruby", 1, 1, 4).item("minecraft:iron_ingot")));
```

Blocks don't get a loot table automatically, so give each block one (`blockDropsSelf` or `blockDrops`), as the examples do.

### Advancements

```java
import dev.keystone.api.data.AdvancementDefinition;
import dev.keystone.api.data.Advancements;

Advancements.register(ctx.id("root"), AdvancementDefinition.builder()
    .icon("mymod:ruby").title("My Mod").description("Find a ruby")
    .background("minecraft:block/stone").hasItem("ruby", "mymod:ruby").build());
Advancements.register(ctx.id("first_ruby"), AdvancementDefinition.builder()
    .parent("mymod:root").icon("mymod:ruby_lamp").title("Lit Up").description("Craft a ruby lamp")
    .frame(AdvancementDefinition.Frame.GOAL).impossible("granted_by_code").rewardExperience(10).build());

Advancements.grant(player, ctx.id("first_ruby"));
boolean done = Advancements.has(player, ctx.id("first_ruby"));
Advancements.revoke(player, ctx.id("first_ruby"));
```

Criteria are `hasItem(name, item or #tag)`, `impossible(name)` (only granted from code) and `onJoin(name)`. Other builder options: `titleKey`/`descriptionKey` (lang keys), `frame` (`TASK`, `GOAL`, `CHALLENGE`), `toast`, `announce`, `hidden`, `rewardRecipe` and `rewardLoot`. An advancement without a parent starts a new tab.

### Other data files

`DataFiles.add("data/mymod/damage_type/zap.json", json)` adds any other data file as-is. The JSON must match the running version's format. Prefer static files under `data/` in the jar.

## World generation and biomes (Stage 6)

```java
import dev.keystone.api.entity.EntityCategory;
import dev.keystone.api.worldgen.*;

Worldgen.ore(ctx.id("ruby_ore"), OreDefinition.builder()
    .block("mymod:ruby_ore").deepslateBlock("mymod:deepslate_ruby_ore")
    .veinSize(6).veinsPerChunk(8).height(-32, 64).triangle()
    .biomes(BiomeSelector.overworld().excluding("#minecraft:is_ocean"))
    .build());

Worldgen.patch(ctx.id("ruby_flowers"), PatchDefinition.builder()
    .block("minecraft:poppy").onlyOn("minecraft:grass_block").tries(16).spread(7, 3).rarity(4)
    .biomes(BiomeSelector.of("minecraft:plains", "minecraft:forest")).build());

BiomeModifications.addSpawn(BiomeSelector.of("#minecraft:is_forest"), ctx.id("ruby_mite"),
    EntityCategory.CREATURE, 8, 2, 4);
BiomeModifications.removeSpawn(BiomeSelector.all(), Identifier.parse("minecraft:bat"));
BiomeModifications.addFeature(BiomeSelector.of("minecraft:plains"), GenerationStep.VEGETAL_DECORATION,
    ctx.id("ruby_flowers"));

// at runtime, on the server
boolean placed = Worldgen.place(world, ctx.id("ruby_ore"), pos);
Identifier biome = Worldgen.biomeAt(world, pos);
```

- `OreDefinition.Target`: `STONE` (default), `DEEPSLATE`, `NETHERRACK`, `END_STONE`.
- `BiomeSelector`: `all()`, `overworld()`, `nether()`, `end()`, `of(ids or #tags...)`, each with `.excluding(...)`.
- `GenerationStep` follows vanilla's order: `RAW_GENERATION`, `LAKES`, `LOCAL_MODIFICATIONS`, `UNDERGROUND_STRUCTURES`, `SURFACE_STRUCTURES`, `STRONGHOLDS`, `UNDERGROUND_ORES`, `UNDERGROUND_DECORATION`, `FLUID_SPRINGS`, `VEGETAL_DECORATION`, `TOP_LAYER_MODIFICATION`.
- `Worldgen.feature(id, featureJson, placedJson, step, biomes)` adds a raw configured and placed feature for anything the helpers don't cover. The JSON must match the running version.
- `Worldgen.place` loads the chunks around the position first.
- Biome changes apply when a server's levels are created. New worlds show generated ores; existing chunks don't change.

## Enchantments (Stage 6)

```java
import dev.keystone.api.enchantment.EnchantmentDefinition;
import dev.keystone.api.enchantment.EnchantmentTarget;
import dev.keystone.api.enchantment.Enchantments;

Registries.enchantments().register("ruby_edge", EnchantmentDefinition.builder()
    .target(EnchantmentTarget.WEAPON).maxLevel(3).weight(5).cost(10, 8, 40, 8)
    .exclusiveWith("#minecraft:exclusive_set/damage")
    .damageBonus((level, target) -> 1.5f * level)
    .onHit((attacker, target, level) -> target.addEffect(Identifier.parse("minecraft:glowing"), 60 * level, 0))
    .build());

Registries.enchantments().register("ruby_ward", EnchantmentDefinition.builder()
    .target(EnchantmentTarget.HEAD).maxLevel(2).protection((level, source) -> 0.1f * level).build());
```

- Targets: `WEAPON`, `MINING`, `ARMOR`, `HEAD`, `CHEST`, `LEGS`, `FEET`, `BOW`, `CROSSBOW`, `TRIDENT`, `FISHING_ROD`, `DURABILITY`.
- Other options: `anvilCost`, `treasure()`, `curse()`, `tradeable(boolean)`, `discoverable(boolean)`.
- The display name comes from the lang key `enchantment.<modid>.<path>`.
- Helpers: `Enchantments.level(stack, id)`, `canApply(stack, id)`, `apply(stack, id, level)`, `all(stack)` (a map of ids to levels) and `book(id, level)`.
- Keystone tools, armour and durable items are added to the vanilla enchantable item tags automatically, so they work at the enchanting table, the anvil and with `/enchant`.
- On 1.20.1, vanilla Sweeping Edge is `minecraft:sweeping`; Keystone also accepts `minecraft:sweeping_edge` there.

## Client rendering (Stage 6)

Register rendering hooks in the **client** entrypoint.

```java
import dev.keystone.api.client.render.RenderLayer;
import dev.keystone.api.client.render.Rendering;

// Extra drawing after a block entity: a spinning ruby above the block
Rendering.blockEntity(ctx.id("ruby_counter"), (be, r) -> {
    float spin = ((r.gameTime() % 120) + r.partialTick()) * 3f;
    r.push().translate(0.5, 1.25, 0.5).rotateY(spin).item(Identifier.of("mymod", "ruby")).pop();
    r.push().translate(0.5, 1.7, 0.5).text("Counter", 0xFFFF5555).pop();
});

// Extra drawing after an entity (origin at its feet)
Rendering.entity(ctx.id("ruby_mite"), (e, r) -> r.push().translate(0, 0.85, 0).text("Ruby Mite", 0xFFFF5555).pop());

// A number that item models switch on (0 or 1 here)
Rendering.itemProperty(ctx.id("charged"), (stack, holder) -> stack.enchantmentLevel(ctx.id("ruby_edge")) > 0 ? 1f : 0f);

Rendering.itemTint(ctx.id("ruby_helm"), (stack, layer) -> 0xE0304A);
Rendering.blockTint(ctx.id("ruby_ore"), (state, pos) -> 0xFF8090);   // pos is null when drawn as an item
Rendering.blockLayer(ctx.id("ruby_lamp"), RenderLayer.CUTOUT);
```

`RenderContext` methods can be chained: `push`, `pop`, `translate(x, y, z)`, `scale(x, y, z)`, `rotateX/Y/Z(degrees)`, `item(stack or id)`, `block(id)`, `text(string, argb)`. It also has `partialTick()` and `gameTime()`. Coordinates are in blocks. `RenderLayer` is `SOLID`, `CUTOUT`, `CUTOUT_MIPPED` or `TRANSLUCENT`.

Item properties use model overrides on 1.20.1 and 1.21.1, and the `keystone:property` range-dispatch model on 26.x:

```json
{
  "model": {
    "type": "minecraft:range_dispatch",
    "property": "keystone:property",
    "id": "mymod:charged",
    "entries": [{ "threshold": 0.5, "model": { "type": "minecraft:model", "model": "mymod:item/ruby_blade_lit" } }],
    "fallback": { "type": "minecraft:model", "model": "mymod:item/ruby_blade" }
  }
}
```

On 1.20.1 and 1.21.1, put an `overrides` entry with `"predicate": { "mymod:charged": 1 }` in `models/item/ruby_blade.json` (use a version overlay folder if needed).

## Working with other mods (Stage 6)

```java
import dev.keystone.api.Mods;

if (Mods.isLoaded("othermod")) ctx.logger().info("othermod {} is here", Mods.get("othermod").get().version());
if (Mods.isLoaded("othermod", ">=2.0")) { /* version-checked */ }

// Publish an API object; other mods fetch it without depending on your jar
Mods.provide("mymod:api", new MyApi());

// In another mod, whatever the load order:
Mods.whenAvailable("mymod:api", api -> ((MyApi) api).hello());
Object answer = Mods.call("othermod:api", "hello");     // calls a published function

// Messages
ctx.interMod().onMessage(m -> ctx.logger().info("{} sent {}: {}", m.sender(), m.method(), m.payload()));
ctx.interMod().send("othermod", "hello", "from mymod");  // queued until the target listens
```

`Mods.all()` lists every loaded mod (Keystone Java and Python mods, and converted Fabric/NeoForge mods). `Mods.api(key)` returns an `Optional`. `Mods.provideFunction(key, fn)` publishes a function. This works across Java and Python mods.

## Features and game versions

Check capabilities instead of the game version:

```java
import dev.keystone.api.Features;

if (ctx.features().has(Features.Feature.ITEM_COMPONENTS)) { /* 1.20.5+ */ }
ctx.logger().info("game {} api {}", ctx.features().gameVersion(), ctx.features().apiVersion());
```

Every supported version currently provides the Stage 1–6 features: `BLOCK_ENTITIES`, `GUI_MENUS`, `HUD`, `EQUIPMENT`, `SOUNDS`, `PARTICLES`, `MOB_EFFECTS`, `KEY_INPUT`, `ENTITIES`, `SAVED_DATA`, `CONFIG_SCREEN`, `CONFIG_SYNC`, `DATA_GENERATION`, `WORLDGEN`, `ENCHANTMENTS`, `RENDERING` and `INTER_MOD`. `GUI_MENUS`, `PARTICLES` (custom types), `MOB_EFFECTS` and `KEY_INPUT` are marked experimental in the javadoc.

## Resources: models, lang, overlays

Keystone doesn't generate models or names. Add them like a resource pack:

- Blocks: `assets/<id>/blockstates/<block>.json`, `assets/<id>/models/block/<block>.json`, `assets/<id>/textures/block/<block>.png`.
- Items: `assets/<id>/models/item/<item>.json`, `assets/<id>/textures/item/<item>.png`, and on 26.x `assets/<id>/items/<item>.json`.
- Names: `assets/<id>/lang/en_us.json` with keys such as `item.<id>.<path>`, `block.<id>.<path>`, `entity.<id>.<path>`, `effect.<id>.<path>`, `enchantment.<id>.<path>`, `key.<id>.<path>`.

When a data format differs between versions, put the version-specific file in an overlay folder: `mc1_21_1/` for 1.21.1 and `mc1_20_1/` for 1.20.1 (which uses plural folders such as `recipes/` and `loot_tables/`). Stage 6 data registered in code doesn't need overlays. See [MOD_FORMAT.md](MOD_FORMAT.md).

## Cookbook: a small complete mod

A ruby lamp that counts right-clicks in its block entity, gives the player a ruby on sneak-use, and has a `/ruby` command. Save it as `src/main/java/com/example/mymod/MyMod.java`.

```java
package com.example.mymod;

import dev.keystone.api.Identifier;
import dev.keystone.api.Mod;
import dev.keystone.api.ModContext;
import dev.keystone.api.ModInitializer;
import dev.keystone.api.block.Block;
import dev.keystone.api.block.BlockDefinition;
import dev.keystone.api.block.BlockEntity;
import dev.keystone.api.block.BlockEntityDefinition;
import dev.keystone.api.config.ConfigSpec;
import dev.keystone.api.config.ModConfig;
import dev.keystone.api.data.LootTables;
import dev.keystone.api.data.Recipes;
import dev.keystone.api.event.PlayerEvents;
import dev.keystone.api.item.CreativeTabs;
import dev.keystone.api.item.Item;
import dev.keystone.api.item.ItemDefinition;
import dev.keystone.api.registry.Registries;
import dev.keystone.api.registry.RegistryRef;
import dev.keystone.api.text.Color;
import dev.keystone.api.text.Text;
import dev.keystone.api.world.Interaction;

@Mod("mymod")
public final class MyMod implements ModInitializer {
    private static final ConfigSpec SPEC = new ConfigSpec();
    private static final ConfigSpec.Key<Integer> RUBIES = SPEC.integer("rubies_per_click", 1, 0, 16, "Rubies per sneak-use");

    static RegistryRef<Item> ruby;
    static RegistryRef<Block> lamp;

    @Override
    public void init(ModContext ctx) {
        ModConfig config = ctx.config(SPEC);

        ruby = Registries.items().register("ruby", ItemDefinition.builder().tab(CreativeTabs.MISC).build());
        lamp = Registries.blocks().register("ruby_lamp", BlockDefinition.builder()
                .material(BlockDefinition.Material.GLASS).light(15).strength(0.3f).withItem()
                .blockEntity(BlockEntityDefinition.builder().build())
                .onUse((world, pos, state, player, hand, stack) -> {
                    BlockEntity be = world.getBlockEntity(pos);
                    if (be == null) return Interaction.PASS;
                    int clicks = be.data().getInt("clicks", 0) + 1;
                    be.data().putInt("clicks", clicks);
                    be.setChanged();
                    player.sendMessage(Text.literal("Clicks: " + clicks).color(Color.GOLD));
                    return Interaction.SUCCESS;
                })
                .build());

        LootTables.blockDropsSelf(ctx.id("ruby_lamp"));
        Recipes.shaped(ctx.id("ruby_lamp")).pattern(" R ", "RGR", " R ")
                .key('R', "mymod:ruby").key('G', "minecraft:glowstone")
                .result("mymod:ruby_lamp").register();

        ctx.events().on(PlayerEvents.BLOCK_INTERACT, e -> {
            if (e.player().sneaking() && e.state().is(lamp.get().id())) {
                e.player().give(ruby.get().stack(config.get(RUBIES)));
                e.setCancelled(true);
            }
        });

        ctx.commands().register("ruby", (source, args) -> {
            if (source.player() == null) { source.reply(Text.literal("Players only")); return 0; }
            source.player().give(ruby.get().stack(1));
            return 1;
        });

        ctx.logger().info("My Mod ready on {}", ctx.features().gameVersion());
    }
}
```

The examples in the repo go further: [Glow Berries](../examples/glowberries) and the [Starloom](../examples/starloom/README.md) showcase, which uses Stages 1–6 together.

## Troubleshooting

| Symptom | What to check |
|---|---|
| `Plugin [id: 'dev.keystone.mod' ...] was not found` | Run `./gradlew publishToMavenLocal` in the Keystone repo (on `main`), and keep `mavenLocal()` first in `settings.gradle` |
| `keystone-check` fails with a Minecraft class | Move version-specific code into a `direct` module, or use the stable API instead |
| `IllegalStateException` from `ref.get()` during `init` | The content isn't bound yet; call `get()` later, in handlers or commands |
| A block is invisible or purple-black | Missing blockstate, model or texture in `assets/<id>/` |
| A block drops nothing | Add a loot table (`LootTables.blockDropsSelf`) |
| Client-only code runs on a server | Put screens, HUD, key bindings and rendering in the `client` entrypoint |
| Packets aren't received | Register the packet in `init` on both sides, with the same name and direction |
