package dev.keystone.adapter.v1201;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.keystone.api.Identifier;
import dev.keystone.loader.KeystoneLoader;
import dev.keystone.loader.data.GeneratedPack;
import dev.keystone.loader.discovery.ModDiscovery;
import net.minecraft.core.registries.BuiltInRegistries;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Enchantment tags on 1.20.1, which has no data-driven enchantments and reads no enchantment tags. Keystone loads
 * {@code data/<ns>/tags/enchantment/**.json} from the mod jars and the generated pack, adds the vanilla 1.21 tags
 * (computed from each enchantment's own flags), and resolves them with the same rules as 26.x and 1.21.1:
 * {@code values} may be ids or {@code #tags}, and tags from several sources merge.
 */
public final class EnchantTags1201 {
    private EnchantTags1201() {}

    private static volatile Map<String, Set<String>> resolved;

    /** @param tag a tag id such as {@code minecraft:non_treasure} @param enchantment an enchantment id @return whether the tag holds it */
    public static boolean contains(Identifier tag, Identifier enchantment) {
        Set<String> s = all().get(tag.toString());
        return s != null && s.contains(enchantment.toString());
    }

    /** @param tag a tag id @return the enchantment ids in it (empty when the tag is unknown) */
    public static Set<String> members(Identifier tag) {
        Set<String> s = all().get(tag.toString());
        return s == null ? Collections.<String>emptySet() : Collections.unmodifiableSet(s);
    }

    static Map<String, Set<String>> all() {
        Map<String, Set<String>> r = resolved;
        if (r == null) synchronized (EnchantTags1201.class) {
            if (resolved == null) resolved = build();
            r = resolved;
        }
        return r;
    }

    static synchronized void reset() { resolved = null; }

    private static Map<String, Set<String>> build() {
        Map<String, Set<String>> raw = new LinkedHashMap<>();
        builtIns(raw);
        for (ModDiscovery.Candidate c : KeystoneLoader.mods()) readJar(c.jar(), raw);
        readDir(GeneratedPack.dir(), raw);
        Map<String, Set<String>> out = new LinkedHashMap<>();
        for (String k : raw.keySet()) out.put(k, expand(k, raw, new HashSet<String>()));
        return out;
    }

    private static Set<String> expand(String tag, Map<String, Set<String>> raw, Set<String> seen) {
        Set<String> r = new LinkedHashSet<>();
        if (!seen.add(tag)) return r;
        Set<String> vals = raw.get(tag);
        if (vals == null) return r;
        for (String v : vals) {
            if (v.startsWith("#")) r.addAll(expand(v.substring(1), raw, seen));
            else r.add(v);
        }
        return r;
    }

    private static void add(Map<String, Set<String>> raw, String tag, String value) {
        raw.computeIfAbsent(tag, k -> new LinkedHashSet<>()).add(value);
    }

    /** The 1.21 vanilla enchantment tags, derived from what 1.20.1 knows about each enchantment. */
    private static void builtIns(Map<String, Set<String>> raw) {
        for (net.minecraft.world.item.enchantment.Enchantment e : BuiltInRegistries.ENCHANTMENT) {
            var key = BuiltInRegistries.ENCHANTMENT.getKey(e);
            if (key == null) continue;
            String id = key.toString();
            if (e.isCurse()) add(raw, "minecraft:curse", id);
            if (e.isTreasureOnly()) add(raw, "minecraft:treasure", id);
            else {
                add(raw, "minecraft:non_treasure", id);
                add(raw, "minecraft:on_mob_spawn_equipment", id);
                add(raw, "minecraft:on_traded_equipment", id);
            }
            if (e.isTradeable()) add(raw, "minecraft:tradeable", id);
            if (e.isDiscoverable()) add(raw, "minecraft:on_random_loot", id);
            if (e.isDiscoverable() && !e.isTreasureOnly()) add(raw, "minecraft:in_enchanting_table", id);
        }
        group(raw, "armor", "protection", "fire_protection", "blast_protection", "projectile_protection");
        group(raw, "damage", "sharpness", "smite", "bane_of_arthropods");
        group(raw, "boots", "frost_walker", "depth_strider");
        group(raw, "bow", "infinity", "mending");
        group(raw, "crossbow", "multishot", "piercing");
        group(raw, "mining", "fortune", "silk_touch");
        group(raw, "riptide", "riptide", "loyalty", "channeling");
        raw.computeIfAbsent("minecraft:exclusive_set/riptide", k -> new LinkedHashSet<>());
    }

    private static void group(Map<String, Set<String>> raw, String name, String... ids) {
        for (String i : ids) add(raw, "minecraft:exclusive_set/" + name, "minecraft:" + i);
    }

    private static void readJar(java.io.File jar, Map<String, Set<String>> raw) {
        try (ZipFile z = new ZipFile(jar)) {
            Map<String, ZipEntry> found = new LinkedHashMap<>();
            for (Enumeration<? extends ZipEntry> en = z.entries(); en.hasMoreElements(); ) {
                ZipEntry e = en.nextElement();
                String n = e.getName();
                if (!n.endsWith(".json")) continue;
                String rel = n.startsWith(ModPacks.OVERLAY + "/") ? n.substring(ModPacks.OVERLAY.length() + 1) : n;
                if (!rel.startsWith("data/")) continue;
                // The version overlay replaces the base file at the same path.
                if (found.containsKey(rel) && !n.startsWith(ModPacks.OVERLAY + "/")) continue;
                found.put(rel, e);
            }
            for (Map.Entry<String, ZipEntry> f : found.entrySet()) {
                String tag = tagId(f.getKey());
                if (tag == null) continue;
                try (InputStream in = z.getInputStream(f.getValue())) { parse(tag, new InputStreamReader(in, StandardCharsets.UTF_8), raw); }
            }
        } catch (IOException ex) {
            KeystoneLoader.log("WARN could not read enchantment tags from " + jar + ": " + ex);
        }
    }

    private static void readDir(Path dir, Map<String, Set<String>> raw) {
        if (!Files.isDirectory(dir)) return;
        try (Stream<Path> s = Files.walk(dir)) {
            for (Path p : (Iterable<Path>) s.filter(x -> x.toString().endsWith(".json"))::iterator) {
                String rel = dir.relativize(p).toString().replace('\\', '/');
                String tag = tagId(rel);
                if (tag == null) continue;
                try (java.io.Reader r = Files.newBufferedReader(p, StandardCharsets.UTF_8)) { parse(tag, r, raw); }
            }
        } catch (IOException ex) {
            KeystoneLoader.log("WARN could not read generated enchantment tags: " + ex);
        }
    }

    /** {@code data/ns/tags/enchantment(s)/a/b.json} to {@code ns:a/b}, or null for any other file. */
    static String tagId(String rel) {
        String[] p = rel.split("/", 5);
        if (p.length < 5 || !p[0].equals("data") || !p[2].equals("tags")) return null;
        String rest = rel.substring(("data/" + p[1] + "/tags/").length());
        String dir = rest.startsWith("enchantments/") ? "enchantments/" : rest.startsWith("enchantment/") ? "enchantment/" : null;
        if (dir == null) return null;
        return p[1] + ":" + rest.substring(dir.length(), rest.length() - ".json".length());
    }

    private static void parse(String tag, java.io.Reader r, Map<String, Set<String>> raw) {
        try {
            JsonObject o = JsonParser.parseReader(r).getAsJsonObject();
            if (o.has("replace") && o.get("replace").getAsBoolean()) raw.remove(tag);
            JsonArray values = o.has("values") ? o.getAsJsonArray("values") : new JsonArray();
            for (JsonElement v : values) {
                String s = v.isJsonObject() ? v.getAsJsonObject().get("id").getAsString() : v.getAsString();
                add(raw, tag, s);
            }
            raw.computeIfAbsent(tag, k -> new LinkedHashSet<>());
        } catch (RuntimeException ex) {
            KeystoneLoader.log("WARN bad enchantment tag " + tag + ": " + ex);
        }
    }
}
