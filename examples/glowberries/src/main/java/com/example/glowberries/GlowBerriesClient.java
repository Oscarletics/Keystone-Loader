package com.example.glowberries;

import dev.keystone.api.client.render.RenderLayer;
import dev.keystone.api.client.render.Rendering;
import dev.keystone.api.enchantment.Enchantments;

import dev.keystone.api.ClientModInitializer;
import dev.keystone.api.Identifier;
import dev.keystone.api.ModContext;
import dev.keystone.api.event.LifecycleEvents;
import dev.keystone.api.entity.Player;
import dev.keystone.api.client.KeyBinding;
import dev.keystone.api.gui.Gui;
import dev.keystone.api.gui.SimpleScreen;
import dev.keystone.api.text.Color;
import dev.keystone.api.text.Text;

/** Client entrypoint: runs only in the game client, after the common {@link GlowBerries} init. */
public final class GlowBerriesClient implements ClientModInitializer {
    private static ModContext ctx;
    /** Last status received from the server (read by the client smoke test). */
    public static volatile String lastStatus;

    @Override
    public void initClient(ModContext context) {
        ctx = context;
        ctx.events().on(LifecycleEvents.CLIENT_TICK, e -> GlowStats.CLIENT_TICKS.incrementAndGet());
        Gui.registerScreen(Identifier.of("glowberries", "info"), title -> SimpleScreen.panel(title,
                Text.literal("The Glow Jar stores one stack.").color(Color.WHITE),
                Text.literal("Sneak-use the jar to toggle its light.").color(Color.rgb(0xAAAAAA)),
                Text.literal("Click anywhere to close.").color(Color.rgb(0xAAAAAA))));
        KeyBinding.register(Identifier.of("glowberries", "chime"), "G", "Glow Berries",
                () -> GlowStats.KEY_PRESSES.incrementAndGet());
        Gui.hud(hud -> {
            GlowStats.HUD_FRAMES.incrementAndGet();
            hud.fill(4, 4, 130, 22, 0x80101018);
            hud.text(8, 8, Text.literal("Glow Berries").color(Color.GOLD));
        });
        // Rendering hooks: a spinning pie and label above the jar, a name tag over mites,
        // a lit blade model when enchanted, a tinted cap and tinted ore.
        Rendering.blockEntity(Identifier.of("glowberries", "glow_jar"), (be, r) -> {
            GlowStats.BER_FRAMES.incrementAndGet();
            float spin = ((r.gameTime() % 90) + r.partialTick()) * 4f;
            r.push().translate(0.5, 1.3, 0.5).rotateY(spin).item(Identifier.of("glowberries", "glow_pie")).pop();
            r.push().translate(0.5, 1.75, 0.5).text("Glow Jar", 0xFFFFE680).pop();
        });
        Rendering.entity(Identifier.of("glowberries", "glow_mite"), (e, r) -> {
            GlowStats.ENTITY_HOOK_FRAMES.incrementAndGet();
            r.push().translate(0, 0.8, 0).text("Glow Mite", 0xFF7CFF6A).pop();
        });
        Rendering.itemProperty(Identifier.of("glowberries", "glowing"), (stack, holder) -> {
            GlowStats.PROPERTY_CALLS.incrementAndGet();
            return Enchantments.level(stack, GlowWorld.GLOWING_EDGE) > 0 ? 1f : 0f;
        });
        Rendering.itemTint(Identifier.of("glowberries", "glow_cap"), (stack, layer) -> {
            GlowStats.TINT_CALLS.incrementAndGet();
            return 0xB8FFC0;
        });
        Rendering.blockTint(GlowWorld.GLOW_ORE, (state, pos) -> {
            GlowStats.BLOCK_TINT_CALLS.incrementAndGet();
            if (pos == null) return 0x7CFF6A;
            int shade = 0x30 + (((pos.x() * 31) ^ (pos.z() * 17) ^ (pos.y() * 7)) & 0x3F);
            return (shade << 16) | 0xFF00 | shade;
        });
        Rendering.blockLayer(Identifier.of("glowberries", "glow_jar"), RenderLayer.CUTOUT);
        ctx.logger().info("Glow Berries client ready (side={}, textures/models/lang come from this jar's assets/)", ctx.side());
    }

    /** Sends a ping to the server; the answer arrives in {@link #onStatus}. @param message text */
    public static void ping(String message) { ctx.network().sendToServer(new GlowPackets.Ping(message)); }

    static void onStatus(Player player, GlowPackets.Status status) {
        lastStatus = status.reply;
        player.sendMessage(Text.literal("[Glow Berries] server says: " + status.reply).color(Color.GOLD));
    }
}
