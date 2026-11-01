package dev.keystone.gradle;

import org.gradle.api.*;
import org.gradle.api.artifacts.Configuration;
import org.gradle.api.file.FileCollection;
import org.gradle.api.plugins.JavaPlugin;
import org.gradle.api.tasks.JavaExec;
import org.gradle.api.tasks.bundling.Jar;
import org.gradle.api.tasks.compile.JavaCompile;
import org.gradle.jvm.toolchain.JavaLanguageVersion;
import org.gradle.jvm.toolchain.JavaToolchainService;

import java.io.*;
import java.nio.file.Files;
import java.util.*;
import java.util.concurrent.Callable;

/**
 * {@code plugins { id 'dev.keystone.mod' }}: compiles against the Keystone API (Java 8 bytecode), adds
 * {@code keystoneCheck} to {@code check}, and {@code runClient} / {@code runServer} that start Minecraft with
 * Keystone and your mod from {@code run/}. Python sources in {@code src/main/python} are packed under
 * {@code python/} in the jar.
 */
public class KeystonePlugin implements Plugin<Project> {
    static String ownVersion() {
        try (InputStream in = KeystonePlugin.class.getResourceAsStream("/keystone-gradle.properties")) {
            Properties p = new Properties(); p.load(in); return p.getProperty("version");
        } catch (IOException | NullPointerException e) { return "0.1.0-SNAPSHOT"; }
    }

