package net.neoforged.neoforge.fluids;

import com.mojang.serialization.Codec;
import java.util.function.Predicate;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponentHolder;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.material.Fluid;

/** An immutable fluid stack for use as a data component value. */
public class SimpleFluidContent implements DataComponentHolder {
    public static final SimpleFluidContent EMPTY = new SimpleFluidContent(FluidStack.EMPTY);
    public static final Codec<SimpleFluidContent> CODEC = FluidStack.OPTIONAL_CODEC.xmap(SimpleFluidContent::new, c -> c.fluidStack);
    public static final StreamCodec<RegistryFriendlyByteBuf, SimpleFluidContent> STREAM_CODEC = FluidStack.OPTIONAL_STREAM_CODEC.map(SimpleFluidContent::new, c -> c.fluidStack);

    private final FluidStack fluidStack;
    private SimpleFluidContent(FluidStack s) { fluidStack = s; }

    public static SimpleFluidContent copyOf(FluidStack s) { return s.isEmpty() ? EMPTY : new SimpleFluidContent(s.copy()); }
    public FluidStack copy() { return fluidStack.copy(); }
    public boolean isEmpty() { return fluidStack.isEmpty(); }
    public Fluid getFluid() { return fluidStack.getFluid(); }
    public Holder<Fluid> getFluidHolder() { return fluidStack.getFluidHolder(); }
    public boolean is(TagKey<Fluid> t) { return fluidStack.is(t); }
    public boolean is(Fluid f) { return fluidStack.is(f); }
    public boolean is(Predicate<Holder<Fluid>> p) { return p.test(getFluidHolder()); }
    public boolean is(Holder<Fluid> h) { return fluidStack.is(h); }
    public boolean is(HolderSet<Fluid> s) { return s.contains(getFluidHolder()); }
    public int getAmount() { return fluidStack.getAmount(); }
    public FluidType getFluidType() { return fluidStack.getFluidType(); }
    public boolean is(FluidType t) { return getFluidType() == t; }
    public boolean matches(FluidStack s) { return FluidStack.matches(fluidStack, s); }
    public boolean isSameFluid(FluidStack s) { return FluidStack.isSameFluid(fluidStack, s); }
    public boolean isSameFluidSameComponents(FluidStack s) { return FluidStack.isSameFluidSameComponents(fluidStack, s); }
    public boolean isSameFluidSameComponents(SimpleFluidContent o) { return FluidStack.isSameFluidSameComponents(fluidStack, o.fluidStack); }
    @Override public DataComponentMap getComponents() { return fluidStack.getComponents(); }
    @Override public boolean equals(Object o) { return o instanceof SimpleFluidContent c && FluidStack.matches(fluidStack, c.fluidStack); }
    @Override public int hashCode() { return fluidStack.getAmount() * 31 + FluidStack.hashFluidAndComponents(fluidStack); }
}
