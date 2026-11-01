package dev.keystone.api.block;

import dev.keystone.api.Identifier;

/** A block plus property values. On 1.12.2 adapters map these onto block metadata. */
public interface BlockState {
    /**
     * @return the block
     */
    Block block();
    /**
     * @param id block id
     * @return whether this is that block
     */
    default boolean is(Identifier id) { return block().id().equals(id); }
    /**
     * @return whether this is air
     */
    boolean isAir();
}
