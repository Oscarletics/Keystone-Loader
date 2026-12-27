package dev.keystone.loader.python;

import dev.keystone.api.Mods;
import dev.keystone.loader.KeystoneLoader;
import dev.keystone.loader.config.KeystoneConfig;
import dev.keystone.loader.discovery.ModDiscovery;
import dev.keystone.loader.settings.KeystoneSettings;
import dev.keystone.manifest.ManifestParser;
import dev.keystone.manifest.ModManifest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.FileOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.*;

/** Python support toggle: default on, persisted, the skip decision, and full unload at discovery. */
class PythonSupportTest {
    @TempDir Path dir;
    final String savedConfigDir = System.getProperty("keystone.configDir");

    @AfterEach void restore() {
        if (savedConfigDir == null) System.clearProperty("keystone.configDir"); else System.setProperty("keystone.configDir", savedConfigDir);
        KeystoneConfig.resetForTests(null);
    }

    private void fresh() {
        System.clearProperty("keystone.configDir");
        KeystoneConfig.resetForTests(dir);
    }

    private String toml() throws Exception {
        return new String(Files.readAllBytes(dir.resolve("config/keystone.toml")), StandardCharsets.UTF_8);
    }

    @Test void pythonSupportIsOnByDefaultAndAnAbsentKeyStaysOn() throws Exception {
        fresh();
        assertTrue(PythonSupport.enabled());
        assertEquals("Python support: On", PythonSupport.toggleLabel());
        assertEquals("Python support: On", KeystoneSettings.pythonToggleLabel());
        String text = toml();
        assertTrue(text.contains("python.enabled = true"), text);
        assertTrue(text.contains("crashReports.local = false"), text);
        assertFalse(PythonSupport.skipEntrypoint("py:pythonberries.main:init"));
        assertFalse(PythonSupport.skipEntrypoint("dev.example.GlowBerries"));
        assertTrue(KeystoneSettings.pythonNote().contains("Restart"));

        // A file written before this key existed (or with the key removed) still means on.
        Files.write(dir.resolve("config/keystone.toml"), "crashReports.local = false\n".getBytes(StandardCharsets.UTF_8));
        KeystoneConfig.resetForTests(dir);
        assertTrue(PythonSupport.enabled(), "absent python.enabled stays on");
        assertFalse(PythonSupport.skipEntrypoint("py:pythonberries.main:init"));
        assertTrue(toml().contains("python.enabled = true"));
    }

    @Test void turningPythonOffPersistsAndIsReadBack() throws Exception {
        fresh();
        PythonSupport.Result off = PythonSupport.setEnabled(false);
        assertTrue(off.ok, off.message);
        assertTrue(off.message.contains("Restart"), off.message);
        assertFalse(PythonSupport.enabled());
        assertEquals("Python support: Off", KeystoneSettings.pythonToggleLabel());
        String text = toml();
        assertTrue(text.contains("python.enabled = false"), text);
        assertTrue(text.contains("crashReports.local = false"), "saving Python must keep the crash-report key");

        KeystoneConfig.resetForTests(dir);
        assertFalse(PythonSupport.enabled(), "off survives a restart");
        assertTrue(PythonSupport.skipEntrypoint("py:pythonberries.main:init"));
        assertTrue(PythonSupport.skipEntrypoint("py:pythonberries.client:init_client"));
        assertFalse(PythonSupport.skipEntrypoint("dev.example.GlowBerries"), "Java entrypoints are not skipped");
        assertFalse(PythonSupport.skipEntrypoint(null));

        KeystoneSettings.Result on = KeystoneSettings.togglePython();
        assertTrue(on.ok, on.message);
        assertTrue(PythonSupport.enabled());
        assertTrue(toml().contains("python.enabled = true"));
        KeystoneConfig.resetForTests(dir);
        assertTrue(PythonSupport.enabled());
        assertFalse(PythonSupport.skipEntrypoint("py:starloompy.main:init"));
    }

