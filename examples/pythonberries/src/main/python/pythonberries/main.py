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
        harvest_message=ks.Str("Python pie!"),
        sync_to_clients=True,
    )

    pie = mod.items.register("python_pie", food=ks.Food(6, 0.6))
    lamp = mod.blocks.register("snake_lamp", material=ks.materials.GLASS, light=12, strength=0.3)
    fang = mod.items.register("python_fang", tool="sword", tier="iron")
    hood = mod.items.register("python_hood", armor="head", material="iron")
    hiss = mod.sounds.register("python_hiss")
    spark = mod.particles.register("python_spark")
    mite = mod.entities.register(
        "python_mite", width=0.4, height=0.4, health=8, movement_speed=0.28, follow_range=12,
        spawn_egg=(0x2EC4B6, 0x1B4D3E), natural_spawn=(6, 1, 2),
        ai=ks.Ai.builder().floatGoal(0).panic(1, 1.25).wander(2, 1.0).lookAtPlayer(3, 8.0).lookAround(4)
            .custom(5, ks.Behaviours.ticking(lambda e: e.data.put_int("pythonberries:ai_ticks", e.data.get_int("pythonberries:ai_ticks") + 1))).build(),
        on_tick=lambda e: (e.data.put_int("pythonberries:ticks", e.data.get_int("pythonberries:ticks") + 1), stats.__setitem__("mite_ticks", stats.get("mite_ticks", 0) + 1)),
    )

    def on_rush(entity, amp):
        stats["effect_ticks"] = stats.get("effect_ticks", 0) + 1

    rush = mod.effects.register("python_rush", color=0x33CC88, beneficial=True, on_tick=on_rush)

    LIT = ks.BooleanProperty.of("lit")

    def open_jar(world, pos, state, player, hand, stack):
        player.open_menu(jar_menu, "Python Jar", pos)
        return ks.Interaction.SUCCESS

    def tick_jar(be):
        be.data().putInt("ticks", be.data().getInt("ticks", 0) + 1)

    jar = mod.blocks.register(
        "python_jar",
        material=ks.materials.GLASS,
        light=12,
        strength=0.3,
        properties=[LIT],
        on_use=open_jar,
        block_entity=ks.BlockEntityDef(ticking=tick_jar),
    )
    jar_menu = mod.menus.register("python_jar", slots=1)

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
            e.world.data.put_int("pythonberries:harvests", e.world.data.get_int("pythonberries:harvests") + 1)
            e.player.data.put_int("pythonberries:harvests", e.player.data.get_int("pythonberries:harvests") + 1)
            if cfg.bonus_pie:
                e.player.give(pie)
                e.player.send(cfg.harvest_message, ks.Color.AQUA)

    @mod.on(ks.events.SERVER_STARTED)
    def started(e):
        mod.log.info("Python Berries is ready on Minecraft %s", mod.game_version)

    def apply_fx(player):
        stats["fx"] = stats.get("fx", 0) + 1
        player.play_sound(hiss.id)
        if player.world is not None:
            ks.Particles.spawn(player.world, spark.id, player.x, player.y + 1, player.z, 16)
        player.add_effect(rush.id, 200, 0)

    @mod.on(ks.events.USE_ITEM)
    def on_use_item(e):
        stats["use_item"] = stats.get("use_item", 0) + 1
        if e.stack is not None and str(e.stack.item().id()) == fang.id:
            apply_fx(e.player)

    @mod.on(ks.events.BLOCK_INTERACT)
    def on_block_interact(e):
        stats["block_interact"] = stats.get("block_interact", 0) + 1
        # Vanilla does not call on_use when sneaking, so the light toggle lives here.
        if e.player.sneaking and e.state.is_("pythonberries:python_jar"):
            e.world.set_state(e.pos, e.state.with_(LIT, not e.state.get(LIT)))
            e.cancel()

    @mod.on(ks.events.CHUNK_LOAD)
    def on_chunk_load(e):
        stats["chunk_load"] = stats.get("chunk_load", 0) + 1

    @mod.on(ks.events.ENTITY_SPAWN)
    def on_mite_spawn(e):
        if str(e.entity.type_id) == str(mite.id):
            stats["entity_spawn"] = stats.get("entity_spawn", 0) + 1


    # Server -> client packet. Channels are declared on both sides; client.py adds the receiver.
    status = mod.channel("status", to="client")

    @mod.command("pyberries")
    def pyberries(source, args):
        player = source.player
        if player is None:
            source.reply("Python Berries: %d bushes harvested" % stats["bushes"])
            return 1
        if args and args[0] == "screen":
            player.open_screen("pythonberries:info", "Python Berries")
            return 1
        if args and args[0] == "fx":
            apply_fx(player)
            return 1
        if args and args[0] == "data":
            stats["data_checks"] = stats.get("data_checks", 0) + 1
            w = player.world.data
            n = w.get_int("pythonberries:data_checks") + 1
            w.put_int("pythonberries:data_checks", n)
            p = player.data.get_int("pythonberries:data_checks") + 1
            player.data.put_int("pythonberries:data_checks", p)
            source.reply("Python data world=%d player=%d" % (n, p))
            return 1
        if args and args[0] == "config":
            mod.open_config(player)
            return 1
        if args and args[0] == "mite":
            ks.Entities.spawn(player.world, mite.id, player.x, player.y, player.z)
            player.give("pythonberries:python_mite_spawn_egg", 1)
            return 1
        stats["commands"] += 1
        n = cfg.pies_per_command
        player.give(pie, n)
        player.send(ks.Text("Here are %d Python Pies, %s!" % (n, player.name), ks.Color.GOLD))
        status.send(player, {"pies": n, "bushes": stats["bushes"], "msg": "hello from Python"})
        return n

    mod.log.info("Python Berries registered %s, %s and %s (side=%s)", pie.id, lamp.id, jar.id, mod.side)
