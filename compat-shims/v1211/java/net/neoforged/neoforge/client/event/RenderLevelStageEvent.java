package net.neoforged.neoforge.client.event;

import net.neoforged.bus.api.Event;
/** Not fired by Keystone yet (listeners are accepted). */
public class RenderLevelStageEvent extends Event {
    public static class Stage {
        public static final Stage AFTER_SKY = new Stage(), AFTER_SOLID_BLOCKS = new Stage(), AFTER_CUTOUT_BLOCKS = new Stage(), AFTER_ENTITIES = new Stage(),
            AFTER_BLOCK_ENTITIES = new Stage(), AFTER_TRANSLUCENT_BLOCKS = new Stage(), AFTER_PARTICLES = new Stage(), AFTER_WEATHER = new Stage(), AFTER_LEVEL = new Stage();
    }
    public static class RegisterStageEvent extends Event implements net.neoforged.fml.event.IModBusEvent {}
}