    @Override
    public void apply(Project p) {
        p.getPluginManager().apply(JavaPlugin.class);
        KeystoneExtension ext = p.getExtensions().create("keystone", KeystoneExtension.class);
        ext.getMinecraft().convention(String.valueOf(p.findProperty("keystone.minecraft") == null ? "26.3" : p.findProperty("keystone.minecraft")));
        ext.getVersion().convention(ownVersion());
        ext.getAcceptEula().convention("true".equals(p.findProperty("keystone.acceptEula")));

        p.getRepositories().mavenLocal();
        p.getRepositories().mavenCentral();
        p.getRepositories().maven(r -> { r.setUrl("https://maven.fabricmc.net/"); r.content(c -> c.includeGroup("net.fabricmc")); });
        p.getTasks().withType(JavaCompile.class).configureEach(t -> { t.getOptions().getRelease().convention(8); t.getOptions().setEncoding("UTF-8"); });

        Configuration loader = p.getConfigurations().create("keystoneLoader");
        Configuration adapter = p.getConfigurations().create("keystoneAdapter", c -> c.setTransitive(false));
        Configuration checker = p.getConfigurations().create("keystoneChecker");
        // Python bridge: always on the run class path; Keystone only starts GraalPy if a mod has a py: entrypoint.
        Configuration python = p.getConfigurations().create("keystonePython", c -> c.setTransitive(false));
        p.getDependencies().addProvider("compileOnly", ext.getVersion().map(v -> "dev.keystone:keystone-api:" + v));
        p.getDependencies().addProvider("keystoneLoader", ext.getVersion().map(v -> "dev.keystone:keystone-loader:" + v));
        p.getDependencies().addProvider("keystoneAdapter", ext.getVersion().map(v -> "dev.keystone:keystone-adapter-26x:" + v));
        p.getDependencies().addProvider("keystonePython", ext.getVersion().map(v -> "dev.keystone:keystone-python:" + v));
        p.getDependencies().addProvider("keystoneChecker", ext.getVersion().map(v -> "dev.keystone:keystone-checker:" + v));

        File cache = new File(p.getGradle().getGradleUserHomeDir(), "caches/keystone/minecraft");
        Object assetsProp = p.findProperty("keystone.assetsDir");
        File assets = assetsProp != null ? p.file(assetsProp) : new File(cache, "assets");
        org.gradle.api.provider.Provider<File> serverDir = ext.getMinecraft().map(v -> new File(cache, v + "/server"));
        org.gradle.api.provider.Provider<File> clientDir = ext.getMinecraft().map(v -> new File(cache, v + "/client"));
        JavaToolchainService tc = p.getExtensions().getByType(JavaToolchainService.class);
        Jar jar = (Jar) p.getTasks().getByName("jar");
        // Python mods: src/main/python/** ships as python/** in the jar (see docs/PYTHON_MODS.md).
        jar.from(p.file("src/main/python"), c -> { c.into("python"); c.exclude("**/__pycache__/**", "**/*.pyc"); });

        p.getTasks().register("keystoneCheck", JavaExec.class, t -> {
            t.setGroup("verification");
            t.setDescription("Runs keystone-check on the mod jar (manifest, API use, Python, mixins)");
            t.dependsOn(jar);
            t.setClasspath(checker);
            t.getMainClass().set("dev.keystone.checker.Main");
            t.getArgumentProviders().add(() -> Collections.singletonList(jar.getArchiveFile().get().getAsFile().getPath()));
        });
        p.getTasks().named("check", t -> t.dependsOn("keystoneCheck"));

        p.getTasks().register("downloadMinecraftServer", t -> {
            t.setGroup("keystone");
            t.setDescription("Downloads the Minecraft server from Mojang into ~/.gradle/caches/keystone");
            t.doLast(x -> { try { MinecraftFiles.server(serverDir.get(), ext.getMinecraft().get()); } catch (IOException e) { throw new GradleException("Download failed: " + e, e); } });
        });
        p.getTasks().register("downloadMinecraftClient", t -> {
            t.setGroup("keystone");
            t.setDescription("Downloads the Minecraft client, libraries and assets from Mojang into ~/.gradle/caches/keystone");
            t.doLast(x -> { try { MinecraftFiles.client(clientDir.get(), ext.getMinecraft().get(), assets); } catch (Exception e) { throw new GradleException("Download failed: " + e, e); } });
        });

        p.getTasks().register("runServer", JavaExec.class, t -> {
            t.setGroup("keystone");
            t.setDescription("Starts a dedicated server with Keystone and this mod in run/server (needs -Pkeystone.acceptEula=true)");
            t.dependsOn(jar, "downloadMinecraftServer");
            File run = p.file("run/server");
            t.setWorkingDir(run);
            t.getJavaLauncher().set(tc.launcherFor(s -> s.getLanguageVersion().set(JavaLanguageVersion.of(25))));
            t.setClasspath(loader);
            t.getMainClass().set("dev.keystone.loader.launch.KeystoneLauncher");
            t.args("nogui");
            t.setMaxHeapSize("2G");
            t.jvmArgs("--enable-native-access=ALL-UNNAMED", "--sun-misc-unsafe-memory-access=allow");
            t.doFirst(x -> {
                if (!ext.getAcceptEula().get())
                    throw new GradleException("Accept the Minecraft EULA (https://aka.ms/MinecraftEULA): keystone { acceptEula = true } or -Pkeystone.acceptEula=true");
                File mods = prepare(p, run, jar);
                write(new File(run, "eula.txt"), "eula=true\n");
                File props = new File(run, "server.properties");
                if (!props.exists()) write(props, "online-mode=false\nspawn-protection=0\n");
                List<File> cp = new ArrayList<>();
                cp.add(new File(serverDir.get(), "game.jar"));
                cp.addAll(jars(new File(serverDir.get(), "libraries")));
                cp.addAll(adapter.getFiles());
                cp.addAll(python.getFiles());
                t.systemProperty("keystone.gameClasspath", join(cp));
                t.systemProperty("keystone.mainClass", "net.minecraft.server.Main");
                t.systemProperty("keystone.gameVersion", ext.getMinecraft().get());
                t.systemProperty("keystone.modsDir", mods.getAbsolutePath());
            });
        });

        p.getTasks().register("runClient", JavaExec.class, t -> {
            t.setGroup("keystone");
            t.setDescription("Starts the Minecraft client (offline, player 'Dev') with Keystone and this mod in run/client");
            t.dependsOn(jar, "downloadMinecraftClient");
            File run = p.file("run/client");
            t.setWorkingDir(run);
            t.getJavaLauncher().set(tc.launcherFor(s -> s.getLanguageVersion().set(JavaLanguageVersion.of(25))));
            t.setClasspath(p.files((Callable<Object>) () -> {
                List<File> cp = new ArrayList<>();
                for (File f : loader.getFiles()) if (!f.getName().startsWith("gson") && !f.getName().startsWith("error_prone")) cp.add(f);
                cp.addAll(adapter.getFiles());
                cp.addAll(python.getFiles());
                cp.add(new File(clientDir.get(), "client.jar"));
                cp.addAll(jars(new File(clientDir.get(), "libraries")));
                return cp;
            }));
            t.getMainClass().set("dev.keystone.loader.launch.KeystoneLauncher");
            t.setMaxHeapSize("2G");
            t.jvmArgs("--enable-native-access=ALL-UNNAMED", "--sun-misc-unsafe-memory-access=allow");
            t.doFirst(x -> {
                File mods = prepare(p, run, jar);
                String index;
                try { index = new String(Files.readAllBytes(new File(clientDir.get(), "asset-index.txt").toPath())).trim(); }
                catch (IOException e) { throw new GradleException("Run downloadMinecraftClient first", e); }
                t.systemProperty("keystone.gameVersion", ext.getMinecraft().get());
                t.systemProperty("keystone.modsDir", mods.getAbsolutePath());
                t.args("--username", "Dev", "--version", ext.getMinecraft().get(), "--gameDir", run.getAbsolutePath(),
                        "--assetsDir", assets.getAbsolutePath(), "--assetIndex", index,
                        "--uuid", "00000000-0000-0000-0000-000000000001", "--accessToken", "0", "--versionType", "release");
            });
        });
    }

    private static File prepare(Project p, File run, Jar jar) {
        File mods = new File(run, "mods");
        mods.mkdirs();
        File built = jar.getArchiveFile().get().getAsFile();
        File[] old = mods.listFiles((d, n) -> n.startsWith(jar.getArchiveBaseName().get() + "-"));
        if (old != null) for (File f : old) f.delete();
        p.copy(c -> { c.from(built); c.into(mods); });
        return mods;
    }

    private static List<File> jars(File dir) {
        List<File> out = new ArrayList<>();
        File[] fs = dir.listFiles();
        if (fs == null) return out;
        Arrays.sort(fs);
        for (File f : fs) if (f.isDirectory()) out.addAll(jars(f)); else if (f.getName().endsWith(".jar")) out.add(f);
        return out;
    }

    private static String join(List<File> fs) {
        StringBuilder sb = new StringBuilder();
        for (File f : fs) { if (sb.length() > 0) sb.append(File.pathSeparator); sb.append(f.getAbsolutePath()); }
        return sb.toString();
    }

    private static void write(File f, String s) {
        try { Files.write(f.toPath(), s.getBytes("UTF-8")); } catch (IOException e) { throw new GradleException("Cannot write " + f, e); }
    }
}
