package net.neoforged.neoforge.model.data;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;

/** Extra per-block render data. Keystone's renderer never fills it; mods can still build and pass it around. */
public final class ModelData {
    public static final ModelData EMPTY = new ModelData(Map.of());
    private final Map<ModelProperty<?>, Object> props;
    private ModelData(Map<ModelProperty<?>, Object> p) { props = p; }
    public Set<ModelProperty<?>> getProperties() { return props.keySet(); }
    public boolean has(ModelProperty<?> p) { return props.containsKey(p); }
    @SuppressWarnings("unchecked") public <T> T get(ModelProperty<T> p) { return (T) props.get(p); }
    public Builder derive() { Builder b = new Builder(); b.map.putAll(props); return b; }
    public static Builder builder() { return new Builder(); }
    public static <T> ModelData of(ModelProperty<T> p, T v) { return builder().with(p, v).build(); }
    public static final class Builder {
        private final Map<ModelProperty<?>, Object> map = new IdentityHashMap<>();
        public <T> Builder with(ModelProperty<T> p, T v) { map.put(p, v); return this; }
        public ModelData build() { return map.isEmpty() ? EMPTY : new ModelData(new IdentityHashMap<>(map)); }
    }
}
