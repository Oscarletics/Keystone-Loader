"""Common entrypoint: runs on the dedicated server and in the game client."""
import keystone as ks

# Filled in by init(); handlers use them later.
shard = glass = loom = needle = circlet = chime = glint = blessed = status = None
stats = {"commands": 0}


def init(mod: ks.Mod):
    global shard, glass, loom, needle, circlet, chime, glint, blessed, status
    cfg = mod.config(
        shards_per_command=ks.Int(4, 1, 64, "Shards given by /pystarloo"),
        shard_on_amethyst=ks.Bool(True, "Breaking an amethyst cluster also yields a Star Shard"),
        loose_message=ks.Str("A shard of starlight comes loose."),
        sync_to_clients=True,
    )

    shard = mod.items.register("star_shard")
    glass = mod.blocks.register("star_glass", material=ks.materials.GLASS, light=10, strength=0.3)
    needle = mod.items.register("star_needle", tool="sword", tier="iron")
    circlet = mod.items.register("star_circlet", armor="head", material="iron")
    chime = mod.sounds.register("star_chime")
    glint = mod.particles.register("star_glint")
    def hop(e):
        ticks = e.data.get_int("starloompy:ai_ticks") + 1
        e.data.put_int("starloompy:ai_ticks", ticks)
        if ticks % 40 == 0:
            e.push(0, 0.3, 0)

    mite = mod.entities.register(
        "star_mite", width=0.4, height=0.5, health=8, movement_speed=0.25, follow_range=16,
        spawn_egg=(0xF4D35E, 0x3D2B6B),
        natural_spawn=(5, 1, 2, "minecraft:plains", "minecraft:forest"),
        model=ks.MobModel.builder().textureSize(64, 32)
            .box("body", 0, 16, 0, -3, 0, -3, 6, 8, 6, 0, 0)
            .box("spike", 0, 24, 0, -1, 0, -1, 2, 4, 2, 24, 0)
            .box("leg_fl", -2.5, 19, -2.5, -1, 0, -1, 2, 3, 2, 40, 0, ks.MobModel.Swing.LEG_A)
            .box("leg_fr", 2.5, 19, -2.5, -1, 0, -1, 2, 3, 2, 40, 0, ks.MobModel.Swing.LEG_B)
            .box("leg_bl", -2.5, 19, 2.5, -1, 0, -1, 2, 3, 2, 40, 0, ks.MobModel.Swing.LEG_B)
            .box("leg_br", 2.5, 19, 2.5, -1, 0, -1, 2, 3, 2, 40, 0, ks.MobModel.Swing.LEG_A)
            .build(),
        ai=ks.Ai.builder().floatGoal(0).panic(1, 1.25).wander(2, 1.0).lookAtPlayer(3, 8.0).lookAround(4)
            .custom(5, ks.Behaviours.ticking(hop)).build(),
        on_tick=lambda e: (e.data.put_int("starloompy:ticks", e.data.get_int("starloompy:ticks") + 1), stats.__setitem__("mite_ticks", stats.get("mite_ticks", 0) + 1)),
    )
    bolt = mod.entities.register(
        "star_bolt", kind="projectile", width=0.25, height=0.25,
        projectile_item="starloompy:star_shard",
    )

    def on_blessed(entity, amp):
        stats["effect_ticks"] = stats.get("effect_ticks", 0) + 1

    blessed = mod.effects.register("starblessed", color=0xC8B4FF, beneficial=True, on_tick=on_blessed)

    LIT = ks.BooleanProperty.of("lit")

    def open_loom(world, pos, state, player, hand, stack):
        player.open_menu(loom_menu, "Starloom (Python)", pos)
        return ks.Interaction.SUCCESS

    def tick_loom(be):
        be.data().putInt("ticks", be.data().getInt("ticks", 0) + 1)
        stats["loom_ticks"] = stats.get("loom_ticks", 0) + 1

    loom = mod.blocks.register(
        "star_loom",
        material=ks.materials.WOOD,
        light=12,
        strength=1.5,
        properties=[LIT],
        on_use=open_loom,
        block_entity=ks.BlockEntityDef(ticking=tick_loom),
    )
    loom_menu = mod.menus.register("star_loom", slots=1)

    @mod.on(ks.events.PLAYER_JOIN)
    def on_join(e):
        mod.log.info("Starloom (Python): %s arrived at the loft", e.player.name)

    @mod.on(ks.events.PLAYER_LEAVE)
    def on_leave(e):
        mod.log.info("Starloom (Python): %s left the loft", e.player.name)

    @mod.on(ks.events.BLOCK_BREAK)
    def on_break(e):
        if cfg.shard_on_amethyst and e.state.is_("minecraft:amethyst_cluster"):
            stats["clusters"] = stats.get("clusters", 0) + 1
            e.player.give(shard)
            e.world.data.put_int("starloompy:shards", e.world.data.get_int("starloompy:shards") + 1)
            e.player.data.put_int("starloompy:shards", e.player.data.get_int("starloompy:shards") + 1)
            e.player.send(cfg.loose_message, ks.Color.AQUA)

    @mod.on(ks.events.SERVER_STARTED)
    def started(e):
        mod.log.info("Starloom (Python) is ready on Minecraft %s", mod.game_version)

    def apply_weave(player):
        stats["weave"] = stats.get("weave", 0) + 1
        player.play_sound(chime.id)
        if player.world is not None:
            ks.Particles.spawn(player.world, glint.id, player.x, player.y + 1, player.z, 16)
        player.add_effect(blessed.id, 200, 0)

    @mod.on(ks.events.USE_ITEM)
    def on_use_item(e):
        stats["use_item"] = stats.get("use_item", 0) + 1
        if e.stack is not None and str(e.stack.item().id()) == needle.id:
            apply_weave(e.player)

    @mod.on(ks.events.BLOCK_INTERACT)
    def on_block_interact(e):
        stats["block_interact"] = stats.get("block_interact", 0) + 1
        # Vanilla does not call on_use when sneaking, so the light toggle lives here.
        if e.player.sneaking and e.state.is_("starloompy:star_loom"):
            e.world.set_state(e.pos, e.state.with_(LIT, not e.state.get(LIT)))
            e.cancel()

    @mod.on(ks.events.CHUNK_LOAD)
    def on_chunk_load(e):
        stats["chunk_load"] = stats.get("chunk_load", 0) + 1

    @mod.on(ks.events.ENTITY_SPAWN)
    def on_mite_spawn(e):
        if str(e.entity.type_id) == str(mite.id):
            stats["entity_spawn"] = stats.get("entity_spawn", 0) + 1


    status = mod.channel("status", to="client")

    @mod.command("pystarloo")
    def pystarloo(source, args):
        player = source.player
        if player is None:
            source.reply("Starloom (Python): players only")
            return 0
        if args and args[0] == "screen":
            stats["screen"] = stats.get("screen", 0) + 1
            player.open_screen("starloompy:notes", "Starloom notes")
            return 1
        if args and args[0] == "weave":
            apply_weave(player)
            return 1
        if args and args[0] == "data":
            stats["data_checks"] = stats.get("data_checks", 0) + 1
            w = player.world.data
            n = w.get_int("starloompy:data_checks") + 1
            w.put_int("starloompy:data_checks", n)
            pv = player.data.get_int("starloompy:data_checks") + 1
            player.data.put_int("starloompy:data_checks", pv)
            source.reply("Starloom (Python) data world=%d player=%d" % (n, pv))
            return 1
        if args and args[0] == "config":
            mod.open_config(player)
            return 1
        if args and args[0] == "mite":
            ks.Entities.spawn(player.world, mite.id, player.x, player.y, player.z)
            player.give("starloompy:star_mite_spawn_egg", 1)
            return 1
        if args and args[0] == "bolt":
            ks.Entities.shoot(player, bolt.id)
            return 1
        stats["commands"] += 1
        n = cfg.shards_per_command
        player.give(shard, n)
        player.give(needle, 1)
        player.give(circlet, 1)
        player.send(ks.Text("Here are %d star shards, %s." % (n, player.name), ks.Color.AQUA))
        status.send(player, {"shards": n, "msg": "loom ready"})
        return 1

    mod.log.info("Starloom (Python) registered %s, %s and %s (side=%s)", shard.id, glass.id, loom.id, mod.side)
