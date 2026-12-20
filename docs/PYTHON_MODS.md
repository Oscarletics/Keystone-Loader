# Python mods

> **Guide.** For a task-by-task guide to the whole Python API (Stages 1–6), see the [Python API guide](PYTHON_API_GUIDE.md).

Keystone mods can be written in Python 3.11 with no Java. They run on **GraalPy 24.2.2 Community** (Oracle, UPL-1.0 licence) inside the game's JVM, on **Minecraft 26.1 through 26.4.1, 1.21.1 and 1.20.1** (all of them need Java 17+, which is what GraalPy needs too). A Python mod is a normal Keystone jar, and like a Java mod, **the same jar runs on every supported version**.

![Python Berries on 26.3](img/python-berries-26.3.png)

## Quick start

```bash
./gradlew publishToMavenLocal              # once, from the Keystone repo
cp -r templates/python-mod-template ~/mymod && cd ~/mymod
./gradlew build                            # packs src/main/python into the jar and runs keystone-check
./gradlew runServer -Pkeystone.acceptEula=true   # or runClient (both run 26.3, need JDK 25)
```

Layout:
```
src/main/python/mymod/__init__.py
src/main/python/mymod/main.py              def init(mod): ...
src/main/resources/keystone.mod.json       "entrypoints": { "main": "py:mymod.main:init" }
src/main/resources/assets/mymod/...        textures, models, lang (same as Java mods)
```
The Gradle plugin copies `src/main/python/` to `python/` in the jar (skipping `__pycache__` and `.pyc` files).

## Entrypoints

`"main"` and `"client"` accept `py:<package.module>:<function>`. The function gets a `keystone.Mod`. `main` runs on both sides, and `client` runs only in the game client after `main`. `keystone-check` and the loader report a missing module (`python/<package>/<module>.py`). The old `"python"` key is an error.

A jar may mix Java and Python entrypoints (e.g. Java `main` and Python `client`).

## API (`import keystone as ks`)

```python
import keystone as ks

def init(mod: ks.Mod):
    cfg = mod.config(bonus=ks.Bool(True, "comment"), count=ks.Int(2, 1, 64, "comment"), name=ks.Str("x", "comment"), sync_to_clients=True)
    # cfg.bonus, cfg['count']; mod.open_config(player) opens the in-game screen
    pie = mod.items.register("python_pie", food=ks.Food(6, 0.6), tab=ks.tabs.FOOD)     # also max_stack=, durability=
    lamp = mod.blocks.register("snake_lamp", material=ks.materials.GLASS, light=12, strength=0.3)  # item=True, requires_tool=False
    # also properties=[ks.BooleanProperty.of("lit")], on_use=fn, block_entity=ks.BlockEntityDef(ticking=fn)
    jar_menu = mod.menus.register("python_jar", slots=1)   # also player_inventory=, on_open=, on_close=

    @mod.on(ks.events.BLOCK_BREAK)        # also PLAYER_JOIN, PLAYER_LEAVE, SERVER_TICK, SERVER_STARTED,
                                       # USE_ITEM, BLOCK_INTERACT, ENTITY_INTERACT, DAMAGE, DEATH, CHAT, CRAFT,
                                       # CLIENT_TICK, CHUNK_LOAD, CHUNK_UNLOAD
    def on_break(e):
        if e.state.is_("minecraft:sweet_berry_bush") and cfg.bonus:
            e.player.give(pie)
            e.player.send("Sss!", ks.Color.AQUA)   # e.cancel() cancels the break
            # e.player.sneaking, e.player.open_menu(jar_menu, "Jar", e.pos), e.player.open_screen("mymod:info", "Info")

    status = mod.channel("status", to="client")  # declare on both sides; payload is any JSON-able value

    @mod.command("pyberries")
    def cmd(source, args):
        if source.player:
            status.send(source.player, {"pies": 2})
        source.reply(ks.Text("Done", ks.Color.GOLD))
        return 1

    mod.log.info("ready on %s (side=%s, client=%s)", mod.game_version, mod.side, mod.is_client)
```
and on the client (`client.py`):
```python
from . import main
def init(mod):
    @main.status.receiver
    def got(data, player): player.send("server says %s" % data)

    @mod.screen("info")
    def info(title):
        return ks.panel_screen(title, "Hello from Python")

    @mod.hud
    def hud(ctx):
        ctx.text(8, 8, "Python Berries", ks.Color.AQUA)
```

