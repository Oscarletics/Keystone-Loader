package dev.keystone.loader.crash;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import static org.junit.jupiter.api.Assertions.*;

class LocalCrashReportsTest {
    @TempDir Path dir;
    final String savedConfigDir = System.getProperty("keystone.configDir");

    @AfterEach void restore() {
        if (savedConfigDir == null) System.clearProperty("keystone.configDir"); else System.setProperty("keystone.configDir", savedConfigDir);
        LocalCrashReports.resetForTests(null);
    }

    private void fresh() {
        System.clearProperty("keystone.configDir");
        LocalCrashReports.resetForTests(dir);
    }

    /** Stand-in for the game's CrashReport (same method names). */
    public static final class FakeCrashReport {
        final Throwable t; final Path file;
        FakeCrashReport(Throwable t, Path file) { this.t = t; this.file = file; }
        public String getTitle() { return "Ticking block entity"; }
        public Throwable getException() { return t; }
        public Path getSaveFile() { return file; }
        public String getDetails() { return "-- Block entity being ticked --\n  Name: test\n"; }
    }

    static Throwable boom() {
        try { throw new IllegalStateException("boom in mod", new NullPointerException("inner")); }
        catch (Throwable t) { return t; }
    }

    @Test void optInIsOffByDefaultAndNothingIsWritten() throws Exception {
        fresh();
        Path cfg = dir.resolve("config/keystone.toml");
        assertTrue(Files.exists(cfg), "config file created with defaults");
        assertTrue(new String(Files.readAllBytes(cfg), StandardCharsets.UTF_8).contains("crashReports.local = false"));
        assertFalse(LocalCrashReports.enabled());
        assertEquals("Local crash reports: Off", LocalCrashReports.toggleLabel());

        LocalCrashReports.onGameCrashReport(new FakeCrashReport(boom(), dir.resolve("crash-reports/crash.txt")));
        LocalCrashReports.onLaunchCrash(new RuntimeException("startup"));
        LocalCrashReports.Crash c = new LocalCrashReports.Crash(); c.error = boom();
        assertNull(LocalCrashReports.write(c));
        assertFalse(Files.exists(dir.resolve("keystone")), "no report folder while disabled");
        assertTrue(LocalCrashReports.reports().isEmpty());
    }

    @Test void optedInWritesStructuredReportWithMetadataAndStackTrace() throws Exception {
        fresh();
        assertTrue(LocalCrashReports.setEnabled(true).ok);
        assertTrue(LocalCrashReports.enabled());
        assertTrue(new String(Files.readAllBytes(dir.resolve("config/keystone.toml")), StandardCharsets.UTF_8).contains("crashReports.local = true"));
        // survives a restart
        LocalCrashReports.resetForTests(dir);
        assertTrue(LocalCrashReports.enabled(), "setting persisted");

        Path vanilla = dir.resolve("crash-reports/crash-2026-12-20_13.00.00-client.txt");
        LocalCrashReports.onGameCrashReport(new FakeCrashReport(boom(), vanilla));
        List<Path> reports = LocalCrashReports.reports();
        assertEquals(1, reports.size());
        String text = new String(Files.readAllBytes(reports.get(0)), StandardCharsets.UTF_8);
        assertTrue(reports.get(0).getFileName().toString().startsWith("keystone-crash-"));
        assertEquals(dir.resolve("keystone/crash-reports").toAbsolutePath().normalize(), reports.get(0).getParent());
        for (String want : new String[]{"---- Keystone local crash report ----", "Time: ", "Keystone: ", "Minecraft: ", "Java: ",
                "OS: ", "-- Native Keystone mods", "-- Converted Fabric/Forge/NeoForge mods", "-- Compatibility warnings and errors --",
                "-- Mod loading problems --", "-- Stack trace --", "Crash: Ticking block entity", "java.lang.IllegalStateException: boom in mod",
                "Caused by: java.lang.NullPointerException: inner", "at dev.keystone.loader.crash.LocalCrashReportsTest.boom",
                "-- Game crash report details --", "Block entity being ticked", "Nothing was uploaded"}) {
            assertTrue(text.contains(want), "missing " + want + " in:\n" + text);
        }
        // the same game crash report saved twice gives one Keystone report
        FakeCrashReport same = new FakeCrashReport(boom(), vanilla);
        LocalCrashReports.onGameCrashReport(same);
        LocalCrashReports.onGameCrashReport(same);
        assertEquals(2, LocalCrashReports.reports().size());

        // turning it off stops capture again, and persists
        assertTrue(LocalCrashReports.toggle().ok);
        assertFalse(LocalCrashReports.enabled());
        LocalCrashReports.resetForTests(dir);
        assertFalse(LocalCrashReports.enabled());
        LocalCrashReports.onGameCrashReport(new FakeCrashReport(boom(), vanilla));
        assertEquals(2, LocalCrashReports.reports().size());
    }