    @Test void disabledPythonSkipsEntrypointsWithoutStartingTheRuntime() throws Exception {
        fresh();
        assertTrue(PythonSupport.setEnabled(false).ok);
        String msg = PythonSupport.skipMessage("Python Berries", "pythonberries", "0.1.0", "py:pythonberries.main:init");
        assertTrue(msg.contains("Skipped Python Berries"), msg);
        assertTrue(msg.contains("because Python support is disabled"), msg);
        assertTrue(msg.contains("py:pythonberries.main:init"), msg);
        assertTrue(msg.contains("not a loading failure"), msg);
        assertTrue(msg.contains("Java mods still load"), msg);

        IllegalStateException e = assertThrows(IllegalStateException.class, () -> PythonSupport.host(null));
        assertTrue(e.getMessage().contains("Python support is disabled"), e.getMessage());
        assertEquals(-1, PythonSupport.startupMillis(), "GraalPy was not started");
    }

    private static ModManifest manifest(String json) {
        ModManifest m = ManifestParser.parse(json).manifest();
        assertNotNull(m, json);
        return m;
    }

    private static String modJson(String id, String name, String entrypoints) {
        return "{\"schema\":1,\"id\":\"" + id + "\",\"version\":\"1.0\",\"name\":\"" + name + "\",\"api\":\"*\",\"entrypoints\":{" + entrypoints + "}}";
    }

    @Test void unloadRuleDropsAnyModThatDeclaresAPythonEntrypoint() {
        ModManifest javaOnly = manifest(modJson("glowberries", "Glow Berries", "\"main\":\"com.example.GlowBerries\""));
        ModManifest pythonOnly = manifest(modJson("pythonberries", "Python Berries", "\"main\":\"py:pythonberries.main:init\",\"client\":\"py:pythonberries.client:init\""));
        ModManifest mixed = manifest(modJson("mixed", "Mixed", "\"main\":\"com.example.Mixed\",\"client\":\"py:mixed.client:init\""));
        assertFalse(PythonSupport.isPythonMod(javaOnly));
        assertTrue(PythonSupport.isPythonMod(pythonOnly));
        assertTrue(PythonSupport.isPythonMod(mixed), "one py: entrypoint makes the whole mod a Python mod");
        assertFalse(PythonSupport.isPythonMod(null));

        // Config not loaded yet: discovery must not treat that as off, and must not create a file.
        KeystoneConfig.resetForTests(null);
        assertFalse(PythonSupport.unloadMod(pythonOnly));
        assertFalse(PythonSupport.unloadMod(mixed));

        fresh();
        assertFalse(PythonSupport.unloadMod(pythonOnly), "default on loads Python mods");
        assertTrue(PythonSupport.setEnabled(false).ok);
        assertTrue(PythonSupport.unloadMod(pythonOnly));
        assertTrue(PythonSupport.unloadMod(mixed));
        assertFalse(PythonSupport.unloadMod(javaOnly));
        String line = PythonSupport.skipMessage("Python Berries", "pythonberries", "1.0");
        assertTrue(line.contains("Skipped Python Berries"), line);
        assertTrue(line.contains("because Python support is disabled"), line);
        assertTrue(line.contains("no data pack or resource pack"), line);

        assertTrue(PythonSupport.setEnabled(true).ok);
        assertFalse(PythonSupport.unloadMod(pythonOnly));
        assertFalse(PythonSupport.unloadMod(mixed));
    }

