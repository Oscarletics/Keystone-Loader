package net.neoforged.neoforge.network.codec;

import io.netty.buffer.ByteBuf;
import java.util.function.Supplier;
import net.minecraft.core.Registry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;

/** Extra stream codecs NeoForge provides (Keystone's implementation). */
public final class NeoForgeStreamCodecs {
    public NeoForgeStreamCodecs() {}

    public static final StreamCodec<FriendlyByteBuf, byte[]> UNBOUNDED_BYTE_ARRAY = new StreamCodec<>() {
        public byte[] decode(FriendlyByteBuf b) { return b.readByteArray(); }
        public void encode(FriendlyByteBuf b, byte[] v) { b.writeByteArray(v); }
    };
    public static final StreamCodec<FriendlyByteBuf, ChunkPos> CHUNK_POS = new StreamCodec<>() {
        public ChunkPos decode(FriendlyByteBuf b) { return b.readChunkPos(); }
        public void encode(FriendlyByteBuf b, ChunkPos v) { b.writeChunkPos(v); }
    };

    public static <B, V> StreamCodec<B, V> lazy(Supplier<StreamCodec<B, V>> s) {
        return new StreamCodec<>() {
            private StreamCodec<B, V> c;
            private StreamCodec<B, V> c() { if (c == null) c = s.get(); return c; }
            public V decode(B b) { return c().decode(b); }
            public void encode(B b, V v) { c().encode(b, v); }
        };
    }

    public static <B extends FriendlyByteBuf, V extends Enum<V>> StreamCodec<B, V> enumCodec(Class<V> cls) {
        return new StreamCodec<>() {
            public V decode(B b) { return b.readEnum(cls); }
            public void encode(B b, V v) { b.writeEnum(v); }
        };
    }

    public static <B extends FriendlyByteBuf> StreamCodec<B, ResourceKey<? extends Registry<?>>> registryKey() {
        return new StreamCodec<>() {
            public ResourceKey<? extends Registry<?>> decode(B b) { return ResourceKey.createRegistryKey(b.readIdentifier()); }
            public void encode(B b, ResourceKey<? extends Registry<?>> k) { b.writeIdentifier(k.identifier()); }
        };
    }

    /** NeoForge picks the codec by the connection type; Keystone peers are always "NeoForge-capable", so the first is used. */
    public static <V> StreamCodec<RegistryFriendlyByteBuf, V> connectionAware(StreamCodec<? super RegistryFriendlyByteBuf, V> neo, StreamCodec<? super RegistryFriendlyByteBuf, V> other) {
        return new StreamCodec<>() {
            public V decode(RegistryFriendlyByteBuf b) { return neo.decode(b); }
            public void encode(RegistryFriendlyByteBuf b, V v) { neo.encode(b, v); }
        };
    }

    public static <B, V> StreamCodec<B, V> uncheckedUnit(V v) {
        return new StreamCodec<>() {
            public V decode(B b) { return v; }
            public void encode(B b, V x) {}
        };
    }
}
