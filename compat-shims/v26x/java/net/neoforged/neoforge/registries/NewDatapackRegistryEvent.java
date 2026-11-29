package net.neoforged.neoforge.registries;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.Registry;
import net.minecraft.resources.RegistryDataLoader;
import net.minecraft.resources.RegistryValidator;
import net.minecraft.resources.ResourceKey;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;

/** Mods declare data pack (world or reloadable) registries; Keystone appends them to vanilla's loader lists. */
public final class NewDatapackRegistryEvent extends Event implements IModBusEvent {
    record RegistryData<T>(RegistryDataLoader.RegistryData<T> loaderData, Codec<T> networkCodec) {
        RegistryData(ResourceKey<Registry<T>> key, Codec<T> codec, Codec<T> networkCodec) {
            this(new RegistryDataLoader.RegistryData<>(key, codec, RegistryValidator.none()), networkCodec);
        }
    }

    private final List<RegistryData<?>> worldRegistries = new ArrayList<>();
    private final List<RegistryData<?>> reloadableRegistries = new ArrayList<>();

    public NewDatapackRegistryEvent() {}

    public <T> void worldRegistry(ResourceKey<Registry<T>> key, Codec<T> codec) { worldRegistry(key, codec, null); }
    public <T> void worldRegistry(ResourceKey<Registry<T>> key, Codec<T> codec, Codec<T> networkCodec) {
        worldRegistries.add(new RegistryData<>(key, codec, networkCodec));
    }
    public <T> void worldRegistry(Consumer<DatapackRegistryBuilder<T>> c) {
        DatapackRegistryBuilder<T> b = new DatapackRegistryBuilder<>(false); c.accept(b); worldRegistries.add(b.build());
    }
    public <T> void reloadableRegistry(ResourceKey<Registry<T>> key, Codec<T> codec) {
        reloadableRegistries.add(new RegistryData<>(key, codec, null));
    }
    public <T> void reloadableRegistry(Consumer<DatapackRegistryBuilder<T>> c) {
        DatapackRegistryBuilder<T> b = new DatapackRegistryBuilder<>(true); c.accept(b); reloadableRegistries.add(b.build());
    }

    void process() {
        for (RegistryData<?> d : worldRegistries) DataPackRegistriesHooks.addWorldRegistry(d);
        for (RegistryData<?> d : reloadableRegistries) DataPackRegistriesHooks.addReloadableRegistry(d);
    }

    /** Keystone: post one event to every mod, then apply what they declared. */
    public static void keystone$fire(Consumer<NewDatapackRegistryEvent> post) {
        NewDatapackRegistryEvent e = new NewDatapackRegistryEvent(); post.accept(e); e.process();
    }
}
