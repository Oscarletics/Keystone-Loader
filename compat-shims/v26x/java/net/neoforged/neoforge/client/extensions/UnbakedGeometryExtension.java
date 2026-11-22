package net.neoforged.neoforge.client.extensions;

import net.minecraft.client.renderer.block.dispatch.ModelState;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelDebugName;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.client.resources.model.geometry.UnbakedGeometry;
import net.minecraft.client.resources.model.sprite.TextureSlots;
import net.minecraft.util.context.ContextMap;

/** Official NeoForge 26.x: adds a ContextMap-aware bake overload that defaults to the vanilla four-argument bake. */
public interface UnbakedGeometryExtension {
    default QuadCollection bake(TextureSlots textureSlots, ModelBaker modelBaker, ModelState modelState, ModelDebugName name, ContextMap additionalProperties) {
        return ((UnbakedGeometry) this).bake(textureSlots, modelBaker, modelState, name);
    }
}
