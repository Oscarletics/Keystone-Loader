package dev.keystone.compat;

import com.mojang.blaze3d.platform.InputConstants;
import dev.keystone.compat.fabric.FabricLoaderImpl;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ReloadableResourceManager;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Client-only half of {@link GameHooks}. */
public final class ClientGameHooks {
    private ClientGameHooks() {}
    private static final List<KeyMapping> pendingKeys = new ArrayList<>();
    private static final List<PreparableReloadListener> pendingReload = new ArrayList<>();
    private static boolean started;

    public static void tickStart(Minecraft mc) {
        GameHooks.loader.clientTick(true);
        ClientTickEvents.START_CLIENT_TICK.invoker().onStartTick(mc);
        if (mc.level != null) ClientTickEvents.START_WORLD_TICK.invoker().onStartTick(mc.level);
    }

    public static void tickEnd(Minecraft mc) {
        GameHooks.loader.clientTick(false);
        ClientTickEvents.END_CLIENT_TICK.invoker().onEndTick(mc);
        if (mc.level != null) ClientTickEvents.END_WORLD_TICK.invoker().onEndTick(mc.level);
    }

    public static void stopping(Minecraft mc) { ClientLifecycleEvents.CLIENT_STOPPING.invoker().onClientStopping(mc); }

    static synchronized void started() {
        if (started) return;
        started = true;
        Minecraft mc = Minecraft.getInstance();
        FabricLoaderImpl.INSTANCE.setGameInstance(mc);
        for (KeyMapping k : pendingKeys) appendKey(mc, k);
        pendingKeys.clear();
        for (PreparableReloadListener l : pendingReload) ((ReloadableResourceManager) mc.getResourceManager()).registerReloadListener(l);
        pendingReload.clear();
        ClientLifecycleEvents.CLIENT_STARTED.invoker().onClientStarted(mc);
    }

    static synchronized void addKeyMapping(KeyMapping k) {
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.options != null) appendKey(mc, k); else pendingKeys.add(k);
    }

    /**
     * Vanilla sorts key mappings by KeyMapping.CATEGORY_SORT_ORDER and throws on a category it does not list (Controls >
     * Key Binds crashed). Like NeoForge and Fabric API, a new mod category goes after all known ones, in registration order.
     * (Versions whose KeyMapping has no such map use category objects instead and need nothing.)
     */
    @SuppressWarnings("unchecked")
    private static void addCategory(KeyMapping k) throws ReflectiveOperationException {
        Field f;
        try { f = KeyMapping.class.getDeclaredField("CATEGORY_SORT_ORDER"); } catch (NoSuchFieldException e) { return; }
        f.setAccessible(true);
        java.util.Map<String, Integer> order = (java.util.Map<String, Integer>) f.get(null);
        Object cat = KeyMapping.class.getMethod("getCategory").invoke(k);
        if (cat instanceof String c && !order.containsKey(c))
            order.put(c, order.values().stream().mapToInt(Integer::intValue).max().orElse(0) + 1);
    }

    private static void appendKey(Minecraft mc, KeyMapping k) {
        try {
            Field f = mc.options.getClass().getDeclaredField("keyMappings");
            f.setAccessible(true);
            KeyMapping[] old = (KeyMapping[]) f.get(mc.options);
            if (Arrays.asList(old).contains(k)) return;
            addCategory(k);
            KeyMapping[] n = Arrays.copyOf(old, old.length + 1);
            n[old.length] = k;
            f.set(mc.options, n);
            mc.options.load(); // pick up a saved binding for the new key
        } catch (ReflectiveOperationException e) { throw new IllegalStateException("Could not add key mapping " + k.getName(), e); }
    }

    static InputConstants.Key boundKey(KeyMapping k) {
        try { Field f = KeyMapping.class.getDeclaredField("key"); f.setAccessible(true); return (InputConstants.Key) f.get(k); }
        catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
    }

    static synchronized void addReloadListener(PreparableReloadListener l) {
        Minecraft mc = Minecraft.getInstance();
        if (started && mc != null) ((ReloadableResourceManager) mc.getResourceManager()).registerReloadListener(l); else pendingReload.add(l);
    }
}
