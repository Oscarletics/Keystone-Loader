package net.minecraftforge.common;

import dev.keystone.compat.forge.ConfigCore;
import java.util.*;
import java.util.function.*;
import net.minecraftforge.fml.config.IConfigSpec;
import org.apache.commons.lang3.tuple.Pair;

/** Forge config spec, stored by Keystone as {@code config/<file>.toml}. */
public class ForgeConfigSpec implements IConfigSpec {
    final ConfigCore.Spec core = new ConfigCore.Spec();
    public boolean isLoaded() { return core.loaded(); }
    public void save() { core.save(); }
    /** Takes values from a NightConfig config a mod loaded itself (out-of-range or invalid values are ignored). */
    public void setConfig(com.electronwill.nightconfig.core.CommentedConfig c) {
        for (ConfigCore.Entry e : core.entries) {
            Object v = c.get(e.path);
            if (v == null) continue;
            if (e.def instanceof Enum<?> d && v instanceof String n) { try { v = Enum.valueOf(d.getDeclaringClass(), n); } catch (IllegalArgumentException x) { continue; } }
            if (e.def instanceof Double && v instanceof Number n) v = n.doubleValue();
            if (e.def instanceof Long && v instanceof Number n) v = n.longValue();
            if (e.def instanceof Integer && v instanceof Number n) v = n.intValue();
            if (e.valid != null && !e.valid.test(v)) continue;
            if (e.def != null && !e.def.getClass().isInstance(v) && !(e.def instanceof List && v instanceof List)) continue;
            e.set(v);
        }
    }
    public boolean isCorrect(com.electronwill.nightconfig.core.CommentedConfig c) { return true; }
    public int correct(com.electronwill.nightconfig.core.CommentedConfig c) { return 0; }
    public void keystone$load(java.nio.file.Path file) { core.load(file); }

    public static class Builder {
        private final ForgeConfigSpec spec = new ForgeConfigSpec();
        private final List<String> current = new ArrayList<>();
        private String comment;
        private static List<String> split(String p) { return Arrays.asList(p.split("\\.")); }
        public Builder comment(String c) { comment = comment == null ? c : comment + "\n" + c; return this; }
        public Builder comment(String... c) { for (String s : c) comment(s); return this; }
        public Builder translation(String key) { return this; }
        public Builder worldRestart() { return this; }
        public Builder gameRestart() { return this; }
        public Builder push(String path) { current.addAll(split(path)); comment = null; return this; }
        public Builder push(List<String> path) { current.addAll(path); comment = null; return this; }
        public Builder pop() { return pop(1); }
        public Builder pop(int n) { for (int i = 0; i < n && !current.isEmpty(); i++) current.remove(current.size() - 1); return this; }
        public ForgeConfigSpec build() { return spec; }
        public <T> Pair<T, ForgeConfigSpec> configure(Function<Builder, T> f) { T t = f.apply(this); return Pair.of(t, build()); }

        private ConfigCore.Entry entry(List<String> path, Object def, Predicate<Object> valid, Object min, Object max) {
            List<String> full = new ArrayList<>(current); full.addAll(path);
            ConfigCore.Entry e = spec.core.add(new ConfigCore.Entry(full, def, comment, valid, min, max));
            comment = null;
            return e;
        }

