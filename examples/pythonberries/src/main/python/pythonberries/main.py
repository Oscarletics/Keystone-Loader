"""Common entrypoint: runs on the dedicated server and in the game client."""
import keystone as ks

# Filled in by init(); handlers use them later.
pie = lamp = status = None
stats = {"bushes": 0, "commands": 0}


def init(mod: ks.Mod):
    global pie, lamp, status
    cfg = mod.config(
        bonus_pie=ks.Bool(True, "Breaking a sweet berry bush also gives a Python Pie"),
        pies_per_command=ks.Int(2, 1, 64, "Pies given by /pyberries"),
    )

    pie = mod.items.register("python_pie", food=ks.Food(6, 0.6))
    lamp = mod.blocks.register("snake_lamp", material=ks.materials.GLASS, light=12, strength=0.3)

    @mod.on(ks.events.PLAYER_JOIN)
    def on_join(e):
        mod.log.info("Python Berries: %s joined", e.player.name)

    @mod.on(ks.events.PLAYER_LEAVE)
    def on_leave(e):
        mod.log.info("Python Berries: %s left", e.player.name)

    @mod.on(ks.events.BLOCK_BREAK)
    def on_break(e):
        if e.state.is_("minecraft:sweet_berry_bush"):
            stats["bushes"] += 1
            if cfg.bonus_pie:
                e.player.give(pie)
                e.player.send("Sss! A Python Pie!", ks.Color.AQUA)

    @mod.on(ks.events.SERVER_STARTED)
    def started(e):
        mod.log.info("Python Berries is ready on Minecraft %s", mod.game_version)

    # Server -> client packet. Channels are declared on both sides; client.py adds the receiver.
    status = mod.channel("status", to="client")

    @mod.command("pyberries")
    def pyberries(source, args):
        player = source.player
        if player is None:
            source.reply("Python Berries: %d bushes harvested" % stats["bushes"])
            return 1
        stats["commands"] += 1
        n = cfg.pies_per_command
        player.give(pie, n)
        player.send(ks.Text("Here are %d Python Pies, %s!" % (n, player.name), ks.Color.GOLD))
        status.send(player, {"pies": n, "bushes": stats["bushes"], "msg": "hello from Python"})
        return n

    mod.log.info("Python Berries registered %s and %s (side=%s)", pie.id, lamp.id, mod.side)
