package net.neoforged.neoforge.fluids;

import net.minecraft.core.Holder;
import net.minecraft.world.level.material.*;
/** Minimal fluid stack (fluid + amount). Keystone has no fluid transfer API. */
public final class FluidStack {
    public static final FluidStack EMPTY = new FluidStack(Fluids.EMPTY, 0);
    private final Fluid fluid; private int amount;
    public FluidStack(Fluid f, int a) { fluid = f; amount = a; }
    public FluidStack(Holder<Fluid> f, int a) { this(f.value(), a); }
    public Fluid getFluid() { return isEmpty() ? Fluids.EMPTY : fluid; }
    public Holder<Fluid> getFluidHolder() { return getFluid().builtInRegistryHolder(); }
    public int getAmount() { return isEmpty() ? 0 : amount; }
    public void setAmount(int a) { amount = a; }
    public void grow(int a) { amount += a; }
    public void shrink(int a) { amount -= a; }
    public boolean isEmpty() { return amount <= 0 || fluid == Fluids.EMPTY; }
    public FluidStack copy() { return new FluidStack(fluid, amount); }
    public FluidStack copyWithAmount(int a) { return new FluidStack(fluid, a); }
    public boolean is(Fluid f) { return getFluid() == f; }
    public static boolean isSameFluid(FluidStack a, FluidStack b) { return a.getFluid() == b.getFluid(); }
    public static boolean isSameFluidSameComponents(FluidStack a, FluidStack b) { return isSameFluid(a, b); }
}
