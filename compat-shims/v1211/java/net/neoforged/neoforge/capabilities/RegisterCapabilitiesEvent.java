package net.neoforged.neoforge.capabilities;

import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;
/** Fired; registered providers are ignored by Keystone for now. */
public class RegisterCapabilitiesEvent extends Event implements IModBusEvent {
    public <T, C> void registerBlock(BlockCapability<T, C> cap, IBlockCapabilityProvider<T, C> provider, net.minecraft.world.level.block.Block... blocks) {}
    public <T, C, BE extends net.minecraft.world.level.block.entity.BlockEntity> void registerBlockEntity(BlockCapability<T, C> cap, net.minecraft.world.level.block.entity.BlockEntityType<BE> type, ICapabilityProvider<? super BE, C, T> provider) {}
}
