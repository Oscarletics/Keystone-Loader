package dev.keystone.loader.settings;

import dev.keystone.loader.crash.LocalCrashReports;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class KeystoneSettingsTest {
    @TempDir Path dir;
    final String savedConfigDir = System.getProperty("keystone.configDir");
    final String savedCacheDir = System.getProperty("keystone.cacheDir");

    static void reset(Path d) throws Exception {
        java.lang.reflect.Method m = LocalCrashReports.class.getDeclaredMethod("resetForTests", Path.class);
        m.setAccessible(true);
        m.invoke(null, d);
    }

    @AfterEach void restore() throws Exception {
        if (savedConfigDir == null) System.clearProperty("keystone.configDir"); else System.setProperty("keystone.configDir", savedConfigDir);
        if (savedCacheDir == null) System.clearProperty("keystone.cacheDir"); else System.setProperty("keystone.cacheDir", savedCacheDir);
        reset(null);
    }

    private Path cache() throws Exception {
        Path c = dir.resolve("cache");
        System.setProperty("keystone.cacheDir", c.toString());
        Files.createDirectories(c.resolve("converted"));
        return c;
    }

    private static void file(Path p, int size) throws Exception {
        Files.createDirectories(p.getParent());
        Files.write(p, new byte[size]);
    }

    @Test void crashToggleAndExportGoThroughSettings() throws Exception {
        System.clearProperty("keystone.configDir");
        reset(dir);
        assertFalse(KeystoneSettings.crashReportsEnabled());
        assertEquals("Local crash reports: Off", KeystoneSettings.crashToggleLabel());
        assertTrue(KeystoneSettings.crashStatusLine().startsWith("Off (default)"), KeystoneSettings.crashStatusLine());

        KeystoneSettings.Result on = KeystoneSettings.toggleCrashReports();
        assertTrue(on.ok, on.message);
        assertTrue(KeystoneSettings.crashReportsEnabled());
        assertEquals("Local crash reports: On", KeystoneSettings.crashToggleLabel());
        assertTrue(new String(Files.readAllBytes(dir.resolve("config/keystone.toml")), StandardCharsets.UTF_8).contains("crashReports.local = true"));

        KeystoneSettings.Result none = KeystoneSettings.exportCrashReport();
        assertFalse(none.ok);

        LocalCrashReports.onLaunchCrash(new RuntimeException("settings test crash"));
        KeystoneSettings.Result ex = KeystoneSettings.exportCrashReport();
        assertTrue(ex.ok, ex.message);
        Path exported = dir.resolve("keystone/crash-reports/export/keystone-crash-report-latest.txt").toAbsolutePath().normalize();
        assertTrue(ex.message.contains(exported.toString()), ex.message);
        assertTrue(Files.isRegularFile(exported));
        assertTrue(KeystoneSettings.crashStatusLine().contains("1 saved report"), KeystoneSettings.crashStatusLine());

        assertTrue(KeystoneSettings.toggleCrashReports().ok);
        assertFalse(KeystoneSettings.crashReportsEnabled());
        assertTrue(KeystoneSettings.privacyNote().contains("uploads nothing"));
    }

    @Test void cacheStatsCountRealEntriesAndSize() throws Exception {
        Path c = cache();
        Path conv = c.resolve("converted");
        assertEquals(conv, KeystoneSettings.conversionCacheDir());
        assertEquals(0, KeystoneSettings.cacheStats().entries);
        file(conv.resolve("03109a81370c2515562ff06e-26.3-server-f86-e319ec8d.jar"), 1000);
        file(conv.resolve("03109a81370c2515562ff06e-26.3-server-f86-e319ec8d.properties"), 100);
        file(conv.resolve("03109a81370c2515562ff06e-1.21.1-client-f86-e319ec8d.jar"), 2000);
        file(conv.resolve("jei-nested-0.jar"), 500); // nested jar: a file, not a top-level entry
        file(conv.resolve("jei-nested-0.properties"), 50);
        file(conv.resolve("03109a81370c2515562ff06e-26.3-server-f86-e319ec8d.lock"), 0);
        KeystoneSettings.CacheStats s = KeystoneSettings.cacheStats();
        assertEquals(2, s.entries);
        assertEquals(5, s.files);
        assertEquals(3650, s.bytes);
        String sum = KeystoneSettings.cacheSummary();
        assertTrue(sum.startsWith("2 cached mod conversions, 5 files, 3.6 KB"), sum);

        assertTrue(KeystoneSettings.isTopLevelEntry("abcdef0123456789abcdef01-1.20.1-client-f86-0a1b2c3d.jar"));
        assertFalse(KeystoneSettings.isTopLevelEntry("sodium-nested-1.jar"));
    }

    @Test void missingCacheIsReportedAsEmpty() throws Exception {
        Path c = dir.resolve("nocache");
        System.setProperty("keystone.cacheDir", c.toString());
        assertEquals(0, KeystoneSettings.cacheStats().files);
        assertTrue(KeystoneSettings.cacheSummary().startsWith("Empty"), KeystoneSettings.cacheSummary());
        KeystoneSettings.Result r = KeystoneSettings.clearCache();
        assertTrue(r.ok);
        assertTrue(r.message.contains("already empty"), r.message);
        assertFalse(Files.exists(c), "clearing must not create folders");
    }

    @Test void clearOnlyRemovesConversionCacheFiles() throws Exception {
        Path c = cache();
        Path conv = c.resolve("converted");
        file(conv.resolve("03109a81370c2515562ff06e-26.3-server-f86-e319ec8d.jar"), 1000);
        file(conv.resolve("03109a81370c2515562ff06e-26.3-server-f86-e319ec8d.properties"), 100);
        file(conv.resolve("jei-nested-0.jar"), 500);
        file(conv.resolve("03109a81370c2515562ff06e-26.3-server-f86-e319ec8d.lock"), 0);
        file(conv.resolve("sub/keep.jar"), 10);
        // everything else in the Keystone cache stays
        file(c.resolve("mappings/intermediary-1.21.1-v2.jar"), 10);
        file(c.resolve("minecraft-1.21.1-server-mojmap-a8ae1f986e20.jar"), 10);
        file(c.resolve("graalpy-24.2.2/runtime"), 10);
        // a symlink inside converted pointing outside must not be followed or removed
        Path outside = dir.resolve("outside");
        file(outside.resolve("precious.jar"), 10);
        boolean symlinks = true;
        try { Files.createSymbolicLink(conv.resolve("link-dir"), outside); Files.createSymbolicLink(conv.resolve("link.jar"), outside.resolve("precious.jar")); }
        catch (Exception e) { symlinks = false; }

        KeystoneSettings.Result r = KeystoneSettings.clearCache();
        assertTrue(r.ok, r.message);
        assertTrue(r.message.startsWith("Cleared 3 cached files"), r.message);
        assertTrue(r.message.contains("1.6 KB"), r.message);
        assertFalse(Files.exists(conv.resolve("03109a81370c2515562ff06e-26.3-server-f86-e319ec8d.jar")));
        assertFalse(Files.exists(conv.resolve("jei-nested-0.jar")));
        assertTrue(Files.exists(conv.resolve("03109a81370c2515562ff06e-26.3-server-f86-e319ec8d.lock")), "lock files kept");
        assertTrue(Files.exists(conv.resolve("sub/keep.jar")), "sub-folders untouched");
        assertTrue(Files.exists(c.resolve("mappings/intermediary-1.21.1-v2.jar")));
        assertTrue(Files.exists(c.resolve("minecraft-1.21.1-server-mojmap-a8ae1f986e20.jar")));
        assertTrue(Files.exists(c.resolve("graalpy-24.2.2/runtime")));
        if (symlinks) {
            assertTrue(Files.isSymbolicLink(conv.resolve("link-dir")));
            assertTrue(Files.isSymbolicLink(conv.resolve("link.jar")));
            assertTrue(Files.exists(outside.resolve("precious.jar")));
        }
        assertEquals(0, KeystoneSettings.cacheStats().entries);

        // clearing again is harmless
        KeystoneSettings.Result again = KeystoneSettings.clearCache();
        assertTrue(again.ok);
        assertTrue(again.message.startsWith("Cleared 0 cached files"), again.message);
    }

    @Test void clearRefusesWhenConvertedIsNotAFolderOrIsASymlink() throws Exception {
        Path c = dir.resolve("cache2");
        System.setProperty("keystone.cacheDir", c.toString());
        Files.createDirectories(c);
        Files.write(c.resolve("converted"), new byte[]{1});
        KeystoneSettings.Result r = KeystoneSettings.clearCache();
        assertFalse(r.ok);
        assertTrue(Files.exists(c.resolve("converted")));
        Files.delete(c.resolve("converted"));

        Path outside = dir.resolve("outside2");
        file(outside.resolve("precious.jar"), 10);
        try { Files.createSymbolicLink(c.resolve("converted"), outside); } catch (Exception e) { assumeTrue(false, "no symlinks"); }
        r = KeystoneSettings.clearCache();
        assertFalse(r.ok, r.message);
        assertTrue(Files.exists(outside.resolve("precious.jar")), "must not clear through a symlinked cache folder");
    }

    @Test void infoLinesAreLocalAndComplete() {
        List<String> lines = KeystoneSettings.infoLines("1.21.1");
        assertEquals(4, lines.size());
        assertTrue(lines.get(0).contains("Keystone ") && lines.get(0).contains("Minecraft 1.21.1"), lines.get(0));
        assertTrue(lines.get(1).startsWith("Loaded mods: "), lines.get(1));
        assertTrue(lines.get(2).startsWith("Java "), lines.get(2));
        assertTrue(lines.get(3).contains("not checked online"), lines.get(3));
    }

    @Test void humanSizeAndTilde() {
        assertEquals("0 B", KeystoneSettings.humanSize(0));
        assertEquals("1023 B", KeystoneSettings.humanSize(1023));
        assertEquals("1.0 KB", KeystoneSettings.humanSize(1024));
        assertEquals("1.8 GB", KeystoneSettings.humanSize((long) (1.8 * 1024 * 1024 * 1024)));
        Path home = Path.of(System.getProperty("user.home"));
        assertEquals("~", KeystoneSettings.tildify(home));
        assertEquals("~/.keystone/cache", KeystoneSettings.tildify(home.resolve(".keystone/cache")));
        assertEquals("/srv/x", KeystoneSettings.tildify(Path.of("/srv/x")));
    }

    @Test void layoutFitsAtStandardGuiScalesWithoutOverlap() {
        // Scaled sizes Minecraft produces at GUI scales 1-4 on common window sizes, including the 320x240 minimum.
        int[][] sizes = {{320, 240}, {427, 240}, {320, 270}, {400, 240}, {480, 270}, {420, 240}, {640, 360}, {640, 480},
                {854, 480}, {960, 540}, {1280, 720}, {1920, 1080}, {341, 256}, {455, 256}};
        List<String> bad = new ArrayList<>();
        for (int[] s : sizes) for (int tab = 0; tab < SettingsLayout.TABS; tab++) {
            SettingsLayout.Layout l = SettingsLayout.compute(s[0], s[1], tab);
            if (!l.fits()) bad.add(s[0] + "x" + s[1] + " tab " + tab);
            if (tab == 0 && (l.pythonToggle == null || l.buttons.size() != 3)) bad.add("python toggle missing " + s[0] + "x" + s[1]);
            // content must stay below the tab row and above Done
            for (SettingsLayout.Block b : l.blocks) if (b.rect.y < SettingsLayout.TAB_Y + SettingsLayout.BTN_H) bad.add("block under tabs " + s[0] + "x" + s[1]);
            for (SettingsLayout.Rect r : l.buttons) if (r.y < SettingsLayout.TAB_Y + SettingsLayout.BTN_H || r.bottom() > l.done.y) bad.add("button out of content " + s[0] + "x" + s[1] + " " + r);
        }
        // sweep every size from the minimum up
        for (int w = 320; w <= 1000; w += 7) for (int h = 240; h <= 800; h += 9) for (int tab = 0; tab < SettingsLayout.TABS; tab++)
            if (!SettingsLayout.compute(w, h, tab).fits()) bad.add("sweep " + w + "x" + h + " tab " + tab);
        assertTrue(bad.isEmpty(), bad.toString());
    }

    @Test void noNetworkCodeInSettingsClasses() throws Exception {
        List<String> bad = new ArrayList<>();
        for (Class<?> c : new Class<?>[]{KeystoneSettings.class, SettingsLayout.class}) {
            String res = "/" + c.getName().replace('.', '/') + ".class";
            byte[] bytes;
            try (InputStream in = c.getResourceAsStream(res)) { bytes = in.readAllBytes(); }
            String cp = new String(bytes, StandardCharsets.ISO_8859_1);
            for (String net : new String[]{"java/net/", "javax/net/", "HttpURLConnection", "Socket"})
                if (cp.contains(net)) bad.add(c.getSimpleName() + " references " + net);
        }
        assertTrue(bad.isEmpty(), bad.toString());
        for (String f : new String[]{"KeystoneSettings.java", "SettingsLayout.java"}) {
            String src = new String(Files.readAllBytes(Path.of("src/main/java/dev/keystone/loader/settings/" + f)), StandardCharsets.UTF_8);
            assertFalse(src.contains("java.net"), f);
        }
    }
}
