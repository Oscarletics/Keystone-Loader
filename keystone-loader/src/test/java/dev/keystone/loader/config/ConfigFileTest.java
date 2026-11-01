package dev.keystone.loader.config;

import dev.keystone.api.config.ConfigSpec;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ConfigFileTest {
    final ConfigSpec spec = new ConfigSpec();
    final ConfigSpec.Key<Boolean> chat = spec.bool("chat", true, "Say hi");
    final ConfigSpec.Key<Integer> count = spec.integer("count", 1, 1, 64, "How many");
    final ConfigSpec.Key<String> name = spec.string("name", "pie \"x\"", "Name");

    @Test void createsFileWithDefaults(@TempDir Path dir) throws Exception {
        Path f = dir.resolve("config/m.toml");
        ConfigFile c = ConfigFile.load(f, spec);
        assertTrue(c.get(chat));
        assertEquals(1, c.get(count));
        String text = new String(Files.readAllBytes(f), StandardCharsets.UTF_8);
        assertTrue(text.contains("# Range: 1 to 64"));
        assertTrue(text.contains("count = 1"));
        assertEquals("pie \"x\"", ConfigFile.load(f, spec).get(name));
    }

    @Test void readsEditsAndRejectsBadValues(@TempDir Path dir) throws Exception {
        Path f = dir.resolve("m.toml");
        Files.write(f, "chat = false\ncount = 99\nname = \"lamp\"\nold = 1\n".getBytes(StandardCharsets.UTF_8));
        ConfigFile c = ConfigFile.load(f, spec);
        assertFalse(c.get(chat));
        assertEquals(1, c.get(count));
        assertEquals("lamp", c.get(name));
        assertEquals(2, c.warnings().size());
        c.set(count, 5);
        assertEquals(5, ConfigFile.load(f, spec).get(count));
        assertThrows(IllegalArgumentException.class, () -> c.set(count, 0));
    }
}
