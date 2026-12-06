package dev.keystone.api.effect;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MobEffectDefinitionTest {
    @Test void defaultsBeneficialWhite() {
        MobEffectDefinition d = MobEffectDefinition.builder().build();
        assertTrue(d.beneficial());
        assertEquals(0xFFFFFF, d.color());
        assertNull(d.onTick());
    }
    @Test void colorStripsAlpha() {
        MobEffectDefinition d = MobEffectDefinition.builder().color(0xFF66AABB).beneficial(false).build();
        assertEquals(0x66AABB, d.color());
        assertFalse(d.beneficial());
    }
}