        public <T> ConfigValue<T> define(String path, T def) { return define(split(path), def); }
        public <T> ConfigValue<T> define(List<String> path, T def) { return new ConfigValue<>(entry(path, def, null, null, null)); }
        public <T> ConfigValue<T> define(String path, T def, Predicate<Object> valid) { return new ConfigValue<>(entry(split(path), def, valid, null, null)); }
        public <T> ConfigValue<T> define(List<String> path, T def, Predicate<Object> valid) { return new ConfigValue<>(entry(path, def, valid, null, null)); }
        public <T> ConfigValue<T> define(String path, Supplier<T> def, Predicate<Object> valid) { return define(path, def.get(), valid); }
        public BooleanValue define(String path, boolean def) { return new BooleanValue(entry(split(path), def, null, null, null)); }
        public BooleanValue define(List<String> path, boolean def) { return new BooleanValue(entry(path, def, null, null, null)); }
        public IntValue defineInRange(String path, int def, int min, int max) { return new IntValue(entry(split(path), def, null, min, max)); }
        public LongValue defineInRange(String path, long def, long min, long max) { return new LongValue(entry(split(path), def, null, min, max)); }
        public DoubleValue defineInRange(String path, double def, double min, double max) { return new DoubleValue(entry(split(path), def, null, min, max)); }
        public <V extends Enum<V>> EnumValue<V> defineEnum(String path, V def) { return new EnumValue<>(entry(split(path), def, null, null, null)); }
        @SafeVarargs public final <V extends Enum<V>> EnumValue<V> defineEnum(String path, V def, V... ok) { Set<V> s = new HashSet<>(Arrays.asList(ok)); return new EnumValue<>(entry(split(path), def, o -> s.contains(o), null, null)); }
        public <V extends Enum<V>> EnumValue<V> defineEnum(String path, V def, Collection<V> ok) { return new EnumValue<>(entry(split(path), def, ok::contains, null, null)); }
        public <T> ConfigValue<List<? extends T>> defineList(String path, List<? extends T> def, Predicate<Object> el) { return list(split(path), def, el); }
        public <T> ConfigValue<List<? extends T>> defineList(List<String> path, List<? extends T> def, Predicate<Object> el) { return list(path, def, el); }
        public <T> ConfigValue<List<? extends T>> defineList(String path, List<? extends T> def, Supplier<T> newEl, Predicate<Object> el) { return list(split(path), def, el); }
        public <T> ConfigValue<List<? extends T>> defineList(String path, Supplier<List<? extends T>> def, Supplier<T> newEl, Predicate<Object> el) { return list(split(path), def.get(), el); }
        public <T> ConfigValue<List<? extends T>> defineListAllowEmpty(String path, List<? extends T> def, Predicate<Object> el) { return list(split(path), def, el); }
        public <T> ConfigValue<List<? extends T>> defineListAllowEmpty(String path, List<? extends T> def, Supplier<T> newEl, Predicate<Object> el) { return list(split(path), def, el); }
        public <T> ConfigValue<List<? extends T>> defineListAllowEmpty(List<String> path, List<? extends T> def, Predicate<Object> el) { return list(path, def, el); }
        private <T> ConfigValue<List<? extends T>> list(List<String> path, List<? extends T> def, Predicate<Object> el) {
            return new ConfigValue<>(entry(path, new ArrayList<>(def), o -> { for (Object x : (List<?>) o) if (!el.test(x)) return false; return true; }, null, null));
        }
    }

    public static class ConfigValue<T> implements Supplier<T> {
        final ConfigCore.Entry e;
        ConfigValue(ConfigCore.Entry e) { this.e = e; }
        @SuppressWarnings("unchecked") public T get() { return (T) e.get(); }
        public T getRaw() { return get(); }
        @SuppressWarnings("unchecked") public T getDefault() { return (T) e.def; }
        public void set(T v) { e.set(v); }
        public void save() { e.save(); }
        public List<String> getPath() { return e.path; }
        public void clearCache() {}
    }
    public static class BooleanValue extends ConfigValue<Boolean> implements BooleanSupplier { BooleanValue(ConfigCore.Entry e) { super(e); } public boolean getAsBoolean() { return get(); } public boolean isTrue() { return get(); } public boolean isFalse() { return !get(); } }
    public static class IntValue extends ConfigValue<Integer> implements IntSupplier { IntValue(ConfigCore.Entry e) { super(e); } public int getAsInt() { return get(); } }
    public static class LongValue extends ConfigValue<Long> implements LongSupplier { LongValue(ConfigCore.Entry e) { super(e); } public long getAsLong() { return get(); } }
    public static class DoubleValue extends ConfigValue<Double> implements DoubleSupplier { DoubleValue(ConfigCore.Entry e) { super(e); } public double getAsDouble() { return get(); } }
    public static class EnumValue<T extends Enum<T>> extends ConfigValue<T> { EnumValue(ConfigCore.Entry e) { super(e); } }
}
