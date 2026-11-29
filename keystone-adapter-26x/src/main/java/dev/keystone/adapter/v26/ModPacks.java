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
            PackLocationInfo info = new PackLocationInfo(id, Component.literal(c.manifest().name()), PackSource.BUILT_IN, Optional.empty());
            Pack.Metadata meta = new Pack.Metadata(Component.literal(c.manifest().name() + " (Keystone mod)"),
                    PackCompatibility.COMPATIBLE, FeatureFlagSet.of(), List.of());
            out.accept(new Pack(info, new FilePackResources.FileResourcesSupplier(c.jar()), meta,
                    new PackSelectionConfig(true, Pack.Position.TOP, false)));
        }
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
