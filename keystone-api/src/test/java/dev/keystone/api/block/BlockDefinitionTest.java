package dev.keystone.api.block;

import dev.keystone.api.event.LifecycleEvents;
import dev.keystone.api.event.PlayerEvents;
import dev.keystone.api.event.WorldEvents;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BlockDefinitionTest {
    @Test
    void propertiesAndBlockEntityRoundTrip() {
        BooleanProperty lit = BooleanProperty.of("lit");
        IntProperty charges = IntProperty.of("charges", 0, 4);
        BlockEntityDefinition be = BlockEntityDefinition.builder().ticking(e -> e.data().putInt("n", 1)).build();
        BlockDefinition d = BlockDefinition.builder()
                .material(BlockDefinition.Material.GLASS)
                .light(15).strength(0.3f).withItem()
                .property(lit).property(charges)
                .blockEntity(be)
                .onUse((w, p, s, pl, h, st) -> dev.keystone.api.world.Interaction.SUCCESS)
                .build();
        assertEquals(2, d.properties().size());
        assertSame(lit, d.properties().get(0));
        assertTrue(d.blockEntity().ticking());
        assertNotNull(d.onUse());
        assertEquals("lit", lit.name());
        assertEquals(Integer.valueOf(0), charges.min());
        assertThrows(IllegalArgumentException.class, () -> BooleanProperty.of("Lit"));
        PersistentData data = new PersistentData();
        data.putInt("ticks", 3);
        data.putString("owner", "a");
        data.putBoolean("on", true);
        assertEquals(3, data.getInt("ticks", 0));
        assertEquals("a", data.getString("owner", ""));
        assertTrue(data.getBoolean("on", false));
        assertTrue(data.contains("ticks"));
    }

    @Test
    void newEventKeysAreUnique() {
        assertNotEquals(PlayerEvents.BLOCK_BREAK, PlayerEvents.USE_ITEM);
        assertNotEquals(PlayerEvents.CHAT, PlayerEvents.CRAFT);
        assertNotEquals(WorldEvents.CHUNK_LOAD, WorldEvents.CHUNK_UNLOAD);
        assertNotNull(LifecycleEvents.CLIENT_TICK);
        assertEquals("keystone:player/block_interact", PlayerEvents.BLOCK_INTERACT.id().toString());
    }
}
