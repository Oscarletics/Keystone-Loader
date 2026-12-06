package dev.keystone.adapter.v1201;

import dev.keystone.api.Identifier;
import dev.keystone.api.data.GeneratedData;
import dev.keystone.api.worldgen.BiomeModification;
import dev.keystone.loader.KeystoneLoader;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeGenerationSettings;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

import java.lang.reflect.Field;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.*;
import java.util.function.Supplier;

/**
 * Applies {@link dev.keystone.api.worldgen.BiomeModifications} when the server creates its levels: features are
 * added to or removed from each matching biome's generation settings and every chunk generator's per-step feature
 * list is rebuilt; spawn changes are resolved per biome id and applied where spawn lists are read. Fields are found by type so the code is mapping independent.
 */
public final class Biomes1201 {
    private Biomes1201() {}
    private static final Set<Object> DONE = Collections.newSetFromMap(new WeakHashMap<>());
    /** Spawn additions and removals by biome id, read by {@link Entities1201#withNatural}. */
    static volatile Map<Identifier, List<BiomeModification>> SPAWNS = Map.of();

    /** Injected at the head of {@code MinecraftServer.createLevels}. */
    public static void apply(MinecraftServer server) {
        Sync1201.server = server;
        List<BiomeModification> mods = GeneratedData.biomeModifications();
        if (mods.isEmpty()) return;
        var biomes = server.registryAccess().lookupOrThrow(Registries.BIOME);
        var placed = server.registryAccess().lookupOrThrow(Registries.PLACED_FEATURE);
        int features = 0, spawns = 0;
        Map<Identifier, List<BiomeModification>> spawnMap = new HashMap<>();
        for (Holder.Reference<Biome> b : biomes.listElements().toList()) {
            Biome biome = b.value();
            Identifier id = Entities1201.biomeId(b);
            List<BiomeModification> mine = new ArrayList<>();
            for (BiomeModification m : mods) if (m.biomes().matches(id, tag -> b.is(TagKey.create(Registries.BIOME, Wrappers.mc(tag))))) mine.add(m);
            if (mine.isEmpty()) continue;
            List<BiomeModification> sp = new ArrayList<>();
            for (BiomeModification m : mine) if (m.kind() == BiomeModification.Kind.ADD_SPAWN || m.kind() == BiomeModification.Kind.REMOVE_SPAWN) sp.add(m);
            if (!sp.isEmpty()) { spawnMap.put(id, List.copyOf(sp)); spawns += sp.size(); }
            if (!DONE.add(biome)) continue;
            try {
                features += features(biome.getGenerationSettings(), mine, placed, id);
            } catch (ReflectiveOperationException | RuntimeException e) {
                KeystoneLoader.log("WARN could not modify biome " + id + ": " + e);
            }
        }
        SPAWNS = spawnMap;
        KeystoneLoader.log("Keystone biome modifications: " + features + " feature change(s), " + spawns + " spawn change(s)");
    }

    /** Rebuilds a level's per-step features; injected after each level is created. */
    public static void refresh(ServerLevel level) {
        if (GeneratedData.biomeModifications().isEmpty()) return;
        try {
            var gen = level.getChunkSource().getGenerator();
            Field steps = null, getter = null;
            for (Class<?> c = gen.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
                for (Field f : c.getDeclaredFields()) {
                    if (java.lang.reflect.Modifier.isStatic(f.getModifiers())) continue;
                    if (f.getType() == Supplier.class && arg(f.getGenericType(), 0) instanceof ParameterizedType p && p.getRawType() == List.class
                            && p.getActualTypeArguments()[0].getTypeName().contains("FeatureSorter")) steps = f;
                    if (f.getType() == java.util.function.Function.class && f.getGenericType().getTypeName().contains("BiomeGenerationSettings")) getter = f;
                }
            }
            if (steps == null || getter == null) { KeystoneLoader.log("WARN chunk generator fields not found for feature refresh"); return; }
            steps.setAccessible(true); getter.setAccessible(true);
            @SuppressWarnings("unchecked") java.util.function.Function<Holder<Biome>, BiomeGenerationSettings> g = (java.util.function.Function<Holder<Biome>, BiomeGenerationSettings>) getter.get(gen);
            List<Holder<Biome>> possible = List.copyOf(gen.getBiomeSource().possibleBiomes());
            Object[] cache = new Object[1];
            Supplier<Object> rebuilt = () -> {
                if (cache[0] == null) cache[0] = net.minecraft.world.level.biome.FeatureSorter.buildFeaturesPerStep(possible, h -> g.apply(h).features(), true);
                return cache[0];
            };
            steps.set(gen, rebuilt);
        } catch (ReflectiveOperationException | RuntimeException e) {
            KeystoneLoader.log("WARN could not refresh features for " + level.dimension() + ": " + e);
        }
    }

