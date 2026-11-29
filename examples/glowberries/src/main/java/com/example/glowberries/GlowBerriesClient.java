package com.example.glowberries;

import dev.keystone.api.ClientModInitializer;
import dev.keystone.api.ModContext;
import dev.keystone.api.event.LifecycleEvents;
import dev.keystone.api.entity.Player;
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
        ctx.logger().info("Glow Berries client ready (side={}, textures/models/lang come from this jar's assets/)", ctx.side());
    }

    /** Sends a ping to the server; the answer arrives in {@link #onStatus}. @param message text */
    public static void ping(String message) { ctx.network().sendToServer(new GlowPackets.Ping(message)); }

    static void onStatus(Player player, GlowPackets.Status status) {
        lastStatus = status.reply;
        player.sendMessage(Text.literal("[Glow Berries] server says: " + status.reply).color(Color.GOLD));
    }
}
