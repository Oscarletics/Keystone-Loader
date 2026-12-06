package com.example.starloom;

import dev.keystone.api.ClientModInitializer;
import dev.keystone.api.Identifier;
import dev.keystone.api.ModContext;
import dev.keystone.api.event.LifecycleEvents;
import dev.keystone.api.entity.Player;
import dev.keystone.api.client.KeyBinding;
import dev.keystone.api.client.render.RenderLayer;
import dev.keystone.api.client.render.Rendering;
import dev.keystone.api.enchantment.Enchantments;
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
        // Rendering: a slowly turning shard and label over the loom, a name tag over mites, a glowing needle when it
        // carries Star Edge, a cool tint on the circlet and a shimmer across the ore.
        Rendering.blockEntity(Identifier.of("starloom", "star_loom"), (be, r) -> {
            StarloomStats.BER_FRAMES.incrementAndGet();
            float spin = ((r.gameTime() % 120) + r.partialTick()) * 3f;
            r.push().translate(0.5, 1.25, 0.5).rotateY(spin).item(Identifier.of("starloom", "star_shard")).pop();
            r.push().translate(0.5, 1.7, 0.5).text("Starloom", 0xFFF0C84A).pop();
        });
        Rendering.entity(Identifier.of("starloom", "star_mite"), (e, r) -> {
            StarloomStats.ENTITY_HOOK_FRAMES.incrementAndGet();
            r.push().translate(0, 0.85, 0).text("Star Mite", 0xFFF4D35E).pop();
        });
        Rendering.itemProperty(Identifier.of("starloom", "woven"), (stack, holder) -> {
            StarloomStats.PROPERTY_CALLS.incrementAndGet();
            return Enchantments.level(stack, StarloomWorld.STAR_EDGE) > 0 ? 1f : 0f;
        });
        Rendering.itemTint(Identifier.of("starloom", "star_circlet"), (stack, layer) -> {
            StarloomStats.TINT_CALLS.incrementAndGet();
            return 0xCFE0FF;
        });
        Rendering.blockTint(StarloomWorld.STAR_ORE, (state, pos) -> {
            StarloomStats.BLOCK_TINT_CALLS.incrementAndGet();
            if (pos == null) return 0x9C8CFF;
            int shade = (((pos.x() * 31) ^ (pos.z() * 17) ^ (pos.y() * 7)) & 0x3F);
            return ((0x90 + shade) << 16) | ((0x80 + (shade >> 1)) << 8) | 0xFF;
        });
        Rendering.blockLayer(Identifier.of("starloom", "star_loom"), RenderLayer.CUTOUT);
        ctx.logger().info("Starloom client ready (side={})", ctx.side());
    }

    /** Sends a ping to the server; the answer arrives in {@link #onStatus}. @param message text */
    public static void ping(String message) { ctx.network().sendToServer(new StarloomPackets.Ping(message)); }

    static void onStatus(Player player, StarloomPackets.Status status) {
        lastStatus = status.reply;
        player.sendMessage(Text.literal("[Starloom] " + status.reply).color(Color.GOLD));
    }
}
