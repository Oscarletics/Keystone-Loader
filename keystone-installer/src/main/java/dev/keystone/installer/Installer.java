package dev.keystone.installer;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.regex.*;
import java.util.zip.*;

/** Installs Keystone into the official Minecraft Launcher or Prism Launcher. No dependencies; Java 8+. */
public final class Installer {
    /** Install targets. */
    public enum Target { OFFICIAL, PRISM, PRISM_ZIP, SERVER }

    public final String version;
    /** The Minecraft version to install for (one of {@link #supported}); see {@link #select}. */
    public String minecraft;
    private final Properties index;
    private final List<String> libraries;
    private final PrintStream log;
    /** Also put the Glow Berries example mod into mods/. */
    public boolean includeExample;
    /** Also put the Python Berries example mod (a Python mod; GraalPy downloads on first start) into mods/. */
    public boolean includePythonExample;
    /** Minecraft versions this installer has Keystone builds for. */
    public final List<String> supported;

    /** @param log progress output */
    public Installer(PrintStream log) throws IOException {
        Properties p = new Properties();
        try (InputStream in = res("index.properties")) { p.load(in); }
        version = p.getProperty("version");
        minecraft = p.getProperty("minecraft");
        libraries = Arrays.asList(p.getProperty("libraries").split(","));
        supported = Arrays.asList(p.getProperty("supported", minecraft).split(","));
        this.log = log;
        index = p;
    }

    /**
     * Chooses the Minecraft version to install for.
     * @param mc one of {@link #supported}
     * @return this
     */
    public Installer select(String mc) {
        if (!supported.contains(mc)) throw new IllegalArgumentException("Keystone " + version + " supports Minecraft " + String.join(", ", supported) + ", not " + mc);
        minecraft = mc;
        return this;
    }

    /** @return the Java major version the selected Minecraft version needs */
    public int java() { return Integer.parseInt(index.getProperty("java." + minecraft, "25")); }

    private static InputStream res(String name) throws IOException {
        InputStream in = Installer.class.getResourceAsStream("/keystone-install/" + name);
        if (in == null) throw new FileNotFoundException("installer resource missing: " + name);
        return in;
    }

    static String os() {
        String os = System.getProperty("os.name").toLowerCase(Locale.ROOT);
        return os.contains("win") ? "windows" : os.contains("mac") ? "mac" : "linux";
    }

    /** @return the default .minecraft folder for this OS */
    public static File defaultMinecraftDir() {
        String home = System.getProperty("user.home");
        switch (os()) {
            case "windows": return new File(System.getenv().getOrDefault("APPDATA", home + "\\AppData\\Roaming"), ".minecraft");
            case "mac": return new File(home, "Library/Application Support/minecraft");
            default: return new File(home, ".minecraft");
        }
    }

    /** @return the Prism Launcher data folder for this OS (portable/flatpak installs are detected when present) */
    public static File defaultPrismDir() {
        String home = System.getProperty("user.home");
        List<File> c = new ArrayList<>();
        switch (os()) {
            case "windows": c.add(new File(System.getenv().getOrDefault("APPDATA", home + "\\AppData\\Roaming"), "PrismLauncher")); break;
            case "mac": c.add(new File(home, "Library/Application Support/PrismLauncher")); break;
            default:
                String xdg = System.getenv("XDG_DATA_HOME");
                c.add(new File(xdg != null ? xdg : home + "/.local/share", "PrismLauncher"));
                c.add(new File(home, ".var/app/org.prismlauncher.PrismLauncher/data/PrismLauncher"));
        }
        for (File f : c) if (new File(f, "instances").isDirectory()) return f;
        return c.get(0);
    }

    /** group:artifact:version for an embedded jar file name */
    static String[] coords(String file, String fallbackVersion) {
        Matcher m = Pattern.compile("^(.+?)-(\\d+\\.[\\w.\\-+]*)\\.jar$").matcher(file);
        return m.matches() ? new String[]{"dev.keystone.local", m.group(1), m.group(2)} : new String[]{"dev.keystone.local", file.replace(".jar", ""), fallbackVersion};
    }

