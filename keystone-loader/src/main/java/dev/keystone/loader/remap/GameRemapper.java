package dev.keystone.loader.remap;

import dev.keystone.loader.KeystoneLoader;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipFile;

/**
 * Finds obfuscated Minecraft jars (1.20.x/1.21.x) and swaps them for a copy remapped to Mojang's official
 * names, so every adapter and Mixin works against readable names. The mappings are downloaded from Mojang
 * on first launch and the result is cached in {@code ~/.keystone/cache} (or {@code -Dkeystone.cacheDir});
 * neither is redistributed. {@code -Dkeystone.mappings=<file>} uses a local mappings file instead.
 */
public final class GameRemapper {
    private static final String MANIFEST = "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json";

    private GameRemapper() {}

    /**
     * @param jar a classpath entry
     * @return "client" or "server" if it is an obfuscated Minecraft game jar, else null
     */
    public static String obfuscatedSide(File jar) {
        if (!jar.isFile() || !jar.getName().endsWith(".jar")) return null;
        try (ZipFile z = new ZipFile(jar)) {
            boolean client = z.getEntry("net/minecraft/client/main/Main.class") != null;
            boolean server = z.getEntry("net/minecraft/server/Main.class") != null && z.getEntry("net/minecraft/bundler/Main.class") == null;
            if (!client && !server) return null;
            if (z.getEntry("net/minecraft/world/level/block/Block.class") != null) return null; // already readable (26.x, or remapped)
            return client ? "client" : "server";
        } catch (IOException e) {
            return null;
        }
    }

    /**
     * @param jar obfuscated game jar
     * @param version Minecraft version
     * @param side "client" or "server"
     * @return the remapped jar (cached)
     * @throws IOException if mappings cannot be fetched or the jar cannot be remapped
     */
    public static File remapped(File jar, String version, String side) throws IOException {
        File cache = new File(System.getProperty("keystone.cacheDir", new File(System.getProperty("user.home"), ".keystone/cache").getPath()));
        String sha = sha1(jar);
        File out = new File(cache, "minecraft-" + version + "-" + side + "-mojmap-" + sha.substring(0, 12) + ".jar");
        if (out.isFile()) { KeystoneLoader.log("Using remapped " + side + " jar " + out); return out; }
        String local = System.getProperty("keystone.mappings");
        File mappings = local != null ? new File(local) : new File(cache, "mappings/" + version + "-" + side + ".txt");
        if (!mappings.isFile()) download(version, side, mappings);
        KeystoneLoader.log("Remapping Minecraft " + version + " " + side + " to Mojang names (first launch only) ...");
        long t = System.currentTimeMillis();
        int n = JarRemapper.remap(jar, ProguardMappings.read(mappings), out);
        KeystoneLoader.log("Remapped " + n + " classes in " + (System.currentTimeMillis() - t) + " ms -> " + out);
        return out;
    }

    /** @return the Keystone cache folder ({@code -Dkeystone.cacheDir}, default {@code ~/.keystone/cache}) */
    public static File cacheDir() { return new File(System.getProperty("keystone.cacheDir", new File(System.getProperty("user.home"), ".keystone/cache").getPath())); }

    /**
     * @param version Minecraft version
     * @param side "client" or "server"
     * @return Mojang's mappings file, downloaded (SHA-1 checked) if needed
     * @throws IOException if it cannot be fetched
     */
    public static File mappings(String version, String side) throws IOException {
        String local = System.getProperty("keystone.mappings");
        File mappings = local != null ? new File(local) : new File(cacheDir(), "mappings/" + version + "-" + side + ".txt");
        if (!mappings.isFile()) download(version, side, mappings);
        return mappings;
    }

    private static void download(String version, String side, File dest) throws IOException {
        String manifest = get(MANIFEST);
        Matcher v = Pattern.compile("\\{\"id\":\\s*\"" + Pattern.quote(version) + "\"[^}]*?\"url\":\\s*\"([^\"]+)\"").matcher(manifest);
        if (!v.find()) throw new IOException("Minecraft " + version + " is not in Mojang's version manifest");
        String meta = get(v.group(1));
        Matcher m = Pattern.compile("\"" + side + "_mappings\":\\s*\\{\"sha1\":\\s*\"(\\w+)\",\\s*\"size\":\\s*\\d+,\\s*\"url\":\\s*\"([^\"]+)\"").matcher(meta);
        if (!m.find()) throw new IOException("No " + side + " mappings published for Minecraft " + version);
        KeystoneLoader.log("Downloading Mojang " + side + " mappings for " + version);
        File tmp = new File(dest.getPath() + "." + java.util.UUID.randomUUID() + ".part"); // unique: instances may share the cache
        if (dest.getParentFile() != null) dest.getParentFile().mkdirs();
        try (InputStream in = open(m.group(2)); OutputStream o = new FileOutputStream(tmp)) {
            byte[] b = new byte[65536]; int k;
            while ((k = in.read(b)) > 0) o.write(b, 0, k);
        }
        String got = sha1(tmp);
        if (!got.equals(m.group(1))) { tmp.delete(); throw new IOException("SHA-1 mismatch for " + side + " mappings: " + got); }
        if (!tmp.renameTo(dest)) throw new IOException("cannot write " + dest);
    }

    private static InputStream open(String url) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(20000); c.setReadTimeout(60000);
        c.setRequestProperty("User-Agent", "Keystone/" + KeystoneLoader.VERSION);
        return c.getInputStream();
    }

    private static String get(String url) throws IOException {
        try (InputStream in = open(url)) { return new String(JarRemapper.readAll(in), StandardCharsets.UTF_8); }
    }

    static String sha1(File f) throws IOException {
        try (InputStream in = new FileInputStream(f)) {
            MessageDigest d = MessageDigest.getInstance("SHA-1");
            byte[] b = new byte[65536]; int k;
            while ((k = in.read(b)) > 0) d.update(b, 0, k);
            StringBuilder s = new StringBuilder();
            for (byte x : d.digest()) s.append(String.format("%02x", x));
            return s.toString();
        } catch (java.security.NoSuchAlgorithmException e) { throw new IOException(e); }
    }
}
