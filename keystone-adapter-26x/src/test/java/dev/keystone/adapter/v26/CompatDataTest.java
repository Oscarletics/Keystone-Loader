package dev.keystone.adapter.v26;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Fluid tags must drop ids the small 26.4 fluid registry does not have. Other registries stay fail-open below the floor. */
class CompatDataTest {
    @Test
    void fluidsBelowTheFloorAreFiltered() {
        Set<String> fluids = Set.of("minecraft:empty", "minecraft:water", "minecraft:lava");
        assertFalse(TagIdFilter.keep("fluid", fluids, "minecraft:flowing_water"));
        assertFalse(TagIdFilter.keep("fluid", fluids, "minecraft:flowing_lava"));
        assertTrue(TagIdFilter.keep("fluid", fluids, "minecraft:water"));
        assertTrue(TagIdFilter.keep("fluid", Set.of(), "minecraft:flowing_water"));
        assertTrue(TagIdFilter.keep("fluid", null, "minecraft:lava"));
    }

    @Test
    void aTinyItemRegistryStillFailsOpen() {
        Set<String> items = Set.of("minecraft:stone");
        assertTrue(TagIdFilter.keep("item", items, "minecraft:dirt"));
    }
}
