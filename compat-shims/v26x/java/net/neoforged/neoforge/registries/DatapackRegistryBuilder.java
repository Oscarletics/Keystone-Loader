package net.neoforged.neoforge.registries;

import com.mojang.serialization.Codec;
import java.util.Objects;
import java.util.function.Consumer;
import net.minecraft.core.Registry;
import net.minecraft.resources.RegistryDataLoader;
import net.minecraft.resources.RegistryValidator;
import net.minecraft.resources.ResourceKey;

public final class DatapackRegistryBuilder<T> {
    private final boolean reloadable;
    private ResourceKey<Registry<T>> key;
    private Codec<T> codec;
    private Codec<T> networkCodec;
    private RegistryValidator<T> validator = RegistryValidator.none();
    private Consumer<RegistryBuilder<T>> configurator = b -> {};

    DatapackRegistryBuilder(boolean reloadable) { this.reloadable = reloadable; }
    public DatapackRegistryBuilder<T> key(ResourceKey<Registry<T>> key) { this.key = key; return this; }
    public DatapackRegistryBuilder<T> codec(Codec<T> codec) { this.codec = codec; return this; }
    public DatapackRegistryBuilder<T> networkCodec(Codec<T> c) { this.networkCodec = c; return this; }
    public DatapackRegistryBuilder<T> validator(RegistryValidator<T> v) { this.validator = v; return this; }
    /** Registry options (sync, default key) are not applied to data pack registries by Keystone yet. */
    public DatapackRegistryBuilder<T> configurator(Consumer<RegistryBuilder<T>> c) { this.configurator = c; return this; }

    NewDatapackRegistryEvent.RegistryData<T> build() {
        Objects.requireNonNull(key, "key"); Objects.requireNonNull(codec, "codec");
        return new NewDatapackRegistryEvent.RegistryData<>(new RegistryDataLoader.RegistryData<>(key, codec, validator), networkCodec);
    }
}
