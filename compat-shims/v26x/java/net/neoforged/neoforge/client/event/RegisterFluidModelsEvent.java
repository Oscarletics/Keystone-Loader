package net.neoforged.neoforge.client.event;

import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.resources.model.sprite.MaterialBaker;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;

public final class RegisterFluidModelsEvent extends Event implements IModBusEvent {
    private final Map<Fluid, FluidModel> models;
    private final MaterialBaker materials;

    public RegisterFluidModelsEvent(Map<Fluid, FluidModel> models, MaterialBaker materials) {
        this.models = models;
        this.materials = materials;
    }

    public void register(FluidModel.Unbaked unbaked, Supplier<? extends Fluid> fluid) {
        register(unbaked, fluid.get());
    }

    public void register(FluidModel.Unbaked unbaked, Fluid fluid) {
        register(fluid, unbaked.bake(materials, fluid::toString));
    }

    public void register(FluidModel.Unbaked unbaked, Supplier<? extends Fluid> still, Supplier<? extends Fluid> flowing) {
        register(unbaked, still.get(), flowing.get());
    }

    public void register(FluidModel.Unbaked unbaked, Fluid still, Fluid flowing) {
        FluidModel baked = unbaked.bake(materials, still::toString);
        register(still, baked);
        register(flowing, baked);
    }

    private void register(Fluid fluid, FluidModel model) {
        FluidModel old = models.putIfAbsent(fluid, model);
        if (old != null) {
            throw new IllegalStateException("Duplicate FluidModel registration for Fluid " + fluid + " (old: " + old + ", new: " + model + ")");
        }
        Objects.requireNonNull(fluid);
    }
}
