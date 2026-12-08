"""Common entrypoint: runs on the dedicated server and in the game client."""
import keystone as ks

# Filled in by init(); handlers use them later.
pie = lamp = status = venom_bite = None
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


    ore = mod.blocks.register("python_ore", material=ks.materials.STONE, strength=3.0, light=3, requires_tool=True)
    stage6(mod, fang, mite)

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
        if args and args[0] == "stage6":
            if not source.has_permission(2):  # a developer self-test: operators only
                source.reply("Python Berries: you do not have permission to run the stage6 self-test (operators only)")
                return 0
            stats["stage6"] = stage6_selftest(player)
            source.reply("Python stage 6 self-test: %s" % stats["stage6"])
            return 1
        if args and args[0] == "mite":
            ks.Entities.spawn(player.world, mite.id, player.x, player.y, player.z)
            player.give("pythonberries:python_mite_spawn_egg", 1)
            return 1
        stats["commands"] += 1
        n = cfg.pies_per_command
        player.give(pie, n)
        blade = fang.stack(1)
        ks.Enchantments.apply(blade, venom_bite.id, 2)
        player.give(blade)
        player.send(ks.Text("Here are %d Python Pies, %s!" % (n, player.name), ks.Color.GOLD))
        status.send(player, {"pies": n, "bushes": stats["bushes"], "msg": "hello from Python"})
        return n

    mod.log.info("Python Berries registered %s, %s and %s (side=%s)", pie.id, lamp.id, jar.id, mod.side)


def stage6(mod, fang, mite):
    """Recipes, tags, loot, advancements, worldgen, an enchantment and cross-mod hooks."""
    global venom_bite

    # Recipes (written into Keystone's generated data pack in the right format for each Minecraft version).
    mod.recipes.shapeless("python_pie_quick", ["minecraft:sweet_berries", "minecraft:sweet_berries", "minecraft:wheat"], pie.id)
    mod.recipes.shaped("python_jar", ["GSG", "G G", "GGG"], {"G": "minecraft:glass", "S": "minecraft:slime_ball"}, "pythonberries:python_jar")
    mod.recipes.smelting("python_pie_from_ore", "pythonberries:python_ore", pie.id, xp=0.2)
    mod.recipes.stonecutting("snake_lamp_from_glass", "minecraft:glass", lamp.id)

    # Tags: our own, and adding to vanilla ones (vanilla entries are kept).
    mod.tags.add("item", "snake_foods", pie.id, "minecraft:sweet_berries")
    mod.tags.add("block", "minecraft:mineable/pickaxe", "pythonberries:python_ore")
    mod.tags.add("block", "minecraft:needs_stone_tool", "pythonberries:python_ore")

    # Loot tables: block and entity drops, and an extra pool injected into a vanilla chest.
    mod.loot.block_drops("pythonberries:python_ore", pie.id, 1, 2)
    mod.loot.entity_drops(mite, "minecraft:sweet_berries", 0, 2)
    mod.loot.inject("minecraft:chests/abandoned_mineshaft", ks.LootPool(1).item(pie.id, 1, 1, 3))

    # Advancements: a new tab and a code-granted child.
    mod.advancements.register("root", icon=pie.id, title_key="advancements.pythonberries.root.title",
                              description_key="advancements.pythonberries.root.description",
                              background="minecraft:block/moss_block", criteria={"pie": ks.has_item(pie.id)})
    mod.advancements.register("snake_charmer", icon="pythonberries:python_mite_spawn_egg", parent="root",
                              title="Snake Charmer", description="Befriend a Python Mite", frame="goal",
                              criteria={"befriended": ks.IMPOSSIBLE}, reward_xp=10)

    # Worldgen: an ore, a plant patch and biome changes.
    mod.worldgen.ore("python_ore", "pythonberries:python_ore", vein_size=6, veins_per_chunk=6, height=(-16, 48),
                     biomes=ks.biomes.overworld().excluding("#minecraft:is_ocean"))
    mod.worldgen.patch("python_berry_patch", "minecraft:sweet_berry_bush", only_on="minecraft:grass_block", tries=24,
                       rarity=4, biomes=ks.biomes.of("#minecraft:is_taiga", "minecraft:forest"))
    mod.biomes.remove_feature("minecraft:snowy_plains", "minecraft:ore_coal_upper")
    mod.biomes.add_spawn("minecraft:forest", "minecraft:rabbit", "creature", 4, 2, 3)
    mod.biomes.remove_spawn("minecraft:forest", "minecraft:wolf")

    # An enchantment with code-driven behaviour.
    def venom_hit(attacker, target, level):
        stats["venom_hits"] = stats.get("venom_hits", 0) + 1
        target.add_effect("minecraft:poison", 60 * level, 0)

    venom_bite = mod.enchantments.register("venom_bite", target="weapon", max_level=2, weight=2,
                                           damage_bonus=lambda level, target: 1.0 * level, on_hit=venom_hit)

    # Cross-mod: publish an API, use another mod's API when it shows up, and exchange messages.
    ks.mods.provide("pythonberries:api", lambda name: "pythonberries greets " + str(name))

    @ks.mods.when_available("glowberries:api")
    def got_glow(api):
        stats["glow_answer"] = str(api.greet("pythonberries"))

    @mod.inter_mod.on_message
    def got_message(msg):
        stats["messages"] = stats.get("messages", 0) + 1
        if msg.method == "ping":
            mod.inter_mod.send(msg.sender, "pong", "from Python")

    if ks.mods.is_loaded("glowberries"):
        mod.inter_mod.send("glowberries", "ping", "hello from Python")


def stage6_selftest(player):
    """Exercises the Python wrappers in a running world; returns {check: bool}."""
    r = {}
    r["tag"] = ks.Tags.contains("item", "pythonberries:snake_foods", pie.id) and not ks.Tags.contains("item", "pythonberries:snake_foods", lamp.id)
    r["mods"] = ks.mods.is_loaded("pythonberries") and ks.mods.version("pythonberries") is not None and "minecraft" in ks.mods.all()
    r["call"] = ks.mods.call("pythonberries:api", "selftest") == "pythonberries greets selftest"
    r["glow_api"] = (not ks.mods.is_loaded("glowberries")) or stats.get("glow_answer") == "Glow Berries greets pythonberries"
    blade = ks.item.get("pythonberries:python_fang").stack(1)
    r["enchant"] = ks.Enchantments.apply(blade, venom_bite.id, 2) and ks.Enchantments.level(blade, venom_bite) == 2 \
        and ks.Enchantments.all(blade).get(venom_bite.id) == 2 and venom_bite.max_level == 2
    r["book"] = ks.Enchantments.level(ks.Enchantments.book(venom_bite, 1), venom_bite) == 1
    ks.Advancements.revoke(player, "pythonberries:snake_charmer")
    before = ks.Advancements.has(player, "pythonberries:snake_charmer")
    ks.Advancements.grant(player, "pythonberries:snake_charmer")
    after = ks.Advancements.has(player, "pythonberries:snake_charmer")
    ks.Advancements.revoke(player, "pythonberries:snake_charmer")
    r["advancement"] = (not before) and after and not ks.Advancements.has(player, "pythonberries:snake_charmer")
    r["biome_at"] = ks.Worldgen.biome_at(player.world, (0, 64, 0)) is not None
    # The smoke test fills chunk 44,44 with stone first so this works on superflat worlds.
    r["place"] = ks.Worldgen.place(player.world, "pythonberries:python_ore", (44 * 16, 0, 44 * 16))
    return r
