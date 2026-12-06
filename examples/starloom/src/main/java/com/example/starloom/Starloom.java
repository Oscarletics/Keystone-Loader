package com.example.starloom;

import dev.keystone.api.Identifier;
import dev.keystone.api.Mod;
import dev.keystone.api.ModContext;
import dev.keystone.api.ModInitializer;
import dev.keystone.api.block.Block;
import dev.keystone.api.block.BlockDefinition;
import dev.keystone.api.block.BlockEntityDefinition;
import dev.keystone.api.block.BooleanProperty;
import dev.keystone.api.config.ConfigScreens;
import dev.keystone.api.config.ConfigSpec;
import dev.keystone.api.config.ModConfig;
import dev.keystone.api.entity.Entities;
import dev.keystone.api.entity.EntityAttributes;
import dev.keystone.api.entity.MobModel;
import dev.keystone.api.entity.EntityBehaviours;
import dev.keystone.api.entity.EntityAi;
import dev.keystone.api.entity.EntityDefinition;
import dev.keystone.api.entity.EntityType;
import dev.keystone.api.event.EntityEvents;
import dev.keystone.api.event.PlayerEvents;
import dev.keystone.api.event.WorldEvents;
import dev.keystone.api.gui.MenuType;
import dev.keystone.api.gui.MenuHandler;
import dev.keystone.api.gui.MenuDefinition;
import dev.keystone.api.item.CreativeTabs;
import dev.keystone.api.effect.MobEffect;
import dev.keystone.api.effect.MobEffectDefinition;
import dev.keystone.api.item.ArmorMaterial;
import dev.keystone.api.item.ArmorSlot;
import dev.keystone.api.item.ToolTier;
import dev.keystone.api.item.ToolType;
import dev.keystone.api.particle.ParticleDefinition;
import dev.keystone.api.particle.Particles;
import dev.keystone.api.particle.ParticleType;
import dev.keystone.api.sound.Sound;
import dev.keystone.api.sound.SoundDefinition;
import dev.keystone.api.sound.SoundEvent;
import dev.keystone.api.item.Item;
import dev.keystone.api.item.ItemDefinition;
import dev.keystone.api.network.Networking;
import dev.keystone.api.registry.Registries;
import dev.keystone.api.registry.RegistryRef;
import dev.keystone.api.text.Color;
import dev.keystone.api.text.Text;
import dev.keystone.api.world.Interaction;

/**
 * Starloom: a stargazer's workbench. The same features exist in the Python sibling
 * at {@code examples/starloom-python}. This jar talks only to the Keystone API.
 */
@Mod("starloom")
public final class Starloom implements ModInitializer {
    private static final ConfigSpec SPEC = new ConfigSpec();
    private static final ConfigSpec.Key<Integer> SHARD_COUNT = SPEC.integer("shards_per_command", 4, 1, 64, "Shards given by /starloom");
    private static final ConfigSpec.Key<Boolean> SHARD_ON_AMETHYST = SPEC.bool("shard_on_amethyst", true, "Breaking an amethyst cluster also yields a Star Shard");
    private static final ConfigSpec.Key<String> LOOSE_MESSAGE = SPEC.string("loose_message", "A shard of starlight comes loose.", "Chat shown when an amethyst cluster yields a shard");

    static RegistryRef<Item> starShard;
    static RegistryRef<Block> starGlass;
    static RegistryRef<Block> starLoom;
    static RegistryRef<Block> starOre;
    static volatile ModContext context;
    static RegistryRef<MenuType> starLoomMenu;
    static RegistryRef<Item> starNeedle;
    static RegistryRef<Item> starCirclet;
    static RegistryRef<SoundEvent> starChime;
    static RegistryRef<MobEffect> starblessed;
    static RegistryRef<ParticleType> starGlint;
    static RegistryRef<EntityType> starMite;
    static RegistryRef<EntityType> starBolt;
    /** Shared {@code lit} property for {@code star_loom}. */
    public static final BooleanProperty LIT = BooleanProperty.of("lit");