    private static String q(String s) { return "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"") + "\""; }

    /** Java 25 (Minecraft 26.x) needs the native-access flags; Java 17/21 would refuse to start with them. */
    private String jvmArgs() { return "-Dkeystone.gameVersion=" + minecraft + (java() >= 25 ? " --enable-native-access=ALL-UNNAMED --sun-misc-unsafe-memory-access=allow" : ""); }

    /** @return the official-launcher version id, e.g. keystone-0.1.0-26.3 */
    public String versionId() { return "keystone-" + version + "-" + minecraft; }

    /** Official launcher: version JSON + libraries under the .minecraft folder, optional profile. */
    public void installOfficial(File mcDir, boolean profile) throws IOException {
        if (!mcDir.isDirectory()) throw new IOException(mcDir + " does not exist. Start the Minecraft Launcher once, or choose the right folder.");
        StringBuilder libs = new StringBuilder();
        for (String f : libraries) {
            String[] c = coords(f, version);
            File out = new File(mcDir, "libraries/" + c[0].replace('.', '/') + "/" + c[1] + "/" + c[2] + "/" + c[1] + "-" + c[2] + ".jar");
            copy("libraries/" + f, out);
            if (libs.length() > 0) libs.append(",\n");
            libs.append("    {\"name\": ").append(q(c[0] + ":" + c[1] + ":" + c[2])).append("}");
        }
        StringBuilder jvm = new StringBuilder();
        for (String a : jvmArgs().split(" ")) jvm.append(jvm.length() > 0 ? ", " : "").append(q(a));
        String now = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSXXX").format(new Date());
        String json = "{\n  \"id\": " + q(versionId()) + ",\n  \"inheritsFrom\": " + q(minecraft) + ",\n  \"type\": \"release\",\n"
                + "  \"time\": " + q(now) + ",\n  \"releaseTime\": " + q(now) + ",\n"
                + "  \"mainClass\": \"dev.keystone.loader.launch.KeystoneLauncher\",\n"
                + "  \"arguments\": {\"game\": [], \"jvm\": [" + jvm + "]},\n  \"libraries\": [\n" + libs + "\n  ]\n}\n";
        File vdir = new File(mcDir, "versions/" + versionId());
        vdir.mkdirs();
        write(new File(vdir, versionId() + ".json"), json);
        log.println("Wrote " + new File(vdir, versionId() + ".json"));
        example(new File(mcDir, "mods"));
        if (profile) addProfile(mcDir, now);
        log.println("Done. Open the Minecraft Launcher and pick the \"Keystone " + minecraft + "\" installation. Put mods in " + new File(mcDir, "mods"));
    }

