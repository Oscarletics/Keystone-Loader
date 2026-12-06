package dev.keystone.api.client.render;

import dev.keystone.api.item.ItemStack;

/** Colours an item model's tinted layers; see {@link Rendering#itemTint}. */
public interface ItemTint {
    /** @param stack the stack @param layer the model's {@code tintindex} @return colour 0xRRGGBB */ int color(ItemStack stack, int layer);
}
