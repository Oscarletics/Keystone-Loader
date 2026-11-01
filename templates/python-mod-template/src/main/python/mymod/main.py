"""My first Keystone mod in Python. Docs: docs/PYTHON_MODS.md in the Keystone repo."""
import keystone as ks


def init(mod: ks.Mod):
    cfg = mod.config(pies=ks.Int(1, 1, 64, "Pies given by /hello"))
    pie = mod.items.register("example_pie", food=ks.Food(6, 0.6))

    @mod.command("hello")
    def hello(source, args):
        if source.player is None:
            source.reply("Hello, console!")
            return
        source.player.give(pie, cfg.pies)
        source.player.send("Hello from Python, %s!" % source.player.name, ks.Color.GOLD)

    @mod.on(ks.events.PLAYER_JOIN)
    def joined(e):
        mod.log.info("%s joined", e.player.name)

    mod.log.info("My Python mod is ready on Minecraft %s", mod.game_version)
