# Starloom

A small Keystone showcase about a stargazer's workbench — the same idea, twice:

- **Java:** `examples/starloom` (mod id `starloom`)
- **Python:** `examples/starloom-python` (mod id `starloompy`)

Both jars talk only to the Keystone API (no mixins, no game-version branches in the source). They are meant to run on every version Keystone supports (1.20.1, 1.21.1, and 26.x) and to show the Stage 1–3 APIs as one coherent loft, not as a feature checklist.

## In the loft

You collect **Star Shards**, set them in **Star Glass**, and feed them into a **Starloom**. The loom keeps a quiet count of each tick it weaves. A **Star Needle** stitches a brief **Starblessed** charm onto you; a **Star Circlet** is the stargazer's crown. Using the needle, pressing the weave key, or running the weave command plays a chime that only you hear, showers custom **star_glint** sparks, and applies the charm.

The Java loft is gold on indigo. The Python loft is silver-violet on teal, so you can tell them apart at a glance when both are loaded.

## Trying it

With the example mods on the classpath (the default `runServer` / `runClient` setup already includes them):

| | Java | Python |
|---|---|---|
| Give a kit (shards, needle, circlet) | `/starloom` | `/pystarloo` |
| Weave (chime, sparks, Starblessed) | `/starloom weave` | `/pystarloo weave` |
| Field notes | `/starloom screen` | `/pystarloo screen` |
| Weave key (listed under Controls, rebindable, saved in options) | **J** | **K** |

Place a Starloom and use it to open the one-slot tray. Sneak-use toggles its glow (vanilla does not call the block's use handler while sneaking, so that toggle lives on `BLOCK_INTERACT`). Breaking an amethyst cluster can also yield a shard (configurable).

A small HUD label sits under the Glow / Python Berries overlays. `/starloom` (and `/pystarloo`) also send a short status packet to the client.

## Crafting

- **Star Shard** ×2 — shapeless: amethyst shard + glowstone dust
- **Star Glass** ×4 — glass around a Star Shard
- **Starloom** — oak planks around a Star Shard

Recipes and loot tables ship with 1.20.1 / 1.21.1 overlays, the same way Glow Berries does.

## Building

From the Keystone repo root:

```
./gradlew :examples:starloom:jar :examples:starloom-python:jar
```

The default smoke and run tasks load `glowberries,pythonberries,starloom,starloom-python`. To run only Starloom:

```
./gradlew :keystone-adapter-26x:runClient -Pkeystone.mods=starloom,starloom-python
```

## What's covered

Items and creative tabs, light-emitting blocks, a ticking block entity with a one-slot menu, commands, config, join/leave/break/use/interact/damage/chunk events, a client HUD and info screen, custom sounds and particle types with original textures, a mob effect, equipment (sword + helmet), Controls-menu key bindings, player-targeted sounds, and a small client↔server packet. The Python twin uses the `keystone` package (`mod.items.register`, `@mod.command`, `@mod.keybind`, `mod.channel`, and so on) rather than the Java API directly.
