package net.neoforged.neoforge.fluids;

import net.minecraft.core.TypedInstance;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.world.level.material.Fluid;

/** A fluid with an amount and components (FluidStack, FluidStackTemplate). */
@dev.keystone.compat.StubRest
public interface FluidInstance extends TypedInstance<Fluid>, DataComponentGetter {
    String FIELD_ID = "id", FIELD_AMOUNT = "amount", FIELD_COMPONENTS = "components";
    int amount();
    default FluidType getFluidType() { return dev.keystone.compat.neoforge.FluidTypes.of(typeHolder().value()); }
    default boolean is(FluidType type) { return getFluidType() == type; }
}
