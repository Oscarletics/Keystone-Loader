# Python API guide

> **Status.** This guide describes the API in [v0.1.0-alpha.2](https://github.com/Oscarletics/Keystone-Loader/releases/tag/v0.1.0-alpha.2), "The API Update" (20 December 2026), including **Stages 1–6 of the API update**.

This is a task-by-task guide to writing a Keystone mod in **Python 3.11**, with no Java needed. It covers setup, then the whole `keystone` package: events, blocks and block entities, items, recipes, loot, entities, world and chunks, commands, networking, config, saved data, client UI, rendering, worldgen, enchantments, other mods, and calling the Java API from Python. Every sample uses names that exist in `keystone-python/src/main/resources/keystone_py/keystone/__init__.py` in this release, and the samples were checked with Python's compiler.

Other pages:
- [PYTHON_MODS.md](PYTHON_MODS.md) covers the GraalPy runtime, its download, startup cost and limits.
- [JAVA_API_GUIDE.md](JAVA_API_GUIDE.md) covers the same features in Java.
- [MOD_FORMAT.md](MOD_FORMAT.md) describes `keystone.mod.json`.

## Contents
1. [How Python mods work](#how-python-mods-work)
2. [Getting started and project layout](#getting-started-and-project-layout)
3. [The manifest and entrypoints](#the-manifest-and-entrypoints)
4. [The dev.keystone.mod plugin and keystone-check](#the-devkeystonemod-plugin-and-keystone-check)
5. [The Mod object](#the-mod-object)
6. [Text and colours](#text-and-colours)
7. [Events and interactions (Stage 1)](#events-and-interactions-stage-1)
8. [Blocks, block states and block entities (Stage 1)](#blocks-block-states-and-block-entities-stage-1)
9. [Menus, screens and HUD (Stage 2)](#menus-screens-and-hud-stage-2)
10. [Items, tools and armour (Stage 3)](#items-tools-and-armour-stage-3)
11. [Sounds, particles, effects and key bindings (Stage 3)](#sounds-particles-effects-and-key-bindings-stage-3)
12. [Entities (Stage 4)](#entities-stage-4)
13. [Game objects: Player, Entity, World, BlockState, Data](#game-objects-player-entity-world-blockstate-data)
14. [Saved data (Stage 5)](#saved-data-stage-5)
15. [Commands](#commands)
16. [Networking](#networking)
17. [Config (Stage 5)](#config-stage-5)
18. [Recipes, tags, loot and advancements (Stage 6)](#recipes-tags-loot-and-advancements-stage-6)
19. [World generation and biomes (Stage 6)](#world-generation-and-biomes-stage-6)
20. [Enchantments (Stage 6)](#enchantments-stage-6)
21. [Client rendering (Stage 6)](#client-rendering-stage-6)
22. [Working with other mods (Stage 6)](#working-with-other-mods-stage-6)
23. [Calling the Java API from Python](#calling-the-java-api-from-python)
24. [Errors](#errors)
25. [GraalPy specifics and limits](#graalpy-specifics-and-limits)
26. [Cookbook: a small complete mod](#cookbook-a-small-complete-mod)
27. [Java to Python quick map](#java-to-python-quick-map)

## How Python mods work

- Python mods run on **GraalPy 24.2.2 Community** (Python 3.11) inside the game's JVM. They work on Minecraft 26.1–26.4.1, 1.21.1 and 1.20.1.
- A Python mod is a normal Keystone jar. Its sources live under `python/` in the jar, and the **same jar runs on every supported version**.
- `import keystone as ks` gives a Pythonic layer over the same stable Java API that Java mods use. Java and Python mods can use each other's content, APIs and messages.
- The first Python mod in an install makes Keystone download GraalPy (about 198 MB, verified with SHA-256) once. See [PYTHON_MODS.md](PYTHON_MODS.md).

## Getting started and project layout

```bash
git clone https://github.com/Oscarletics/Keystone-Loader && cd Keystone-Loader
git switch main                     # the API update (Stages 1-6) is released in v0.1.0-alpha.2
./gradlew publishToMavenLocal       # once

cp -r templates/python-mod-template ~/mymod && cd ~/mymod
./gradlew build                                  # packs src/main/python and runs keystone-check
./gradlew runServer -Pkeystone.acceptEula=true   # or ./gradlew runClient
```

You need **JDK 17+** for Gradle and **JDK 25** for `runClient` / `runServer`, which run 26.3.

```
mymod/
├── build.gradle
├── settings.gradle
└── src/main/
    ├── python/mymod/
    │   ├── __init__.py
    │   ├── main.py                 def init(mod): ...   ("main" entrypoint)
    │   └── client.py               def init(mod): ...   (optional "client" entrypoint)
    └── resources/
        ├── keystone.mod.json       "main": "py:mymod.main:init"
        └── assets/mymod/...        textures, models, lang, sounds, particles (same as Java mods)
```

The Gradle plugin copies `src/main/python/` to `python/` in the jar and skips `__pycache__` and `.pyc` files. Use relative imports (`from . import main`) between your modules.

## The manifest and entrypoints

```json
{
  "schema": 1,
  "id": "mymod",
  "version": "0.1.0",
  "name": "My Mod",
  "description": "My first Keystone mod, written in Python.",
  "authors": ["You"],
  "license": "LGPL-3.0-only",
  "api": ">=0.1 <1.0",
  "entrypoints": {
    "main": "py:mymod.main:init",
    "client": "py:mymod.client:init"
  },
  "side": "both",
  "depends": { "minecraft": ">=1.18" }
}
```

- A Python entrypoint is `py:<package.module>:<function>`. The module must be `python/<package>/<module>.py` (or `__init__.py`) in the jar.
- The function receives a `keystone.Mod`. `main` runs on both sides; `client` runs only in the game client, after `main`.
- A jar may mix Java and Python entrypoints, for example a Java `main` with a Python `client`.
- `depends: { "minecraft": ">=1.18" }` records that Python needs a Java 17+ game.

## The dev.keystone.mod plugin and keystone-check

The template's `build.gradle` is the same as for Java mods:

```groovy
plugins {
    id 'dev.keystone.mod' version '0.1.0-SNAPSHOT'
}
keystone {
    minecraft = '26.3'     // version used by runClient / runServer
}
java { toolchain { languageVersion = JavaLanguageVersion.of(17) } }
```

`keystone-check` runs as part of `build`. For Python mods it checks the manifest, reports a missing Python module for a `py:` entrypoint, and checks that any Java classes in the jar only use the stable API. A pass looks like `build/libs/mymod-0.1.0.jar: OK, 0 warning(s)`.

## The Mod object

```python
import keystone as ks

def init(mod: ks.Mod):
    mod.log.info("ready on %s (side=%s, client=%s)", mod.game_version, mod.side, mod.is_client)
    print(mod.id, mod.name, mod.version, mod.ident("ruby"))   # mymod ... mymod:ruby
```

| Member | What it is |
|---|---|
| `mod.id`, `mod.name`, `mod.version` | From the manifest |
| `mod.game_version` | Running Minecraft version |
| `mod.side`, `mod.is_client` | `'client'` (game client) or `'server'` (dedicated server) |
| `mod.log` | `info`, `warn`, `error`, `debug`; uses `%` formatting |
| `mod.ident(path)` | `"<modid>:<path>"` |
| `mod.items`, `mod.blocks`, `mod.menus`, `mod.sounds`, `mod.effects`, `mod.particles`, `mod.entities` | Registration (also `ks.item`, `ks.block`, `ks.menus`, ...) |
| `mod.recipes`, `mod.tags`, `mod.loot`, `mod.advancements` | Data (Stage 6) |
| `mod.worldgen`, `mod.biomes` | World generation (Stage 6) |
| `mod.enchantments` | Enchantments (Stage 6) |
| `mod.render` | Client rendering hooks (Stage 6) |
| `mod.inter_mod` | Messages to other mods (Stage 6) |
| `mod.on`, `mod.command`, `mod.config`, `mod.open_config`, `mod.channel` | Events, commands, config, packets |
| `mod.screen`, `mod.hud`, `mod.keybind` | Client UI and keys |
| `mod.data_file(path, json)` | Raw data-pack file |
| `mod.java` | The Java `ModContext`, for anything the Python layer doesn't wrap |

Registration returns a reference (`ItemRef`, `BlockRef`, `MenuRef`, `SoundRef`, `EffectRef`, `ParticleRef`, `EntityRef`, `EnchantmentRef`). Each has `.id` (a string such as `"mymod:ruby"`). Items and blocks also have `.stack(count)`, blocks have `.default_state()`, and most have `.java`. Use the reference only after loading, in handlers and commands, not to build stacks while `init` runs.

## Text and colours

```python
t = ks.Text("Hello", ks.Color.GOLD)
u = ks.Text("item.mymod.ruby", translate=True)
b = ks.Text("Bold", bold=True)
c = ks.Text("Custom", ks.Color.rgb(0x33AAFF))
```

Most methods that show text accept a plain string, a string with a colour argument, or a `Text`. `Color` has `WHITE`, `GOLD`, `RED`, `GREEN`, `AQUA`, `YELLOW`, `GRAY` and `rgb(value)`.

## Events and interactions (Stage 1)

```python
@mod.on(ks.events.BLOCK_BREAK)
def on_break(e):
    if e.state.is_("minecraft:sweet_berry_bush"):
        e.player.send("Berries!", ks.Color.GOLD)
        # e.cancel() would stop the break

@mod.on(ks.events.CHAT, priority="high", receive_cancelled=True)
def on_chat(e):
    mod.log.info("%s said %s", e.player.name, e.message)
```

`priority` is `"highest"`, `"high"`, `"normal"` (default), `"low"` or `"lowest"`; highest runs first. A listener that throws is reported and skipped. The exception is not propagated to the code that posted the event, and later listeners still run.

| Event | Cancellable | Attributes |
|---|---|---|
| `events.SERVER_STARTED` | no | none |
| `events.SERVER_TICK`, `events.CLIENT_TICK` | no | `tick` |
| `events.BLOCK_BREAK` | yes | `player`, `world`, `pos` (x, y, z tuple), `state` |
| `events.PLAYER_JOIN`, `events.PLAYER_LEAVE` | no | `player` |
| `events.USE_ITEM` | yes | `player`, `world`, `stack` (Java `ItemStack`), `hand` |
| `events.BLOCK_INTERACT` | yes | `player`, `world`, `pos`, `state`, `stack`, `hand` |
| `events.ENTITY_INTERACT` | yes | `player`, `world`, `target` (`Entity`), `stack`, `hand` |
| `events.DAMAGE` | yes | `entity`, `source` (Java `DamageSource`), `amount`, `set_amount(v)` |
| `events.DEATH` | no | `entity`, `source` |
| `events.CHAT` | yes | `player`, `message`, `set_message(v)` (experimental) |
| `events.CRAFT` | no | `player`, `result` (Java `ItemStack`) |
| `events.CHUNK_LOAD`, `events.CHUNK_UNLOAD` | no | `world`, `chunk_x`, `chunk_z` |
| `events.ENTITY_SPAWN` | no | `world`, `entity` |
| `events.KEY` (client) | no wrapper cancel | `key`, `key_code`, `pressed`, `released`, `repeat`, `shift`, `ctrl`, `alt` |

Cancellable events have `cancelled` and `cancel()`. Note that `BlockBreakEvent` also exposes `health` and `max_health`, which are the breaking **player's** health.

`stack` on use and interact events is the Java `ItemStack`, so read the item id with `str(e.stack.item().id())`.

**Sneaking.** Vanilla doesn't call a block's `on_use` while the player sneaks and holds an item, so handle sneak-use in `BLOCK_INTERACT` with `e.player.sneaking`.

## Blocks, block states and block entities (Stage 1)

```python
lamp = mod.blocks.register("ruby_lamp", material=ks.materials.GLASS, light=15, strength=0.3)
ore = mod.blocks.register("ruby_ore", material=ks.materials.STONE, strength=(3.0, 3.0), requires_tool=True)
hidden = mod.blocks.register("marker", item=False)     # no block item
```

- `material`: `ks.materials.STONE`, `WOOD`, `GLASS`, `METAL`, `PLANT`, `SOIL`.
- `strength` is a number, or `(hardness, resistance)`.
- `item=True` (default) also registers the block item.
- `properties`, `on_use` and `block_entity` are below.

### Properties and states

```python
LIT = ks.BooleanProperty.of("lit")
CHARGES = ks.IntProperty.of("charges", 0, 4)

def use_jar(world, pos, state, player, hand, stack):
    world.set_state(pos, state.with_(LIT, not state.get(LIT)))
    return ks.Interaction.SUCCESS

jar = mod.blocks.register("ruby_jar", properties=[LIT, CHARGES], on_use=use_jar)
```

`on_use(world, pos, state, player, hand, stack)` gets a `World`, an `(x, y, z)` tuple, a `BlockState`, a `Player`, the Java `Hand` and the Java `ItemStack`. Return `ks.Interaction.PASS`, `SUCCESS`, `FAIL` or `CONSUME`. Returning `None` counts as `SUCCESS`.

`BlockState`: `id` (string), `is_air`, `is_(block_id)`, `has(prop)`, `get(prop)`, `with_(prop, value)`.

### Block entities

```python
def tick_jar(be):
    # be is the Java BlockEntity
    be.data().putInt("ticks", be.data().getInt("ticks", 0) + 1)

jar2 = mod.blocks.register("ruby_counter", block_entity=ks.BlockEntityDef(ticking=tick_jar))
```

The tick callback and `world.block_entity_at(x, y, z)` hand you the **Java** `BlockEntity` (`typeId()`, `pos()`, `world()`, `data()`, `setChanged()`), so call Java-style methods on it. `world.block_entity_at` returns `None` if there is no Keystone block entity.

## Menus, screens and HUD (Stage 2)

```python
jar_menu = mod.menus.register("ruby_jar", slots=1)    # player_inventory=True, on_open=fn, on_close=fn

def use_open(world, pos, state, player, hand, stack):
    player.open_menu(jar_menu, "Ruby Jar", pos)       # bound to the block, so slots persist in its block entity
    return ks.Interaction.SUCCESS
```

When a menu is bound to a block with a Keystone block entity, its slots load from and save to that block entity's data.

Simple screens and the HUD belong in `client.py`:

```python
import keystone as ks

def init(mod: ks.Mod):
    @mod.screen("info")
    def info(title):
        return ks.panel_screen(title, "Ruby lamps glow at level 15.", "Click anywhere to close.")

    @mod.hud
    def hud(ctx):
        ctx.fill(4, 4, 90, 18, 0x80101018)
        ctx.text(8, 7, "My Mod", ks.Color.GOLD)
```

From the server, `player.open_screen("mymod:info", "My Mod")` opens the screen for that player. `panel_screen` makes a centred text panel that closes on click. The HUD `ctx` has `width`, `height`, `fill(x1, y1, x2, y2, argb)` and `text(x, y, message, color=None)`. `mod.hud` works as a decorator or as `mod.hud(fn)`.

## Items, tools and armour (Stage 3)

```python
pie = mod.items.register("ruby_pie", food=ks.Food(8, 0.6), tab=ks.tabs.FOOD)
gem = mod.items.register("ruby", max_stack=16, tab=ks.tabs.MISC)
blade = mod.items.register("ruby_blade", tool="sword", tier="iron")
helm = mod.items.register("ruby_helm", armor="head", material="iron")
```

- `ks.Food(nutrition, saturation, always_edible=False)`. Food goes in the food tab unless you set `tab`.
- `tab`: `ks.tabs.BUILDING`, `FOOD`, `TOOLS`, `COMBAT`, `MISC`.
- `tool`: `"sword"`, `"pickaxe"`, `"axe"`, `"shovel"`, `"hoe"`. `tier`: `"wood"`, `"stone"`, `"iron"` (default), `"gold"`, `"diamond"`, `"netherite"`, `"copper"`.
- `armor`: `"head"`, `"chest"`, `"legs"`, `"feet"` (or `"helmet"`, `"chestplate"`, `"leggings"`, `"boots"`). `material`: `"leather"`, `"chain"`, `"iron"` (default), `"gold"`, `"diamond"`, `"netherite"`, `"turtle"`, `"copper"`.
- Swords and armour go in the combat tab, other tools in the tools tab, unless you set `tab`.
- `copper` falls back to iron on 1.20.1 and 1.21.1.
- `ks.item.get("minecraft:apple")` returns the Java `Item`, or `None`.

## Sounds, particles, effects and key bindings (Stage 3)

```python
chime = mod.sounds.register("chime")          # assets/mymod/sounds.json
spark = mod.particles.register("spark")       # assets/mymod/particles/spark.json + textures/particle/
boost = mod.effects.register("boost", color=0x66FF88, beneficial=True,
                             on_tick=lambda entity, amp: None)

ks.Sound.play(player, chime.id)                          # only this player hears it
ks.Sound.play(world, "minecraft:block.amethyst_block.chime", 1.0, 1.0, x, y, z)
player.play_sound(chime.id, 1.0, 1.0)
ks.Particles.spawn(world, spark.id, x, y, z, 12)
world.spawn_particles("minecraft:happy_villager", x, y, z)

player.add_effect(boost.id, 200, 0)                      # 200 ticks, amplifier 0 = level I
player.has_effect("minecraft:speed")
```

Key bindings go in the client entrypoint. They appear in the vanilla Controls screen, can be rebound and are saved:

```python
@mod.keybind("chime", key="G")
def on_chime():
    mod.log.info("G pressed")
```

The name comes from the lang key `key.<modid>.<path>`.

## Entities (Stage 4)

```python
def hop(e):
    ticks = e.data.get_int("mymod:ai_ticks") + 1
    e.data.put_int("mymod:ai_ticks", ticks)
    if ticks % 40 == 0:
        e.push(0, 0.3, 0)

mite = mod.entities.register(
    "ruby_mite", width=0.4, height=0.4, health=8, movement_speed=0.28, follow_range=16,
    spawn_egg=(0xE0304A, 0x4A0A14),
    natural_spawn=(6, 1, 2, "minecraft:plains", "minecraft:forest"),
    model=ks.MobModel.builder().textureSize(64, 32)
        .box("body", 0, 16, 0, -3, 0, -3, 6, 8, 6, 0, 0)
        .box("leg", -2.5, 19, -2.5, -1, 0, -1, 2, 3, 2, 40, 0, ks.MobModel.Swing.LEG_A)
        .build(),
    ai=ks.Ai.builder().floatGoal(0).panic(1, 1.25).wander(2, 1.0).lookAtPlayer(3, 8.0).lookAround(4)
        .custom(5, ks.Behaviours.ticking(hop)).build(),
)

bolt = mod.entities.register("ruby_bolt", kind="projectile", width=0.25, height=0.25,
                             projectile_item="mymod:ruby")
```

- Attributes: `health`, `movement_speed`, `follow_range`, `attack_damage`, `armor`. `category=` takes `"creature"`, `"monster"` and the other `EntityCategory` names.
- `ai` defaults to `"peaceful"`; pass `None` for no AI or a built `ks.Ai`. `ks.Ai.builder()` returns the Java builder: `floatGoal`, `panic`, `wander`, `lookAtPlayer`, `lookAround`, `meleeAttack`, `hurtByTarget`, `nearestPlayerTarget`, `custom`, `customTarget`, `build`. `ks.Behaviours.of(can_start=, can_continue=, start=, stop=, tick=)` builds a conditional behaviour.
- `natural_spawn` is `(weight, min, max)` or `(weight, min, max, biome, ...)`. No biomes means every overworld biome of the category.
- `fire_immune=True` and `on_tick=fn` are also available.
- The mob texture goes in `assets/<modid>/textures/entity/<path>.png`. Without `model`, the shared mite shape is used.
- `ks.MobModel.builder()` is the Java builder; `ks.MobModel.mite()` is the default shape.

Spawning:

```python
ks.Entities.spawn(world, mite.id, x, y, z)      # or world.spawn_entity(...)
ks.Entities.shoot(player, bolt.id)             # along the look direction; speed=1.5 by default
```

## Game objects: Player, Entity, World, BlockState, Data

| Wrapper | Members |
|---|---|
| `Player` | `name`, `uuid`, `x`, `y`, `z`, `pos`, `world`, `health`, `max_health`, `data`, `sneaking`, `send(message, color=None)`, `give(what, count=1)`, `open_menu(menu, title, pos=None)`, `open_screen(id, title)`, `play_sound(id, volume=1.0, pitch=1.0)`, `add_effect(id, ticks, amplifier=0)`, `has_effect(id)` |
| `Entity` | `uuid`, `x`, `y`, `z`, `yaw`, `pitch`, `type_id`, `world`, `health` (living only, else `None`), `data`, `push(x, y, z)`, `discard()`, `add_effect(...)`, `has_effect(id)` |
| `World` | `dimension`, `is_client`, `time`, `data`, `block_at(x, y, z)`, `set_block(x, y, z, block_id or BlockRef)`, `set_state(pos, state)`, `block_entity_at(x, y, z)`, `play_sound(...)`, `spawn_particles(...)`, `spawn_entity(...)` |
| `BlockState` | `id`, `is_air`, `is_(id)`, `has`, `get`, `with_` |
| `Data` | `get_int`, `put_int`, `get_str`, `put_str`, `get_bool`, `put_bool`, `contains`, `remove`, `clear` |
| `CommandSource` | `player` (or `None`), `reply(message, color=None)`, `has_permission(level)` |

`player.give` accepts an `ItemRef`, a `"namespace:item"` string or a Java `ItemStack`. Every wrapper has `.java` for the underlying Java object.

## Saved data (Stage 5)

```python
w = player.world.data
w.put_int("mymod:harvests", w.get_int("mymod:harvests") + 1)
player.data.put_str("mymod:title", "miner")
if not player.data.get_bool("mymod:seen"):
    player.data.put_bool("mymod:seen", True)
```

World data is shared per dimension and saved in `data/keystone.dat`, so use namespaced keys. Player and entity data is saved in the entity's NBT. World data and the local player's data are synced to the client. Getters take an optional default (`0`, `""`, `False`).

## Commands

```python
@mod.command("ruby")
def ruby(source, args):
    if source.player is None:
        source.reply("Players only")
        return 0
    if args and args[0] == "give":
        if not source.has_permission(2):
            source.reply("Operators only", ks.Color.RED)
            return 0
        source.player.give(gem)
        return 1
    source.reply("Usage: /ruby give")
    return 1
```

`args` is a list of strings. Returning `None` counts as 1. If the command raises, the error is logged with a traceback and the source gets a red message.

## Networking

Python channels carry any JSON-compatible value (dicts, lists, strings, numbers, booleans). Declare each channel in the `main` entrypoint, which runs on both sides, and keep it at module level so `client.py` can reach it.

```python
# main.py
import keystone as ks

status = None


def init(mod: ks.Mod):
    global status
    status = mod.channel("status", to="client")    # server -> client

    @mod.command("ruby")
    def ruby(source, args):
        if source.player:
            status.send(source.player, {"rubies": 2, "msg": "here you go"})
        return 1
```

Attach the receiver on the side that receives, with the `@channel.receiver` decorator:

```python
# client.py
import keystone as ks
from . import main


def init(mod: ks.Mod):
    @main.status.receiver
    def got_status(data, player):
        player.send("server says %s" % data["msg"], ks.Color.GOLD)
```

A channel with `to="server"` goes the other way: the client calls `channel.send_to_server(data)`, and the server's receiver gets `(data, sender_player)`. [examples/starloom-python](../examples/starloom-python) uses this pattern.

## Config (Stage 5)

```python
cfg = mod.config(
    rubies=ks.Int(2, 1, 64, "Rubies given by /ruby"),
    greet=ks.Bool(True, "Greet players on join"),
    greeting=ks.Str("Welcome", "Greeting text"),
    sync_to_clients=True,
)

n = cfg.rubies            # or cfg["rubies"]
cfg.greet = False         # saved to config/mymod.toml
mod.open_config(player)   # opens the in-game config screen
```

The file is `config/<modid>.toml`. `ks.Int(default, min, max, comment)` sets a range. With `sync_to_clients=True`, the server's values apply on connected clients. The Mods screen also has a **Config** button for mods with a config.

## Recipes, tags, loot and advancements (Stage 6)

Data registered in code is written by Keystone in each version's own format. Paths without a namespace use your mod id.

### Recipes

```python
mod.recipes.shaped("ruby_lamp", [" R ", "RGR", " R "], {"R": "mymod:ruby", "G": "minecraft:glowstone"}, "mymod:ruby_lamp")
mod.recipes.shapeless("ruby", ["mymod:ruby_block"], "mymod:ruby", count=9)
mod.recipes.smelting("ruby_from_ore", "mymod:ruby_ore", "mymod:ruby", xp=0.7, ticks=200)
mod.recipes.blasting("ruby_from_ore_blast", "mymod:ruby_ore", "mymod:ruby", xp=0.7)
mod.recipes.smoking("cooked", "mymod:raw", "mymod:cooked")
mod.recipes.campfire("cooked_campfire", "mymod:raw", "mymod:cooked")
mod.recipes.stonecutting("ruby_cut", "mymod:ruby_block", "mymod:ruby_lamp", count=2)
```

Ingredients can be ids, `"#"` tags, `ItemRef`s or `BlockRef`s.

### Tags

```python
mod.tags.add("block", "minecraft:mineable/pickaxe", "mymod:ruby_ore")
mod.tags.add("item", "rubies", "mymod:ruby", "#minecraft:gems")
if ks.Tags.contains("item", "mymod:rubies", "mymod:ruby"):
    mod.log.info("ruby is a ruby")
```

Kinds: `"item"`, `"block"`, `"entity_type"`, `"biome"`, `"enchantment"`. Check tags once a world is running.

### Loot

```python
mod.loot.block_drops_self("mymod:ruby_lamp")
mod.loot.block_drops("mymod:ruby_ore", "mymod:ruby", 1, 3)
mod.loot.entity_drops(mite, "mymod:ruby", 0, 1)
mod.loot.inject("minecraft:chests/simple_dungeon", ks.LootPool(rolls=1).item("mymod:ruby", weight=2, min=1, max=3).chance(0.5))
mod.loot.register("chests/ruby_chest", "chest", ks.LootPool(3).item("mymod:ruby", 1, 1, 4).survives_explosion())
```

`LootPool` also has `killed_by_player()`. Table kinds are `"block"`, `"entity"`, `"chest"` and `"generic"`.

### Advancements

```python
mod.advancements.register("root", icon="mymod:ruby", title="My Mod", description="Find a ruby",
                          background="minecraft:block/stone", toast=False, announce=False,
                          criteria={"ruby": ks.has_item("mymod:ruby")})
mod.advancements.register("first_ruby", icon="mymod:ruby_lamp", parent="root", title="Lit Up",
                          description="Craft a ruby lamp", frame="goal",
                          criteria={"granted_by_code": ks.IMPOSSIBLE}, reward_xp=10)

ks.Advancements.grant(player, "mymod:first_ruby")
ks.Advancements.has(player, "mymod:first_ruby")
ks.Advancements.revoke(player, "mymod:first_ruby")
```

Criteria: `ks.has_item(id or "#tag")`, `ks.IMPOSSIBLE` (granted only from code) and `ks.ON_JOIN`. Other options: `title_key`, `description_key`, `frame` (`"task"`, `"goal"`, `"challenge"`), `hidden`, `reward_recipes`, `reward_loot`. Without `parent`, the advancement starts a new tab.

### Other data files

`mod.data_file("data/mymod/damage_type/zap.json", {...})` writes any other data file. A dict is converted to JSON; the content must match the running version's format.

## World generation and biomes (Stage 6)

```python
mod.worldgen.ore("ruby_ore", "mymod:ruby_ore", deepslate="mymod:deepslate_ruby_ore",
                 vein_size=6, veins_per_chunk=8, height=(-32, 64), triangle=True,
                 biomes=ks.biomes.overworld().excluding("#minecraft:is_ocean"))
mod.worldgen.patch("ruby_flowers", "minecraft:poppy", only_on="minecraft:grass_block",
                   tries=16, spread=(7, 3), rarity=4, biomes=ks.biomes.of("minecraft:plains"))

mod.biomes.add_spawn(ks.biomes.of("#minecraft:is_forest"), "mymod:ruby_mite", "creature", 8, 2, 4)
mod.biomes.remove_spawn(ks.biomes.all(), "minecraft:bat")
mod.biomes.add_feature("minecraft:plains", "vegetal_decoration", "mymod:ruby_flowers")
mod.biomes.remove_feature("minecraft:meadow", "minecraft:ore_gravel")

ks.Worldgen.place(world, "mymod:ruby_ore", (x, y, z))
biome = ks.Worldgen.biome_at(world, (x, y, z))
```

- `target` for ores: `"stone"` (default), `"deepslate"`, `"netherrack"`, `"end_stone"`.
- Selectors: `ks.biomes.all()`, `overworld()`, `nether()`, `end()`, `of(*ids_or_tags)`, each with `.excluding(...)`. A plain string or list also works where a selector is expected.
- Steps: `"raw_generation"`, `"lakes"`, `"local_modifications"`, `"underground_structures"`, `"surface_structures"`, `"strongholds"`, `"underground_ores"`, `"underground_decoration"`, `"fluid_springs"`, `"vegetal_decoration"` (default for raw features), `"top_layer_modification"`.
- `mod.worldgen.feature(path, feature_json, placed_json, step=..., biomes=...)` adds raw feature JSON (string or dict).
- Generated ores appear in newly generated chunks.

## Enchantments (Stage 6)

```python
def edge_hit(attacker, target, level):
    target.add_effect("minecraft:glowing", 60 * level, 0)

edge = mod.enchantments.register("ruby_edge", target="weapon", max_level=3, weight=5, cost=(10, 8, 40, 8),
                                 exclusive_with=("#minecraft:exclusive_set/damage",),
                                 damage_bonus=lambda level, target: 1.5 * level, on_hit=edge_hit)
ward = mod.enchantments.register("ruby_ward", target="head", max_level=2,
                                 protection=lambda level, source: 0.1 * level)

blade_stack = blade.stack(1)
if ks.Enchantments.can_apply(blade_stack, edge):
    ks.Enchantments.apply(blade_stack, edge, 2)
lvl = ks.Enchantments.level(blade_stack, "mymod:ruby_edge")
every = ks.Enchantments.all(blade_stack)          # {"mymod:ruby_edge": 2, ...}
book = ks.Enchantments.book(ward, 1)
```

- `target`: `weapon`, `mining`, `armor`, `head`, `chest`, `legs`, `feet`, `bow`, `crossbow`, `trident`, `fishing_rod`, `durability`.
- Other options: `anvil_cost`, `treasure`, `curse`, `tradeable`, `discoverable`.
- The name comes from `enchantment.<modid>.<path>` in the lang file.
- Keystone tools, armour and durable items are enchantable like their vanilla equivalents.

## Client rendering (Stage 6)

Register rendering hooks in `client.py`.

```python
import keystone as ks
from . import main

def init(mod: ks.Mod):
    @mod.render.block_entity("mymod:ruby_counter")
    def draw_counter(be, ctx):
        spin = (ctx.game_time % 120 + ctx.partial_tick) * 3
        ctx.push().translate(0.5, 1.25, 0.5).rotate_y(spin).item("mymod:ruby").pop()
        ctx.push().translate(0.5, 1.7, 0.5).text("Counter", 0xFFFF5555).pop()

    @mod.render.entity("mymod:ruby_mite")
    def draw_mite(entity, ctx):
        ctx.push().translate(0, 0.85, 0).text("Ruby Mite", 0xFFFF5555).pop()

    @mod.render.item_property("charged")
    def charged(stack, holder):
        return 1.0 if ks.Enchantments.level(stack, "mymod:ruby_edge") > 0 else 0.0

    @mod.render.item_tint("mymod:ruby_helm")
    def helm_tint(stack, layer):
        return 0xE0304A

    @mod.render.block_tint("mymod:ruby_ore")
    def ore_tint(state, pos):
        return 0xFF8090 if pos is None else 0xFF7080

    mod.render.block_layer("mymod:ruby_lamp", "cutout")
```

- The block entity renderer gets a `BlockEntityView` (`type_id`, `pos`, `data`).
- `RenderContext` methods return the context for chaining: `push`, `pop`, `translate`, `scale(x, y=None, z=None)`, `rotate_x/y/z(degrees)`, `item(id, ItemRef or stack)`, `block(id)`, `text(message, argb)`. It also has `partial_tick` and `game_time`.
- `block_tint` receives a `BlockState` and `pos` as an `(x, y, z)` tuple, or `None` when drawn as an item.
- `block_layer`: `"solid"`, `"cutout"`, `"cutout_mipped"`, `"translucent"`.
- Item properties switch models: a `range_dispatch` on `"keystone:property"` in `assets/<id>/items/<item>.json` on 26.x, and `overrides` in the item model on 1.20.1 and 1.21.1. See the [Java guide](JAVA_API_GUIDE.md#client-rendering-stage-6) for the JSON.

## Working with other mods (Stage 6)

```python
if ks.mods.is_loaded("othermod"):
    mod.log.info("othermod %s", ks.mods.version("othermod"))
print(ks.mods.all())                                  # ids of every loaded mod

ks.mods.provide("mymod:api", lambda name: "mymod greets " + str(name))   # a function
ks.mods.provide("mymod:data", {"version": 1})                            # or any object

@ks.mods.when_available("othermod:api")
def got_api(api):
    mod.log.info("answer: %s", ks.mods.call("othermod:api", "hello"))

@mod.inter_mod.on_message
def got_message(msg):
    mod.log.info("%s sent %s: %s", msg.sender, msg.method, msg.payload)
    if msg.method == "hello":
        mod.inter_mod.send(msg.sender, "welcome", "glad you are here")

if ks.mods.is_loaded("othermod"):
    mod.inter_mod.send("othermod", "hello", "from mymod")   # queued until the target listens
```

A Python function published with `provide` becomes a Java function, so Java mods can call it with `Mods.call`.

## Calling the Java API from Python

Anything the Python layer doesn't wrap is reachable through GraalPy's Java interop:

```python
import java

Identifier = java.type("dev.keystone.api.Identifier")
Tags = java.type("dev.keystone.api.data.Tags")

stone = Identifier.parse("minecraft:stone")
side = mod.java.side()                 # the Java ModContext
features = mod.java.features()
```

- Every wrapper has `.java`, for example `player.java`, `world.java` or `e.state.java`.
- Java methods keep their Java names (`camelCase`), and Java `Optional`s need `isPresent()` / `get()`.
- Python callbacks passed to Java functional interfaces work, but keep them short.

## Errors

- If `init` raises, the game shows the Keystone error screen with the exception and its location, for example `mymod failed to initialize: PythonError: NameError: ... (at mymod/main.py:7)`. The full traceback is in `logs/latest.log`.
- Errors in event handlers, packet receivers, commands, rendering hooks and enchantment hooks are caught and logged with the mod id and traceback, so they don't crash the game.
- A failing command also replies in red.

## GraalPy specifics and limits

- **Python 3.11** syntax and standard library. Use only pure-Python modules bundled in your jar. Native extensions (numpy and similar) and pip packages aren't supported.
- All Python mods share **one** GraalPy context, and each mod's sources are extracted to `~/.keystone/cache/python/mods/<id>-<hash>`.
- Python mods have **full access** to the JVM, like Java mods. There is no sandbox, so players should only install mods they trust.
- GraalPy runs in **interpreter mode** on stock JDKs, because the Graal JIT needs GraalVM. That's fine for event handlers, commands and GUI logic. Keep per-tick work over many entities and rendering code light, or write it in Java.
- Starting the context costs a few seconds once per launch (about 3 s measured; see [PYTHON_MODS.md](PYTHON_MODS.md)).
- Python's `int` is unbounded, but ARGB colours such as `0x80101018` are converted to signed Java ints for you by the wrappers.
- Java `with` is a Python keyword, so block states use `with_`; likewise `is_` avoids `is`.

## Cookbook: a small complete mod

`src/main/python/mymod/main.py`:

```python
import keystone as ks

gem = lamp = None


def init(mod: ks.Mod):
    global gem, lamp
    cfg = mod.config(rubies_per_click=ks.Int(1, 0, 16, "Rubies per sneak-use"))

    gem = mod.items.register("ruby", tab=ks.tabs.MISC)

    def use_lamp(world, pos, state, player, hand, stack):
        be = world.block_entity_at(*pos)
        if be is None:
            return ks.Interaction.PASS
        clicks = be.data().getInt("clicks", 0) + 1
        be.data().putInt("clicks", clicks)
        be.setChanged()
        player.send("Clicks: %d" % clicks, ks.Color.GOLD)
        return ks.Interaction.SUCCESS

    lamp = mod.blocks.register("ruby_lamp", material=ks.materials.GLASS, light=15, strength=0.3,
                               on_use=use_lamp, block_entity=ks.BlockEntityDef())

    mod.loot.block_drops_self(lamp)
    mod.recipes.shaped("ruby_lamp", [" R ", "RGR", " R "], {"R": gem, "G": "minecraft:glowstone"}, lamp)

    @mod.on(ks.events.BLOCK_INTERACT)
    def sneak_use(e):
        if e.player.sneaking and e.state.is_(lamp.id):
            e.player.give(gem, cfg.rubies_per_click)
            e.cancel()

    @mod.command("ruby")
    def ruby(source, args):
        if source.player is None:
            source.reply("Players only")
            return 0
        source.player.give(gem)
        return 1

    mod.log.info("My Mod ready on %s", mod.game_version)
```

For bigger examples, see [Python Berries](../examples/pythonberries) and the [Starloom Python twin](../examples/starloom-python).

## Java to Python quick map

| Java | Python |
|---|---|
| `ModInitializer.init(ModContext ctx)` | `def init(mod: ks.Mod)` |
| `ctx.logger().info("{}", x)` | `mod.log.info("%s", x)` |
| `Registries.items().register("ruby", ItemDefinition.builder()...build())` | `mod.items.register("ruby", ...)` |
| `Registries.blocks().register(...)` | `mod.blocks.register(...)` |
| `ctx.events().on(PlayerEvents.JOIN, e -> ...)` | `@mod.on(ks.events.PLAYER_JOIN)` |
| `e.setCancelled(true)` | `e.cancel()` |
| `ctx.commands().register("ruby", ...)` | `@mod.command("ruby")` |
| `player.sendMessage(Text.literal("hi"))` | `player.send("hi")` |
| `ctx.config(spec)` | `mod.config(key=ks.Int(...))` |
| `ctx.network().register(...)` | `mod.channel("name", to="client")` |
| `Gui.hud(...)`, `Gui.registerScreen(...)` | `@mod.hud`, `@mod.screen("id")` |
| `KeyBinding.register(...)` | `@mod.keybind("id", key="G")` |
| `Recipes.shaped(id)...register()` | `mod.recipes.shaped(path, ...)` |
| `Tags.add(...)`, `LootTables...`, `Advancements...` | `mod.tags.add(...)`, `mod.loot....`, `mod.advancements.register(...)` |
| `Worldgen.ore(...)`, `BiomeModifications...` | `mod.worldgen.ore(...)`, `mod.biomes....` |
| `Registries.enchantments().register(...)` | `mod.enchantments.register(...)` |
| `Rendering.blockEntity(...)` | `@mod.render.block_entity(id)` |
| `Mods.isLoaded(id)`, `ctx.interMod().send(...)` | `ks.mods.is_loaded(id)`, `mod.inter_mod.send(...)` |
