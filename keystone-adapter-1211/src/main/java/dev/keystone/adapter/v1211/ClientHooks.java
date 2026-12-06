package dev.keystone.adapter.v1211;

import dev.keystone.api.event.LifecycleEvents;
import dev.keystone.loader.KeystoneLoader;
import net.minecraft.client.Minecraft;

/** Client-only entry points; this class is only loaded inside the game client. */
public final class ClientHooks {
    private ClientHooks() {}
    private static boolean errorsShown;

    /**
     * Injected before the {@code Minecraft} constructor returns.
     * @param mc the client
     */
    public static void onClientInit(Minecraft mc) {
        KeystoneLoader.log("1211 adapter: client created; running client entrypoints");
        KeystoneLoader.initClientMods(m -> { Runtime1211.currentMod = m.id(); return new Context1211(m); });
        Runtime1211.currentMod = "minecraft";
        RenderHooks1211.clientReady = true;
        Render1211.apply();
    }

    /**
     * Injected at the head of {@code Minecraft.tick()}.
     * @param mc the client
     */
    public static void onClientTick(Minecraft mc) {
        if (!errorsShown && !KeystoneLoader.failures().isEmpty() && mc.screen instanceof net.minecraft.client.gui.screens.TitleScreen t) {
            errorsShown = true;
            mc.setScreen(new KeystoneErrorScreen(t));
        }
        final long n = ++clientTicks;
        Hooks.EVENTS.post(LifecycleEvents.CLIENT_TICK, () -> n);
        KeyBindings1211.tick();
        if (ClientSmoke.ENABLED) ClientSmoke.tick(mc);
    }
    private static long clientTicks;
}
