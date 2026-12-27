package dev.keystone.loader.compat;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CompatBlockedReasonTest {
    @Test
    void unsupported26LineNamesTheVersionsThatWork() {
        for (String range : new String[]{">=26.1", ">=26.4", "[26.4,)", "26.5", "*", ""}) {
            String r = ModConverter.compatLayerBlockedReason(range, "26.5");
            assertTrue(r.startsWith("converted Fabric/NeoForge mods are not supported on Minecraft 26.5 yet"), r);
            assertTrue(r.contains("26.1, 26.1.1, 26.1.2, 26.2, 26.3, 26.4 and 26.4.1"), r);
            assertFalse(r.contains("built for Minecraft 26.3"), r);
            assertFalse(r.contains("26.3 only"), r);
            if (range.isEmpty()) assertFalse(r.contains("declares Minecraft"), r);
            else assertTrue(r.contains("declares Minecraft " + range), r);
        }
        String noRange = ModConverter.compatLayerBlockedReason(null, "26.0");
        assertTrue(noRange.contains("not supported on Minecraft 26.0 yet"), noRange);
        assertFalse(noRange.contains("declares Minecraft"), noRange);
    }
}
