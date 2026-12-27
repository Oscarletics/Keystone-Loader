package dev.keystone.loader;

import dev.keystone.api.ModContext;
import dev.keystone.api.ModInitializer;
import dev.keystone.loader.crash.ModAttribution;
import dev.keystone.loader.discovery.ModDiscovery;
import dev.keystone.loader.failure.HandlerGuard;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.*;

/** Broken mods are skipped, handler failures stay inside the mod, and crashes name the mod. */
class ModIsolationTest {
    @TempDir Path tmp;

    @AfterEach void cleanup() {
        System.clearProperty("keystone.safeMode");
        System.clearProperty("keystone.gameDir");
        System.clearProperty("keystone.reportDir");
        new File("keystone-safe-mode").delete();
        KeystoneLoader.resetForTests();
        GoodMod.ran = false;
    }

    /** Common entrypoint that records it ran. */
    public static final class GoodMod implements ModInitializer {
        static boolean ran;
        @Override public void init(ModContext ctx) { ran = true; }
    }

    /** Common entrypoint that fails. */
    public static final class BadMod implements ModInitializer {
        @Override public void init(ModContext ctx) { throw new IllegalStateException("nope-from-badmod"); }
    }

    /** Common entrypoint that throws a fatal JVM error. */
    public static final class OomMod implements ModInitializer {
        @Override public void init(ModContext ctx) { throw new OutOfMemoryError("oom-from-mod"); }
    }

    private File jar(String name, Object... entries) throws Exception {
        File f = tmp.resolve(name).toFile();
        f.getParentFile().mkdirs();
        try (ZipOutputStream z = new ZipOutputStream(new FileOutputStream(f))) {
            for (int i = 0; i < entries.length; i += 2) {
                z.putNextEntry(new ZipEntry((String) entries[i]));
                Object v = entries[i + 1];
                z.write(v instanceof String ? ((String) v).getBytes(StandardCharsets.UTF_8) : (byte[]) v);
            }
        }
        return f;
    }

    private static final String GOOD = "{\"schema\":1,\"id\":\"good\",\"version\":\"1.0.0\",\"name\":\"Good\",\"api\":\">=0.1\",\"entrypoints\":{\"main\":\"a.B\"}}";

    @Test void skipsCorruptJarAndInvalidManifest() throws Exception {
        Files.createDirectories(tmp.resolve("mods"));
        Files.write(tmp.resolve("mods/corrupt.jar"), new byte[]{1, 2, 3, 4, 5});
        jar("mods/badjson.jar", "keystone.mod.json", "{not json");
        jar("mods/badid.jar", "keystone.mod.json",
                "{\"schema\":1,\"id\":\"BadID\",\"version\":\"1.0\",\"api\":\"*\",\"entrypoints\":{\"main\":\"a.B\"}}");
        jar("mods/good.jar", "keystone.mod.json", GOOD);
        ModDiscovery.Result r = ModDiscovery.scan(tmp.resolve("mods").toFile(), "26.3", "0.1.0", KeystoneLoader.DEFAULT_MODULES);
        assertEquals(1, r.mods().size(), r.skipped().toString());
        assertEquals("good", r.mods().get(0).manifest().id());
        assertTrue(r.fatal().isEmpty(), r.fatal().toString());
        String skipped = r.skipped().toString();
        assertTrue(skipped.contains("corrupt.jar") && skipped.contains("skipped"), skipped);
        assertTrue(skipped.contains("badjson.jar") && skipped.contains("Not valid JSON"), skipped);
        assertTrue(skipped.contains("badid.jar") && skipped.contains("BadID"), skipped);
    }

    @Test void safeModePropertyLoadsNothing() throws Exception {
        jar("mods/good.jar", "keystone.mod.json", GOOD);
        System.setProperty("keystone.safeMode", "true");
        ModDiscovery.Result r = ModDiscovery.scan(tmp.resolve("mods").toFile(), "26.3", "0.1.0", KeystoneLoader.DEFAULT_MODULES);
        assertTrue(r.mods().isEmpty());
        assertTrue(r.warnings().toString().contains("keystone.safeMode"), r.warnings().toString());
        assertTrue(r.fatal().isEmpty());
    }