Wrappers: `Player` (`name`, `pos`, `world`, `health`, `data`, `sneaking`, `send`, `give`, `open_menu`, `open_screen`, `play_sound`, `add_effect`, `has_effect`), `Entity` (`type_id`, `pos` via `x/y/z`, `world`, `health`, `data`, `discard`), `World` (`dimension`, `is_client`, `time`, `data`, `block_at`, `set_block`, `set_state`, `block_entity_at`, `play_sound`, `spawn_particles`, `spawn_entity`), `Data` (`get_int`/`put_int`, `get_str`/`put_str`, `get_bool`/`put_bool`, `contains`, `remove`, `clear`), `BlockState` (`id`, `is_air`, `is_`, `get`, `with_`, `has`), `CommandSource` (`player`, `reply`, `has_permission`). Block helpers: `ks.BooleanProperty.of`, `ks.IntProperty.of`, `ks.BlockEntityDef`, `ks.Interaction`. Each wrapper has `.java` for the underlying Keystone API object, and Python code can call any Java API directly (`import java`).

Also: `mod.items.register(..., tool=("sword", "iron"))` or `armor=("head", "iron")` (vanilla-equivalent tiers and materials; `copper` falls back to iron on 1.20.1 and 1.21.1); `mod.sounds.register("hiss")` plus `assets/<modid>/sounds.json`; `ks.Sound.play` / `player.play_sound`; `mod.particles.register("spark")` plus `assets/<modid>/particles/spark.json`; `ks.Particles.spawn` for vanilla or custom types; `mod.effects.register("rush", color=0x88FFAA, beneficial=True, on_tick=fn)` and `player.add_effect` / `has_effect`; `mod.entities.register("mite", health=8, movement_speed=0.28, spawn_egg=(0x7CFF6A, 0x2A6B22), natural_spawn=(6, 1, 2))` (add biome ids after the group size to limit natural spawning; pass `model=ks.MobModel.builder()...` for a custom shape and `ai=ks.Ai.builder()....custom(5, ks.Behaviours.ticking(fn)).build()` for custom goals; projectiles use `kind="projectile"` and `projectile_item=...`); `ks.Entities.spawn` / `world.spawn_entity`; `ks.Entities.shoot(player, type)` to throw along the look direction; `ks.events.ENTITY_SPAWN` (vanilla entities and projectiles too); `@mod.keybind("hiss", key="H")` (listed in the vanilla Controls screen, rebindable and saved in options) and `ks.events.KEY` (raw key names are still best-effort).

Stage 6 (data, worldgen, enchantments, rendering and other mods; see [API.md](API.md) for what each does):
- **Recipes:** `mod.recipes.shaped("pie", ["BB", "BB"], {"B": "pythonberries:python_berry"}, "pythonberries:python_pie")`, `shapeless`, `smelting`, `blasting`, `smoking`, `campfire` and `stonecutting`.
- **Tags:** `mod.tags.add("item", "pythonberries:snake_foods", "minecraft:apple", "#minecraft:fishes")` and `ks.Tags.contains(kind, tag, entry)`.
- **Loot:** `mod.loot.block_drops`, `block_drops_self`, `entity_drops`, `register(table, kind, *pools)` and `inject("minecraft:chests/abandoned_mineshaft", ks.LootPool(...))`.
- **Advancements:** `mod.advancements.register("root", icon=..., title_key=..., criteria=ks.has_item(...) / ks.IMPOSSIBLE / ks.ON_JOIN)`, plus `ks.Advancements.grant`, `revoke` and `has`.
- **Worldgen and biomes:**
  - `mod.worldgen.ore("python_ore", block, veins_per_chunk=..., biomes=ks.biomes.overworld().excluding("#minecraft:is_ocean"))`, `mod.worldgen.patch(...)` and `mod.worldgen.feature(...)`.
  - `mod.biomes.add_feature`, `remove_feature`, `add_spawn` and `remove_spawn`.
  - `ks.Worldgen.place(world, feature, pos)` and `ks.Worldgen.biome_at(world, pos)`.
- **Enchantments:** `mod.enchantments.register("venom_bite", target="weapon", max_level=2, damage_bonus=lambda lvl, target: 1.0 * lvl, on_hit=fn)`, plus `ks.Enchantments.level`, `apply`, `can_apply` (what the enchanting table, anvil and `/enchant` allow), `all` and `book`.
- **Rendering (client.py):**
  - `@mod.render.block_entity(id)` and `@mod.render.entity(id)` get a chainable `ks.RenderContext`: `push`, `pop`, `translate`, `scale`, `rotate_x`, `rotate_y`, `rotate_z`, `item`, `block` and `text`.
  - `@mod.render.item_property(id)`, `@mod.render.item_tint(id)`, `@mod.render.block_tint(id)` and `mod.render.block_layer(id, "cutout")`.
