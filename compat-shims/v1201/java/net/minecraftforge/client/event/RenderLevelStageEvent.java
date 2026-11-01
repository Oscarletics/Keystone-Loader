package net.minecraftforge.client.event;

import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;
/** Not fired by Keystone yet (listeners are accepted). */
public class RenderLevelStageEvent extends Event {
    public static class RegisterStageEvent extends Event implements IModBusEvent {}
}
