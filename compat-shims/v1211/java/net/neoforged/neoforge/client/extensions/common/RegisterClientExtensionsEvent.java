package net.neoforged.neoforge.client.extensions.common;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;

/** Mod-bus event for client item/effect/block/fluid extensions. Block and fluid extensions are not supported yet. */
public class RegisterClientExtensionsEvent extends Event implements IModBusEvent {
    public RegisterClientExtensionsEvent() {}
    public void registerItem(IClientItemExtensions ext, Item... items) { for (Item i : items) IClientItemExtensions.KEYSTONE$BY_ITEM.put(i, ext); }
    public boolean isItemRegistered(Item i) { return IClientItemExtensions.KEYSTONE$BY_ITEM.containsKey(i); }
    public void registerMobEffect(IClientMobEffectExtensions ext, MobEffect... effects) { for (MobEffect e : effects) IClientMobEffectExtensions.KEYSTONE$BY_EFFECT.put(e, ext); }
}
