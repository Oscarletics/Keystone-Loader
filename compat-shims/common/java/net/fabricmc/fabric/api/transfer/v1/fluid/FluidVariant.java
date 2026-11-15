package net.fabricmc.fabric.api.transfer.v1.fluid;

import net.fabricmc.fabric.api.transfer.v1.storage.TransferVariant;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

/** A fluid kind. */
public interface FluidVariant extends TransferVariant<Fluid> {
    static FluidVariant blank() { return Impl.BLANK; }
    static FluidVariant of(Fluid fluid) { return fluid == Fluids.EMPTY ? Impl.BLANK : new Impl(fluid); }
    default Fluid getFluid() { return getObject(); }
    // 26.x: components are not kept (Keystone variants are fluid-only); the codec stores the fluid id
//26x     static FluidVariant of(Fluid fluid, net.minecraft.core.component.DataComponentPatch components) { return of(fluid); }
//26x     default net.minecraft.core.component.DataComponentPatch getComponentsPatch() { return net.minecraft.core.component.DataComponentPatch.EMPTY; }
//26x     com.mojang.serialization.Codec<FluidVariant> CODEC = net.minecraft.core.registries.BuiltInRegistries.FLUID.byNameCodec().xmap(FluidVariant::of, FluidVariant::getFluid);

    /** Keystone implementation. */
    final class Impl implements FluidVariant {
        static final Impl BLANK = new Impl(Fluids.EMPTY);
        private final Fluid fluid;
        Impl(Fluid fluid) { this.fluid = fluid; }
        @Override public Fluid getObject() { return fluid; }
        @Override public boolean isBlank() { return fluid == Fluids.EMPTY; }
        @Override public boolean equals(Object o) { return o instanceof Impl && ((Impl) o).fluid == fluid; }
        @Override public int hashCode() { return fluid.hashCode(); }
    }
}
