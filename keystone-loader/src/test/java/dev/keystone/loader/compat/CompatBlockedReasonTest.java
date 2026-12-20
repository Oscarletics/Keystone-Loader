package dev.keystone.loader.compat;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CompatBlockedReasonTest {
    @Test
    void modsMadeFor263KeepTheUsualWording() {
        for (String range : new String[]{"26.3", "=26.3", "[26.3]", "~26.3", ">=26.1", "*", "", null}) {
            assertEquals("built for Minecraft 26.3, but this is 26.4. Converted mods only run on the version they were made for.",
                    ModConverter.compatLayerBlockedReason(range, "26.4"), String.valueOf(range));
        }
        assertEquals("built for Minecraft 26.3, but this is 26.1. Converted mods only run on the version they were made for.",
                ModConverter.compatLayerBlockedReason("26.3", "26.1"));
    }

    @Test
    void modsTargeting264OrLaterAreNotCalledBuiltFor263() {
        for (String range : new String[]{">=26.4", "[26.4,)", "26.4", "26.4.1", "~26.4"}) {
            for (String mc : new String[]{"26.4", "26.4.1"}) {
                String r = ModConverter.compatLayerBlockedReason(range, mc);
                assertFalse(r.contains("built for Minecraft 26.3"), range + " on " + mc + ": " + r);
                assertTrue(r.startsWith("converted Fabric/NeoForge mods are not supported on Minecraft " + mc + " yet"), r);
                assertTrue(r.contains("declares Minecraft " + range), r);
                assertTrue(r.contains("supports Minecraft 26.3 only"), r);
            }
        }
    }
}
