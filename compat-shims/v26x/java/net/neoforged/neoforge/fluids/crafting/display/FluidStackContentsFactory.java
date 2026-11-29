package net.neoforged.neoforge.fluids.crafting.display;

import net.neoforged.neoforge.fluids.FluidStack;

/** Identity factory: a FluidStack slot display resolves to the FluidStack itself. */
public class FluidStackContentsFactory implements ForFluidStacks<FluidStack> {
    public static final FluidStackContentsFactory INSTANCE = new FluidStackContentsFactory();
    public FluidStackContentsFactory() {}
    @Override public FluidStack forStack(FluidStack stack) { return stack; }
}