    @Test void safeModeMarkerInModsFolder() throws Exception {
        jar("mods/good.jar", "keystone.mod.json", GOOD);
        Files.write(tmp.resolve("mods/keystone-safe-mode"), new byte[0]);
        ModDiscovery.Result r = ModDiscovery.scan(tmp.resolve("mods").toFile(), "26.3", "0.1.0", KeystoneLoader.DEFAULT_MODULES);
        assertTrue(r.mods().isEmpty(), r.mods().toString());
        assertTrue(r.warnings().toString().contains("keystone-safe-mode"), r.warnings().toString());
    }

    @Test void safeModeMarkerInGameDirectory() throws Exception {
        jar("mods/good.jar", "keystone.mod.json", GOOD);
        // The game directory is the parent of the mods folder when --gameDir is not set.
        Path marker = tmp.resolve("keystone-safe-mode");
        Files.write(marker, new byte[0]);
        ModDiscovery.Result r = ModDiscovery.scan(tmp.resolve("mods").toFile(), "26.3", "0.1.0", KeystoneLoader.DEFAULT_MODULES);
        assertTrue(r.mods().isEmpty());
        assertTrue(r.warnings().toString().contains("keystone-safe-mode"), r.warnings().toString());
        assertTrue(r.warnings().toString().contains(tmp.toFile().getAbsolutePath())
                || r.warnings().get(0).contains("keystone-safe-mode"), r.warnings().toString());
    }

    @Test void safeModeMarkerUsesGameDirNotWorkingDirectory() throws Exception {
        jar("mods/good.jar", "keystone.mod.json", GOOD);
        File cwdMarker = new File("keystone-safe-mode");
        try {
            Files.write(cwdMarker.toPath(), new byte[0]);
            ModDiscovery.Result ignored = ModDiscovery.scan(tmp.resolve("mods").toFile(), "26.3", "0.1.0", KeystoneLoader.DEFAULT_MODULES);
            assertEquals(1, ignored.mods().size(), ignored.warnings().toString());
        } finally {
            Files.deleteIfExists(cwdMarker.toPath());
        }
        Path game = tmp.resolve("instance");
        Files.createDirectories(game);
        Files.write(game.resolve("keystone-safe-mode"), new byte[0]);
        System.setProperty("keystone.gameDir", game.toString());
        ModDiscovery.Result safe = ModDiscovery.scan(tmp.resolve("mods").toFile(), "26.3", "0.1.0", KeystoneLoader.DEFAULT_MODULES);
        assertTrue(safe.mods().isEmpty(), safe.mods().toString());
        assertTrue(safe.warnings().toString().contains(game.toString()) || safe.warnings().toString().contains("keystone-safe-mode"),
                safe.warnings().toString());
    }

    @Test void entrypointFailureSkipsThatModOnly() throws Exception {
        String bad = "{\"schema\":1,\"id\":\"badmod\",\"version\":\"2.0.0\",\"name\":\"Bad Mod\",\"api\":\">=0.1\","
                + "\"entrypoints\":{\"main\":\"dev.keystone.loader.ModIsolationTest$BadMod\"}}";
        String good = "{\"schema\":1,\"id\":\"goodmod\",\"version\":\"1.0.0\",\"name\":\"Good Mod\",\"api\":\">=0.1\","
                + "\"entrypoints\":{\"main\":\"dev.keystone.loader.ModIsolationTest$GoodMod\"}}";
        jar("mods/a-bad.jar", "keystone.mod.json", bad);
        jar("mods/b-good.jar", "keystone.mod.json", good);
        System.setProperty("keystone.reportDir", tmp.resolve("reports").toString());
        ModDiscovery.Result r = ModDiscovery.scan(tmp.resolve("mods").toFile(), "26.3", "0.1.0", KeystoneLoader.DEFAULT_MODULES);
        assertEquals(2, r.mods().size());
        KeystoneLoader.setup(ModIsolationTest.class.getClassLoader(), "26.3", r);
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        PrintStream old = System.out;
        System.setOut(new PrintStream(buf, true, StandardCharsets.UTF_8));
        try {
            KeystoneLoader.initMods(m -> null);
        } finally {
            System.setOut(old);
        }
        assertTrue(GoodMod.ran, "the good mod should still initialize");
        assertEquals(1, KeystoneLoader.failures().size());
        KeystoneLoader.Failure f = KeystoneLoader.failures().get(0);
        assertEquals("badmod", f.modId());
        assertTrue(f.reason().contains("nope-from-badmod"), f.reason());
        String log = buf.toString(StandardCharsets.UTF_8);
        assertTrue(log.contains("Skipping Bad Mod (badmod 2.0.0)"), log);
        assertTrue(log.contains("Other mods will still load"), log);
        assertTrue(Files.isDirectory(tmp.resolve("reports")));
    }

