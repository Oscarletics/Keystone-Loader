package com.example.starloom;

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

/** Client entrypoint: runs only in the game client, after the common {@link Starloom} init. */
public final class StarloomClient implements ClientModInitializer {
    private static ModContext ctx;
    /** Last status received from the server (read by the client smoke test). */
    public static volatile String lastStatus;

    @Override
    public void initClient(ModContext context) {
        ctx = context;
        ctx.events().on(LifecycleEvents.CLIENT_TICK, e -> StarloomStats.CLIENT_TICKS.incrementAndGet());
        Gui.registerScreen(Identifier.of("starloom", "notes"), title -> SimpleScreen.panel(title,
                Text.literal("Feed a Star Shard to the loom to keep it weaving.").color(Color.WHITE),
                Text.literal("Sneak-use the loom to toggle its glow. Press J to weave.").color(Color.rgb(0xC8D0E8)),
                Text.literal("Click anywhere to close.").color(Color.rgb(0xAAAAAA))));
        KeyBinding.register(Identifier.of("starloom", "weave"), "J", "Starloom",
                () -> StarloomStats.KEY_PRESSES.incrementAndGet());
        Gui.hud(hud -> {
            StarloomStats.HUD_FRAMES.incrementAndGet();
            hud.fill(4, 46, 130, 64, 0x80101428);
            hud.text(8, 50, Text.literal("Starloom").color(Color.GOLD));
        });
        ctx.logger().info("Starloom client ready (side={})", ctx.side());
    }

    /** Sends a ping to the server; the answer arrives in {@link #onStatus}. @param message text */
    public static void ping(String message) { ctx.network().sendToServer(new StarloomPackets.Ping(message)); }

    static void onStatus(Player player, StarloomPackets.Status status) {
        lastStatus = status.reply;
        player.sendMessage(Text.literal("[Starloom] " + status.reply).color(Color.GOLD));
    }
}
