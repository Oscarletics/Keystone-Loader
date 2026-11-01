package net.minecraftforge.client.event;

import java.util.ArrayList;
import net.minecraftforge.eventbus.api.Event;
/** Not fired by Keystone yet (listeners are accepted). */
public abstract class CustomizeGuiOverlayEvent extends Event {
    public static class DebugText extends CustomizeGuiOverlayEvent {
        private final ArrayList<String> left = new ArrayList<>(), right = new ArrayList<>();
        public ArrayList<String> getLeft() { return left; }
        public ArrayList<String> getRight() { return right; }
    }
}
