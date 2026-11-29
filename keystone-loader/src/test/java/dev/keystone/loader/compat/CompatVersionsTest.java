package dev.keystone.loader.compat;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CompatVersionsTest {
    @Test
    void fabricAndNeoForgeCompatOn26LineIs26_3Only() {
        for (String v : new String[]{"26.1", "26.1.1", "26.1.2", "26.2"}) {
            assertFalse(CompatVersions.compatLayerSupported("fabric", v), v);
            assertFalse(CompatVersions.compatLayerSupported("neoforge", v), v);
        }
        assertTrue(CompatVersions.compatLayerSupported("fabric", "26.3"));
        assertTrue(CompatVersions.compatLayerSupported("neoforge", "26.3"));
        assertTrue(CompatVersions.compatLayerSupported("fabric", "26.4"));
        assertTrue(CompatVersions.compatLayerSupported("fabric", "1.21.1"));
        assertTrue(CompatVersions.compatLayerSupported("neoforge", "1.21.1"));
        assertTrue(CompatVersions.compatLayerSupported("forge", "1.20.1"));
        assertTrue(CompatVersions.compatLayerSupported("forge", "26.1"));
        assertTrue(CompatVersions.compatLayerSupported("library", "26.1"));
    }
}
