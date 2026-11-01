# Keystone API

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
```java
@Mod("glowberries")
public final class GlowBerries implements ModInitializer {
    public static final RegistryRef<Item> GLOW_PIE =
        Registries.ITEMS.register("glow_pie",
            () -> Item.builder().food(Food.of(8, 0.6f)).tab(CreativeTabs.FOOD).build());

    public static final RegistryRef<Block> GLOW_LAMP =
        Registries.BLOCKS.register("glow_lamp",
            () -> Block.builder(Material.GLASS).light(15).strength(0.3f).withItem().build());

    @Override public void init(ModContext ctx) {
        ctx.events().on(PlayerEvents.BLOCK_BROKEN, e -> {
            if (e.block().is(Blocks.SWEET_BERRY_BUSH))
                e.player().sendMessage(Text.literal("Berries!").color(Color.GOLD));
        });
        ctx.commands().register(Command.literal("glow")
            .executes(c -> { c.source().player().give(GLOW_PIE.stack(1)); return 1; }));
    }
}
```

## Python example
```python
from keystone import mod, registries, events, Item, Block, Food, Text, Color

@mod("glowberries_py")
class GlowBerries:
    GLOW_PIE = registries.items.register("glow_pie", Item.builder().food(Food.of(8, 0.6)))

    def init(self, ctx):
        @ctx.events.on("player.block_broken")
        def on_break(e):
            if e.block.is_("minecraft:sweet_berry_bush"):
                e.player.send_message(Text.literal("Berries!").color(Color.GOLD))
```
Python mods call the same Java API through generated, Pythonic bindings (snake_case names and type stubs for IDEs).

## Python runtime: GraalPy vs Jython
| | GraalPy | Jython |
|---|---|---|
| Python version | 3.13 (GraalPy 25.3+) | **2.7 only** (no Jython 3 release) |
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
if (Features.has(Feature.ITEM_COMPONENTS)) { ... } // 1.20.5+
ctx.requireApi("1.3");                             // also declared in the manifest
```
