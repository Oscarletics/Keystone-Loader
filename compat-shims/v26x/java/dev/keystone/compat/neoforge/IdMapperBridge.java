package dev.keystone.compat.neoforge;

import java.lang.reflect.Field;
import net.minecraft.core.Registry;
import net.minecraft.core.WritableRegistry;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs;
import dev.keystone.loader.KeystoneLoader;

/**
 * 26.1–26.3 keep a static {@code ID_MAPPER}. 26.4 passes a {@link WritableRegistry} into
 * {@code bootstrap} and dropped the field. Registration events still call {@code mapper.put},
 * so the 26.4 mapper forwards {@code put} to {@link Registry#register}.
 */
public final class IdMapperBridge {
    private IdMapperBridge() {}

    @SuppressWarnings("unchecked")
    public static <V> ExtraCodecs.LateBoundIdMapper<Identifier, V> existing(Class<?> owner) {
        try {
            Field field = owner.getDeclaredField("ID_MAPPER");
            field.setAccessible(true);
            return (ExtraCodecs.LateBoundIdMapper<Identifier, V>) field.get(null);
        } catch (ReflectiveOperationException e) {
            KeystoneLoader.log("ID_MAPPER missing on " + owner.getName() + ": " + e.getClass().getSimpleName());
            return null;
        }
    }

    public static <V> ExtraCodecs.LateBoundIdMapper<Identifier, V> registry(WritableRegistry<V> registry) {
        return new ExtraCodecs.LateBoundIdMapper<>() {
            @Override
            public ExtraCodecs.LateBoundIdMapper<Identifier, V> put(Identifier id, V value) {
                Registry.register(registry, id, value);
                return this;
            }
        };
    }
}
