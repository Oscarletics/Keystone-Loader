package dev.keystone.api.block;

import dev.keystone.api.Identifier;

/** A block type (vanilla or modded). */
public interface Block {
    /**
     * @return registry id
     */
    Identifier id();
    /**
     * @return the default state
     */
    BlockState defaultState();
    /**
     * @return the definition used to create it, or null for vanilla blocks
     */
    BlockDefinition definition();
}
