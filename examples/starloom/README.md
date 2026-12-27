# Starloom

A small Keystone showcase about a stargazer's workbench — the same idea, twice:

- **Java:** `examples/starloom` (mod id `starloom`)
- **Python:** `examples/starloom-python` (mod id `starloompy`)

Both jars talk only to the Keystone API (no mixins, no game-version branches in the source). They run unchanged on every version Keystone supports (1.20.1, 1.21.1, and 26.x) and show the Keystone APIs of Stages 1–6 as one coherent loft, not as a feature checklist.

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
| Enchanted tour kit (needle, circlet, ore, loom, glass) | `/starloom tour` | `/pystarloo tour` |
| Weave key (listed under Controls, rebindable, saved in options) | **J** | **K** |

Place a Starloom and use it to open the one-slot tray. Sneak-use toggles its glow (vanilla does not call the block's use handler while sneaking, so that toggle lives on `BLOCK_INTERACT`). Breaking an amethyst cluster can also yield a shard (configurable).

A small HUD label sits under the Glow / Python Berries overlays. `/starloom` (and `/pystarloo`) also send a short status packet to the client.

## Crafting

All recipes are written once with the `Recipes` API, so each Minecraft version gets its own correct format (the old hand-written recipe files, including the 1.21.1 `star_shard` one, are gone).

- **Star Shard** ×2 — shapeless: amethyst shard + glowstone dust (also **smelted/blasted from Star Ore**, or **stonecut** ×4 from an amethyst block)
- **Star Glass** ×4 — glass around a Star Shard
- **Starloom** — oak planks around a Star Shard
- **Star Needle** — a Star Shard and two iron ingots on a diagonal

## Stage 6 in the loft

- **Rendering.** The Star Needle and Star Circlet use item definitions with a `keystone:property` range dispatch and `keystone:tint`: the needle swaps to a lit model while the loom glows (on 1.20.1/1.21.1 the same idea ships as model overrides); the circlet is tinted. Star Ore has its own block model and texture. All art is original.
- **Recipes** (`Recipes`): shaped, shapeless, smelting, blasting and stonecutting, as above.
- **Tags** (`Tags`): `#starloom:star_materials` (items), `#starloom:star_blocks`, `#starloom:star_creatures`, and `#starloom:stargazer_enchantments`. Star Ore and Star Glass join `#minecraft:mineable/pickaxe`, and Star Ore joins `#minecraft:needs_stone_tool`.
- **Loot** (`LootTables`): block drops (Star Ore drops 1–3 shards; Star Glass and Starloom drop themselves), a Star Mite drop, and a shard injected into vanilla chests (bonus chest in Java, shipwreck treasure in Python) without replacing the vanilla loot.
- **Advancements** (`Advancements`): a *Starloom* root, *Shard Collector* (has a shard) and *First Weave* (granted from code on the first weave, with an XP reward).
- **Worldgen** (`Worldgen`, `BiomeModifications`): Star Ore veins in the overworld (except oceans); Allium "star blooms" in meadows, cherry groves and forests; Star Mite spawns in meadows and cherry groves; gravel ore is removed from meadows. `Worldgen.place` can grow a vein on demand (the smoke test uses it to prove the ore feature works).
- **Enchantments** (`Registries.enchantments`): **Star Edge** (III, weapon: bonus damage and a short levitation on hit, exclusive with `#minecraft:exclusive_set/damage`, not a treasure enchantment) and **Star Ward** (II, helmet: damage reduction), both in `#starloom:stargazer_enchantments`. `/starloom tour` hands out an enchanted needle and circlet plus ore, shards, a loom and glass. Keystone tools and armour are placed in the vanilla enchantable item tags automatically, so the needle and circlet accept these enchantments (and Sharpness, Unbreaking, Looting, Protection) at the enchanting table, the anvil and with `/enchant`; `/starloom tour` only applies an enchantment where `Enchantments.canApply` allows it. Tags, exclusivity and exact weights match across versions (1.20.1 resolves tags and weights in Keystone itself).
- **Cross-mod** (`Mods`, `interMod`): each twin publishes an API (`starloom:api`, `starloompy:api`) with `Mods.provide`, finds the other with `Mods.whenAvailable` and calls it with `Mods.call`, and they exchange `hello` / `welcome` / `weave` messages. Weaving in one tells the other. Both still work alone.

## Python runtime

The Python twin runs on GraalPy 24.2.2 Community, which implements Python 3.11. Keystone downloads it (about 198 MB, SHA-256-checked) the first time a Python mod loads. Prism zips and server zips ship `starloom-python`. Turn Python support off in Keystone Settings and restart to skip Python mods without downloading GraalPy. The installer still has a separate option for the Python examples.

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

Stages 1–3: items and creative tabs, light-emitting blocks, a ticking block entity with a one-slot menu, commands, config, join/leave/break/use/interact/damage/chunk events, a client HUD and info screen, custom sounds and particle types, a mob effect, equipment (sword + helmet), Controls-menu key bindings, player-targeted sounds, and a small client↔server packet. Stages 4–5: entities with custom AI and loot, networking, saved data (shard counts on the world and the player, plus a client-side copy of the world data) and a synced config (`/starloom config` and the Mods screen, read-only for non-ops on a server). Stage 6: the rendering, data, worldgen, enchantment and cross-mod areas above. The Python twin uses the `keystone` package (`mod.items.register`, `@mod.command`, `@mod.keybind`, `mod.channel`, `mod.recipes`, `mod.tags`, `mod.loot`, `mod.advancements`, `mod.worldgen`, `mod.biomes`, `mod.enchantments`, `mod.render`, `mod.inter_mod`) rather than the Java API directly.
