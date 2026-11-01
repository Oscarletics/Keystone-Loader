package net.neoforged.neoforge.client.event;

import net.neoforged.bus.api.Event;
/** Not fired by Keystone yet (listeners are accepted). */
public abstract class CustomizeGuiOverlayEvent extends Event {
    public static class DebugText extends CustomizeGuiOverlayEvent {
        public java.util.List<String> getLeft() { return new java.util.ArrayList<>(); }
        public java.util.List<String> getRight() { return new java.util.ArrayList<>(); }
    }
    public static class Chat extends CustomizeGuiOverlayEvent {}
    public static class BossEventProgress extends CustomizeGuiOverlayEvent implements net.neoforged.bus.api.ICancellableEvent {}
}