- **Other mods:**
  - Finding mods and sharing an API: `ks.mods.is_loaded(id)`, `all()`, `version(id)`, `provide(key, fn)`, `api(key)`, `call(key, arg)` and `@ks.mods.when_available(key)`.
  - Messages: `mod.inter_mod.send(target, method, payload)` and `@mod.inter_mod.on_message`.
- **Data files:** `mod.data_file(path, json)`.

Python Berries uses all of these: `python_ore`, venom_bite, the `python_jar` renderer, a `venomous` fang property, the `pythonberries:api` API, and `/pyberries stage6` for a self-test (operators only; other players get a permission message). Starloom (Python) has the same self-test as `/pystarloo stage6`.

Errors in event handlers are logged with the mod id and a Python traceback and don't crash the game. A failing command replies in red.

 [examples/starloom-python](../examples/starloom-python) is the Python twin of the Starloom showcase (same features as the Java loft, with `/pystarloo`, a K key, a custom-model `star_mite` (plains and forest) and an aimed `star_bolt`).

The full example is [examples/pythonberries](../examples/pythonberries): an item, a light-emitting block, a `python_jar` with a ticking block entity, a one-slot container menu (sneak-use still toggles `lit`), `/pyberries screen` for a simple info panel, a HUD overlay, a `python_fang` sword and `python_hood` helmet, `/pyberries fx` (sound, custom `python_spark` particles, `python_rush` effect), an H key binding, a wandering `python_mite` (`/pyberries mite`), a command, a synced config file and in-game screen (`/pyberries config`), persistent world/player/mite data (`/pyberries data`), block-break and Stage 1 events, and a server→client packet. Its assets and recipes use the same version overlays as Java mods.

## Errors

If `init` raises, the game still opens on the Keystone error screen. The screen shows the exception and where it was raised, with paths shown inside the jar:

```
pybroken failed to initialize: PythonError: NameError: name 'make_berries' is not defined (at pybroken/main.py:7)
```

The full Python traceback is in `logs/latest.log` and in `crash-reports/keystone-<date>.txt`.

![Python error](img/python-error.png)

## The GraalPy runtime: downloaded once, verified

GraalPy is **about 198 MB (21 jars)**, roughly 60 times the size of Keystone itself, so installers and zips don't bundle it. When the first Python mod loads, Keystone downloads the jars pinned in `keystone-python`'s `graalpy.lock` from Maven Central into `~/.keystone/cache/graalpy-24.2.2/`. Each jar is checked against its **SHA-256** (a mismatch is an error, and the file is deleted). Verified jars get a stamp, so later starts skip both the download and the re-hash.

- **No Python mods installed means no download and no cost**: the runtime is never touched.
- **Offline or pre-provisioned installs:** `-Dkeystone.graalpyDir=/path/with/the/jars` (the hashes are still checked). `-Dkeystone.cacheDir=` moves the whole cache.
- The small bridge jar `keystone-python` (about 21 KB) is in every Keystone install, and loads the runtime in its own class loader.
- Maintainers: `./gradlew :keystone-python:updateGraalPyLock` regenerates the lock file. `verifyGraalPyLock` runs in `check`.

## Startup cost (measured on the box, Nov 2026)

| | Time |
|---|---|
| First start: download + verify 198 MB | about 5 s (fast link), plus context start |
| GraalPy context start (every launch) | 2.7–3.3 s |
| Python Berries `init` including context | about 3.1 s |
| Python client init | about 30 ms |
| 26.3 dedicated server, Loading → Starting | about 4 s with Java mods only, about 7 s with Python Berries added |

GraalPy runs in **interpreter mode** on stock JDKs, because the Graal JIT needs GraalVM. That is fast enough for event handlers and commands. Put hot per-tick code in Java.

## Trust model and limits

- Python mods have **full access** (`allowAllAccess`), like Java mods. There is no sandbox, so only install mods you trust.
- All Python mods share one GraalPy context. Each mod's sources are extracted to `~/.keystone/cache/python/mods/<id>-<hash>`.
- Native extensions (numpy, etc.) and pip packages are not supported, only pure Python bundled in the jar.
- Minecraft 1.18+ / Java 17+ only (all current Keystone targets qualify). The Gradle plugin's `runClient`/`runServer` target 26.3; use the adapters' run tasks in this repo for 1.21.1 and 1.20.1.
- The API covers items, blocks, food, tabs, events, commands, config (including a config screen and server sync), saved data, packets and logging. Anything else is reachable through Java interop.
