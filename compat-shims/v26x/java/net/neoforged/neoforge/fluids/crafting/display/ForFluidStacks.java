package net.neoforged.neoforge.fluids.crafting.display;

import net.minecraft.core.Holder;
import net.minecraft.world.item.crafting.display.DisplayContentsFactory;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;

/** DisplayContentsFactory that can materialize fluid stacks (NeoForge 26.x). */
public interface ForFluidStacks<T> extends DisplayContentsFactory<T> {
    default T forStack(Holder<Fluid> fluid) { return forStack(new FluidStack(fluid, 1000)); }
    default T forStack(Fluid fluid) { return forStack(fluid.builtInRegistryHolder()); }
    T forStack(FluidStack stack);
}
