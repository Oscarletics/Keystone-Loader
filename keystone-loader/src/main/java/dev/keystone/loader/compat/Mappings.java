package dev.keystone.loader.compat;

import dev.keystone.loader.KeystoneLoader;
import dev.keystone.loader.remap.GameRemapper;
import dev.keystone.loader.remap.ProguardMappings;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;

/** Downloads (once, checked) the name tables converted mods need. Nothing is redistributed. */
final class Mappings {
    private Mappings() {}
    /** MCPConfig release that matches Forge 1.20.1's SRG names. */
    static final String MCP_1201 = "1.20.1-20230612.114412";

    static NameMap intermediary(String mc, String side, File cache) {
        try {
            File jar = new File(cache, "mappings/intermediary-" + mc + "-v2.jar");
            String base = "https://maven.fabricmc.net/net/fabricmc/intermediary/" + mc + "/intermediary-" + mc + "-v2.jar";
            fetch(base, jar);
            long t = System.currentTimeMillis();
            NameMap n = NameMap.intermediary(jar, ProguardMappings.read(GameRemapper.mappings(mc, side)));
            KeystoneLoader.log("Loaded intermediary to Mojang names for " + mc + " (" + n.size() + " names, " + (System.currentTimeMillis() - t) + " ms)");
            return n;
        } catch (IOException e) { throw new UncheckedIOException("Could not get Fabric's intermediary mappings for " + mc, e); }
    }

    static NameMap srg(String mc, String side, File cache) {
        if (!mc.equals("1.20.1")) return null;
        try {
            File zip = new File(cache, "mappings/mcp_config-" + MCP_1201 + ".zip");
            fetch("https://maven.minecraftforge.net/de/oceanlabs/mcp/mcp_config/" + MCP_1201 + "/mcp_config-" + MCP_1201 + ".zip", zip);
            NameMap n = NameMap.srg(zip, ProguardMappings.read(GameRemapper.mappings(mc, side)));
            KeystoneLoader.log("Loaded SRG to Mojang names for " + mc + " (" + n.size() + " names)");
            return n;
        } catch (IOException e) { throw new UncheckedIOException("Could not get Forge's SRG mappings for " + mc, e); }
    }

    /** Downloads url to dest unless present, checking the Maven .sha1 next to it. */
    private static void fetch(String url, File dest) throws IOException {
        if (dest.isFile()) return;
        dest.getParentFile().mkdirs();
        KeystoneLoader.log("Downloading " + url);
        String want = new String(read(url + ".sha1"), "UTF-8").trim().split("\\s+")[0];
        byte[] b = read(url);
        String got;
        try { StringBuilder s = new StringBuilder(); for (byte x : MessageDigest.getInstance("SHA-1").digest(b)) s.append(String.format("%02x", x)); got = s.toString(); }
        catch (java.security.NoSuchAlgorithmException e) { throw new IOException(e); }
        if (!got.equalsIgnoreCase(want)) throw new IOException("SHA-1 mismatch for " + url + ": " + got + " != " + want);
        File tmp = new File(dest.getPath() + ".part");
        try (OutputStream o = new FileOutputStream(tmp)) { o.write(b); }
        if (!tmp.renameTo(dest)) throw new IOException("cannot write " + dest);
    }

    private static byte[] read(String url) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(20000); c.setReadTimeout(60000);
        c.setRequestProperty("User-Agent", "Keystone/" + KeystoneLoader.VERSION);
        try (InputStream in = c.getInputStream()) { return dev.keystone.loader.remap.JarRemapper.readAll(in); }
    }
}
