package net.neoforged.neoforge.common.conditions;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.*;
import java.util.List;
import java.util.Optional;

/** Reading values guarded by "neoforge:conditions". */
public final class ConditionalOps {
    private ConditionalOps() {}
    public static final String DEFAULT_CONDITIONS_KEY = "neoforge:conditions";
    public static final String CONDITIONAL_VALUE_KEY = "neoforge:value";

    public static <T> Codec<Optional<T>> createConditionalCodec(Codec<T> owner) { return createConditionalCodec(owner, DEFAULT_CONDITIONS_KEY); }
    public static <T> Codec<Optional<T>> createConditionalCodec(Codec<T> owner, String key) {
        return new Codec<>() {
            @Override public <V> DataResult<Pair<Optional<T>, V>> decode(DynamicOps<V> ops, V input) {
                Optional<MapLike<V>> map = ops.getMap(input).result();
                if (map.isPresent() && map.get().get(key) != null) {
                    DataResult<List<ICondition>> cs = ICondition.LIST_CODEC.parse(ops, map.get().get(key));
                    if (cs.error().isPresent()) return DataResult.error(() -> cs.error().get().message());
                    if (!dev.keystone.compat.neoforge.Conditions.all(cs.result().get())) return DataResult.success(Pair.of(Optional.empty(), input));
                    V value = map.get().get(CONDITIONAL_VALUE_KEY);
                    if (value != null) input = value;
                }
                V in = input;
                return owner.decode(ops, in).map(p -> p.mapFirst(Optional::of));
            }
            @Override public <V> DataResult<V> encode(Optional<T> v, DynamicOps<V> ops, V prefix) { return v.isPresent() ? owner.encode(v.get(), ops, prefix) : DataResult.success(prefix); }
        };
    }
}
