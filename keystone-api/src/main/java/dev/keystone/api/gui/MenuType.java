package dev.keystone.api.gui;

import dev.keystone.api.Identifier;

/** A registered container menu type. */
public interface MenuType {
    /**
     * @return registry id
     */
    Identifier id();
    /**
     * @return the definition this type was registered with
     */
    MenuDefinition definition();
}