    @Test void attributesSyntheticStackToTheModJar() throws Exception {
        File jar = jar("brokenmod.jar",
                "com/example/broken/BrokenMod.class", new byte[]{0},
                "com/example/broken/BrokenMod$Inner.class", new byte[]{0});
        ModAttribution.ModRef mod = new ModAttribution.ModRef(jar, "brokenmod", "Broken Mod", "1.2.3");
        Throwable top = new RuntimeException("wrapper");
        top.setStackTrace(new StackTraceElement[]{
                new StackTraceElement("net.minecraft.CrashReport", "save", "CrashReport.java", 3)});
        Throwable root = new IllegalStateException("explode");
        root.setStackTrace(new StackTraceElement[]{
                new StackTraceElement("net.minecraft.server.MinecraftServer", "tick", "MinecraftServer.java", 8),
                new StackTraceElement("com.example.broken.BrokenMod", "onTick", "BrokenMod.java", 12)});
        top.initCause(root);
        ModAttribution.Hit hit = ModAttribution.attribute(top, Collections.singletonList(mod));
        assertNotNull(hit);
        assertEquals("brokenmod", hit.modId);
        assertTrue(hit.frame.contains("onTick"), hit.frame);
        assertTrue(hit.describe().contains("Broken Mod"), hit.describe());
        assertTrue(hit.describe().contains("1.2.3"), hit.describe());

        Throwable lambda = new RuntimeException("lambda");
        lambda.setStackTrace(new StackTraceElement[]{
                new StackTraceElement("com.example.broken.BrokenMod$$Lambda/0x0001", "run", null, -1)});
        ModAttribution.Hit viaLambda = ModAttribution.attribute(lambda, Collections.singletonList(mod));
        assertNotNull(viaLambda);
        assertEquals("brokenmod", viaLambda.modId);

        Throwable inner = new RuntimeException("inner");
        inner.setStackTrace(new StackTraceElement[]{
                new StackTraceElement("com.example.broken.BrokenMod$Inner", "go", "BrokenMod.java", 2)});
        assertEquals("brokenmod", ModAttribution.attribute(inner, Collections.singletonList(mod)).modId);

        Throwable none = new RuntimeException("vanilla");
        none.setStackTrace(new StackTraceElement[]{
                new StackTraceElement("net.minecraft.server.MinecraftServer", "tick", "MinecraftServer.java", 1),
                new StackTraceElement("java.lang.Thread", "run", "Thread.java", 1)});
        assertNull(ModAttribution.attribute(none, Collections.singletonList(mod)));
    }

    @Test void handlerFailuresAreRateLimitedAndNamed() throws Exception {
        String manifest = "{\"schema\":1,\"id\":\"noisymod\",\"version\":\"1.0.0\",\"name\":\"Noisy Mod\",\"api\":\">=0.1\",\"entrypoints\":{\"main\":\"com.example.noisy.Noisy\"}}";
        jar("mods/noisymod.jar", "keystone.mod.json", manifest, "com/example/noisy/Noisy.class", new byte[]{0});
        ModDiscovery.Result r = ModDiscovery.scan(tmp.resolve("mods").toFile(), "26.3", "0.1.0", KeystoneLoader.DEFAULT_MODULES);
        KeystoneLoader.setup(getClass().getClassLoader(), "26.3", r);
        HandlerGuard.resetForTests();
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        PrintStream old = System.out;
        System.setOut(new PrintStream(buf, true, StandardCharsets.UTF_8));
        try {
            for (int i = 0; i < 12; i++) {
                IllegalStateException ex = new IllegalStateException("tick-broke-" + i);
                ex.setStackTrace(new StackTraceElement[]{
                        new StackTraceElement("com.example.noisy.Noisy", "onTick", "Noisy.java", 4)});
                HandlerGuard.onFailure("EventKey[test:tick]", null, ex);
            }
            IllegalStateException other = new IllegalStateException("different");
            other.setStackTrace(new StackTraceElement[]{
                    new StackTraceElement("com.example.noisy.Noisy", "onChat", "Noisy.java", 9)});
            HandlerGuard.onFailure("EventKey[test:tick]", null, other);
        } finally {
            System.setOut(old);
        }
        String log = buf.toString(StandardCharsets.UTF_8);
        assertTrue(log.contains("noisymod"), log);
        assertTrue(log.contains("tick-broke-0"), log);
        assertFalse(log.contains("tick-broke-11"), log);
        assertTrue(log.contains("10 times"), log);
        assertTrue(log.contains("different"), log);
        int reports = count(log, "Event handler from");
        assertEquals(3, reports, log); // first, the 10th reminder, and the different frame
    }

