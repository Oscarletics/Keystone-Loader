package dev.keystone.api.entity;

import dev.keystone.api.Identifier;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class EntityDefinitionTest {
    @Test
    void mobDefaultsAndSpawnEgg() {
        EntityDefinition d = EntityDefinition.mob()
                .size(0.5f, 0.4f)
                .attributes(EntityAttributes.builder().health(8).movementSpeed(0.25).build())
                .spawnEgg(0x66FF88, 0x224422)
                .naturalSpawn(8, 1, 3)
                .build();
        assertEquals(EntityDefinition.Kind.MOB, d.kind());
        assertEquals(0.5f, d.width());
        assertEquals(0.4f, d.height());
        assertEquals(EntityCategory.CREATURE, d.category());
        assertEquals(8.0, d.attributes().health());
        assertTrue(d.hasSpawnEgg());
        assertEquals(0x66FF88, d.eggBackground());
        assertEquals(8, d.naturalWeight());
        assertFalse(d.ai().steps().isEmpty());
    }

    @Test
    void projectileRequiresItem() {
        assertThrows(IllegalStateException.class, () -> EntityDefinition.projectile().build());
        EntityDefinition d = EntityDefinition.projectile()
                .size(0.25f, 0.25f)
                .projectileItem(Identifier.parse("starloom:star_shard"))
                .build();
        assertEquals(EntityDefinition.Kind.PROJECTILE, d.kind());
        assertEquals(EntityCategory.MISC, d.category());
        assertEquals("starloom:star_shard", d.projectileItem().toString());
        assertFalse(d.hasSpawnEgg());
    }
}
