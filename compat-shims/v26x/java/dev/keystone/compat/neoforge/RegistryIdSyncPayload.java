package dev.keystone.compat.neoforge;

import dev.keystone.loader.KeystoneLoader;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Keystone configuration payload that sends each built-in registry's raw id order.
 * Client-only registrations (for example JEI's recipe serializers) otherwise shift later ids
 * and break official {@code neoforge:recipe_content} decoding on a dedicated server.
 */
public record RegistryIdSyncPayload(List<RegistryMap> registries) implements CustomPacketPayload {
    public static final Type<RegistryIdSyncPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath("keystone", "registry_ids"));

    public record RegistryMap(Identifier registry, List<Identifier> ids) {
        static final StreamCodec<FriendlyByteBuf, RegistryMap> STREAM_CODEC = StreamCodec.composite(
                Identifier.STREAM_CODEC, RegistryMap::registry,
                Identifier.STREAM_CODEC.apply(ByteBufCodecs.list()), RegistryMap::ids,
                RegistryMap::new);
    }

    private static final StreamCodec<FriendlyByteBuf, RegistryIdSyncPayload> RAW = StreamCodec.composite(
            RegistryMap.STREAM_CODEC.apply(ByteBufCodecs.list()), RegistryIdSyncPayload::registries,
            RegistryIdSyncPayload::new);

    /** Applies the snapshot as soon as the packet is decoded, before later packets are read. */
    public static final StreamCodec<FriendlyByteBuf, RegistryIdSyncPayload> STREAM_CODEC = StreamCodec.of(
            RAW::encode,
            buf -> {
                RegistryIdSyncPayload payload = RAW.decode(buf);
                apply(payload);
                return payload;
            });

    @Override
    public Type<RegistryIdSyncPayload> type() {
        return TYPE;
    }

    public static RegistryIdSyncPayload capture() {
        List<RegistryMap> maps = new ArrayList<>();
        for (Registry<?> registry : BuiltInRegistries.REGISTRY) {
            List<Identifier> ids = new ArrayList<>(registry.size());
            boolean dense = true;
            for (int i = 0; i < registry.size(); i++) {
                Object value = registry.byId(i);
                Identifier key = value == null ? null : keyOf(registry, value);
                if (key == null) { dense = false; break; }
                ids.add(key);
            }
            if (!dense) {
                KeystoneLoader.log("Registry id sync skipped " + registry.key().identifier() + " (not dense)");
                continue;
            }
            maps.add(new RegistryMap(registry.key().identifier(), ids));
        }
        return new RegistryIdSyncPayload(maps);
    }

    static void apply(RegistryIdSyncPayload payload) {
        int changed = 0;
        StringBuilder details = new StringBuilder();
        for (RegistryMap map : payload.registries()) {
            Registry<?> registry = BuiltInRegistries.REGISTRY.getValue(map.registry());
            if (!(registry instanceof RegistryIdRemap remap)) continue;
            int before = firstMismatch(registry, map.ids());
            if (before < 0) continue;
            remap.keystone$applyServerIds(map.ids());
            changed++;
            if (details.length() > 0) details.append(", ");
            details.append(map.registry()).append(" from ").append(registry.size())
                    .append(" (first mismatch at ").append(before).append(')');
        }
        if (changed == 0) {
            KeystoneLoader.log("Registry id sync: already aligned (" + payload.registries().size() + " registries)");
        } else {
            KeystoneLoader.log("Registry id sync remapped " + changed + " registries: " + details);
        }
    }

    @SuppressWarnings("unchecked")
    private static Identifier keyOf(Registry<?> registry, Object value) {
        return ((Registry<Object>) registry).getKey(value);
    }

    private static int firstMismatch(Registry<?> registry, List<Identifier> serverOrder) {
        int n = Math.max(registry.size(), serverOrder.size());
        for (int i = 0; i < n; i++) {
            Object value = i < registry.size() ? registry.byId(i) : null;
            Identifier have = value == null ? null : keyOf(registry, value);
            Identifier want = i < serverOrder.size() ? serverOrder.get(i) : null;
            if (have == null ? want != null : !have.equals(want)) return i;
        }
        return -1;
    }
}
