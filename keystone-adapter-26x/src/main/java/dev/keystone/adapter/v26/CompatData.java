package dev.keystone.adapter.v26;

import dev.keystone.loader.KeystoneLoader;
import dev.keystone.loader.compat.MiniJson;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Copies {@code keystone-compat-data} into the run directory and drops tag entries the running game does not have.
 * The pack is generated against 26.3. Loaded unfiltered on 26.1 it names biomes and tags that do not exist, and an
 * unbound biome holder freezes the registry. Pack format is taken from the running game's vanilla datapack metadata.
 */
public final class CompatData {
    private static final int REGISTRY_FLOOR = 10;

    private CompatData() {}

    /**
     * @return the filtered pack root, or null when the pack is missing or filtering failed
     * (the caller may fall back to the unfiltered pack on 26.3)
     */
    public static Path prepare() {
        try {
            Path src = bundledRoot();
            if (src == null) return null;
            Path dest = Path.of(".keystone-compat-data").toAbsolutePath();
            if (Files.exists(dest)) {
                try (var walk = Files.walk(dest)) {
                    for (Path p : walk.sorted(Comparator.reverseOrder()).toList()) Files.deleteIfExists(p);
                }
            }
            Files.createDirectories(dest);
            GameFiles game = GameFiles.open();
            Map<String, Set<String>> regs = registries();
            int dropped = 0, rewritten = 0;
            try (var walk = Files.walk(src)) {
                for (Path p : walk.toList()) {
                    if (Files.isDirectory(p)) continue;
                    String rel = src.relativize(p).toString().replace('\\', '/');
                    byte[] raw = Files.readAllBytes(p);
                    byte[] out;
                    if (rel.equals("pack.mcmeta")) out = rewritePack(raw, game);
                    else if (rel.startsWith("data/c/tags/") && rel.endsWith(".json")) {
                        Filter f = filterTag(rel, raw, game, regs);
                        out = f.bytes;
                        dropped += f.dropped;
                        if (f.dropped > 0) rewritten++;
                    } else out = raw;
                    Path to = dest.resolve(rel);
                    Files.createDirectories(to.getParent());
                    Files.write(to, out);
                }
            } finally { game.close(); }
            String ver = KeystoneLoader.gameVersion();
            KeystoneLoader.log("Keystone compat data: convention tags for Minecraft " + ver
                    + ", dropped " + dropped + " entries in " + rewritten + " tags that do not exist on this version");
            return dest;
        } catch (Exception e) {
            KeystoneLoader.log("Keystone compat data pack filter failed: " + e);
            return null;
        }
    }

    private static Path bundledRoot() throws Exception {
        java.net.URL u = CompatData.class.getClassLoader().getResource("keystone-compat-data/pack.mcmeta");
        if (u == null) return null;
        java.net.URI uri = u.toURI();
        if ("jar".equals(uri.getScheme())) {
            try { FileSystems.newFileSystem(uri, Map.of()); }
            catch (java.nio.file.FileSystemAlreadyExistsException ignored) {}
        }
        return Path.of(uri).getParent();
    }

    @SuppressWarnings("unchecked")
    private static byte[] rewritePack(byte[] raw, GameFiles game) {
        if (game.tradePack == null) return raw;
        Object ours = MiniJson.parse(new String(raw, StandardCharsets.UTF_8));
        Object vanilla = MiniJson.parse(new String(game.tradePack, StandardCharsets.UTF_8));
        if (!(ours instanceof Map) || !(vanilla instanceof Map)) return raw;
        Object pack = ((Map<String, Object>) ours).get("pack");
        Object vpack = ((Map<String, Object>) vanilla).get("pack");
        if (!(pack instanceof Map) || !(vpack instanceof Map)) return raw;
        Map<String, Object> p = (Map<String, Object>) pack;
        Map<String, Object> v = (Map<String, Object>) vpack;
        if (v.get("min_format") != null) p.put("min_format", v.get("min_format"));
        if (v.get("max_format") != null) p.put("max_format", v.get("max_format"));
        return MiniJson.write(ours).getBytes(StandardCharsets.UTF_8);
    }

    @SuppressWarnings("unchecked")
    private static Filter filterTag(String rel, byte[] raw, GameFiles game, Map<String, Set<String>> regs) {
        String folder = folderOf(rel);
        Object parsed;
        try { parsed = MiniJson.parse(new String(raw, StandardCharsets.UTF_8)); }
        catch (RuntimeException e) { return new Filter(raw, 0); }
        if (!(parsed instanceof Map) || folder == null) return new Filter(raw, 0);
        Map<String, Object> obj = (Map<String, Object>) parsed;
        if (!(obj.get("values") instanceof List)) return new Filter(raw, 0);
        List<Object> values = (List<Object>) obj.get("values");
        List<Object> keep = new ArrayList<>();
        int dropped = 0;
        for (Object v : values) {
            if (v instanceof String) {
                if (keepValue((String) v, folder, game, regs)) keep.add(v);
                else dropped++;
            } else if (v instanceof Map && ((Map<String, Object>) v).get("id") instanceof String) {
                if (keepValue((String) ((Map<String, Object>) v).get("id"), folder, game, regs)) keep.add(v);
                else dropped++;
            } else keep.add(v);
        }
        if (dropped == 0) return new Filter(raw, 0);
        obj.put("values", keep);
        return new Filter(MiniJson.write(obj).getBytes(StandardCharsets.UTF_8), dropped);
    }

