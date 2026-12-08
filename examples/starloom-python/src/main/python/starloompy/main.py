"""Common entrypoint: runs on the dedicated server and in the game client."""
import keystone as ks

# Filled in by init(); handlers use them later.
shard = glass = loom = needle = circlet = chime = glint = blessed = status = None
star_edge = star_ward = None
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
    mod.blocks.register("star_ore", material=ks.materials.STONE, strength=3.0, light=4, requires_tool=True)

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
        ks.Advancements.grant(player, "starloompy:first_weave")
        if ks.mods.is_loaded("starloom"):
            mod.inter_mod.send("starloom", "weave", player.name)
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
        if args and args[0] == "tour":
            tour(player)
            return 1
        if args and args[0] == "stage6":
            if not source.has_permission(2):  # a developer self-test: operators only
                source.reply("Starloom (Python): you do not have permission to run the stage6 self-test (operators only)")
                return 0
            stats["stage6"] = stage6_selftest(player)
            source.reply("Starloom (Python) stage 6 self-test: %s" % stats["stage6"])
            return 1
        stats["commands"] += 1
        n = cfg.shards_per_command
        player.give(shard, n)
        player.give(needle, 1)
        player.give(circlet, 1)
        player.send(ks.Text("Here are %d star shards, %s." % (n, player.name), ks.Color.AQUA))
        status.send(player, {"shards": n, "msg": "loom ready"})
        return 1

    def enchant_if_allowed(stack, ench, level):
        """Only where the table, anvil and /enchant would allow it, so the tour shows real eligibility."""
        if ks.Enchantments.can_apply(stack, ench):
            ks.Enchantments.apply(stack, ench, level)

    def tour(player):
        """One of everything the loft adds, enchanted where it can be."""
        blade = needle.stack(1)
        enchant_if_allowed(blade, star_edge.id, 2)
        enchant_if_allowed(blade, "minecraft:unbreaking", 2)
        enchant_if_allowed(blade, "minecraft:looting", 1)
        crown = circlet.stack(1)
        enchant_if_allowed(crown, star_ward.id, 2)
        enchant_if_allowed(crown, "minecraft:protection", 1)
        player.give(blade)
        player.give(crown)
        player.give(shard, 4)
        player.give("starloompy:star_ore", 4)
        player.give("starloompy:star_loom", 1)
        player.give("starloompy:star_glass", 4)
        player.send("Starloom (Python) tour kit: enchanted needle and circlet, ore, shards, loom and glass.", ks.Color.AQUA)

    stage6(mod, shard, mite)

    mod.log.info("Starloom (Python) registered %s, %s and %s (side=%s)", shard.id, glass.id, loom.id, mod.side)


