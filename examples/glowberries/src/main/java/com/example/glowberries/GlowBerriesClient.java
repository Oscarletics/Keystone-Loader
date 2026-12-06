package com.example.glowberries;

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
        ctx.logger().info("Glow Berries client ready (side={}, textures/models/lang come from this jar's assets/)", ctx.side());
    }

    /** Sends a ping to the server; the answer arrives in {@link #onStatus}. @param message text */
    public static void ping(String message) { ctx.network().sendToServer(new GlowPackets.Ping(message)); }

    static void onStatus(Player player, GlowPackets.Status status) {
        lastStatus = status.reply;
        player.sendMessage(Text.literal("[Glow Berries] server says: " + status.reply).color(Color.GOLD));
    }
}
