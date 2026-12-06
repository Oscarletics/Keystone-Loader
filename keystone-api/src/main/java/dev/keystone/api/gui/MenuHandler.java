package dev.keystone.api.gui;

import java.util.function.Consumer;

/** Callbacks for a container menu. */
public interface MenuHandler {
    /** A handler that does nothing. */
    MenuHandler NONE = new MenuHandler() {};

    /**
     * @param menu the open menu
     */
    default void opened(Menu menu) {}
    /**
     * @param menu the menu that is closing
     */
    default void closed(Menu menu) {}

    /**
     * @param opened called when the menu opens (may be {@code null})
     * @param closed called when the menu closes (may be {@code null})
     * @return a handler
     */
    static MenuHandler of(Consumer<Menu> opened, Consumer<Menu> closed) {
        return new MenuHandler() {
            @Override public void opened(Menu menu) { if (opened != null) opened.accept(menu); }
            @Override public void closed(Menu menu) { if (closed != null) closed.accept(menu); }
        };
    }
}