    @Override
    public void init(ModContext ctx) {
        SPEC.syncToClients();
        final ModConfig config = ctx.config(SPEC);

        starShard = Registries.items().register("star_shard",
                ItemDefinition.builder().tab(CreativeTabs.MISC).build());
        starGlass = Registries.blocks().register("star_glass",
                BlockDefinition.builder().material(BlockDefinition.Material.GLASS).light(10).strength(0.3f).withItem().build());
        starLoom = Registries.blocks().register("star_loom",
                BlockDefinition.builder().material(BlockDefinition.Material.WOOD).light(12).strength(1.5f).withItem()
                        .property(LIT)
                        .onUse((world, pos, state, player, hand, stack) -> {
                            player.openMenu(starLoomMenu, Text.literal("Starloom"), pos);
                            return Interaction.SUCCESS;
                        })
                        .blockEntity(BlockEntityDefinition.builder().ticking(be -> {
                            be.data().putInt("ticks", be.data().getInt("ticks", 0) + 1);
                            StarloomStats.LOOM_TICKS.incrementAndGet();
                        }).build())
                        .build());
        starOre = Registries.blocks().register("star_ore",
                BlockDefinition.builder().material(BlockDefinition.Material.STONE).strength(3.0f).requiresTool().light(4).withItem().build());
        starLoomMenu = Registries.menus().register("star_loom", MenuDefinition.builder().slots(1).playerInventory()
                .handler(MenuHandler.of(m -> StarloomStats.MENU_OPENED.incrementAndGet(), null)).build());

        starNeedle = Registries.items().register("star_needle",
                ItemDefinition.builder().tool(ToolType.SWORD, ToolTier.IRON).tab(CreativeTabs.COMBAT).build());
        starCirclet = Registries.items().register("star_circlet",
                ItemDefinition.builder().armor(ArmorSlot.HEAD, ArmorMaterial.IRON).tab(CreativeTabs.COMBAT).build());
        starChime = Registries.sounds().register("star_chime", SoundDefinition.of());
        starblessed = Registries.effects().register("starblessed", MobEffectDefinition.builder()
                .color(0xF0C84A).beneficial(true)
                .onTick((entity, amp) -> StarloomStats.EFFECT_TICKS.incrementAndGet())
                .build());
        starGlint = Registries.particles().register("star_glint", ParticleDefinition.of());
        starMite = Registries.entities().register("star_mite", EntityDefinition.mob()
                .size(0.4f, 0.5f)
                .attributes(EntityAttributes.builder().health(8).movementSpeed(0.25).followRange(16).build())
                .spawnEgg(0xF4D35E, 0x3D2B6B)
                .model(starModel())
                .naturalSpawn(5, 1, 2, Identifier.parse("minecraft:plains"), Identifier.parse("minecraft:forest"))
                .ai(EntityAi.builder().floatGoal(0).panic(1, 1.25).wander(2, 1.0).lookAtPlayer(3, 8.0f).lookAround(4)
                        .custom(5, EntityBehaviours.ticking(e -> {
                            int ticks = e.data().getInt("starloom:ai_ticks", 0) + 1;
                            e.data().putInt("starloom:ai_ticks", ticks);
                            if (ticks % 40 == 0) e.push(0, 0.3, 0);
                        })).build())
                .onTick(e -> { e.data().putInt("starloom:ticks", e.data().getInt("starloom:ticks", 0) + 1); StarloomStats.MITE_TICKS.incrementAndGet(); })
                .build());
        starBolt = Registries.entities().register("star_bolt", EntityDefinition.projectile()
                .size(0.25f, 0.25f)
                .projectileItem(Identifier.of("starloom", "star_shard"))
                .build());

        final Identifier amethyst = Identifier.parse("minecraft:amethyst_cluster");
        ctx.events().on(PlayerEvents.JOIN, e -> ctx.logger().info("Starloom: {} arrived at the loft", e.player().name()));
        ctx.events().on(PlayerEvents.LEAVE, e -> ctx.logger().info("Starloom: {} left the loft", e.player().name()));
        ctx.events().on(PlayerEvents.BLOCK_BREAK, e -> {
            if (config.get(SHARD_ON_AMETHYST) && e.state().is(amethyst)) {
                e.player().give(starShard.get().stack(1));
                dev.keystone.api.block.PersistentData data = e.world().data();
                data.putInt("starloom:shards", data.getInt("starloom:shards", 0) + 1);
                e.player().data().putInt("starloom:shards", e.player().data().getInt("starloom:shards", 0) + 1);
                e.player().sendMessage(Text.literal(config.get(LOOSE_MESSAGE)).color(Color.GOLD));
            }
        });
        ctx.events().on(PlayerEvents.USE_ITEM, e -> {
            StarloomStats.USE_ITEM.incrementAndGet();
            if (e.stack() != null && e.stack().item().id().equals(starNeedle.get().id())) applyWeave(e.player());
        });
        ctx.events().on(PlayerEvents.BLOCK_INTERACT, e -> {
            StarloomStats.BLOCK_INTERACT.incrementAndGet();
            // Vanilla does not call onUse when the player is sneaking, so the light toggle lives here.
            if (e.player().sneaking() && e.state().is(starLoom.get().id())) {
                e.world().setBlock(e.pos(), e.state().with(LIT, !Boolean.TRUE.equals(e.state().get(LIT))));
                e.setCancelled(true);
            }
        });
        ctx.events().on(PlayerEvents.DAMAGE, e -> StarloomStats.DAMAGE.incrementAndGet());
        ctx.events().on(WorldEvents.CHUNK_LOAD, e -> StarloomStats.CHUNK_LOAD.incrementAndGet());
        ctx.events().on(EntityEvents.SPAWN, e -> {
            if (starMite.get().id().equals(e.entity().typeId())) StarloomStats.ENTITY_SPAWN.incrementAndGet();
        });

        ctx.commands().register("starloom", (source, args) -> {
            if (source.player() == null) { source.reply(Text.literal("Players only")); return 0; }
            if (args.length > 0 && "screen".equals(args[0])) {
                StarloomStats.SCREEN_COMMAND.incrementAndGet();
                source.player().openSimpleScreen(Identifier.of("starloom", "notes"), Text.literal("Starloom notes"));
                return 1;
            }
            if (args.length > 0 && "weave".equals(args[0])) {
                applyWeave(source.player());
                return 1;
            }
            if (args.length > 0 && "data".equals(args[0])) {
                StarloomStats.DATA_CHECKS.incrementAndGet();
                dev.keystone.api.block.PersistentData w = source.player().world().data();
                int n = w.getInt("starloom:data_checks", 0) + 1;
                w.putInt("starloom:data_checks", n);
                int p = source.player().data().getInt("starloom:data_checks", 0) + 1;
                source.player().data().putInt("starloom:data_checks", p);
                source.reply(Text.literal("Starloom data world=" + n + " player=" + p + " shards=" + w.getInt("starloom:shards", 0)));
                return 1;
            }
            if (args.length > 0 && "config".equals(args[0])) {
                ConfigScreens.open(source.player(), "starloom");
                return 1;
            }
            if (args.length > 0 && "mite".equals(args[0])) {
                dev.keystone.api.entity.Player p = source.player();
                Entities.spawn(p.world(), starMite.get().id(), p.x(), p.y(), p.z());
                Registries.items().get(Identifier.of("starloom", "star_mite_spawn_egg"))
                        .ifPresent(item -> p.give(item.stack(1)));
                return 1;
            }
            if (args.length > 0 && "bolt".equals(args[0])) {
                dev.keystone.api.entity.Player p = source.player();
                Entities.shoot(p, starBolt.get().id());
                return 1;
            }
            if (args.length > 0 && "tour".equals(args[0])) {
                tour(source.player());
                return 1;
            }
            int n = config.get(SHARD_COUNT);
            source.player().give(starShard.get().stack(n));
            source.player().give(starNeedle.get().stack(1));
            source.player().give(starCirclet.get().stack(1));
            ctx.network().sendTo(source.player(), new StarloomPackets.Status("loom ready", n));
            return 1;
        });

        final Networking net = ctx.network();
        net.register("status", StarloomPackets.Status.class, Networking.Direction.TO_CLIENT, StarloomPackets.Status.CODEC,
                (status, player) -> StarloomClient.onStatus(player, status));
        net.register("ping", StarloomPackets.Ping.class, Networking.Direction.TO_SERVER, StarloomPackets.Ping.CODEC, (ping, player) -> {
            ctx.logger().info("Starloom ping from {}: {}", player.name(), ping.message);
            net.sendTo(player, new StarloomPackets.Status("pong: " + ping.message, config.get(SHARD_COUNT)));
        });

        context = ctx;
        StarloomWorld.init(ctx);
        ctx.logger().info("Starloom is ready on Minecraft {} (side={})", ctx.features().gameVersion(), ctx.side());
    }

