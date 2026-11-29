package net.neoforged.neoforge.transfer.fluid;

import net.minecraft.core.NonNullList;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.StacksResourceHandler;

/** Fluid tanks backed by a list of FluidStacks, each holding up to {@code capacity}. */
public class FluidStacksResourceHandler extends StacksResourceHandler<FluidStack, FluidResource> {
    protected final int capacity;
    public FluidStacksResourceHandler(int size, int capacity) { super(size, FluidStack.EMPTY, FluidStack.OPTIONAL_CODEC); this.capacity = capacity; }
    public FluidStacksResourceHandler(NonNullList<FluidStack> stacks, int capacity) { super(stacks, FluidStack.EMPTY, FluidStack.OPTIONAL_CODEC); this.capacity = capacity; }
    @Override public FluidResource getResourceFrom(FluidStack s) { return FluidResource.of(s); }
    @Override public int getAmountFrom(FluidStack s) { return s.getAmount(); }
    @Override protected FluidStack getStackFrom(FluidResource r, int amount) { return r.toStack(amount); }
    @Override protected int getCapacity(int index, FluidResource r) { return capacity; }
    @Override protected FluidStack copyOf(FluidStack s) { return s.copy(); }
    @Override public boolean matches(FluidStack s, FluidResource r) { return r.matches(s); }
}
