package dev.keystone.adapter.v1201;

import net.minecraft.client.KeyMapping;

/** Accessor implemented by OptionsMixin. */
public interface OptionsKeyAccess {
    /**
     * @param mappings expanded key-mapping array
     */
    void keystone$setKeyMappings(KeyMapping[] mappings);
}
