package com.example.glowberries;

import dev.keystone.api.Identifier;
import dev.keystone.api.Mod;
import dev.keystone.api.ModContext;
import dev.keystone.api.ModInitializer;
import dev.keystone.api.block.Block;
import dev.keystone.api.block.BlockDefinition;
import dev.keystone.api.config.ConfigSpec;
import dev.keystone.api.config.ModConfig;
import dev.keystone.api.event.PlayerEvents;
import dev.keystone.api.item.CreativeTabs;
import dev.keystone.api.item.Food;
import dev.keystone.api.item.Item;
import dev.keystone.api.item.ItemDefinition;
import dev.keystone.api.registry.Registries;
import dev.keystone.api.registry.RegistryRef;
import dev.keystone.api.text.Color;
import dev.keystone.api.text.Text;

/**
 * Example mod. It touches only the Keystone API, so the same jar is meant to run on every
 * supported game version.
 */
@Mod("glowberries")
public final class GlowBerries implements ModInitializer {
    private static final ConfigSpec SPEC = new ConfigSpec();
    private static final ConfigSpec.Key<Boolean> CHAT = SPEC.bool("chat_on_harvest", true, "Say 'Berries!' when a bush is harvested");
    private static final ConfigSpec.Key<Integer> PIE_COUNT = SPEC.integer("glow_command_pies", 1, 1, 64, "Pies given by /glow");

    /** Created during init, once a runtime exists. */
    static RegistryRef<Item> glowPie;
    static RegistryRef<Block> glowLamp;

    @Override
    public void init(ModContext ctx) {
        ModConfig config = ctx.config(SPEC);

        glowPie = Registries.items().register("glow_pie",
                ItemDefinition.builder().food(Food.of(8, 0.6f)).tab(CreativeTabs.FOOD).build());
        glowLamp = Registries.blocks().register("glow_lamp",
                BlockDefinition.builder().material(BlockDefinition.Material.GLASS).light(15).strength(0.3f).withItem().build());

        final Identifier berryBush = Identifier.parse("minecraft:sweet_berry_bush");
        ctx.events().on(PlayerEvents.BLOCK_BREAK, e -> {
            if (config.get(CHAT) && e.state().is(berryBush))
                e.player().sendMessage(Text.literal("Berries!").color(Color.GOLD));
        });

        ctx.commands().register("glow", (source, args) -> {
            if (source.player() == null) { source.reply(Text.literal("Players only")); return 0; }
            source.player().give(glowPie.get().stack(config.get(PIE_COUNT)));
            return 1;
        });
        ctx.logger().info("Glow Berries ready on Minecraft {} (side={})", ctx.features().gameVersion(), ctx.side());
    }
}