    @Test void homeDirectoryIsSanitized() throws Exception {
        fresh();
        LocalCrashReports.setEnabled(true);
        String home = System.getProperty("user.home");
        LocalCrashReports.onLaunchCrash(new RuntimeException("failed to read " + home + "/secret/file.json"));
        String text = new String(Files.readAllBytes(LocalCrashReports.latest()), StandardCharsets.UTF_8);
        assertFalse(text.contains(home), text);
        assertTrue(text.contains("~/secret/file.json"));
    }

    @Test void exportCopiesLatestAndHandlesMissingAndErrors() throws Exception {
        fresh();
        LocalCrashReports.Result none = LocalCrashReports.exportLatest();
        assertFalse(none.ok);
        assertNull(none.file);
        assertTrue(none.message.contains("off"), none.message);

        LocalCrashReports.setEnabled(true);
        none = LocalCrashReports.exportLatest();
        assertFalse(none.ok);
        assertTrue(none.message.contains("No local crash report yet"), none.message);
        assertFalse(Files.exists(dir.resolve("keystone/crash-reports/export")));

        LocalCrashReports.onLaunchCrash(new RuntimeException("first"));
        Thread.sleep(1100); // file names carry whole seconds
        LocalCrashReports.onLaunchCrash(new RuntimeException("second"));
        Path latest = LocalCrashReports.latest();
        assertTrue(new String(Files.readAllBytes(latest), StandardCharsets.UTF_8).contains("second"));

        LocalCrashReports.Result ok = LocalCrashReports.exportLatest();
        assertTrue(ok.ok, ok.message);
        Path exported = dir.resolve("keystone/crash-reports/export/keystone-crash-report-latest.txt").toAbsolutePath().normalize();
        assertEquals(exported, ok.file);
        assertTrue(ok.message.contains(exported.toString()), ok.message);
        assertArrayEquals(Files.readAllBytes(latest), Files.readAllBytes(exported));

        // exporting again replaces the export cleanly
        assertTrue(LocalCrashReports.exportLatest().ok);

        // error case: the export folder path is blocked by a file
        Files.delete(exported);
        Files.delete(exported.getParent());
        Files.write(exported.getParent(), new byte[]{1});
        LocalCrashReports.Result bad = LocalCrashReports.exportLatest();
        assertFalse(bad.ok);
        assertTrue(bad.message.startsWith("Could not export"), bad.message);
    }

    @Test void unreadableConfigKeepsItOff() throws Exception {
        System.clearProperty("keystone.configDir");
        Files.write(dir.resolve("config"), new byte[]{1}); // config dir path is a file
        LocalCrashReports.resetForTests(dir);
        assertFalse(LocalCrashReports.enabled());
        assertFalse(LocalCrashReports.setEnabled(true).ok);
    }

