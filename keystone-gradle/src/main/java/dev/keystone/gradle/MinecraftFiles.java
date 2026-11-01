package dev.keystone.gradle;

import groovy.json.JsonSlurper;
import org.gradle.api.GradleException;

import java.io.*;
import java.net.URL;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.*;
import java.util.zip.*;

/** Downloads Minecraft from Mojang into the Gradle user home cache (never into the project). */
final class MinecraftFiles {
    private MinecraftFiles() {}
    static final String MANIFEST = "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json";

    @SuppressWarnings("unchecked")
    static Map<String, Object> meta(String version) throws IOException {
        Map<String, Object> m = (Map<String, Object>) new JsonSlurper().parse(new URL(MANIFEST));
        for (Object o : (List<Object>) m.get("versions")) {
            Map<String, Object> v = (Map<String, Object>) o;
            if (version.equals(v.get("id"))) return (Map<String, Object>) new JsonSlurper().parse(new URL((String) v.get("url")));
        }
        throw new GradleException("Minecraft " + version + " is not in Mojang's version manifest");
    }

    static void fetch(String url, String sha1, File out) throws IOException {
        if (out.isFile() && (sha1 == null || sha1.equals(sha1(out)))) return;
        out.getParentFile().mkdirs();
        File tmp = new File(out.getPath() + ".part");
        try (InputStream in = new URL(url).openStream()) { Files.copy(in, tmp.toPath(), StandardCopyOption.REPLACE_EXISTING); }
        if (sha1 != null && !sha1.equals(sha1(tmp))) throw new GradleException("SHA-1 mismatch for " + url);
        Files.move(tmp.toPath(), out.toPath(), StandardCopyOption.REPLACE_EXISTING);
    }

    static String sha1(File f) throws IOException {
        try {
            MessageDigest d = MessageDigest.getInstance("SHA-1");
            d.update(Files.readAllBytes(f.toPath()));
            StringBuilder sb = new StringBuilder();
            for (byte b : d.digest()) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (java.security.NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }

    /** Server: dir/game.jar + dir/libraries (unpacked from Mojang's bundler jar). */
    @SuppressWarnings("unchecked")
    static void server(File dir, String version) throws IOException {
        if (new File(dir, "game.jar").isFile()) return;
        Map<String, Object> server = (Map<String, Object>) ((Map<String, Object>) meta(version).get("downloads")).get("server");
        File bundle = new File(dir, "server-bundle.jar");
        fetch((String) server.get("url"), (String) server.get("sha1"), bundle);
        try (ZipFile z = new ZipFile(bundle)) {
            for (ZipEntry e : Collections.list(z.entries())) {
                if (e.isDirectory()) continue;
                File out = null;
                if (e.getName().startsWith("META-INF/versions/") && e.getName().endsWith(".jar")) out = new File(dir, "game.jar.part");
                else if (e.getName().startsWith("META-INF/libraries/")) out = new File(dir, "libraries/" + e.getName().substring("META-INF/libraries/".length()));
                if (out == null) continue;
                out.getParentFile().mkdirs();
                try (InputStream in = z.getInputStream(e)) { Files.copy(in, out.toPath(), StandardCopyOption.REPLACE_EXISTING); }
            }
        }
        Files.delete(bundle.toPath());
        Files.move(new File(dir, "game.jar.part").toPath(), new File(dir, "game.jar").toPath());
    }

    /** Client: dir/client.jar, dir/libraries for this OS, and the asset index id (written to dir/asset-index.txt). */
    @SuppressWarnings("unchecked")
    static String client(File dir, String version, File assetsDir) throws Exception {
        File done = new File(dir, "asset-index.txt");
        if (done.isFile()) return new String(Files.readAllBytes(done.toPath())).trim();
        Map<String, Object> meta = meta(version);
        String os = System.getProperty("os.name").toLowerCase(Locale.ROOT);
        String osName = os.contains("win") ? "windows" : os.contains("mac") ? "osx" : "linux";
        boolean arm = System.getProperty("os.arch").contains("aarch64") || System.getProperty("os.arch").contains("arm");
        for (Object o : (List<Object>) meta.get("libraries")) {
            Map<String, Object> l = (Map<String, Object>) o;
            boolean ok = true;
            List<Object> rules = (List<Object>) l.get("rules");
            if (rules != null) {
                ok = false;
                for (Object ro : rules) {
                    Map<String, Object> r = (Map<String, Object>) ro;
                    Map<String, Object> ros = (Map<String, Object>) r.get("os");
                    boolean match = ros == null || osName.equals(ros.get("name"));
                    if (match) ok = "allow".equals(r.get("action"));
                }
            }
            String name = (String) l.get("name");
            if (name.contains("natives") && (name.contains("arm64") || name.contains("aarch")) != arm) ok = false;
            Map<String, Object> dl = (Map<String, Object>) l.get("downloads");
            Map<String, Object> a = dl == null ? null : (Map<String, Object>) dl.get("artifact");
            if (ok && a != null) fetch((String) a.get("url"), (String) a.get("sha1"), new File(dir, "libraries/" + a.get("path")));
        }
        Map<String, Object> c = (Map<String, Object>) ((Map<String, Object>) meta.get("downloads")).get("client");
        fetch((String) c.get("url"), (String) c.get("sha1"), new File(dir, "client.jar"));

        Map<String, Object> ai = (Map<String, Object>) meta.get("assetIndex");
        String id = (String) ai.get("id");
        File index = new File(assetsDir, "indexes/" + id + ".json");
        fetch((String) ai.get("url"), (String) ai.get("sha1"), index);
        Map<String, Object> objects = (Map<String, Object>) ((Map<String, Object>) new JsonSlurper().parse(index)).get("objects");
        ExecutorService pool = Executors.newFixedThreadPool(16);
        List<Future<?>> jobs = new ArrayList<>();
        for (Object o : objects.values()) {
            String hash = (String) ((Map<String, Object>) o).get("hash");
            String rel = hash.substring(0, 2) + "/" + hash;
            jobs.add(pool.submit(() -> { fetch("https://resources.download.minecraft.net/" + rel, hash, new File(assetsDir, "objects/" + rel)); return null; }));
        }
        try { for (Future<?> f : jobs) f.get(); } finally { pool.shutdown(); }
        Files.write(done.toPath(), id.getBytes());
        return id;
    }
}
