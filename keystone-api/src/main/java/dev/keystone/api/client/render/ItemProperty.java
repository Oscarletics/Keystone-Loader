package dev.keystone.api.client.render;

import dev.keystone.api.entity.Entity;
import dev.keystone.api.item.ItemStack;

/**
 * A number item models switch on (model overrides on 1.20.1/1.21.1, {@code range_dispatch} on 26.x); see
 * {@link Rendering#itemProperty}.
 */
public interface ItemProperty {
    /**
     * @param stack the stack being drawn
     * @param holder who holds it, or null (item frames, GUI)
     * @return the value (models usually compare 0 to 1)
     */
    float value(ItemStack stack, Entity holder);
}
