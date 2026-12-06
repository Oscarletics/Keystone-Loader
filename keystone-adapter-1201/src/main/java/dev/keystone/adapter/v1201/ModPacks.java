package dev.keystone.adapter.v1201;

import dev.keystone.loader.KeystoneLoader;
import dev.keystone.loader.discovery.ModDiscovery;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.AbstractPackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.repository.RepositorySource;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraft.world.flag.FeatureFlagSet;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.*;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Exposes every Keystone mod jar as a built-in, always-enabled pack, so its {@code assets/} and {@code data/} load
 * like vanilla's. 1.20.1 has no pack overlays, so Keystone reads {@code mc1_20_1/} in the jar first (older formats).
 */
public final class ModPacks implements RepositorySource {
    /** Version overlay directory inside mod jars. */
    static final String OVERLAY = "mc1_20_1";

    @Override public void loadPacks(java.util.function.Consumer<Pack> out) {
        for (ModDiscovery.Candidate c : KeystoneLoader.mods()) {
            String id = "keystone/" + c.manifest().id();
            Pack.Info info = new Pack.Info(Component.literal(c.manifest().name() + " (Keystone mod)"), 15, FeatureFlagSet.of());
            out.accept(Pack.create(id, Component.literal(c.manifest().name()), true, name -> new JarPack(name, c.jar()), info,
                    PackType.SERVER_DATA, Pack.Position.TOP, false, PackSource.BUILT_IN));
        }
        // Recipes, tags, loot, advancements and worldgen registered through the API (1.20.1 enchantments are code-registered).
        java.nio.file.Path gen = dev.keystone.loader.data.GeneratedPack.write(Collections.emptyMap(), OVERLAY + "/");
        Pack.Info genInfo = new Pack.Info(Component.literal("Recipes, tags, loot, advancements and worldgen registered by Keystone mods"), 15, FeatureFlagSet.of());
        out.accept(Pack.create("keystone/generated", Component.literal("Keystone generated data"), true,
                name -> new net.minecraft.server.packs.PathPackResources(name, gen, true), genInfo,
                PackType.SERVER_DATA, Pack.Position.TOP, false, PackSource.BUILT_IN));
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

    /** A mod jar as a pack, with the version overlay taking precedence. */
    static final class JarPack extends AbstractPackResources {
        private final ZipFile zip;
        private static final String[] ROOTS = {OVERLAY + "/", ""};

        JarPack(String name, File jar) {
            super(name, true);
            try { zip = new ZipFile(jar); } catch (IOException e) { throw new java.io.UncheckedIOException(e); }
        }

        private IoSupplier<InputStream> entry(String path) {
            for (String r : ROOTS) {
                ZipEntry e = zip.getEntry(r + path);
                if (e != null) return () -> zip.getInputStream(e);
            }
            return null;
        }

        @Override public IoSupplier<InputStream> getRootResource(String... p) { return entry(String.join("/", p)); }

        @Override public IoSupplier<InputStream> getResource(PackType type, ResourceLocation loc) {
            return entry(type.getDirectory() + "/" + loc.getNamespace() + "/" + loc.getPath());
        }

        @Override public void listResources(PackType type, String ns, String path, ResourceOutput out) {
            Map<ResourceLocation, IoSupplier<InputStream>> found = new LinkedHashMap<>();
            for (int i = ROOTS.length - 1; i >= 0; i--) { // base first, overlay replaces
                String prefix = ROOTS[i] + type.getDirectory() + "/" + ns + "/";
                String dir = prefix + path + "/";
                for (Enumeration<? extends ZipEntry> en = zip.entries(); en.hasMoreElements(); ) {
                    ZipEntry e = en.nextElement();
                    if (e.isDirectory() || !e.getName().startsWith(dir)) continue;
                    ResourceLocation rl = ResourceLocation.tryBuild(ns, e.getName().substring(prefix.length()));
                    if (rl != null) found.put(rl, () -> zip.getInputStream(e));
                }
            }
            found.forEach(out);
        }

        @Override public Set<String> getNamespaces(PackType type) {
            Set<String> ns = new HashSet<>();
            for (Enumeration<? extends ZipEntry> en = zip.entries(); en.hasMoreElements(); ) {
                String n = en.nextElement().getName();
                for (String r : ROOTS) {
                    String p = r + type.getDirectory() + "/";
                    if (n.startsWith(p) && n.indexOf('/', p.length()) > p.length()) ns.add(n.substring(p.length(), n.indexOf('/', p.length())));
                }
            }
            return ns;
        }

        @Override public void close() { try { zip.close(); } catch (IOException ignored) { } }
    }
}
