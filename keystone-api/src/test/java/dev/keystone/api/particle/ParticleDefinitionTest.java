package dev.keystone.api.particle;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ParticleDefinitionTest {
    @Test void ofReturnsADefinition() {
        assertNotNull(ParticleDefinition.of());
        assertSame(ParticleDefinition.of(), ParticleDefinition.of());
    }
}
