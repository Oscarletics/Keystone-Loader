package net.fabricmc.fabric.api.transfer.v1.fluid;

import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.Level;

/** Fluid properties (name, sounds, light, temperature, viscosity); defaults follow water. */
public interface FluidVariantAttributeHandler {
    default Component getName(FluidVariant fluidVariant) { return fluidVariant.getFluid().defaultFluidState().createLegacyBlock().getBlock().getName(); }
    default Component getColoredName(FluidVariant fluidVariant) { return getName(fluidVariant); }
    default int getAssociatedColor(FluidVariant fluidVariant) { return -1; }
    default Optional<SoundEvent> getFillSound(FluidVariant variant) { return Optional.empty(); }
    default Optional<SoundEvent> getEmptySound(FluidVariant variant) { return Optional.empty(); }
    default int getLightEmission(FluidVariant variant) { return 0; }
    default int getTemperature(FluidVariant variant) { return FluidConstants.WATER_TEMPERATURE; }
    default int getViscosity(FluidVariant variant, Level world) { return FluidConstants.WATER_VISCOSITY; }
    default boolean isLighterThanAir(FluidVariant variant) { return false; }
}
