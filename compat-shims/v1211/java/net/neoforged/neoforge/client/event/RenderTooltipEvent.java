package net.neoforged.neoforge.client.event;

import net.neoforged.bus.api.Event;
/** Not fired by Keystone yet (listeners are accepted). */
public abstract class RenderTooltipEvent extends Event {
    public static class Pre extends RenderTooltipEvent implements net.neoforged.bus.api.ICancellableEvent {}
    public static class Color extends RenderTooltipEvent {}
    public static class GatherComponents extends RenderTooltipEvent implements net.neoforged.bus.api.ICancellableEvent {}
}