def stage6(mod, shard, mite):
    """Recipes, tags, loot, advancements, ore and biome changes, two enchantments and a chat with the Java twin."""
    global star_edge, star_ward

    # Recipes (Keystone writes them in the right format for each Minecraft version).
    mod.recipes.shapeless("star_shard", ["minecraft:amethyst_shard", "minecraft:glowstone_dust"], shard.id, count=2)
    mod.recipes.shaped("star_glass", ["GGG", "GSG", "GGG"], {"G": "minecraft:glass", "S": shard.id}, "starloompy:star_glass", count=4)
    mod.recipes.shaped("star_loom", ["PPP", "PSP", "PPP"], {"P": "minecraft:oak_planks", "S": shard.id}, "starloompy:star_loom")
    mod.recipes.shaped("star_needle", ["  S", " I ", "I  "], {"S": shard.id, "I": "minecraft:iron_ingot"}, "starloompy:star_needle")
    mod.recipes.smelting("star_shard_from_ore", "starloompy:star_ore", shard.id, xp=0.5)
    mod.recipes.blasting("star_shard_from_ore_blasting", "starloompy:star_ore", shard.id, xp=0.5)
    mod.recipes.stonecutting("star_shard_cutting", "minecraft:amethyst_block", shard.id, count=4)

    # Tags: our own, and additions to vanilla ones.
    mod.tags.add("item", "star_materials", shard.id, "minecraft:amethyst_shard")
    mod.tags.add("block", "star_blocks", "starloompy:star_glass", "starloompy:star_loom", "starloompy:star_ore")
    mod.tags.add("block", "minecraft:mineable/pickaxe", "starloompy:star_ore", "starloompy:star_glass")
    mod.tags.add("block", "minecraft:needs_stone_tool", "starloompy:star_ore")
    mod.tags.add("entity_type", "star_creatures", "starloompy:star_mite")
    mod.tags.add("enchantment", "stargazer_enchantments", "starloompy:star_edge", "starloompy:star_ward")

    # Loot: blocks drop themselves, the ore and mites drop shards, and the spawn bonus chest gains a pool.
    mod.loot.block_drops_self("starloompy:star_glass")
    mod.loot.block_drops_self("starloompy:star_loom")
    mod.loot.block_drops("starloompy:star_ore", shard.id, 1, 3)
    mod.loot.entity_drops(mite, shard.id, 0, 1)
    mod.loot.inject("minecraft:chests/shipwreck_treasure", ks.LootPool(1).item(shard.id, 1, 1, 3))

    # Advancements: a tab of its own, a collector and a code-granted goal.
    mod.advancements.register("root", icon="starloompy:star_loom", title_key="advancements.starloompy.root.title",
                              description_key="advancements.starloompy.root.description",
                              background="minecraft:block/amethyst_block", toast=False, announce=False,
                              criteria={"shard": ks.has_item(shard.id)})
    mod.advancements.register("shard_collector", icon="starloompy:star_ore", parent="root", title="Shard Collector",
                              description="Pick up a Star Shard from the ore", criteria={"shard": ks.has_item(shard.id)}, reward_xp=5)
    mod.advancements.register("first_weave", icon="starloompy:star_needle", parent="root", title="First Weave",
                              description="Weave starlight with the Star Needle", frame="goal",
                              criteria={"granted_by_code": ks.IMPOSSIBLE}, reward_xp=10)

    # Worldgen and biome changes.
    mod.worldgen.ore("star_ore", "starloompy:star_ore", vein_size=5, veins_per_chunk=5, height=(-16, 96), triangle=True,
                     biomes=ks.biomes.overworld().excluding("#minecraft:is_ocean"))
    mod.worldgen.patch("star_blooms", "minecraft:allium", only_on="minecraft:grass_block", tries=12, spread=(4, 2), rarity=8,
                       biomes=ks.biomes.of("minecraft:meadow", "minecraft:cherry_grove", "minecraft:forest"))
    mod.biomes.add_spawn(ks.biomes.of("minecraft:meadow", "minecraft:cherry_grove"), "starloompy:star_mite", "creature", 4, 1, 2)
    mod.biomes.remove_feature("minecraft:meadow", "minecraft:ore_dirt")

    # Enchantments with code-driven behaviour (tags such as #minecraft:exclusive_set/damage work on every version).
    def edge_hit(attacker, target, level):
        stats["edge_hits"] = stats.get("edge_hits", 0) + 1
        target.add_effect("minecraft:levitation", 20 * level, 0)

    star_edge = mod.enchantments.register("star_edge", target="weapon", max_level=3, weight=4, cost=(10, 8, 40, 8),
                                          exclusive_with=("#minecraft:exclusive_set/damage",),
                                          damage_bonus=lambda level, target: 2.0 * level, on_hit=edge_hit)
    star_ward = mod.enchantments.register("star_ward", target="head", max_level=2, weight=2, cost=(12, 10, 42, 10),
                                          protection=lambda level, source: 0.1 * level)

    # Cross-mod: publish a function API, use the Java twin's object API, and trade messages.
    ks.mods.provide("starloompy:api", lambda name: "starloompy greets " + str(name))

    @ks.mods.when_available("starloom:api")
    def got_java(api):
        stats["peer_answer"] = str(api.greet("starloompy"))

    @mod.inter_mod.on_message
    def got_message(msg):
        stats["messages"] = stats.get("messages", 0) + 1
        mod.log.info("Starloom (Python) got message %s from %s: %s", msg.method, msg.sender, msg.payload)
        if msg.method == "hello":
            mod.inter_mod.send(msg.sender, "welcome", "Starloom (Python) is glad you are here")

    if ks.mods.is_loaded("starloom"):
        mod.inter_mod.send("starloom", "hello", "from Starloom (Python)")


def stage6_selftest(player):
    """Exercises the Python wrappers in a running world; returns {check: bool}."""
    r = {}
    r["tag"] = ks.Tags.contains("item", "starloompy:star_materials", shard_id()) and not ks.Tags.contains("item", "starloompy:star_materials", "minecraft:stick")
    r["enchant_tag"] = ks.Tags.contains("enchantment", "minecraft:non_treasure", star_edge.id) and ks.Tags.contains("enchantment", "starloompy:stargazer_enchantments", star_ward.id)
    r["mods"] = ks.mods.is_loaded("starloompy") and ks.mods.version("starloompy") is not None and "minecraft" in ks.mods.all()
    r["call"] = ks.mods.call("starloompy:api", "selftest") == "starloompy greets selftest"
    r["peer"] = (not ks.mods.is_loaded("starloom")) or stats.get("peer_answer") == "Starloom greets starloompy"
    blade = ks.item.get("starloompy:star_needle").stack(1)
    r["enchant"] = ks.Enchantments.apply(blade, star_edge.id, 2) and ks.Enchantments.level(blade, star_edge) == 2 \
        and ks.Enchantments.all(blade).get(star_edge.id) == 2 and star_edge.max_level == 3
    r["book"] = ks.Enchantments.level(ks.Enchantments.book(star_ward, 1), star_ward) == 1
    ks.Advancements.revoke(player, "starloompy:first_weave")
    before = ks.Advancements.has(player, "starloompy:first_weave")
    ks.Advancements.grant(player, "starloompy:first_weave")
    after = ks.Advancements.has(player, "starloompy:first_weave")
    ks.Advancements.revoke(player, "starloompy:first_weave")
    r["advancement"] = (not before) and after and not ks.Advancements.has(player, "starloompy:first_weave")
    r["biome_at"] = ks.Worldgen.biome_at(player.world, (0, 64, 0)) is not None
    # The smoke test fills this chunk with stone first so this works on superflat worlds.
    r["place"] = ks.Worldgen.place(player.world, "starloompy:star_ore", (46 * 16, 0, 46 * 16))
    return r


def shard_id():
    return "starloompy:star_shard"