    @Test void fatalHandlerErrorsPropagate() {
        OutOfMemoryError oom = new OutOfMemoryError("handler-oom");
        assertThrows(OutOfMemoryError.class, () -> HandlerGuard.onFailure("tick", null, oom));
        assertThrows(ThreadDeath.class, () -> HandlerGuard.onFailure("tick", null, new ThreadDeath()));
    }

    @Test void rateLimitMapIsCapped() {
        HandlerGuard.resetForTests();
        PrintStream old = System.out;
        System.setOut(new PrintStream(new ByteArrayOutputStream(), true, StandardCharsets.UTF_8));
        try {
            for (int i = 0; i < HandlerGuard.MAX_BUCKETS * 3; i++) {
                IllegalStateException ex = new IllegalStateException("boom");
                ex.setStackTrace(new StackTraceElement[]{
                        new StackTraceElement("com.example.many.Many", "m" + i, "Many.java", 1)});
                HandlerGuard.onFailure("EventKey[test:tick]", null, ex);
                assertTrue(HandlerGuard.trackedForTests() <= HandlerGuard.MAX_BUCKETS,
                        "tracked " + HandlerGuard.trackedForTests());
            }
        } finally {
            System.setOut(old);
            HandlerGuard.resetForTests();
        }
    }

    @Test void linkageErrorFromHandlerIsIsolatedNotFatal() {
        HandlerGuard.resetForTests();
        PrintStream old = System.out;
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        System.setOut(new PrintStream(buf, true, StandardCharsets.UTF_8));
        try {
            HandlerGuard.onFailure("EventKey[test:tick]", null, new NoSuchMethodError("missing"));
            HandlerGuard.onFailure("EventKey[test:tick]", null, new NoClassDefFoundError("gone"));
        } finally {
            System.setOut(old);
            HandlerGuard.resetForTests();
        }
        String log = buf.toString(StandardCharsets.UTF_8);
        assertTrue(log.contains("NoSuchMethodError"), log);
        assertTrue(log.contains("NoClassDefFoundError"), log);
    }

    @Test void entrypointVirtualMachineErrorIsNotSwallowed() throws Exception {
        String oom = "{\"schema\":1,\"id\":\"oommod\",\"version\":\"1.0.0\",\"name\":\"Oom Mod\",\"api\":\">=0.1\","
                + "\"entrypoints\":{\"main\":\"dev.keystone.loader.ModIsolationTest$OomMod\"}}";
        jar("mods/oom.jar", "keystone.mod.json", oom);
        ModDiscovery.Result r = ModDiscovery.scan(tmp.resolve("mods").toFile(), "26.3", "0.1.0", KeystoneLoader.DEFAULT_MODULES);
        KeystoneLoader.setup(ModIsolationTest.class.getClassLoader(), "26.3", r);
        OutOfMemoryError thrown = assertThrows(OutOfMemoryError.class, () -> KeystoneLoader.initMods(m -> null));
        assertEquals("oom-from-mod", thrown.getMessage());
        assertTrue(KeystoneLoader.failures().isEmpty(), KeystoneLoader.failures().toString());
    }

    private static int count(String text, String needle) {
        int n = 0, i = 0;
        while ((i = text.indexOf(needle, i)) >= 0) { n++; i += needle.length(); }
        return n;
    }
}
