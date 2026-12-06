package dev.keystone.adapter.v26;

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
        KeystoneLoader.log("26.x adapter: client created; running client entrypoints");
        KeystoneLoader.initClientMods(m -> { Runtime26.currentMod = m.id(); return new Context26(m); });
        Runtime26.currentMod = "minecraft";
        Render26.ClientSide.applyBlockTints();
    }

    /**
     * Injected at the head of {@code Minecraft.tick()}.
     * @param mc the client
     */
    private static long clientTicks;
    public static void onClientTick(Minecraft mc) {
        if (!errorsShown && !KeystoneLoader.failures().isEmpty() && ClientGui.screen(mc) instanceof net.minecraft.client.gui.screens.TitleScreen t) {
            errorsShown = true;
            ClientGui.setScreen(mc, new KeystoneErrorScreen(t));
        }
        final long n = ++clientTicks;
        Hooks.EVENTS.post(LifecycleEvents.CLIENT_TICK, () -> n);
        KeyBindings26.tick();
        if (ClientSmoke.ENABLED) ClientSmoke.tick(mc);
    }
}
