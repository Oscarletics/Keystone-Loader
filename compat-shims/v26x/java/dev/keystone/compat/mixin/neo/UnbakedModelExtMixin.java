package dev.keystone.compat.mixin.neo;

import net.minecraft.client.resources.model.UnbakedModel;
import net.neoforged.neoforge.client.extensions.UnbakedModelExtension;
import org.spongepowered.asm.mixin.Mixin;

/** Official NeoForge: {@code UnbakedModel} extends {@link UnbakedModelExtension}. */
@Mixin(UnbakedModel.class)
public interface UnbakedModelExtMixin extends UnbakedModelExtension {}
