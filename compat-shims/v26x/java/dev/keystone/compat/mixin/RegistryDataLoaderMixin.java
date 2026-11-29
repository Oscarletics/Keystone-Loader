package dev.keystone.compat.mixin;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.RegistryDataLoader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import sun.misc.Unsafe;

/**
 * Makes vanilla's data pack registry lists mutable so mod registries (NewDatapackRegistryEvent) can be appended.
 * Field names changed in 26.3 ({@code WORLD_REGISTRIES} / {@code RELOADABLE_REGISTRIES}); 26.1–26.2 use
 * {@code WORLDGEN_REGISTRIES} and have no reloadable list. Looked up by name so one mixin applies on all of them.
 */
@Mixin(RegistryDataLoader.class)
public abstract class RegistryDataLoaderMixin {
    private static final String[] MUTABLE_LISTS = {
            "WORLD_REGISTRIES", "WORLDGEN_REGISTRIES", "RELOADABLE_REGISTRIES", "SYNCHRONIZED_REGISTRIES"
    };

    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void keystone$mutable(CallbackInfo ci) {
        for (String name : MUTABLE_LISTS) makeMutable(name);
    }

    @SuppressWarnings("unchecked")
    private static void makeMutable(String name) {
        try {
            Field f = RegistryDataLoader.class.getDeclaredField(name);
            f.setAccessible(true);
            Unsafe u = unsafe();
            Object base = u.staticFieldBase(f);
            long off = u.staticFieldOffset(f);
            Object cur = u.getObject(base, off);
            if (cur instanceof List && !(cur instanceof ArrayList)) {
                u.putObject(base, off, new ArrayList<>((List<?>) cur));
            }
        } catch (NoSuchFieldException ignored) {
            // field does not exist on this game version
        }
    }

    private static Unsafe unsafe() {
        try {
            Field f = Unsafe.class.getDeclaredField("theUnsafe");
            f.setAccessible(true);
            return (Unsafe) f.get(null);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
