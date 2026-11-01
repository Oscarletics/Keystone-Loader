"""Python sketch of the same mod (phase 4: runs on GraalPy, Java 17+ games only).

The `keystone` package will be generated from the Java API: same classes,
snake_case method names, and type stubs for IDEs. Nothing runs this file yet.
"""
from keystone import mod, Identifier
from keystone.registry import registries
from keystone.item import ItemDefinition, Food, CreativeTabs
from keystone.event import PlayerEvents
from keystone.text import Text, Color

BERRY_BUSH = Identifier.parse("minecraft:sweet_berry_bush")


@mod("glowberries")
class GlowBerriesPy:
    def init(self, ctx):
        self.berry_juice = registries.items().register(
            "berry_juice",
            ItemDefinition.builder().food(Food.of(3, 0.2).always_edible()).tab(CreativeTabs.FOOD).build(),
        )

        @ctx.events.on(PlayerEvents.BLOCK_BREAK)
        def on_break(e):
            if e.state.is_(BERRY_BUSH):
                e.player.send_message(Text.literal("Berries! (from Python)").color(Color.GREEN))

        @ctx.commands.register("juice")
        def juice(source, args):
            if source.player is None:
                return 0
            source.player.give(self.berry_juice.get().stack(1))
            return 1
