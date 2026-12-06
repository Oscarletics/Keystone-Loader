package dev.keystone.loader.data;

import dev.keystone.api.Identifier;
import dev.keystone.api.enchantment.EnchantmentDefinition;
import dev.keystone.loader.KeystoneLoader;
import dev.keystone.loader.discovery.ModDiscovery;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Collections;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * The {@code keystone/generated} data pack: recipes, tags, loot tables, advancements, worldgen features and
 * enchantments registered through the API, written to {@code .keystone/generated} in the game directory each time
 * the game scans its packs. Adapters add the directory as an always-enabled built-in pack above the mods' own.
 */
public final class GeneratedPack {
    private GeneratedPack() {}
    private static Map<String, String> last;

    /** @return the pack directory ({@code -Dkeystone.generatedDir} overrides it) */
    /**
     * A short hash of the generated files, used as the pack's known-pack version so a client and server running
     * different mod sets never mistake each other's generated data for their own.
     * @return hex digest, or "empty" before the first write
     */
    public static synchronized String version() {
        if (last == null) return "empty";
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
            for (Map.Entry<String, String> e : new java.util.TreeMap<String, String>(last).entrySet()) {
                md.update(e.getKey().getBytes(java.nio.charset.StandardCharsets.UTF_8));
                md.update((byte) 0);
                md.update(e.getValue().getBytes(java.nio.charset.StandardCharsets.UTF_8));
                md.update((byte) 0);
            }
            StringBuilder sb = new StringBuilder();
            byte[] h = md.digest();
            for (int i = 0; i < 8; i++) sb.append(String.format("%02x", h[i] & 0xff));
            return sb.toString();
        } catch (java.security.NoSuchAlgorithmException e) { return "unknown"; }
    }

    public static Path dir() { return Paths.get(System.getProperty("keystone.generatedDir", ".keystone/generated")); }

    /**
     * Writes the pack if its contents changed.
     * @param enchantments Keystone enchantments by id (written as data on 1.21 and later)
     * @param overlay the mod jars' version overlay folder such as {@code mc1_21_1/}, or empty
     * @return the pack directory
     */
    public static synchronized Path write(Map<Identifier, EnchantmentDefinition> enchantments, final String overlay) {
        DataPackWriter.Format f = DataPackWriter.Format.forGame(KeystoneLoader.gameVersion());
        Map<String, String> files = DataPackWriter.generate(f, enchantments == null ? Collections.<Identifier, EnchantmentDefinition>emptyMap() : enchantments,
                p -> existing(overlay, p));
        Path d = dir();
        if (!files.equals(last) || !java.nio.file.Files.isDirectory(d)) {
            try {
                DataPackWriter.write(d, files);
                last = files;
                KeystoneLoader.log("Keystone generated data pack: " + files.size() + " file(s) in " + d.toAbsolutePath());
            } catch (IOException e) {
                KeystoneLoader.log("WARN could not write the generated data pack: " + e);
            }
        }
        return d;
    }

    /** Reads a data file from the mods (version overlay first) or the game, for loot table injection. */
    static String existing(String overlay, String path) {
        for (ModDiscovery.Candidate c : KeystoneLoader.mods()) {
            try (ZipFile z = new ZipFile(c.jar())) {
                ZipEntry e = overlay == null || overlay.isEmpty() ? null : z.getEntry(overlay + path);
                if (e == null) e = z.getEntry(path);
                if (e != null) try (InputStream in = z.getInputStream(e)) { return read(in); }
            } catch (IOException ignored) { }
        }
        ClassLoader l = KeystoneLoader.gameLoader();
        if (l == null) l = GeneratedPack.class.getClassLoader();
        try (InputStream in = l.getResourceAsStream(path)) {
            return in == null ? null : read(in);
        } catch (IOException e) { return null; }
    }

    private static String read(InputStream in) throws IOException {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) b.write(buf, 0, n);
        return new String(b.toByteArray(), StandardCharsets.UTF_8);
    }
}
