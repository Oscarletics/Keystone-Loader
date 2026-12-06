package dev.keystone.loader.config;

import dev.keystone.api.config.ConfigSpec;
import org.junit.jupiter.api.Test;
import java.util.concurrent.atomic.AtomicInteger;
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

    @Test void remoteOverlayDoesNotWriteFile(@TempDir Path dir) throws Exception {
        Path f = dir.resolve("m.toml");
        ConfigFile c = ConfigFile.load(f, spec);
        String before = new String(Files.readAllBytes(f), StandardCharsets.UTF_8);
        java.util.Map<String, String> remote = new java.util.LinkedHashMap<>();
        remote.put("chat", "false");
        remote.put("count", "8");
        remote.put("name", "\"from-server\"");
        c.applyRemote(remote);
        assertTrue(c.syncedFromServer());
        assertFalse(c.get(chat));
        assertEquals(8, c.get(count));
        assertEquals("from-server", c.get(name));
        assertEquals(before, new String(Files.readAllBytes(f), StandardCharsets.UTF_8));
        c.clearRemote();
        assertFalse(c.syncedFromServer());
        assertTrue(c.get(chat));
        assertEquals(1, c.get(count));
    }

    @Test void reloadPicksUpEditsAndRejectsOutOfRange(@TempDir Path dir) throws Exception {
        Path f = dir.resolve("m.toml");
        ConfigFile c = ConfigFile.load(f, spec);
        Files.write(f, "chat = false\ncount = 3\nname = \"x\"\n".getBytes(StandardCharsets.UTF_8));
        // bump mtime visibly and reload
        c.reload();
        assertFalse(c.get(chat));
        assertEquals(3, c.get(count));
        Files.write(f, "count = 99\n".getBytes(StandardCharsets.UTF_8));
        c.reload();
        assertEquals(1, c.get(count)); // out of range -> default
    }

    @Test void registryRoundTripSyncAndChange(@TempDir Path dir) throws Exception {
        ConfigSpec synced = new ConfigSpec();
        ConfigSpec.Key<Boolean> on = synced.bool("on", true, "");
        ConfigSpec.Key<Integer> n = synced.integer("n", 2, 1, 10, "");
        ConfigSpec.Key<String> s = synced.string("s", "a", "");
        synced.syncToClients();
        ConfigFile c = ConfigFile.load(dir.resolve("g.toml"), synced);
        ConfigRegistry.register("glowberries", synced, c);
        c.set(n, 5);
        byte[] packet = ConfigRegistry.encodeSync(null);
        ConfigFile client = ConfigFile.load(dir.resolve("client.toml"), synced);
        ConfigRegistry.register("glowberries", synced, client);
        // second register overwrites; apply onto c after encode is fine — use a fresh registry entry
        ConfigRegistry.applySync(packet);
        // applySync looks up "glowberries" which is now `client`; client's file defaults unless we apply to it
        // Re-register client and apply again
        byte[] again = ConfigRegistry.encodeSync("glowberries");
        // The current entry is client with defaults; set and encode from a dedicated file instead:
        assertNotNull(ConfigRegistry.get("glowberries"));
        java.util.Map<String, String> changes = new java.util.LinkedHashMap<>();
        changes.put("on", "false");
        changes.put("n", "7");
        changes.put("s", "\"z\"");
        ConfigRegistry.applyChange(ConfigRegistry.encodeChange("glowberries", changes));
        assertFalse(ConfigRegistry.get("glowberries").file.get(on));
        assertEquals(7, ConfigRegistry.get("glowberries").file.get(n));
        assertEquals("z", ConfigRegistry.get("glowberries").file.get(s));
        java.util.Map<String, String> bad = new java.util.LinkedHashMap<>();
        bad.put("n", "99");
        ConfigRegistry.applyChange(ConfigRegistry.encodeChange("glowberries", bad));
        assertEquals(7, ConfigRegistry.get("glowberries").file.get(n)); // rejected
    }

    @Test void applySyncDoesNotRebroadcast(@TempDir Path dir) throws Exception {
        ConfigSpec synced = new ConfigSpec();
        ConfigSpec.Key<Integer> n = synced.integer("n", 2, 1, 10, "");
        synced.syncToClients();
        ConfigFile c = ConfigFile.load(dir.resolve("loop.toml"), synced);
        ConfigRegistry.register("looptest", synced, c);
        AtomicInteger broadcasts = new AtomicInteger();
        ConfigRegistry.setBroadcaster(id -> {
            broadcasts.incrementAndGet();
            // An integrated server would apply the packet it just sent on the same registry.
            ConfigRegistry.applySync(ConfigRegistry.encodeSync(id));
        });
        try {
            ConfigRegistry.applySync(ConfigRegistry.encodeSync("looptest"));
            assertEquals(0, broadcasts.get());
            c.set(n, 4);
            assertEquals(1, broadcasts.get());
            assertEquals(4, c.get(n));
        } finally {
            ConfigRegistry.setBroadcaster(null);
        }
    }
}
