package net.neoforged.neoforge.client.extensions;

import net.minecraft.client.resources.model.ResolvableModel;
import net.minecraft.util.context.ContextMap;

/** Official NeoForge 26.x: unbaked models may contribute additional bake properties and extra model dependencies. */
public interface UnbakedModelExtension extends ResolvableModel {
    default void fillAdditionalProperties(ContextMap.Builder builder) {}

    @Override
    default void resolveDependencies(Resolver resolver) {}
}
