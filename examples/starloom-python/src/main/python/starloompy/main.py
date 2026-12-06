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
    )

    shard = mod.items.register("star_shard")
    glass = mod.blocks.register("star_glass", material=ks.materials.GLASS, light=10, strength=0.3)
    needle = mod.items.register("star_needle", tool="sword", tier="iron")
    circlet = mod.items.register("star_circlet", armor="head", material="iron")
    chime = mod.sounds.register("star_chime")
    glint = mod.particles.register("star_glint")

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
            e.player.send("A shard of starlight comes loose.", ks.Color.AQUA)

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
        stats["commands"] += 1
        n = cfg.shards_per_command
        player.give(shard, n)
        player.give(needle, 1)
        player.give(circlet, 1)
        player.send(ks.Text("Here are %d star shards, %s." % (n, player.name), ks.Color.AQUA))
        status.send(player, {"shards": n, "msg": "loom ready"})
        return 1

    mod.log.info("Starloom (Python) registered %s, %s and %s (side=%s)", shard.id, glass.id, loom.id, mod.side)
