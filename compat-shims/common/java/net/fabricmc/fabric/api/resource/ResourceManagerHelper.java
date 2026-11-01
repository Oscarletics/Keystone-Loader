package net.fabricmc.fabric.api.resource;

import net.fabricmc.loader.api.ModContainer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Reload listeners for client resources or server data. */
public interface ResourceManagerHelper {
    static ResourceManagerHelper get(PackType type) { return type == PackType.CLIENT_RESOURCES ? Impl.CLIENT : Impl.SERVER; }
    void registerReloadListener(IdentifiableResourceReloadListener listener);
    /** Built-in resource packs inside mods are not supported yet (returns false); a mod's own resources are always enabled. */
    static boolean registerBuiltinResourcePack(ResourceLocation id, ModContainer container, ResourcePackActivationType type) { return false; }
    static boolean registerBuiltinResourcePack(ResourceLocation id, ModContainer container, Component displayName, ResourcePackActivationType type) { return false; }

    /** Keystone implementation. */
    final class Impl implements ResourceManagerHelper {
        static final Impl CLIENT = new Impl(), SERVER = new Impl();
        /** Listeners registered so far. */
        public final List<IdentifiableResourceReloadListener> listeners = new CopyOnWriteArrayList<>();
        /** @param client client resources (else server data) @return that side's listeners */
        public static List<IdentifiableResourceReloadListener> listeners(boolean client) { return (client ? CLIENT : SERVER).listeners; }
        @Override public void registerReloadListener(IdentifiableResourceReloadListener listener) { listeners.add(listener); dev.keystone.compat.GameHooks.reloadListenerAdded(this == CLIENT, listener); }
    }
}
