package com.example.glowberries;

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
import dev.keystone.api.entity.EntityBehaviours;
import dev.keystone.api.entity.EntityAi;
import dev.keystone.api.entity.EntityDefinition;
import dev.keystone.api.entity.EntityType;
import dev.keystone.api.event.EntityEvents;
import dev.keystone.api.event.LifecycleEvents;
import dev.keystone.api.event.PlayerEvents;
import dev.keystone.api.event.WorldEvents;
import dev.keystone.api.gui.MenuType;
import dev.keystone.api.gui.MenuHandler;
import dev.keystone.api.gui.MenuDefinition;
import dev.keystone.api.item.CreativeTabs;
import dev.keystone.api.item.Food;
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
 * Example mod. It touches only the Keystone API, so the same jar is meant to run on every
 * supported game version.
 */
@Mod("glowberries")
public final class GlowBerries implements ModInitializer {
    private static final ConfigSpec SPEC = new ConfigSpec();
    private static final ConfigSpec.Key<Boolean> CHAT = SPEC.bool("chat_on_harvest", true, "Say a message when a bush is harvested");
    private static final ConfigSpec.Key<Integer> PIE_COUNT = SPEC.integer("glow_command_pies", 1, 1, 64, "Pies given by /glow");
    private static final ConfigSpec.Key<String> CHAT_TEXT = SPEC.string("harvest_message", "Berries!", "Chat shown when harvesting if chat_on_harvest is on");

    /** Created during init, once a runtime exists. */
    static RegistryRef<Item> glowPie;
    static RegistryRef<Block> glowLamp;
    static RegistryRef<Block> glowJar;
    static RegistryRef<MenuType> glowJarMenu;
    static RegistryRef<Item> glowBlade;
    static RegistryRef<Item> glowCap;
    static RegistryRef<SoundEvent> glowChime;
    static RegistryRef<MobEffect> glowBoost;
    static RegistryRef<ParticleType> glowSpark;
    static RegistryRef<EntityType> glowMite;
    static RegistryRef<Block> glowOre;
    /** Shared {@code lit} property for {@code glow_jar}. */
    public static final BooleanProperty LIT = BooleanProperty.of("lit");

