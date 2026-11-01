package dev.keystone.api;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class IdentifierTest {
    @Test void parses() {
        assertEquals(Identifier.of("glow", "pie"), Identifier.parse("glow:pie"));
        assertEquals("minecraft:stone", Identifier.parse("stone").toString());
    }
    @Test void rejectsBadChars() {
        assertThrows(IllegalArgumentException.class, () -> Identifier.of("Glow", "pie"));
        assertThrows(IllegalArgumentException.class, () -> Identifier.parse("glow:pie pie"));
    }
}