    private static boolean keepValue(String value, String folder, GameFiles game, Map<String, Set<String>> regs) {
        if (value.startsWith("#")) {
            String id = value.substring(1);
            if (id.startsWith("c:") || !id.startsWith("minecraft:")) return true;
            String path = id.substring("minecraft:".length());
            String prefix = "data/minecraft/tags/" + folder + "/";
            if (!game.hasPrefix(prefix)) return true;
            return game.names.contains(prefix + path + ".json");
        }
        int colon = value.indexOf(':');
        if (colon <= 0) return true;
        if (!value.startsWith("minecraft:")) return true;
        String path = value.substring(colon + 1);
        return idExists(folder, path, game, regs);
    }

    private static boolean idExists(String folder, String path, GameFiles game, Map<String, Set<String>> regs) {
        switch (folder) {
            case "item": return regHas(regs, "item", "minecraft:" + path);
            case "block": return regHas(regs, "block", "minecraft:" + path);
            case "fluid": return regHas(regs, "fluid", "minecraft:" + path);
            case "entity_type": return regHas(regs, "entity_type", "minecraft:" + path);
            case "potion": return regHas(regs, "potion", "minecraft:" + path);
            case "worldgen/biome": return fileOrOpen(game, "data/minecraft/worldgen/biome/", path);
            case "enchantment": return fileOrOpen(game, "data/minecraft/enchantment/", path);
            case "damage_type": return fileOrOpen(game, "data/minecraft/damage_type/", path);
            case "worldgen/structure": return fileOrOpen(game, "data/minecraft/worldgen/structure/", path);
            default: return true;
        }
    }

    /** A registry that is empty or still tiny is not trusted: keep the entry rather than drop a real id. */
    private static boolean regHas(Map<String, Set<String>> regs, String kind, String id) {
        Set<String> ids = regs.get(kind);
        if (ids == null || ids.size() < REGISTRY_FLOOR) return true;
        return ids.contains(id);
    }

    private static boolean fileOrOpen(GameFiles game, String prefix, String path) {
        if (!game.hasPrefix(prefix)) return true;
        return game.names.contains(prefix + path + ".json");
    }

    private static String folderOf(String rel) {
        String prefix = "data/c/tags/";
        if (!rel.startsWith(prefix)) return null;
        String rest = rel.substring(prefix.length());
        if (rest.startsWith("worldgen/biome/")) return "worldgen/biome";
        if (rest.startsWith("worldgen/structure/")) return "worldgen/structure";
        int slash = rest.indexOf('/');
        if (slash <= 0) return null;
        return rest.substring(0, slash);
    }

    private static Map<String, Set<String>> registries() {
        Map<String, Set<String>> m = new HashMap<>();
        m.put("item", keys(BuiltInRegistries.ITEM));
        m.put("block", keys(BuiltInRegistries.BLOCK));
        m.put("fluid", keys(BuiltInRegistries.FLUID));
        m.put("entity_type", keys(BuiltInRegistries.ENTITY_TYPE));
        m.put("potion", keys(BuiltInRegistries.POTION));
        return m;
    }

    private static Set<String> keys(Registry<?> reg) {
        Set<String> ids = new HashSet<>();
        try {
            for (Identifier id : reg.keySet()) if (id != null) ids.add(id.toString());
        } catch (Throwable ignored) {}
        return ids;
    }

    private static final class Filter {
        final byte[] bytes;
        final int dropped;
        Filter(byte[] bytes, int dropped) { this.bytes = bytes; this.dropped = dropped; }
    }

    private static final class GameFiles implements AutoCloseable {
        final Set<String> names = new HashSet<>();
        byte[] tradePack;
        private final ZipFile zip;

        private GameFiles(ZipFile zip) { this.zip = zip; }

        static GameFiles open() throws IOException {
            Path game = locate();
            if (game == null) return new GameFiles(null);
            if (Files.isDirectory(game)) {
                GameFiles g = new GameFiles(null);
                try (var walk = Files.walk(game)) {
                    for (Path p : walk.toList()) {
                        if (!Files.isDirectory(p)) g.names.add(game.relativize(p).toString().replace('\\', '/'));
                    }
                }
                Path trade = game.resolve("data/minecraft/datapacks/trade_rebalance/pack.mcmeta");
                if (Files.isRegularFile(trade)) g.tradePack = Files.readAllBytes(trade);
                return g;
            }
            ZipFile z = new ZipFile(game.toFile());
            GameFiles g = new GameFiles(z);
            Enumeration<? extends ZipEntry> e = z.entries();
            while (e.hasMoreElements()) g.names.add(e.nextElement().getName());
            ZipEntry trade = z.getEntry("data/minecraft/datapacks/trade_rebalance/pack.mcmeta");
            if (trade != null) try (InputStream in = z.getInputStream(trade)) { g.tradePack = in.readAllBytes(); }
            return g;
        }

        boolean hasPrefix(String prefix) {
            for (String n : names) if (n.startsWith(prefix)) return true;
            return false;
        }

        @Override public void close() throws IOException {
            if (zip != null) zip.close();
        }
    }

    private static Path locate() {
        Class<?>[] classes = {BuiltInRegistries.class, net.minecraft.core.Registry.class};
        for (Class<?> c : classes) {
            try {
                if (c.getProtectionDomain() == null || c.getProtectionDomain().getCodeSource() == null) continue;
                java.net.URL url = c.getProtectionDomain().getCodeSource().getLocation();
                if (url == null) continue;
                Path p = Path.of(url.toURI());
                if (Files.exists(p)) return p;
            } catch (Exception ignored) {}
        }
        return null;
    }
}
