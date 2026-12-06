package dev.keystone.adapter.v1201;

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
    /** 1.20.1's constructor ends on a frame without {@code this} in the locals, so the hook takes no argument. */
    public static void onClientInit() { onClientInit(Minecraft.getInstance()); }

    public static void onClientInit(Minecraft mc) {
        KeystoneLoader.log("1201 adapter: client created; running client entrypoints");
        KeystoneLoader.initClientMods(m -> { Runtime1201.currentMod = m.id(); return new Context1201(m); });
        Runtime1201.currentMod = "minecraft";
        RenderHooks1201.clientReady = true;
        Render1201.apply();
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
        KeyBindings1201.tick();
        if (ClientSmoke.ENABLED) ClientSmoke.tick(mc);
    }
    private static long clientTicks;
}
