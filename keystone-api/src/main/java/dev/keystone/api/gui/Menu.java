package dev.keystone.api.gui;

import dev.keystone.api.Identifier;
import dev.keystone.api.entity.Player;
import dev.keystone.api.item.ItemStack;
import dev.keystone.api.world.BlockPos;

/** An open container menu. */
public interface Menu {
    /**
     * @return the registered type id
     */
    Identifier typeId();
    /**
     * @return container slot count (not counting the player's inventory)
     */
    int containerSlots();
    /**
     * @param index container slot index, {@code 0 .. containerSlots()-1}
     * @return the stack in that slot (empty if none)
     */
    ItemStack getContainerSlot(int index);
    /**
     * @param index container slot index
     * @param stack stack to place
     */
    void setContainerSlot(int index, ItemStack stack);
    /**
     * @return the player who opened the menu
     */
    Player player();
    /**
     * @return the block this menu is bound to, or {@code null}
     */
    BlockPos blockPos();
    /** Closes the menu for the player. */
    void close();
}
