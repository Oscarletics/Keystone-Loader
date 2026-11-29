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
    /**
     * @param property a property of this block
     * @param <T> value type
     * @return the value
     * @throws IllegalArgumentException if the property is not on this block
     */
    <T extends Comparable<T>> T get(StateProperty<T> property);
    /**
     * @param property a property of this block
     * @param value new value
     * @param <T> value type
     * @return a state with that value (this is unchanged)
     */
    <T extends Comparable<T>> BlockState with(StateProperty<T> property, T value);
    /**
     * @param property a property
     * @return whether this block has it
     */
    boolean has(StateProperty<?> property);
}