    @Override
    public void init(ModContext ctx) {
        SPEC.syncToClients();
        ModConfig config = ctx.config(SPEC);

        glowPie = Registries.items().register("glow_pie",
                ItemDefinition.builder().food(Food.of(8, 0.6f)).tab(CreativeTabs.FOOD).build());
        glowLamp = Registries.blocks().register("glow_lamp",
                BlockDefinition.builder().material(BlockDefinition.Material.GLASS).light(15).strength(0.3f).withItem().build());
        glowJar = Registries.blocks().register("glow_jar",
                BlockDefinition.builder().material(BlockDefinition.Material.GLASS).light(12).strength(0.3f).withItem()
                        .property(LIT)
                        .onUse((world, pos, state, player, hand, stack) -> {
                            player.openMenu(glowJarMenu, Text.literal("Glow Jar"), pos);
                            return Interaction.SUCCESS;
                        })
                        .blockEntity(BlockEntityDefinition.builder().ticking(be -> {
                            be.data().putInt("ticks", be.data().getInt("ticks", 0) + 1);
                            GlowStats.JAR_TICKS.incrementAndGet();
                        }).build())
                        .build());
        glowJarMenu = Registries.menus().register("glow_jar", MenuDefinition.builder().slots(1).playerInventory()
                .handler(MenuHandler.of(m -> GlowStats.MENU_OPENED.incrementAndGet(), null)).build());

        glowBlade = Registries.items().register("glow_blade",
                ItemDefinition.builder().tool(ToolType.SWORD, ToolTier.IRON).tab(CreativeTabs.COMBAT).build());
        glowCap = Registries.items().register("glow_cap",
                ItemDefinition.builder().armor(ArmorSlot.HEAD, ArmorMaterial.IRON).tab(CreativeTabs.COMBAT).build());
        glowChime = Registries.sounds().register("glow_chime", SoundDefinition.of());
        glowBoost = Registries.effects().register("glow_boost", MobEffectDefinition.builder()
                .color(0x66FF88).beneficial(true)
                .onTick((entity, amp) -> GlowStats.EFFECT_TICKS.incrementAndGet())
                .build());
        glowSpark = Registries.particles().register("glow_spark", ParticleDefinition.of());
        glowMite = Registries.entities().register("glow_mite", EntityDefinition.mob()
                .size(0.4f, 0.4f)
                .attributes(EntityAttributes.builder().health(8).movementSpeed(0.28).followRange(12).build())
                .spawnEgg(0x7CFF6A, 0x2A6B22)
                .naturalSpawn(6, 1, 2)
                .ai(EntityAi.builder().floatGoal(0).panic(1, 1.25).wander(2, 1.0).lookAtPlayer(3, 8.0f).lookAround(4)
                        .custom(5, EntityBehaviours.ticking(e ->
                                e.data().putInt("glowberries:ai_ticks", e.data().getInt("glowberries:ai_ticks", 0) + 1)))
                        .build())
                .onTick(e -> { e.data().putInt("glowberries:ticks", e.data().getInt("glowberries:ticks", 0) + 1); GlowStats.MITE_TICKS.incrementAndGet(); })
                .build());

        glowOre = Registries.blocks().register("glow_ore",
                BlockDefinition.builder().material(BlockDefinition.Material.STONE).strength(3.0f).requiresTool().light(5).withItem().build());
        GlowWorld.init(ctx);

        final Identifier berryBush = Identifier.parse("minecraft:sweet_berry_bush");
        ctx.events().on(PlayerEvents.JOIN, e -> ctx.logger().info("Glow Berries: {} joined", e.player().name()));
        ctx.events().on(PlayerEvents.LEAVE, e -> ctx.logger().info("Glow Berries: {} left", e.player().name()));
        ctx.events().on(PlayerEvents.BLOCK_BREAK, e -> {
            if (e.state().is(berryBush)) {
                dev.keystone.api.block.PersistentData data = e.world().data();
                data.putInt("glowberries:harvests", data.getInt("glowberries:harvests", 0) + 1);
                e.player().data().putInt("glowberries:harvests", e.player().data().getInt("glowberries:harvests", 0) + 1);
                if (config.get(CHAT))
                    e.player().sendMessage(Text.literal(config.get(CHAT_TEXT)).color(Color.GOLD));
            }
        });
        ctx.events().on(PlayerEvents.USE_ITEM, e -> {
            GlowStats.USE_ITEM.incrementAndGet();
            if (e.stack() != null && e.stack().item().id().equals(glowBlade.get().id())) applyFx(e.player());
        });
        ctx.events().on(PlayerEvents.BLOCK_INTERACT, e -> {
            GlowStats.BLOCK_INTERACT.incrementAndGet();
            // Vanilla does not call onUse when the player is sneaking, so the light toggle lives here.
            if (e.player().sneaking() && e.state().is(glowJar.get().id())) {
                e.world().setBlock(e.pos(), e.state().with(LIT, !Boolean.TRUE.equals(e.state().get(LIT))));
                e.setCancelled(true);
            }
        });
        ctx.events().on(PlayerEvents.DAMAGE, e -> GlowStats.DAMAGE.incrementAndGet());
        ctx.events().on(WorldEvents.CHUNK_LOAD, e -> GlowStats.CHUNK_LOAD.incrementAndGet());
        ctx.events().on(EntityEvents.SPAWN, e -> {
            if (glowMite.get().id().equals(e.entity().typeId())) GlowStats.ENTITY_SPAWN.incrementAndGet();
        });

        ctx.commands().register("glow", (source, args) -> {
            if (source.player() == null) { source.reply(Text.literal("Players only")); return 0; }
            if (args.length > 0 && "screen".equals(args[0])) {
                GlowStats.SCREEN_COMMAND.incrementAndGet();
                source.player().openSimpleScreen(Identifier.of("glowberries", "info"), Text.literal("Glow Berries"));
                return 1;
            }
            if (args.length > 0 && "fx".equals(args[0])) {
                applyFx(source.player());
                return 1;
            }
            if (args.length > 0 && "data".equals(args[0])) {
                GlowStats.DATA_CHECKS.incrementAndGet();
                dev.keystone.api.block.PersistentData w = source.player().world().data();
                int n = w.getInt("glowberries:data_checks", 0) + 1;
                w.putInt("glowberries:data_checks", n);
                int p = source.player().data().getInt("glowberries:data_checks", 0) + 1;
                source.player().data().putInt("glowberries:data_checks", p);
                source.reply(Text.literal("Glow data world=" + n + " player=" + p + " harvests=" + w.getInt("glowberries:harvests", 0)));
                return 1;
            }
            if (args.length > 0 && "config".equals(args[0])) {
                ConfigScreens.open(source.player(), "glowberries");
                return 1;
            }
            if (args.length > 0 && "mite".equals(args[0])) {
                dev.keystone.api.entity.Player p = source.player();
                Entities.spawn(p.world(), glowMite.get().id(), p.x(), p.y(), p.z());
                dev.keystone.api.data.Advancements.grant(p, Identifier.of("glowberries", "mite_friend"));
                Registries.items().get(Identifier.of("glowberries", "glow_mite_spawn_egg"))
                        .ifPresent(item -> p.give(item.stack(1)));
                return 1;
            }
            source.player().give(glowPie.get().stack(config.get(PIE_COUNT)));
            dev.keystone.api.item.ItemStack blade = glowBlade.get().stack(1);
            dev.keystone.api.enchantment.Enchantments.apply(blade, GlowWorld.GLOWING_EDGE, 2);
            source.player().give(blade);
            source.player().give(glowCap.get().stack(1));
            return 1;
        });
        // Networking: registered on both sides; handlers run on the receiving side's game thread.
        final Networking net = ctx.network();
        net.register("status", GlowPackets.Status.class, Networking.Direction.TO_CLIENT, GlowPackets.Status.CODEC,
                (status, player) -> GlowBerriesClient.onStatus(player, status));
        net.register("ping", GlowPackets.Ping.class, Networking.Direction.TO_SERVER, GlowPackets.Ping.CODEC, (ping, player) -> {
            ctx.logger().info("Ping from {}: {}", player.name(), ping.message);
            net.sendTo(player, new GlowPackets.Status("pong: " + ping.message, config.get(PIE_COUNT)));
        });

        ctx.logger().info("Glow Berries ready on Minecraft {} (side={})", ctx.features().gameVersion(), ctx.side());
    }

    static void applyFx(dev.keystone.api.entity.Player player) {
        GlowStats.FX.incrementAndGet();
        Sound.play(player, glowChime.get().id(), 1.0f, 1.0f);
        if (player.world() != null) {
            Particles.spawn(player.world(), glowSpark.get().id(),
                    player.x(), player.y() + 1.0, player.z(), 16);
        }
        player.addEffect(glowBoost.get().id(), 200, 0);
    }
}
