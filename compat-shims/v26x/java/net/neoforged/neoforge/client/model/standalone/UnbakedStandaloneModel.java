package net.neoforged.neoforge.client.model.standalone;

import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelDebugName;
import net.minecraft.client.resources.model.ResolvableModel;

/** An unbaked standalone (non-block/item atlas) model registered via {@code ModelEvent.RegisterStandalone}. */
public interface UnbakedStandaloneModel<T> extends ResolvableModel {
    T bake(ModelBaker baker, ModelDebugName name);
}
