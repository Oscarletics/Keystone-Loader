package dev.keystone.compat.neoforge;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.MapCodec;
import java.io.Reader;
import java.util.*;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.level.biome.Biome;
import net.neoforged.neoforge.common.conditions.ConditionalOps;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.common.world.*;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * NeoForge biome modifiers: reads every {@code data/<ns>/neoforge/biome_modifier/*.json} of the server's data packs
 * (NeoForge reads them as a data-pack registry), decodes them with the registered modifier codecs (NeoForge's built-ins
 * plus mod types such as Farmer's Delight's add_features_by_filter) and rewrites each biome of the server's registry in
 * place, before the levels are created, phase by phase as NeoForge does. Biomes are rebuilt per server start (each
 * world load decodes fresh biome objects); the client gets the modified climate/effects through vanilla registry sync.
 */
public final class BiomeModifierLoader {
    private BiomeModifierLoader() {}
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("Keystone");
    private static final Set<Biome> DONE = Collections.newSetFromMap(new WeakHashMap<>());
    public static final String DIR = "neoforge/biome_modifier";
    /** Modifiers applied at the last server start, by id (for the compat probe). */
    public static volatile Map<ResourceLocation, BiomeModifier> lastApplied = Map.of();

    private static boolean registered;
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static synchronized void registerBuiltins() {
        if (registered) return; registered = true;
        Registry r = NeoForgeRegistries.BIOME_MODIFIER_SERIALIZERS;
        Object[][] b = {{"none", NoneBiomeModifier.CODEC}, {"add_features", BiomeModifiers.AddFeaturesBiomeModifier.CODEC}, {"remove_features", BiomeModifiers.RemoveFeaturesBiomeModifier.CODEC},
            {"add_spawns", BiomeModifiers.AddSpawnsBiomeModifier.CODEC}, {"remove_spawns", BiomeModifiers.RemoveSpawnsBiomeModifier.CODEC}};
        for (Object[] x : b) Registry.register(r, ResourceLocation.fromNamespaceAndPath("neoforge", (String) x[0]), (MapCodec<?>) x[1]);
    }

    /** NeoForge's ChunkGenerator.refreshFeaturesPerStep, with vanilla's own supplier. */
    public static void refresh(net.minecraft.world.level.chunk.ChunkGenerator g) {
        var getter = g.generationSettingsGetter; var source = g.getBiomeSource();
        g.featuresPerStep = com.google.common.base.Suppliers.memoize(() -> net.minecraft.world.level.biome.FeatureSorter.buildFeaturesPerStep(
            List.copyOf(source.possibleBiomes()), h -> getter.apply(h).features(), true));
    }

    public static void apply(MinecraftServer server) {
        Map<ResourceLocation, Resource> files = server.getResourceManager().listResources(DIR, p -> p.getPath().endsWith(".json"));
        if (files.isEmpty()) { lastApplied = Map.of(); return; }
        RegistryOps<JsonElement> ops = RegistryOps.create(JsonOps.INSTANCE, server.registryAccess());
        Map<ResourceLocation, BiomeModifier> mods = new TreeMap<>();
        for (Map.Entry<ResourceLocation, Resource> e : files.entrySet()) {
            ResourceLocation f = e.getKey();
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(f.getNamespace(), f.getPath().substring(DIR.length() + 1, f.getPath().length() - 5));
            try (Reader in = e.getValue().openAsReader()) {
                JsonElement json = JsonParser.parseReader(in);
                if (json instanceof JsonObject o && o.has(ConditionalOps.DEFAULT_CONDITIONS_KEY)) {
                    var c = ICondition.LIST_CODEC.parse(JsonOps.INSTANCE, o.get(ConditionalOps.DEFAULT_CONDITIONS_KEY));
                    if (c.result().isEmpty() || !Conditions.all(c.result().get())) continue;
                }
                var r = BiomeModifier.DIRECT_CODEC.parse(ops, json);
                if (r.error().isPresent()) { LOG.warn("Skipping biome modifier {}: {}", id, r.error().get().message()); continue; }
                mods.put(id, r.result().get());
            } catch (Exception x) { LOG.warn("Skipping biome modifier {}: {}", id, x.toString()); }
        }
        lastApplied = Collections.unmodifiableMap(mods);
        if (mods.isEmpty()) return;
        List<BiomeModifier> list = new ArrayList<>(mods.values());
        Registry<Biome> biomes = server.registryAccess().registryOrThrow(Registries.BIOME);
        int changed = 0;
        for (Holder.Reference<Biome> h : biomes.holders().toList()) {
            Biome b = h.value();
            synchronized (DONE) { if (!DONE.add(b)) continue; }
            ModifiableBiomeInfo info = new ModifiableBiomeInfo(new ModifiableBiomeInfo.BiomeInfo(b.climateSettings, b.specialEffects, b.generationSettings, b.mobSettings));
            try { info.applyBiomeModifiers(h, list, server.registryAccess()); }
            catch (RuntimeException x) { LOG.warn("Biome modifiers failed for {}: {}", h.key().location(), x.toString()); continue; }
            ModifiableBiomeInfo.BiomeInfo m = info.getModifiedBiomeInfo();
            b.climateSettings = m.climateSettings(); b.specialEffects = m.effects(); b.generationSettings = m.generationSettings(); b.mobSettings = m.mobSpawnSettings();
            changed++;
        }
        // chunk generators cache their per-step feature lists (possibly already built while the world loaded): rebuild them
        for (net.minecraft.world.level.dimension.LevelStem stem : server.registryAccess().registryOrThrow(Registries.LEVEL_STEM)) refresh(stem.generator());
        LOG.info("Applied {} NeoForge biome modifier(s) to {} biome(s)", mods.size(), changed);
    }
}
