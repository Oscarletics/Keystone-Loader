package dev.keystone.api;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ModsTest {
    @Test void apisAndMessagesIgnoreLoadOrder() {
        List<Object> got = new ArrayList<>();
        Mods.whenAvailable("test:api", got::add);
        assertTrue(got.isEmpty());
        Mods.provide("test:api", "hello");
        assertEquals(Collections.singletonList("hello"), got);
        assertEquals("hello", Mods.api("test:api", String.class).orElse(null));
        assertFalse(Mods.api("test:api", Integer.class).isPresent());
        assertThrows(IllegalStateException.class, () -> Mods.provide("test:api", "again"));

        Mods.interMod("a").send("b", "greet", 42);
        assertEquals(1, Mods.queuedFor("b"));
        List<Mods.Message> msgs = new ArrayList<>();
        Mods.interMod("b").onMessage(msgs::add);
        assertEquals(1, msgs.size());
        assertEquals("a", msgs.get(0).sender());
        assertEquals(42, msgs.get(0).payload());
        Mods.interMod("a").send("b", "again", null);
        assertEquals(2, msgs.size());
        assertEquals(0, Mods.queuedFor("b"));
    }

    @Test void functionApis() {
        Mods.provideFunction("test:double", o -> ((Integer) o) * 2);
        assertEquals(42, Mods.call("test:double", 21));
        assertTrue(Mods.api("test:double", java.util.function.Function.class).isPresent());
        assertThrows(IllegalStateException.class, () -> Mods.call("test:missing", 1));
    }

    @Test void detection() {
        Mods.install(new Mods.Provider() {
            public List<ModInfo> all() {
                List<ModInfo> l = new ArrayList<>();
                l.add(new ModInfo() { public String id() { return "x"; } public String version() { return "1.2.0"; } public String name() { return "X"; } });
                return l;
            }
            public boolean matches(String version, String range) { return range.equals(">=1") && version.startsWith("1"); }
        });
        assertTrue(Mods.isLoaded("x"));
        assertFalse(Mods.isLoaded("y"));
        assertTrue(Mods.isLoaded("x", ">=1"));
        assertFalse(Mods.isLoaded("x", ">=2"));
        assertEquals("X", Mods.get("x").get().name());
    }
}
