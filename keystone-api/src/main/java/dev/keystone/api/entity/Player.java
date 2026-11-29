package dev.keystone.api.entity;

import dev.keystone.api.item.ItemStack;
import dev.keystone.api.text.Text;

/** A player. */
public interface Player extends LivingEntity {
    /**
     * @return the player's name
     */ String name();
    /**
     * @param message message to show in chat
     */ void sendMessage(Text message);
    /**
     * @param stack stack to give; drops it if the inventory is full
     */ void give(ItemStack stack);
}