    /** Hands out one of everything the loft adds, enchanted where it can be. */
    static void tour(dev.keystone.api.entity.Player p) {
        dev.keystone.api.item.ItemStack needle = starNeedle.get().stack(1);
        enchantIfAllowed(needle, StarloomWorld.STAR_EDGE, 2);
        enchantIfAllowed(needle, Identifier.of("minecraft", "unbreaking"), 2);
        enchantIfAllowed(needle, Identifier.of("minecraft", "looting"), 1);
        dev.keystone.api.item.ItemStack circlet = starCirclet.get().stack(1);
        enchantIfAllowed(circlet, StarloomWorld.STAR_WARD, 2);
        enchantIfAllowed(circlet, Identifier.of("minecraft", "protection"), 1);
        p.give(needle);
        p.give(circlet);
        p.give(starShard.get().stack(4));
        giveBlock(p, "star_ore", 4);
        giveBlock(p, "star_loom", 1);
        giveBlock(p, "star_glass", 4);
        p.sendMessage(Text.literal("Starloom tour kit: enchanted needle and circlet, ore, shards, loom and glass.").color(Color.GOLD));
    }

    /** Applies an enchantment only where the table, anvil and /enchant would allow it, so the tour shows real eligibility. */
    private static void enchantIfAllowed(dev.keystone.api.item.ItemStack stack, Identifier id, int level) {
        if (dev.keystone.api.enchantment.Enchantments.canApply(stack, id)) dev.keystone.api.enchantment.Enchantments.apply(stack, id, level);
    }

