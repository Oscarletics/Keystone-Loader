package dev.keystone.adapter.v26;

import dev.keystone.loader.KeystoneLoader;
import dev.keystone.loader.discovery.ModDiscovery;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.FilePackResources;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackCompatibility;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.repository.RepositorySource;
import net.minecraft.world.flag.FeatureFlagSet;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * Exposes every Keystone mod jar as a built-in, always-enabled pack, so its {@code assets/} (textures, models,
 * blockstates, lang) and {@code data/} (loot tables, recipes, tags) load like vanilla's. The jar needs no pack.mcmeta.
 */
public final class ModPacks implements RepositorySource {
    @Override public void loadPacks(java.util.function.Consumer<Pack> out) {
        for (ModDiscovery.Candidate c : KeystoneLoader.mods()) {
            String id = "keystone/" + c.manifest().id();
            // A known-pack identity makes worldgen/enchantment JSON in the jar load as "stable", so opening a world
            // does not show the experimental-settings backup warning; the version keeps client and server honest.
            PackLocationInfo info = new PackLocationInfo(id, Component.literal(c.manifest().name()), PackSource.BUILT_IN,
                    Optional.of(new net.minecraft.server.packs.repository.KnownPack("keystone", c.manifest().id(), c.manifest().version() + "+" + jarStamp(c))));
            Pack.Metadata meta = new Pack.Metadata(Component.literal(c.manifest().name() + " (Keystone mod)"),
                    PackCompatibility.COMPATIBLE, FeatureFlagSet.of(), List.of());
            out.accept(new Pack(info, new FilePackResources.FileResourcesSupplier(c.jar()), meta,
                    new PackSelectionConfig(true, Pack.Position.TOP, false)));
        }
        java.nio.file.Path gen = dev.keystone.loader.data.GeneratedPack.write(Enchant26.DEFS, "");
        PackLocationInfo genInfo = new PackLocationInfo("keystone/generated", Component.literal("Keystone generated data"), PackSource.BUILT_IN,
                Optional.of(new net.minecraft.server.packs.repository.KnownPack("keystone", "generated", dev.keystone.loader.data.GeneratedPack.version())));
        out.accept(new Pack(genInfo, new net.minecraft.server.packs.PathPackResources.PathResourcesSupplier(gen),
                new Pack.Metadata(Component.literal("Recipes, tags, loot, advancements, worldgen and enchantments registered by Keystone mods"),
                        PackCompatibility.COMPATIBLE, FeatureFlagSet.of(), List.of()),
                new PackSelectionConfig(true, Pack.Position.TOP, false)));
        if (!dev.keystone.loader.compat.CompatSupport.loaded().isEmpty()
                && "26.3".equals(KeystoneLoader.gameVersion())) compatData(out);
    }

    /**
     * Convention tags (data/c, such as c:ingots/iron) that converted mods' recipes name: on 26.x a recipe naming a
     * missing tag fails to load. Keystone's own list (compat-shims/v26x/convention-tags.txt; NeoForge's and Fabric API's
     * tag files are not bundled), generated into the adapter under keystone-compat-data/ at build time and added below
     * the mods' packs, only when converted mods are loaded and the game is 26.3 (the pack names 26.3-only tags and biomes).
     */
    private static void compatData(java.util.function.Consumer<Pack> out) {
        try {
            java.net.URL u = ModPacks.class.getClassLoader().getResource("keystone-compat-data/pack.mcmeta");
            if (u == null) return;
            java.net.URI uri = u.toURI();
            if (uri.getScheme().equals("jar")) try { java.nio.file.FileSystems.newFileSystem(uri, java.util.Map.of()); } catch (java.nio.file.FileSystemAlreadyExistsException ignored) {}
            java.nio.file.Path root = java.nio.file.Paths.get(uri).getParent();
            PackLocationInfo info = new PackLocationInfo("keystone/compat-data", Component.literal("Keystone compatibility data"), PackSource.BUILT_IN, Optional.empty());
            Pack.Metadata meta = new Pack.Metadata(Component.literal("Keystone convention tags for converted mods"), PackCompatibility.COMPATIBLE, FeatureFlagSet.of(), List.of());
            out.accept(new Pack(info, new net.minecraft.server.packs.PathPackResources.PathResourcesSupplier(root), meta, new PackSelectionConfig(true, Pack.Position.BOTTOM, false)));
        } catch (Exception e) { KeystoneLoader.log("Keystone compat data pack unavailable: " + e); }
    }

    static String jarStamp(ModDiscovery.Candidate c) {
        java.io.File f = c.jar();
        return Long.toHexString(f.length());
    }

    /**
     * Rewrites the {@code PackRepository} constructor argument.
     * @param sources vanilla sources
     * @return sources plus Keystone's
     */
    public static RepositorySource[] withKeystone(RepositorySource[] sources) {
        RepositorySource[] r = Arrays.copyOf(sources, sources.length + 1);
        r[sources.length] = new ModPacks();
        return r;
    }
}