    @Test void transformerHooksEverySaveToFileOverload() throws Exception {
        CrashReportTransformer t = new CrashReportTransformer();
        assertTrue(t.handles("net/minecraft/CrashReport"));
        assertFalse(t.handles("net/minecraft/CrashReportCategory"));
        int checked = 0;
        for (String jar : new String[]{"/workspace/mc-client/client.jar",
                System.getProperty("user.home") + "/.keystone/cache/minecraft-1.21.1-server-mojmap-a8ae1f986e20.jar",
                System.getProperty("user.home") + "/.keystone/cache/minecraft-1.20.1-server-mojmap-9afed7fc4927.jar"}) {
            if (!Files.exists(Path.of(jar))) continue;
            byte[] orig;
            try (ZipFile z = new ZipFile(jar)) {
                ZipEntry e = z.getEntry("net/minecraft/CrashReport.class");
                try (InputStream in = z.getInputStream(e)) { orig = in.readAllBytes(); }
            }
            byte[] out = t.transform("net/minecraft/CrashReport", orig);
            final int[] saves = {0}, hooked = {0};
            new ClassReader(out).accept(new ClassVisitor(Opcodes.ASM9) {
                @Override public MethodVisitor visitMethod(int a, String name, String d, String s, String[] ex) {
                    if (!name.equals("saveToFile")) return null;
                    saves[0]++;
                    return new MethodVisitor(Opcodes.ASM9) {
                        boolean first = true;
                        @Override public void visitMethodInsn(int op, String owner, String n, String dd, boolean itf) {
                            if (first && owner.equals("dev/keystone/loader/crash/LocalCrashReports") && n.equals("onGameCrashReport")) hooked[0]++;
                            first = false;
                        }
                        @Override public void visitVarInsn(int op, int v) { }
                    };
                }
            }, 0);
            assertTrue(saves[0] >= 1, jar);
            assertEquals(saves[0], hooked[0], "every saveToFile hooked in " + jar);
            checked++;
        }
        assertTrue(checked > 0, "no game jar found to check the transformer against");
    }

    @Test void noNetworkCodeInCrashReportClasses() throws Exception {
        List<String> bad = new ArrayList<>();
        for (Class<?> c : new Class<?>[]{LocalCrashReports.class, CrashReportTransformer.class}) {
            String res = "/" + c.getName().replace('.', '/') + ".class";
            byte[] bytes;
            try (InputStream in = c.getResourceAsStream(res)) { bytes = in.readAllBytes(); }
            String cp = new String(bytes, StandardCharsets.ISO_8859_1);
            for (String net : new String[]{"java/net/", "javax/net/", "java/net/http", "HttpURLConnection", "Socket"})
                if (cp.contains(net)) bad.add(c.getSimpleName() + " references " + net);
        }
        assertTrue(bad.isEmpty(), bad.toString());
        String src = new String(Files.readAllBytes(Path.of("src/main/java/dev/keystone/loader/crash/LocalCrashReports.java")), StandardCharsets.UTF_8);
        assertFalse(src.contains("java.net"));
    }

    @Test void reportsFollowGameDirNotWorkingDirectory(@TempDir Path other) throws Exception {
        String savedGame = System.getProperty("keystone.gameDir");
        String savedMods = System.getProperty("keystone.modsDir");
        try {
            System.clearProperty("keystone.configDir");
            // --gameDir wins, as it does for the safe-mode marker.
            System.setProperty("keystone.gameDir", other.toString());
            LocalCrashReports.resetForTests(null);
            assertEquals(other.toAbsolutePath().normalize().resolve("keystone/crash-reports"),
                    LocalCrashReports.reportsDir().toAbsolutePath().normalize());
            // Without --gameDir, the folder that contains the mods folder.
            System.clearProperty("keystone.gameDir");
            Path inst = other.resolve("instance");
            Files.createDirectories(inst.resolve("mods"));
            System.setProperty("keystone.modsDir", inst.resolve("mods").toString());
            LocalCrashReports.resetForTests(null);
            assertEquals(inst.toAbsolutePath().normalize().resolve("keystone/crash-reports"),
                    LocalCrashReports.reportsDir().toAbsolutePath().normalize());
        } finally {
            if (savedGame == null) System.clearProperty("keystone.gameDir"); else System.setProperty("keystone.gameDir", savedGame);
            if (savedMods == null) System.clearProperty("keystone.modsDir"); else System.setProperty("keystone.modsDir", savedMods);
            LocalCrashReports.resetForTests(null);
        }
    }
}
