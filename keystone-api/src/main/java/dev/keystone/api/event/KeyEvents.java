package dev.keystone.api.event;

import dev.keystone.api.Identifier;

/**
 * Client key-input events. Experimental: 26.x uses SDL, 1.20.1/1.21.1 use GLFW, so
 * {@link KeyInput#key()} names are best-effort (typically a letter such as {@code G}).
 */
public final class KeyEvents {
    private KeyEvents() {}
    /** A key was pressed, released or repeated on the game client. */
    public static final EventKey<KeyInput> KEY = EventKey.of(Identifier.of("keystone", "client/key"), KeyInput.class);

    /** A keyboard event. */
    public interface KeyInput extends Cancellable {
        /**
         * @return best-effort key name, e.g. {@code G} or {@code ESCAPE}
         */
        String key();
        /**
         * @return the raw key code from the running window toolkit
         */
        int keyCode();
        /**
         * @return true on the press that starts a key-down
         */
        boolean pressed();
        /**
         * @return true when the key is released
         */
        boolean released();
        /**
         * @return true for OS key-repeat while held
         */
        boolean repeat();
        /**
         * @return whether shift is held
         */
        boolean shift();
        /**
         * @return whether control (or command on macOS) is held
         */
        boolean ctrl();
        /**
         * @return whether alt is held
         */
        boolean alt();
    }
}