    static Type arg(Type t, int i) { return t instanceof ParameterizedType p ? p.getActualTypeArguments()[i] : null; }

    @SuppressWarnings("unchecked")
    static int features(BiomeGenerationSettings gs, List<BiomeModification> mods, net.minecraft.core.HolderGetter<PlacedFeature> placed, Identifier biome) throws ReflectiveOperationException {
        Field listF = null, setF = null;
        for (Field f : BiomeGenerationSettings.class.getDeclaredFields()) {
            if (java.lang.reflect.Modifier.isStatic(f.getModifiers())) continue;
            if (f.getType() == List.class) listF = f;
            if (f.getType() == Supplier.class && arg(f.getGenericType(), 0) instanceof ParameterizedType p && p.getRawType() == Set.class) setF = f;
        }
        if (listF == null || setF == null) throw new NoSuchFieldException("BiomeGenerationSettings features");
        listF.setAccessible(true); setF.setAccessible(true);
        List<HolderSet<PlacedFeature>> steps = new ArrayList<>((List<HolderSet<PlacedFeature>>) listF.get(gs));
        int changes = 0;
        for (BiomeModification m : mods) {
            if (m.kind() == BiomeModification.Kind.ADD_FEATURE) {
                var h = placed.get(ResourceKey.create(Registries.PLACED_FEATURE, Wrappers.mc(m.target())));
                if (h.isEmpty()) { KeystoneLoader.log("WARN biome modification: unknown placed feature " + m.target()); continue; }
                int step = m.step().ordinal();
                while (steps.size() <= step) steps.add(HolderSet.direct());
                List<Holder<PlacedFeature>> l = new ArrayList<>(steps.get(step).stream().toList());
                if (l.stream().noneMatch(x -> x.is(h.get().key()))) { l.add(h.get()); changes++; }
                steps.set(step, HolderSet.direct(l));
            } else if (m.kind() == BiomeModification.Kind.REMOVE_FEATURE) {
                for (int i = 0; i < steps.size(); i++) {
                    if (m.step() != null && m.step().ordinal() != i) continue;
                    List<Holder<PlacedFeature>> l = new ArrayList<>(steps.get(i).stream().toList());
                    if (l.removeIf(x -> x.unwrapKey().map(k -> Wrappers.id(k.location()).equals(m.target())).orElse(false))) {
                        steps.set(i, HolderSet.direct(l));
                        changes++;
                    }
                }
            }
        }
        if (changes == 0) return 0;
        List<HolderSet<PlacedFeature>> fin = List.copyOf(steps);
        listF.set(gs, fin);
        @SuppressWarnings({"unchecked", "rawtypes"}) Set<PlacedFeature>[] set = new Set[1];
        setF.set(gs, (Supplier<Set<PlacedFeature>>) () -> {
            if (set[0] == null) {
                Set<PlacedFeature> s = new HashSet<>();
                for (HolderSet<PlacedFeature> hs : fin) for (Holder<PlacedFeature> h : hs) s.add(h.value());
                set[0] = s;
            }
            return set[0];
        });
        return changes;
    }

}
