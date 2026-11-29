package net.neoforged.neoforge.client.extensions;

import net.minecraft.client.resources.model.ResolvedModel;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.util.context.ContextMap;

/** Official NeoForge 26.x: walk the resolved parent chain and collect additional bake properties. */
public interface ResolvedModelExtension {
    static ContextMap findTopAdditionalProperties(ResolvedModel top) {
        ContextMap.Builder builder = ContextMap.builder();
        fillAdditionalProperties(top, builder);
        return builder.build();
    }

    private static void fillAdditionalProperties(ResolvedModel model, ContextMap.Builder builder) {
        if (model == null) return;
        fillAdditionalProperties(model.parent(), builder);
        UnbakedModel wrapped = model.wrapped();
        if (wrapped instanceof UnbakedModelExtension ext) ext.fillAdditionalProperties(builder);
    }

    default ContextMap getTopAdditionalProperties() {
        return findTopAdditionalProperties((ResolvedModel) this);
    }
}
