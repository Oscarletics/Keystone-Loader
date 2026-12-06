package dev.keystone.api.entity;

import dev.keystone.api.Identifier;
import dev.keystone.api.gui.MenuType;
import dev.keystone.api.item.ItemStack;
import dev.keystone.api.registry.RegistryRef;
import dev.keystone.api.spi.KeystoneRuntime;
import dev.keystone.api.text.Text;
import dev.keystone.api.world.BlockPos;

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
    /**
     * @return whether the player is sneaking (holding sneak / shift)
     */
    default boolean sneaking() { return false; }
    /**
     * Opens a registered container menu for this player (server-side).
     * @param type registered menu type
     * @param title window title
     */
    default void openMenu(RegistryRef<MenuType> type, Text title) {
        openMenu(type, title, null);
    }
    /**
     * Opens a registered container menu bound to a block (its slots load from and save to that block entity).
     * @param type registered menu type
     * @param title window title
     * @param pos block position, or {@code null}
     */
    default void openMenu(RegistryRef<MenuType> type, Text title, BlockPos pos) {
        KeystoneRuntime.get().openMenu(this, type.get(), title, pos);
    }
    /**
     * Asks the player's client to open a registered simple screen.
     * @param id screen id passed to {@link dev.keystone.api.gui.Gui#registerScreen}
     * @param title title
     */
    default void openSimpleScreen(Identifier id, Text title) {
        KeystoneRuntime.get().openSimpleScreen(this, id, title);
    }
    /**
     * Plays a sound only this player can hear.
     * @param sound sound id
     * @param volume volume
     * @param pitch pitch
     */
    default void playSound(Identifier sound, float volume, float pitch) {
        dev.keystone.api.sound.Sound.play(this, sound, volume, pitch);
    }
}
