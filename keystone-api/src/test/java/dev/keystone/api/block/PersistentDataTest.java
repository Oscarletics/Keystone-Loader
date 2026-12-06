package dev.keystone.api.block;

import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class PersistentDataTest {
    @Test void storesAllTypesAndNotifies() {
        PersistentData d = new PersistentData();
        AtomicInteger n = new AtomicInteger();
        d.setOnChange(n::incrementAndGet);
        d.putInt("a:i", 3);
        d.putString("a:s", "hi");
        d.putBoolean("a:b", true);
        assertEquals(3, d.getInt("a:i", 0));
        assertEquals("hi", d.getString("a:s", ""));
        assertTrue(d.getBoolean("a:b", false));
        assertTrue(d.contains("a:i"));
        assertEquals(3, n.get());
        d.remove("a:s");
        assertFalse(d.contains("a:s"));
        assertEquals("", d.getString("a:s", ""));
        PersistentData other = new PersistentData();
        other.putInt("b", 9);
        d.replaceFrom(other);
        assertEquals(9, d.getInt("b", 0));
        assertFalse(d.contains("a:i"));
        d.clear();
        assertTrue(d.isEmpty());
        assertTrue(n.get() >= 6);
    }
}
