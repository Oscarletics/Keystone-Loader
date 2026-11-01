package net.fabricmc.fabric.api.networking.v1;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Registers payload codecs per protocol phase and direction. */
public interface PayloadTypeRegistry<B extends FriendlyByteBuf> {
    /** Codecs by id, across all play registries (what Keystone's payload codec hook consults). */
    Map<Identifier, StreamCodec<?, ?>> ALL = new ConcurrentHashMap<>();

    static PayloadTypeRegistry<RegistryFriendlyByteBuf> playC2S() { return Impl.PLAY_C2S; }
    static PayloadTypeRegistry<RegistryFriendlyByteBuf> playS2C() { return Impl.PLAY_S2C; }
    static PayloadTypeRegistry<FriendlyByteBuf> configurationC2S() { return Impl.CONFIG_C2S; }
    static PayloadTypeRegistry<FriendlyByteBuf> configurationS2C() { return Impl.CONFIG_S2C; }
    // 26.x names
    static PayloadTypeRegistry<RegistryFriendlyByteBuf> serverboundPlay() { return Impl.PLAY_C2S; }
    static PayloadTypeRegistry<RegistryFriendlyByteBuf> clientboundPlay() { return Impl.PLAY_S2C; }
    static PayloadTypeRegistry<FriendlyByteBuf> serverboundConfiguration() { return Impl.CONFIG_C2S; }
    static PayloadTypeRegistry<FriendlyByteBuf> clientboundConfiguration() { return Impl.CONFIG_S2C; }

    <T extends CustomPacketPayload> CustomPacketPayload.TypeAndCodec<? super B, T> register(CustomPacketPayload.Type<T> id, StreamCodec<? super B, T> codec);

    default <T extends CustomPacketPayload> CustomPacketPayload.TypeAndCodec<? super B, T> register(CustomPacketPayload.Type<T> id, StreamCodec<? super B, T> codec, java.util.function.Predicate<?> decodePredicate) { return register(id, codec); }
    /** Large payloads are not split by Keystone; registered as normal ones. */
    default <T extends CustomPacketPayload> CustomPacketPayload.TypeAndCodec<? super B, T> registerLarge(CustomPacketPayload.Type<T> id, StreamCodec<? super B, T> codec, int max) { return register(id, codec); }
    default <T extends CustomPacketPayload> CustomPacketPayload.TypeAndCodec<? super B, T> registerLarge(CustomPacketPayload.Type<T> id, StreamCodec<? super B, T> codec, int max, java.util.function.Predicate<?> p) { return register(id, codec); }
    default <T extends CustomPacketPayload> CustomPacketPayload.TypeAndCodec<? super B, T> registerLarge(CustomPacketPayload.Type<T> id, StreamCodec<? super B, T> codec, java.util.function.IntSupplier max) { return register(id, codec); }
    default <T extends CustomPacketPayload> CustomPacketPayload.TypeAndCodec<? super B, T> registerLarge(CustomPacketPayload.Type<T> id, StreamCodec<? super B, T> codec, java.util.function.IntSupplier max, java.util.function.Predicate<?> p) { return register(id, codec); }

    /** @param id channel @return whether registered here */
    boolean has(Identifier id);

    /** Keystone implementation. */
    final class Impl<B extends FriendlyByteBuf> implements PayloadTypeRegistry<B> {
    static final Impl<RegistryFriendlyByteBuf> PLAY_C2S = new Impl<>(), PLAY_S2C = new Impl<>();
    static final Impl<FriendlyByteBuf> CONFIG_C2S = new Impl<>(), CONFIG_S2C = new Impl<>();
    private final Map<Identifier, CustomPacketPayload.TypeAndCodec<?, ?>> types = new ConcurrentHashMap<>();

    @Override public <T extends CustomPacketPayload> CustomPacketPayload.TypeAndCodec<? super B, T> register(CustomPacketPayload.Type<T> id, StreamCodec<? super B, T> codec) {
        @SuppressWarnings("unchecked") StreamCodec<B, T> c = (StreamCodec<B, T>) codec;
        CustomPacketPayload.TypeAndCodec<B, T> tc = new CustomPacketPayload.TypeAndCodec<B, T>(id, c);
        if (types.putIfAbsent(id.id(), tc) != null) throw new IllegalArgumentException("Packet type " + id.id() + " is already registered");
        ALL.put(id.id(), codec);
        return tc;
    }

    @Override public boolean has(Identifier id) { return types.containsKey(id); }
    }
}
