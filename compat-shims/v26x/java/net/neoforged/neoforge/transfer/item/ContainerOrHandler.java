package net.neoforged.neoforge.transfer.item;

import net.minecraft.world.Container;
import net.neoforged.neoforge.transfer.ResourceHandler;

/** Either a vanilla container or an item handler found at a position (hopper logic). */
public record ContainerOrHandler(Container container, ResourceHandler<ItemResource> itemHandler) {
    public static final ContainerOrHandler EMPTY = new ContainerOrHandler(null, null);
    public boolean isEmpty() { return container == null && itemHandler == null; }
}
