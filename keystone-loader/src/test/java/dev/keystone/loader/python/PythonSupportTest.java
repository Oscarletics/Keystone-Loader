package dev.keystone.loader.python;

import dev.keystone.loader.config.KeystoneConfig;
import dev.keystone.loader.settings.KeystoneSettings;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/** Python support toggle: default on, persisted, and the load-time skip decision. */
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
}
