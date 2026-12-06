package dev.keystone.api.worldgen;

import dev.keystone.api.Identifier;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BiomeSelectorTest {
    @Test void idsTagsAndExclusions() {
        BiomeSelector s = BiomeSelector.overworld().excluding("desert");
        assertTrue(s.matches(Identifier.parse("minecraft:plains"), t -> t.toString().equals("minecraft:is_overworld")));
        assertFalse(s.matches(Identifier.parse("minecraft:desert"), t -> true));
        assertFalse(s.matches(Identifier.parse("minecraft:nether_wastes"), t -> false));
        assertTrue(BiomeSelector.all().matches(Identifier.parse("x:y"), t -> false));
        assertTrue(BiomeSelector.of("minecraft:plains").matches(Identifier.parse("minecraft:plains"), t -> false));
        assertThrows(IllegalArgumentException.class, BiomeSelector::of);
    }
}
