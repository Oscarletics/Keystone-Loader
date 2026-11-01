package net.neoforged.neoforge.capabilities;

import java.util.ArrayList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.*;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;
/** Collects capability providers; Keystone answers lookups from them. */
public class RegisterCapabilitiesEvent extends Event implements IModBusEvent {
    public <T, C> void registerBlock(BlockCapability<T, C> cap, IBlockCapabilityProvider<T, C> provider, Block... blocks) {
        for (Block b : blocks) cap.byBlock.computeIfAbsent(b, k -> new ArrayList<>()).add(provider);
    }
    @SuppressWarnings("unchecked")
    public <T, C, BE extends BlockEntity> void registerBlockEntity(BlockCapability<T, C> cap, BlockEntityType<BE> type, ICapabilityProvider<? super BE, C, T> provider) {
        IBlockCapabilityProvider<T, C> p = (l, pos, s, be, ctx) -> be != null && be.getType() == type ? ((ICapabilityProvider<BE, C, T>) provider).getCapability((BE) be, ctx) : null;
        for (Block b : BuiltInRegistries.BLOCK) if (type.isValid(b.defaultBlockState())) registerBlock(cap, p, b);
    }
    @SuppressWarnings("unchecked")
    public <T, C, E extends Entity> void registerEntity(EntityCapability<T, C> cap, EntityType<E> type, ICapabilityProvider<? super E, C, T> provider) {
        cap.byType.computeIfAbsent(type, k -> new ArrayList<>()).add((ICapabilityProvider<Entity, C, T>) (ICapabilityProvider<?, C, T>) provider);
    }
    @SuppressWarnings("unchecked")
    public <T, C> void registerItem(ItemCapability<T, C> cap, ICapabilityProvider<ItemStack, C, T> provider, ItemLike... items) {
        for (ItemLike i : items) cap.byItem.computeIfAbsent(i.asItem(), k -> new ArrayList<>()).add(provider);
    }
    public boolean isBlockRegistered(BlockCapability<?, ?> cap, Block b) { return cap.byBlock.containsKey(b); }
    public boolean isEntityRegistered(EntityCapability<?, ?> cap, EntityType<?> t) { return cap.byType.containsKey(t); }
    public boolean isItemRegistered(ItemCapability<?, ?> cap, Item i) { return cap.byItem.containsKey(i); }
}