    @Test void discoveryLeavesPythonModsUnloadedWhenSupportIsOff() throws Exception {
        Path mods = dir.resolve("mods");
        Files.createDirectories(mods);
        jar(mods.resolve("glowberries.jar"), "keystone.mod.json", modJson("glowberries", "Glow Berries", "\"main\":\"com.example.GlowBerries\""));
        jar(mods.resolve("pythonberries.jar"),
                "keystone.mod.json", modJson("pythonberries", "Python Berries", "\"main\":\"py:pythonberries.main:init\""),
                "data/pythonberries/recipe/python_pie.json", "{\"type\":\"minecraft:crafting_shapeless\"}");
        jar(mods.resolve("mixed.jar"), "keystone.mod.json", modJson("mixed", "Mixed", "\"main\":\"com.example.Mixed\",\"client\":\"py:mixed.client:init\""));
        jar(mods.resolve("needs.jar"), "keystone.mod.json",
                "{\"schema\":1,\"id\":\"needs\",\"version\":\"1.0\",\"name\":\"Needs\",\"api\":\"*\",\"entrypoints\":{\"main\":\"com.example.Needs\"},\"depends\":{\"pythonberries\":\"*\"}}");

        fresh();
        ModDiscovery.Result on = ModDiscovery.scan(mods.toFile(), "26.3", "0.1.0", KeystoneLoader.DEFAULT_MODULES);
        assertEquals(java.util.Arrays.asList("glowberries", "mixed", "needs", "pythonberries"), ids(on));
        assertEquals(4, on.jars().size());
        assertTrue(on.fatal().isEmpty(), on.fatal().toString());

        assertTrue(PythonSupport.setEnabled(false).ok);
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        PrintStream prev = System.out;
        ModDiscovery.Result off;
        System.setOut(new PrintStream(buf, true, "UTF-8"));
        try {
            off = ModDiscovery.scan(mods.toFile(), "26.3", "0.1.0", KeystoneLoader.DEFAULT_MODULES);
            off.printReport();
        } finally {
            System.setOut(prev);
        }
        String log = buf.toString("UTF-8");
        assertEquals(java.util.Arrays.asList("glowberries"), ids(off), "python and mixed mods are not discovered; a hard dependency on one is not loaded either");
        for (java.io.File j : off.jars()) assertFalse(j.getName().contains("python") || j.getName().startsWith("mixed"), j.getName());
        assertTrue(log.contains("Skipped Python Berries (pythonberries 1.0) because Python support is disabled"), log);
        assertTrue(log.contains("Skipped Mixed (mixed 1.0) because Python support is disabled"), log);
        assertTrue(log.contains("no data pack or resource pack"), log);
        assertTrue(log.contains("Loading 1 mod(s): glowberries 1.0"), log);
        assertFalse(log.contains("Loading 4"), log);
        assertTrue(off.fatal().toString().contains("needs pythonberries"), off.fatal().toString());
        assertTrue(off.fatal().toString().contains("not installed"), off.fatal().toString());

        KeystoneLoader.setup(PythonSupportTest.class.getClassLoader(), "26.3", off);
        try {
            assertFalse(Mods.isLoaded("pythonberries"));
            assertFalse(Mods.isLoaded("mixed"));
            assertTrue(Mods.isLoaded("glowberries"));
        } finally {
            Path empty = dir.resolve("empty-mods");
            Files.createDirectories(empty);
            KeystoneLoader.setup(PythonSupportTest.class.getClassLoader(), "26.3",
                    ModDiscovery.scan(empty.toFile(), "26.3", "0.1.0", KeystoneLoader.DEFAULT_MODULES));
        }

        // A config written before python.enabled existed still loads Python mods.
        Files.write(dir.resolve("config/keystone.toml"), "crashReports.local = false\n".getBytes(StandardCharsets.UTF_8));
        KeystoneConfig.resetForTests(dir);
        ModDiscovery.Result absent = ModDiscovery.scan(mods.toFile(), "26.3", "0.1.0", KeystoneLoader.DEFAULT_MODULES);
        assertEquals(java.util.Arrays.asList("glowberries", "mixed", "needs", "pythonberries"), ids(absent));
        assertTrue(absent.fatal().isEmpty(), absent.fatal().toString());
    }

    private static List<String> ids(ModDiscovery.Result r) {
        List<String> ids = new ArrayList<String>();
        for (ModDiscovery.Candidate c : r.mods()) ids.add(c.manifest().id());
        java.util.Collections.sort(ids);
        return ids;
    }

    private static void jar(Path path, Object... entries) throws Exception {
        Files.createDirectories(path.getParent());
        try (ZipOutputStream z = new ZipOutputStream(new FileOutputStream(path.toFile()))) {
            for (int i = 0; i < entries.length; i += 2) {
                z.putNextEntry(new ZipEntry((String) entries[i]));
                z.write(((String) entries[i + 1]).getBytes(StandardCharsets.UTF_8));
            }
        }
    }
}
