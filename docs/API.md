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

## Python example (sketch)
See [examples/glowberries/src/main/python](../examples/glowberries/src/main/python/glowberries/__init__.py).
```python
from keystone import mod, Identifier
from keystone.registry import registries
from keystone.item import ItemDefinition, Food, CreativeTabs
from keystone.event import PlayerEvents
from keystone.text import Text, Color

@mod("glowberries")
class GlowBerriesPy:
    def init(self, ctx):
        registries.items().register("berry_juice",
            ItemDefinition.builder().food(Food.of(3, 0.2)).tab(CreativeTabs.FOOD).build())

        @ctx.events.on(PlayerEvents.BLOCK_BREAK)
        def on_break(e):
            if e.state.is_(Identifier.parse("minecraft:sweet_berry_bush")):
                e.player.send_message(Text.literal("Berries!").color(Color.GOLD))
```
Python mods call the same Java API through generated, Pythonic bindings (snake_case names and type stubs for IDEs).

## Phase 1 status
Implemented in `keystone-api` (Java 8, javadoc'd): `core` (Identifier, Mod, ModInitializer, ClientModInitializer, ModContext, Features, Side), `log`, `registry` (Registry, RegistryRef, Registries, SPI `KeystoneRuntime`), `event` (EventBus, a reference `SimpleEventBus`, priorities, cancellation, Lifecycle/Player events), `world` (BlockPos, Direction, World), `block`, `item`, `entity` (Entity, Player basics), `text`, `config` (ConfigSpec, ModConfig), `network` (skeleton), `command` (skeleton). All other modules in the table are design-only.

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
if (ctx.features().has(Features.Feature.ITEM_COMPONENTS)) { ... } // 1.20.5+
// The required API range is declared in keystone.mod.json ("api": ">=0.1 <1.0")
```
