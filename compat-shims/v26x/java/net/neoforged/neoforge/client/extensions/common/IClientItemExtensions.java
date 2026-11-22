package net.neoforged.neoforge.client.extensions.common;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Client item extensions registered through {@link RegisterClientExtensionsEvent}. Default methods match NeoForge 26.3. */
public interface IClientItemExtensions {
    IClientItemExtensions DEFAULT = new IClientItemExtensions() {};
    Map<Item, IClientItemExtensions> KEYSTONE$BY_ITEM = new ConcurrentHashMap<>();

    static IClientItemExtensions of(ItemStack stack) { return of(stack.getItem()); }
    static IClientItemExtensions of(Item item) { return KEYSTONE$BY_ITEM.getOrDefault(item, DEFAULT); }

    default net.minecraft.client.gui.Font getFont(ItemStack stack, FontContext context) { return null; }

    enum FontContext { ITEM_COUNT, TOOLTIP, SELECTED_ITEM_NAME }
}
