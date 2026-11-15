package net.fabricmc.fabric.api.resource.v1;

import java.util.Collection;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import net.fabricmc.fabric.api.resource.IdentifiableResourceReloadListener;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.v1.pack.PackActivationType;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.world.flag.FeatureFlagSet;

/**
 * Fabric 26.x reload listener registration, on top of Keystone's ResourceManagerHelper. Not yet: listener ordering
 * (listeners run in registration order), built-in packs, and the REGISTRY_LOOKUP_KEY / FEATURE_FLAG_SET_KEY shared
 * state entries (not filled in by Keystone yet).
 */
public interface ResourceLoader {
    PreparableReloadListener.StateKey<HolderLookup.Provider> REGISTRY_LOOKUP_KEY = new PreparableReloadListener.StateKey<>();
    PreparableReloadListener.StateKey<FeatureFlagSet> FEATURE_FLAG_SET_KEY = new PreparableReloadListener.StateKey<>();

    static ResourceLoader get(PackType type) { return type == PackType.CLIENT_RESOURCES ? Impl.CLIENT : Impl.SERVER; }
    void registerReloadListener(Identifier id, PreparableReloadListener listener);
    void addListenerOrdering(Identifier first, Identifier second);

    static boolean registerBuiltinPack(Identifier id, ModContainer mod, PackActivationType type) { return false; }
    static boolean registerBuiltinPack(Identifier id, ModContainer mod, Component name, PackActivationType type) { return false; }
    static boolean registerBuiltinPack(Identifier id, String subPath, ModContainer mod, PackActivationType type) { return false; }
    static boolean registerBuiltinPack(Identifier id, String subPath, ModContainer mod, Component name, PackActivationType type) { return false; }

    /** Keystone implementation. */
    final class Impl implements ResourceLoader {
        static final Impl CLIENT = new Impl(PackType.CLIENT_RESOURCES), SERVER = new Impl(PackType.SERVER_DATA);
        private final PackType type;
        private Impl(PackType type) { this.type = type; }
        @Override public void registerReloadListener(Identifier id, PreparableReloadListener l) {
            ResourceManagerHelper.get(type).registerReloadListener(new IdentifiableResourceReloadListener() {
                @Override public Identifier getFabricId() { return id; }
                @Override public Collection<Identifier> getFabricDependencies() { return List.of(); }
                @Override public void prepareSharedState(PreparableReloadListener.SharedState s) { l.prepareSharedState(s); }
                @Override public String getName() { return l.getName(); }
                @Override public CompletableFuture<Void> reload(PreparableReloadListener.SharedState s, Executor prep, PreparableReloadListener.PreparationBarrier barrier, Executor apply) {
                    return l.reload(s, prep, barrier, apply);
                }
            });
        }
        @Override public void addListenerOrdering(Identifier first, Identifier second) {}
    }
}
