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

    LIT = ks.BooleanProperty.of("lit")

    def toggle_jar(world, pos, state, player, hand, stack):
        world.set_state(pos, state.with_(LIT, not state.get(LIT)))
        return ks.Interaction.SUCCESS

    def tick_jar(be):
        be.data().putInt("ticks", be.data().getInt("ticks", 0) + 1)

    jar = mod.blocks.register(
        "python_jar",
        material=ks.materials.GLASS,
        light=12,
        strength=0.3,
        properties=[LIT],
        on_use=toggle_jar,
        block_entity=ks.BlockEntityDef(ticking=tick_jar),
    )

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

    @mod.on(ks.events.USE_ITEM)
    def on_use_item(e):
        stats["use_item"] = stats.get("use_item", 0) + 1

    @mod.on(ks.events.BLOCK_INTERACT)
    def on_block_interact(e):
        stats["block_interact"] = stats.get("block_interact", 0) + 1

    @mod.on(ks.events.CHUNK_LOAD)
    def on_chunk_load(e):
        stats["chunk_load"] = stats.get("chunk_load", 0) + 1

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

    mod.log.info("Python Berries registered %s, %s and %s (side=%s)", pie.id, lamp.id, jar.id, mod.side)