    private static void giveBlock(dev.keystone.api.entity.Player p, String path, int count) {
        Registries.items().get(Identifier.of("starloom", path)).ifPresent(item -> p.give(item.stack(count)));
    }

    static void applyWeave(dev.keystone.api.entity.Player player) {
        StarloomStats.WEAVE.incrementAndGet();
        dev.keystone.api.data.Advancements.grant(player, StarloomWorld.FIRST_WEAVE);
        if (context != null) StarloomWorld.announceWeave(context, player.name());
        Sound.play(player, starChime.get().id(), 1.0f, 1.0f);
        if (player.world() != null) {
            Particles.spawn(player.world(), starGlint.get().id(),
                    player.x(), player.y() + 1.0, player.z(), 16);
        }
        player.addEffect(starblessed.get().id(), 200, 0);
    }

    /** A taller pointed mite, distinct from the shared default shape, using the original 64×32 texture. */
    private static MobModel starModel() {
        return MobModel.builder().textureSize(64, 32)
                .box("body", 0, 16, 0, -3, 0, -3, 6, 8, 6, 0, 0)
                .box("spike", 0, 24, 0, -1, 0, -1, 2, 4, 2, 24, 0)
                .box("leg_fl", -2.5f, 19, -2.5f, -1, 0, -1, 2, 3, 2, 40, 0, MobModel.Swing.LEG_A)
                .box("leg_fr", 2.5f, 19, -2.5f, -1, 0, -1, 2, 3, 2, 40, 0, MobModel.Swing.LEG_B)
                .box("leg_bl", -2.5f, 19, 2.5f, -1, 0, -1, 2, 3, 2, 40, 0, MobModel.Swing.LEG_B)
                .box("leg_br", 2.5f, 19, 2.5f, -1, 0, -1, 2, 3, 2, 40, 0, MobModel.Swing.LEG_A)
                .build();
    }
}
