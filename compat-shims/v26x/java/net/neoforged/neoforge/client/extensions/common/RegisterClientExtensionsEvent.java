package net.neoforged.neoforge.client.extensions.common;

import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;
import net.neoforged.neoforge.fluids.FluidType;

public final class RegisterClientExtensionsEvent extends Event implements IModBusEvent {
    public RegisterClientExtensionsEvent() {}

    public void registerBlock(IClientBlockExtensions ext, Block... blocks) {
        for (Block b : blocks) IClientBlockExtensions.KEYSTONE$BY_BLOCK.put(b, ext);
    }
    @SafeVarargs public final void registerBlock(IClientBlockExtensions ext, Holder<Block>... holders) {
        for (Holder<Block> h : holders) registerBlock(ext, h.value());
    }
    public boolean isBlockRegistered(Block b) { return IClientBlockExtensions.KEYSTONE$BY_BLOCK.containsKey(b); }

    public void registerItem(IClientItemExtensions ext, Item... items) {
        for (Item i : items) IClientItemExtensions.KEYSTONE$BY_ITEM.put(i, ext);
    }
    @SafeVarargs public final void registerItem(IClientItemExtensions ext, Holder<Item>... holders) {
        for (Holder<Item> h : holders) registerItem(ext, h.value());
    }
    public boolean isItemRegistered(Item i) { return IClientItemExtensions.KEYSTONE$BY_ITEM.containsKey(i); }

    public void registerMobEffect(IClientMobEffectExtensions ext, MobEffect... effects) {
        for (MobEffect e : effects) IClientMobEffectExtensions.KEYSTONE$BY_EFFECT.put(e, ext);
    }
    @SafeVarargs public final void registerMobEffect(IClientMobEffectExtensions ext, Holder<MobEffect>... holders) {
        for (Holder<MobEffect> h : holders) registerMobEffect(ext, h.value());
    }
    public boolean isMobEffectRegistered(MobEffect e) { return IClientMobEffectExtensions.KEYSTONE$BY_EFFECT.containsKey(e); }

    public void registerFluidType(IClientFluidTypeExtensions ext, FluidType... types) {
        for (FluidType t : types) IClientFluidTypeExtensions.KEYSTONE$BY_TYPE.put(t, ext);
    }
    @SafeVarargs public final void registerFluidType(IClientFluidTypeExtensions ext, Holder<FluidType>... holders) {
        for (Holder<FluidType> h : holders) registerFluidType(ext, h.value());
    }
    public boolean isFluidTypeRegistered(FluidType t) { return IClientFluidTypeExtensions.KEYSTONE$BY_TYPE.containsKey(t); }
}
