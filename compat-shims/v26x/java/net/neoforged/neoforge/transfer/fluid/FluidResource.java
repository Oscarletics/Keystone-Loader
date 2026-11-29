package net.neoforged.neoforge.transfer.fluid;

import com.mojang.serialization.Codec;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidStackTemplate;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.transfer.resource.DataComponentHolderResource;

/** A fluid with its data components and no amount (immutable). Keystone's implementation of NeoForge's transfer API. */
@dev.keystone.compat.StubRest
public final class FluidResource implements DataComponentHolderResource<Fluid> {
    public static final FluidResource EMPTY = new FluidResource(FluidStack.EMPTY);
    public static final Codec<FluidResource> CODEC = FluidStack.fixedAmountCodec(1).xmap(FluidResource::of, FluidResource::toStack);
    public static final Codec<FluidResource> OPTIONAL_CODEC = FluidStack.OPTIONAL_CODEC.xmap(FluidResource::of, r -> r.toStack(1));
    public static final StreamCodec<RegistryFriendlyByteBuf, FluidResource> STREAM_CODEC = FluidStack.OPTIONAL_STREAM_CODEC.map(FluidResource::of, r -> r.toStack(1));

    private final FluidStack stack; // amount 1

    private FluidResource(FluidStack stack) { this.stack = stack; }
    public static FluidResource of(FluidStack s) { return s.isEmpty() ? EMPTY : new FluidResource(s.copyWithAmount(1)); }
    public static FluidResource of(FluidStackTemplate t) { return of(t.create()); }
    public static FluidResource of(Fluid f) { return f == Fluids.EMPTY ? EMPTY : new FluidResource(new FluidStack(f, 1)); }
    public static FluidResource of(Fluid f, DataComponentPatch patch) { return of(new FluidStack(f.builtInRegistryHolder(), 1, patch)); }
    public static FluidResource of(Holder<Fluid> h) { return of(h.value()); }
    public static FluidResource of(Holder<Fluid> h, DataComponentPatch patch) { return of(new FluidStack(h, 1, patch)); }

    @Override public Fluid value() { return stack.getFluid(); }
    public Fluid getFluid() { return stack.getFluid(); }
    @Override public Holder<Fluid> typeHolder() { return stack.getFluidHolder(); }
    public FluidType getFluidType() { return stack.getFluidType(); }
    @Override public boolean isEmpty() { return stack.isEmpty(); }
    @Override public boolean isComponentsPatchEmpty() { return stack.getComponentsPatch().isEmpty(); }
    @Override public FluidResource withMergedPatch(DataComponentPatch p) { if (isEmpty()) return this; FluidStack c = stack.copy(); c.applyComponents(p); return new FluidResource(c); }
    @Override public <D> FluidResource with(DataComponentType<D> t, D v) { if (isEmpty()) return this; FluidStack c = stack.copy(); c.set(t, v); return new FluidResource(c); }
    @Override public <D> FluidResource with(Supplier<? extends DataComponentType<D>> t, D v) { return with(t.get(), v); }
    @Override public FluidResource without(DataComponentType<?> t) { if (isEmpty()) return this; FluidStack c = stack.copy(); c.remove(t); return new FluidResource(c); }
    @Override public FluidResource without(Supplier<? extends DataComponentType<?>> t) { return without(t.get()); }
    @Override public DataComponentMap getComponents() { return stack.getComponents(); }
    @Override public DataComponentPatch getComponentsPatch() { return stack.getComponentsPatch(); }
    public FluidStack toStack(int amount) { return amount <= 0 || isEmpty() ? FluidStack.EMPTY : stack.copyWithAmount(amount); }
    private FluidStack toStack() { return toStack(1); }
    public boolean is(FluidType t) { return getFluidType() == t; }
    public boolean matches(FluidStack s) { return isEmpty() ? s.isEmpty() : FluidStack.isSameFluidSameComponents(stack, s); }
    public boolean matches(FluidStackTemplate t) { return !isEmpty() && FluidStack.isSameFluidSameComponents(stack, t); }
    public boolean test(Predicate<FluidStack> p) { return p.test(stack.copy()); }
    @Override public boolean equals(Object o) { return o == this || o instanceof FluidResource r && (isEmpty() ? r.isEmpty() : !r.isEmpty() && FluidStack.isSameFluidSameComponents(stack, r.stack)); }
    @Override public int hashCode() { return isEmpty() ? 0 : FluidStack.hashFluidAndComponents(stack); }
    @Override public String toString() { return isEmpty() ? "FluidResource[EMPTY]" : "FluidResource[" + typeHolder().getRegisteredName() + "]"; }
}
