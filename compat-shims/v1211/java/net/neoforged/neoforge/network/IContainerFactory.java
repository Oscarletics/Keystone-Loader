package net.neoforged.neoforge.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.*;
/** Menu factory that receives the extra data sent with Player.openMenu(provider, writer). */
public interface IContainerFactory<T extends AbstractContainerMenu> extends MenuType.MenuSupplier<T> {
    T create(int windowId, Inventory inv, RegistryFriendlyByteBuf data);
    @Override default T create(int windowId, Inventory inv) { return create(windowId, inv, dev.keystone.compat.neoforge.MenuData.take(inv.player)); }
}
