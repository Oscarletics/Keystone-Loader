package dev.keystone.compat.fabric;

import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.api.EnvType;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.recipe.v1.sync.RecipeSynchronization;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.fabricmc.fabric.api.recipe.v1.sync.SynchronizedRecipes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;

/**
 * Keystone's Fabric recipe sync. The client (with a Fabric mod that registered a serializer) says hello on join with
 * {@code keystone:recipe_sync_hello}; the server answers with the full recipes of the registered serializers in
 * {@code keystone:recipe_sync}, and again after /reload. Clients that never say hello (vanilla, or without such a mod)
 * get nothing, so they are never sent a payload they cannot read. Keystone's own channel: a real Fabric server does not
 * send it (and Keystone does not read Fabric API's), so against a non-Keystone server the event does not fire.
 */
public final class RecipeSync {
    private RecipeSync() {}

    public record Recipes(List<RecipeHolder<?>> recipes) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<Recipes> TYPE = new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("keystone", "recipe_sync"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Recipes> CODEC = RecipeHolder.STREAM_CODEC.apply(ByteBufCodecs.list()).map(Recipes::new, Recipes::recipes);
        @Override public CustomPacketPayload.Type<Recipes> type() { return TYPE; }
    }
    public record Hello() implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<Hello> TYPE = new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("keystone", "recipe_sync_hello"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Hello> CODEC = StreamCodec.unit(new Hello());
        @Override public CustomPacketPayload.Type<Hello> type() { return TYPE; }
    }

    private static boolean registered;
    private static final Set<UUID> LISTENING = ConcurrentHashMap.newKeySet();

    /** Registers the payloads and handlers once (on the first registered serializer). */
    public static synchronized void ensureRegistered() {
        if (registered) return;
        registered = true;
        PayloadTypeRegistry.playS2C().register(Recipes.TYPE, Recipes.CODEC);
        PayloadTypeRegistry.playC2S().register(Hello.TYPE, Hello.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Hello.TYPE, (p, ctx) -> ctx.server().execute(() -> { LISTENING.add(ctx.player().getUUID()); send(ctx.player()); }));
        if (FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT) RecipeSyncClient.register();
    }

    /** Sends the synchronized recipes to a player that asked for them. */
    public static void send(ServerPlayer player) {
        if (RecipeSynchronization.keystone$serializers().isEmpty()) return;
        MinecraftServer s = player.level().getServer();
        if (s == null) return;
        ServerPlayNetworking.send(player, new Recipes(new ArrayList<>(of(s.getRecipeManager()).recipes())));
    }
    /** After a data pack reload: to every player that asked. */
    public static void sendAll(MinecraftServer s) {
        for (ServerPlayer p : s.getPlayerList().getPlayers()) if (LISTENING.contains(p.getUUID())) send(p);
    }
    public static void forget(ServerPlayer p) { LISTENING.remove(p.getUUID()); }

    /** Client side: the event, from received recipes. */
    public static SynchronizedRecipes of(List<RecipeHolder<?>> list) {
        Map<ResourceKey<Recipe<?>>, RecipeHolder<?>> byKey = new LinkedHashMap<>();
        for (RecipeHolder<?> h : list) byKey.put(h.id(), h);
        return view(byKey);
    }

    public static SynchronizedRecipes of(RecipeManager manager) {
        Set<RecipeSerializer<?>> want = RecipeSynchronization.keystone$serializers();
        Map<ResourceKey<Recipe<?>>, RecipeHolder<?>> byKey = new LinkedHashMap<>();
        for (RecipeHolder<?> h : manager.getRecipes()) if (want.contains(h.value().getSerializer())) byKey.put(h.id(), h);
        return view(byKey);
    }

    private static SynchronizedRecipes view(Map<ResourceKey<Recipe<?>>, RecipeHolder<?>> byKey) {
        Collection<RecipeHolder<?>> all = Collections.unmodifiableCollection(byKey.values());
        return new SynchronizedRecipes() {
            @SuppressWarnings("unchecked")
            @Override public <I extends RecipeInput, T extends Recipe<I>> Collection<RecipeHolder<T>> getAllOfType(RecipeType<T> type) {
                return all.stream().filter(h -> h.value().getType() == type).map(h -> (RecipeHolder<T>) h).collect(Collectors.toList());
            }
            @Override public <I extends RecipeInput, T extends Recipe<I>> Stream<RecipeHolder<T>> getAllMatches(RecipeType<T> type, I input, Level level) {
                return this.<I, T>getAllOfType(type).stream().filter(h -> h.value().matches(input, level));
            }
            @Override public <I extends RecipeInput, T extends Recipe<I>> Optional<RecipeHolder<T>> getFirstMatch(RecipeType<T> type, I input, Level level) {
                return getAllMatches(type, input, level).findFirst();
            }
            @Override public RecipeHolder<?> get(ResourceKey<Recipe<?>> key) { return byKey.get(key); }
            @Override public Collection<RecipeHolder<?>> recipes() { return all; }
        };
    }
}
