package net.neoforged.neoforge.client.event;

import net.minecraft.client.color.block.*;
import net.minecraft.client.color.item.*;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;
public abstract class RegisterColorHandlersEvent extends Event implements IModBusEvent {
    public static class Block extends RegisterColorHandlersEvent {
        private final BlockColors colors; public Block(BlockColors c) { colors = c; }
        public BlockColors getBlockColors() { return colors; }
        public void register(BlockColor c, net.minecraft.world.level.block.Block... blocks) { colors.register(c, blocks); }
    }
    public static class Item extends RegisterColorHandlersEvent {
        private final ItemColors colors; private final BlockColors blocks; public Item(ItemColors c, BlockColors b) { colors = c; blocks = b; }
        public ItemColors getItemColors() { return colors; }
        public BlockColors getBlockColors() { return blocks; }
        public void register(ItemColor c, ItemLike... items) { colors.register(c, items); }
    }
}
