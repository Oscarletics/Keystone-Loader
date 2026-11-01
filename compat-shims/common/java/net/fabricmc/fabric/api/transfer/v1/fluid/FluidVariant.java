package net.fabricmc.fabric.api.transfer.v1.fluid;

import net.fabricmc.fabric.api.transfer.v1.storage.TransferVariant;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

/** A fluid kind. */
public interface FluidVariant extends TransferVariant<Fluid> {
    static FluidVariant blank() { return Impl.BLANK; }
    static FluidVariant of(Fluid fluid) { return fluid == Fluids.EMPTY ? Impl.BLANK : new Impl(fluid); }
    default Fluid getFluid() { return getObject(); }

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