    private void addProfile(File mcDir, String now) throws IOException {
        File f = new File(mcDir, "launcher_profiles.json");
        String text = f.isFile() ? new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8) : "{\n  \"profiles\": {\n  },\n  \"version\": 3\n}\n";
        String key = "keystone-" + minecraft;
        String profile = q(key) + ": {\n      \"name\": " + q("Keystone " + minecraft) + ",\n      \"type\": \"custom\",\n      \"created\": " + q(now)
                + ",\n      \"lastUsed\": " + q(now) + ",\n      \"icon\": \"Furnace\",\n      \"lastVersionId\": " + q(versionId()) + "\n    }";
        // Replace an existing Keystone profile for this Minecraft version, else insert as the first profile.
        Matcher existing = Pattern.compile(Pattern.quote(q(key)) + "\\s*:\\s*\\{[^{}]*\\}").matcher(text);
        if (existing.find()) text = text.substring(0, existing.start()) + profile + text.substring(existing.end());
        else {
            Matcher m = Pattern.compile("\"profiles\"\\s*:\\s*\\{").matcher(text);
            if (!m.find()) throw new IOException("launcher_profiles.json has no \"profiles\" object; is it a Minecraft Launcher file?");
            String rest = text.substring(m.end());
            boolean empty = rest.trim().startsWith("}");
            text = text.substring(0, m.end()) + "\n    " + profile + (empty ? "\n  " : ",") + rest;
        }
        if (f.isFile()) Files.copy(f.toPath(), new File(mcDir, "launcher_profiles.json.keystone-backup").toPath(), StandardCopyOption.REPLACE_EXISTING);
        write(f, text);
        log.println("Added the \"Keystone " + minecraft + "\" profile to " + f);
    }

    /** Prism: a ready instance folder inside the Prism data folder. @return the instance folder */
    public File installPrism(File prismDir) throws IOException {
        File instances = new File(prismDir, "instances");
        if (!instances.isDirectory()) throw new IOException(instances + " does not exist. Start Prism Launcher once, or choose its data folder.");
        String base = "Keystone " + minecraft, name = base;
        File dir = new File(instances, name);
        for (int i = 2; dir.exists(); i++) dir = new File(instances, name = base + " (" + i + ")");
        Map<String, byte[]> files = prismFiles(name);
        for (Map.Entry<String, byte[]> e : files.entrySet()) { File out = new File(dir, e.getKey()); out.getParentFile().mkdirs(); Files.write(out.toPath(), e.getValue()); }
        example(new File(dir, "minecraft/mods"));
        log.println("Created Prism instance " + dir);
        log.println("Done. Restart Prism Launcher (or press F5) and launch \"" + name + "\". Put mods in " + new File(dir, "minecraft/mods"));
        return dir;
    }

    /** Prism: an importable instance zip (Add Instance > Import). */
    public void exportPrismZip(File zip) throws IOException {
        if (zip.getParentFile() != null) zip.getParentFile().mkdirs();
        try (ZipOutputStream z = new ZipOutputStream(new FileOutputStream(zip))) {
            for (Map.Entry<String, byte[]> e : prismFiles("Keystone " + minecraft).entrySet()) {
                z.putNextEntry(new ZipEntry(e.getKey())); z.write(e.getValue()); z.closeEntry();
            }
            z.putNextEntry(new ZipEntry("minecraft/mods/")); z.closeEntry();
            if (includeExample) { z.putNextEntry(new ZipEntry("minecraft/mods/glowberries.jar")); z.write(read("example/glowberries.jar")); z.closeEntry(); }
            if (includeExample) { z.putNextEntry(new ZipEntry("minecraft/mods/starloom.jar")); z.write(read("example/starloom.jar")); z.closeEntry(); }
            if (includePythonExample) { z.putNextEntry(new ZipEntry("minecraft/mods/pythonberries.jar")); z.write(read("example/pythonberries.jar")); z.closeEntry(); }
            if (includePythonExample) { z.putNextEntry(new ZipEntry("minecraft/mods/starloom-python.jar")); z.write(read("example/starloom-python.jar")); z.closeEntry(); }
        }
        log.println("Wrote " + zip + ". In Prism Launcher: Add Instance > Import > choose this file.");
    }

    /**
     * Dedicated server: downloads the vanilla server from Mojang (SHA-1 checked), unpacks it into
     * {@code .keystone/minecraft}, copies Keystone into {@code .keystone/libraries} and writes
     * {@code .keystone/server.args} plus start scripts. Start with {@code java @.keystone/server.args nogui}.
     */
    public void installServer(File dir, boolean onlyIfMissing) throws IOException {
        File ks = new File(dir, ".keystone");
        File args = new File(ks, "server.args");
        if (onlyIfMissing && args.isFile()) return;
        File mc = new File(ks, "minecraft");
        File game = new File(mc, "game.jar");
        if (!game.isFile()) {
            dir.mkdirs();
            log.println("Downloading the Minecraft " + minecraft + " server from Mojang...");
            String manifest = http("https://piston-meta.mojang.com/mc/game/version_manifest_v2.json");
            Matcher v = Pattern.compile("\\{\\s*\"id\"\\s*:\\s*\"" + Pattern.quote(minecraft) + "\"[^}]*?\"url\"\\s*:\\s*\"([^\"]+)\"").matcher(manifest);
            if (!v.find()) throw new IOException("Minecraft " + minecraft + " is not in Mojang's version list");
            String meta = http(v.group(1));
            Matcher sv = Pattern.compile("\"server\"\\s*:\\s*\\{\\s*\"sha1\"\\s*:\\s*\"(\\w+)\"[^}]*?\"url\"\\s*:\\s*\"([^\"]+)\"").matcher(meta);
            if (!sv.find()) throw new IOException("No server download for Minecraft " + minecraft);
            mc.mkdirs();
            File bundle = new File(mc, "server-bundle.jar");
            try (InputStream in = new java.net.URL(sv.group(2)).openStream()) { Files.copy(in, bundle.toPath(), StandardCopyOption.REPLACE_EXISTING); }
            if (!sv.group(1).equalsIgnoreCase(sha1(bundle))) { bundle.delete(); throw new IOException("Download corrupted (SHA-1 mismatch); try again"); }
            try (ZipFile z = new ZipFile(bundle)) {
                for (ZipEntry e : Collections.list(z.entries())) {
                    if (e.isDirectory()) continue;
                    File out = null;
                    if (e.getName().startsWith("META-INF/versions/") && e.getName().endsWith(".jar")) out = new File(mc, "game.jar.part");
                    else if (e.getName().startsWith("META-INF/libraries/")) out = new File(mc, "libraries/" + e.getName().substring("META-INF/libraries/".length()));
                    if (out == null) continue;
                    out.getParentFile().mkdirs();
                    try (InputStream in = z.getInputStream(e)) { Files.copy(in, out.toPath(), StandardCopyOption.REPLACE_EXISTING); }
                }
            }
            bundle.delete();
            Files.move(new File(mc, "game.jar.part").toPath(), game.toPath(), StandardCopyOption.REPLACE_EXISTING);
        }
        List<String> cp = new ArrayList<>();
        for (String f : libraries) { copy("libraries/" + f, new File(ks, "libraries/" + f)); cp.add(".keystone/libraries/" + f); }
        cp.add(".keystone/minecraft/game.jar");
        List<String> mcLibs = new ArrayList<>();
        collectJars(new File(mc, "libraries"), ".keystone/minecraft/libraries", mcLibs);
        Collections.sort(mcLibs);
        cp.addAll(mcLibs);
        StringBuilder a = new StringBuilder("-Xmx2G\n");
        for (String j : jvmArgs().split(" ")) a.append(j).append('\n');
        a.append("-Dkeystone.mainClass=net.minecraft.server.Main\n-Dkeystone.modsDir=mods\n");
        a.append("-cp\n\"").append(String.join(File.pathSeparator, cp)).append("\"\n");
        a.append("dev.keystone.loader.launch.KeystoneLauncher\n");
        write(args, a.toString());
        example(new File(dir, "mods"));
        File sh = new File(dir, "start.sh");
        if (!sh.exists()) { write(sh, "#!/bin/sh\ncd \"$(dirname \"$0\")\"\nexec java @.keystone/server.args nogui \"$@\"\n"); sh.setExecutable(true); }
        File bat = new File(dir, "start.bat");
        if (!bat.exists()) write(bat, "@echo off\r\ncd /d \"%~dp0\"\r\njava @.keystone/server.args nogui %*\r\npause\r\n");
        log.println("Done. Start the server with ./start.sh (or start.bat). Put mods in " + new File(dir, "mods")
                + ". On first start, accept the Minecraft EULA in eula.txt.");
    }

    private void example(File mods) throws IOException {
        mods.mkdirs();
        if (includeExample) {
            copy("example/glowberries.jar", new File(mods, "glowberries.jar"));
            log.println("Added the Glow Berries example mod to " + mods);
        }
        if (includeExample) {
            copy("example/starloom.jar", new File(mods, "starloom.jar"));
            log.println("Added the Starloom example mod to " + mods);
        }
        if (includePythonExample) {
            copy("example/pythonberries.jar", new File(mods, "pythonberries.jar"));
            log.println("Added the Python Berries example mod to " + mods);
        }
        if (includePythonExample) {
            copy("example/starloom-python.jar", new File(mods, "starloom-python.jar"));
            log.println("Added the Starloom (Python) example mod to " + mods);
        }
    }

    private static void collectJars(File d, String rel, List<String> out) {
        File[] fs = d.listFiles();
        if (fs == null) return;
        for (File f : fs) if (f.isDirectory()) collectJars(f, rel + "/" + f.getName(), out); else if (f.getName().endsWith(".jar")) out.add(rel + "/" + f.getName());
    }

    private static String http(String url) throws IOException {
        try (InputStream in = new java.net.URL(url).openStream()) {
            ByteArrayOutputStream b = new ByteArrayOutputStream();
            byte[] buf = new byte[65536];
            for (int n; (n = in.read(buf)) > 0; ) b.write(buf, 0, n);
            return new String(b.toByteArray(), StandardCharsets.UTF_8);
        }
    }

    private static String sha1(File f) throws IOException {
        try (InputStream in = new FileInputStream(f)) {
            java.security.MessageDigest d = java.security.MessageDigest.getInstance("SHA-1");
            byte[] buf = new byte[65536];
            for (int n; (n = in.read(buf)) > 0; ) d.update(buf, 0, n);
            StringBuilder sb = new StringBuilder();
            for (byte x : d.digest()) sb.append(String.format("%02x", x));
            return sb.toString();
        } catch (java.security.NoSuchAlgorithmException e) { throw new IOException(e); }
    }

    private Map<String, byte[]> prismFiles(String name) throws IOException {
        Map<String, byte[]> out = new LinkedHashMap<>();
        StringBuilder libs = new StringBuilder();
        for (String f : libraries) {
            String[] c = coords(f, version);
            out.put("libraries/" + c[1] + "-" + c[2] + ".jar", read("libraries/" + f));
            libs.append(libs.length() > 0 ? ",\n" : "").append("    {\"name\": ").append(q(c[0] + ":" + c[1] + ":" + c[2])).append(", \"MMC-hint\": \"local\"}");
        }
        String req = "[{\"uid\": \"net.minecraft\", \"equals\": " + q(minecraft) + "}]";
        out.put("patches/dev.keystone.loader.json", utf8("{\n  \"formatVersion\": 1,\n  \"uid\": \"dev.keystone.loader\",\n  \"name\": \"Keystone Loader\",\n  \"version\": "
                + q(version) + ",\n  \"requires\": " + req + ",\n  \"mainClass\": \"dev.keystone.loader.launch.KeystoneLauncher\",\n  \"libraries\": [\n" + libs + "\n  ]\n}\n"));
        out.put("mmc-pack.json", utf8("{\n  \"formatVersion\": 1,\n  \"components\": [\n    {\"uid\": \"net.minecraft\", \"version\": " + q(minecraft) + ", \"important\": true},\n"
                + "    {\"uid\": \"dev.keystone.loader\", \"version\": " + q(version) + ", \"cachedName\": \"Keystone Loader\", \"cachedVersion\": " + q(version)
                + ", \"cachedRequires\": " + req + "}\n  ]\n}\n"));
        out.put("instance.cfg", utf8("[General]\nConfigVersion=1.2\nInstanceType=OneSix\nname=" + name + "\niconKey=default\nnotes=Keystone " + version
                + " for Minecraft " + minecraft + ". Needs Java " + java() + ".\nOverrideJavaArgs=true\nJvmArgs=" + jvmArgs() + "\n"));
        return out;
    }

    private static byte[] utf8(String s) { return s.getBytes(StandardCharsets.UTF_8); }

    private static byte[] read(String name) throws IOException {
        try (InputStream in = res(name)) {
            ByteArrayOutputStream b = new ByteArrayOutputStream();
            byte[] buf = new byte[65536];
            for (int n; (n = in.read(buf)) > 0; ) b.write(buf, 0, n);
            return b.toByteArray();
        }
    }

    private static void copy(String name, File out) throws IOException {
        out.getParentFile().mkdirs();
        try (InputStream in = res(name)) { Files.copy(in, out.toPath(), StandardCopyOption.REPLACE_EXISTING); }
    }

    private static void write(File f, String s) throws IOException { Files.write(f.toPath(), utf8(s)); }
}
