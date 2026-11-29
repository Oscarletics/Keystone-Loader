package dev.keystone.api.block;

import java.util.List;

/**
 * A block state property (boolean or integer). Compare by {@link #name()}.
 * @param <T> value type
 */
public interface StateProperty<T extends Comparable<T>> {
    /**
     * @return property name in the block state (lowercase)
     */
    String name();
    /**
     * @return allowed values
     */
    List<T> values();
}
