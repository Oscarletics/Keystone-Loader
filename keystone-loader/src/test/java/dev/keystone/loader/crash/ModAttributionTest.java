package dev.keystone.loader.crash;

import dev.keystone.loader.KeystoneLoader;
import dev.keystone.loader.discovery.ModDiscovery;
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
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.*;

/** Crash reports name the mod a synthetic stack trace points at. */
class ModAttributionTest {
    @TempDir Path tmp;

    @AfterEach void cleanup() {
        KeystoneLoader.resetForTests();
        LocalCrashReports.resetForTests(null);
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

    @Test void crashReportAndLogNameTheMod() throws Exception {
        String manifest = "{\"schema\":1,\"id\":\"brokenmod\",\"version\":\"1.2.3\",\"name\":\"Broken Mod\",\"api\":\">=0.1\","
                + "\"entrypoints\":{\"main\":\"com.example.broken.BrokenMod\"}}";
        jar("mods/brokenmod.jar", "keystone.mod.json", manifest, "com/example/broken/BrokenMod.class", new byte[]{0});
        ModDiscovery.Result r = ModDiscovery.scan(tmp.resolve("mods").toFile(), "26.3", "0.1.0", KeystoneLoader.DEFAULT_MODULES);
        assertEquals("brokenmod", r.mods().get(0).manifest().id());
        KeystoneLoader.setup(getClass().getClassLoader(), "26.3", r);
        LocalCrashReports.resetForTests(tmp.resolve("game"));
        assertTrue(LocalCrashReports.setEnabled(true).ok);

        Throwable t = new IllegalStateException("explode");
        t.setStackTrace(new StackTraceElement[]{
                new StackTraceElement("com.example.broken.BrokenMod", "onTick", "BrokenMod.java", 12),
                new StackTraceElement("net.minecraft.server.MinecraftServer", "tick", "MinecraftServer.java", 8)});
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        PrintStream old = System.out;
        System.setOut(new PrintStream(buf, true, StandardCharsets.UTF_8));
        try {
            LocalCrashReports.onLaunchCrash(t);
        } finally {
            System.setOut(old);
        }
        String log = buf.toString(StandardCharsets.UTF_8);
        assertTrue(log.contains("Crash attributed to mod"), log);
        assertTrue(log.contains("brokenmod"), log);
        String text = Files.readString(LocalCrashReports.latest());
        assertTrue(text.contains("-- Likely responsible mod --"), text);
        assertTrue(text.contains("brokenmod"), text);
        assertTrue(text.contains("onTick"), text);
        assertTrue(text.contains("BrokenMod.java:12"), text);
    }
}
