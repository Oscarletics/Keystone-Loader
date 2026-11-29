package net.neoforged.neoforge.common.conditions;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
/** NeoForge 26.x "neoforge:registered" (21.1's ItemExistsCondition, for any built-in registry). */
public record RegisteredCondition<T>(ResourceKey<T> registryKey) implements ICondition {
    public static final MapCodec<RegisteredCondition<?>> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Identifier.CODEC.optionalFieldOf("registry", Identifier.withDefaultNamespace("item")).forGetter(c -> c.registryKey().registry()),
            Identifier.CODEC.fieldOf("value").forGetter(c -> c.registryKey().identifier())).apply(i, RegisteredCondition::new));
    @SuppressWarnings({"unchecked", "rawtypes"})
    private RegisteredCondition(Identifier registry, Identifier value) { this((ResourceKey<T>) ResourceKey.create((ResourceKey) ResourceKey.createRegistryKey(registry), value)); }
    @Override public boolean test(IContext c) {
        Registry<?> r = BuiltInRegistries.REGISTRY.getValue(registryKey.registry());
        return r != null && r.containsKey(registryKey.identifier());
    }
    @Override public MapCodec<? extends ICondition> codec() { return CODEC; }
}
